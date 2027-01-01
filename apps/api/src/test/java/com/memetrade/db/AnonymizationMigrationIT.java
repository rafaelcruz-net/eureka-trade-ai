package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Passo 7 of u5-anonymization (NFR5.3; reliability-design.md): the migration 0015 only adds or relaxes, every changeset
 * declares its rollback, every rollback runs on a base WITHOUT an anonymized account (and the migration applies again),
 * and the two CHECK constraints accept the valid rows and refuse the invalid ones.
 */
@Tag("u5-anonymization")
class AnonymizationMigrationIT extends AbstractPostgresIT {

    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "changelog", "changes", "0015-anonymization.sql");

    @Test
    void everyChangesetDeclaresItsRollbackAndTheNotNullRollbackSaysWhenItIsValid() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        Matcher changesets = Pattern.compile("--changeset ").matcher(sql);
        int count = 0;
        while (changesets.find()) {
            count++;
        }

        assertThat(count).isEqualTo(6);
        assertThat(sql.split("--rollback ", -1)).hasSize(count + 1);
        assertThat(sql).contains("valid ONLY BEFORE THE FIRST ANONYMIZATION");
        assertThat(sql.toLowerCase(java.util.Locale.ROOT))
                .doesNotContain("drop column address")
                .doesNotContain("grant feedback_retention")
                .doesNotContain("create trigger")
                .doesNotContain("drop trigger")
                .doesNotContain("create or replace function feedback_entry_guard");
    }

    @Test
    @SuppressWarnings("deprecation")
    void everyRollbackRunsOnABaseWithoutAnAnonymizedAccountAndTheMigrationAppliesAgain() throws Exception {
        String dbName = "u5anon_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient owner = connect(OWNER, url);
        TestAccounts.betaUser(connect(APP, url), SyntheticIds.mint());
        assertThat(functionExists(owner)).isTrue();

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            // Every changeset from 0015 to the last migration, counted from the files in the order of the master
            // changelog, so a later migration never leaves part of 0015 applied (a fixed count went one short with
            // 0017 and two with 0020). This also exercises the rollback of every later migration before 0015.
            int changesets = changesetsFrom("0015-anonymization.sql");
            assertThat(changesets).isGreaterThanOrEqualTo(6);
            assertThatCode(() -> liquibase.rollback(changesets, "")).doesNotThrowAnyException();
        }

        assertThat(functionExists(owner)).isFalse();
        assertThat(nullable(owner, "address")).isEqualTo("NO");
        assertThat(nullable(owner, "provider")).isEqualTo("NO");
        assertThat(owner.sql("""
                        select count(*) from information_schema.columns
                        where table_name = 'wallet' and column_name = 'anonymized_at'
                        """).query(Long.class).single()).isZero();
        assertThat(owner.sql("select count(*) from pg_indexes where indexname = 'login_challenge_wallet_idx'")
                        .query(Long.class)
                        .single())
                .isZero();

        migrate(url);

        assertThat(functionExists(owner)).isTrue();
        assertThat(nullable(owner, "address")).isEqualTo("YES");
    }

    /** The changesets of {@code first} and of every migration after it in the master changelog. */
    static int changesetsFrom(String first) throws java.io.IOException {
        Path changelog = Path.of("src", "main", "resources", "db", "changelog");
        String master = Files.readString(changelog.resolve("db.changelog-master.yaml"), StandardCharsets.UTF_8);
        Matcher includes =
                Pattern.compile("file:\\s*db/changelog/changes/(\\S+\\.sql)").matcher(master);
        int count = 0;
        boolean counting = false;
        while (includes.find()) {
            counting = counting || includes.group(1).equals(first);
            if (counting) {
                String sql = Files.readString(changelog.resolve("changes").resolve(includes.group(1)));
                count += (int) Pattern.compile("(?m)^--changeset ")
                        .matcher(sql)
                        .results()
                        .count();
            }
        }
        if (!counting) {
            throw new IllegalStateException(first + " is not in the master changelog");
        }
        return count;
    }

    @Test
    void theRollbackCountCoversEveryChangesetFromTheAnonymizationMigrationOn() throws Exception {
        // 0015 (6), 0016 (13), 0017 (1), 0018 (8), 0019 (10) and 0020 (1) when this test was written; it only grows.
        assertThat(changesetsFrom("0015-anonymization.sql")).isGreaterThanOrEqualTo(6 + 13 + 1 + 8 + 10 + 1);
        // 261121-paper-real-unico U4: the rollback above undoes and the migration applies again the 0026 (two
        // changesets,
        // each with its rollback) and the 0027 (one), the last migrations of the master.
        // 261201-bot-delete-discovery U1: the 0028 (two), 0029 (two), 0030 (one) and 0031 (three) come after them.
        // 261201-bot-delete-discovery U2: the 0032 (three: the table, its index and its privileges).
        // 261201-bot-delete-discovery U3: the 0033 (four: the table of the acceptances, the columns of the cycle
        // selection record, the triggers and the privileges) comes last.
        // 261211-canvas-charts U1: the 0035 (two: the table of the snapshots and its privileges).
        // 261211-canvas-charts U3: the 0036 (two: the table of the hourly price and its privileges) comes last.
        // 261221-site-comercial U1: the 0038 (three: the two tables of the waitlist and their privileges).
        assertThat(changesetsFrom("0026-bot-cycle-own-quantity-outcomes.sql"))
                .isEqualTo(3 + 8 + 3 + 4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0027-real-decision-request-bot-pending-sell-idx.sql"))
                .isEqualTo(1 + 8 + 3 + 4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0028-discovery-default-filter.sql"))
                .isEqualTo(8 + 3 + 4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0032-bot-deletion.sql")).isEqualTo(3 + 4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0033-real-discovery-acceptance.sql"))
                .isEqualTo(4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        // 261201-bot-delete-discovery U4: the 0034 (eight: the three tables, the column of real_order, the two pairs of
        // checks of the origin, the triggers and the privileges).
        assertThat(changesetsFrom("0034-real-close-request.sql")).isEqualTo(8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0035-pnl-snapshot.sql")).isEqualTo(2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0036-hourly-token-price.sql")).isEqualTo(2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        // 261216-web-canvas-fidelity U2: the 0037 (one: the partial index of the last confirmed REAL order).
        assertThat(changesetsFrom("0037-u2-last-order-index.sql")).isEqualTo(1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(changesetsFrom("0038-waitlist.sql")).isEqualTo(3 + 2 + 3 + 3 + 2 + 2);
        // 261221-site-comercial U6: the 0039 (two: the table of the visits and its privileges).
        assertThat(changesetsFrom("0039-site-visits.sql")).isEqualTo(2 + 3 + 3 + 2 + 2);
        // 261229-cadastro-usuario U1: the 0040 (three: the table of the registrations, the e-mail of the invitation and
        // the privileges).
        assertThat(changesetsFrom("0040-user-registration.sql")).isEqualTo(3 + 3 + 2 + 2);
        // 261229-cadastro-usuario U4: the 0041 (three: the refusals, the wider lists and the privileges).
        assertThat(changesetsFrom("0041-account-standing.sql")).isEqualTo(3 + 2 + 2);
        // 261229-cadastro-usuario U6: the 0042 (two: the reasons of an administrator and their privileges).
        assertThat(changesetsFrom("0042-admin-action-reason.sql")).isEqualTo(2 + 2);
        // 261229-cadastro-usuario U7: the 0043 (two: the block of an account and its privileges) comes last.
        assertThat(changesetsFrom("0043-account-block.sql")).isEqualTo(2);
    }

    @Test
    void theStatusCheckAcceptsAnonymizedAndRefusesAnythingElse() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        assertThatCode(() -> TestAccounts.setUserStatus(jdbc, person.userId(), "ANONYMIZED"))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> TestAccounts.setUserStatus(jdbc, person.userId(), "DELETED"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theWalletCheckAcceptsTheAnonymizedShapeOnly() {
        assertThatCode(() -> wallet(null, null, Instant.parse("2026-11-10T00:00:00Z")))
                .doesNotThrowAnyException();
        assertThatCode(() -> wallet(SyntheticIds.mint(), "PHANTOM", null)).doesNotThrowAnyException();
        assertThatThrownBy(() -> wallet(null, "PHANTOM", Instant.parse("2026-11-10T00:00:00Z")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> wallet(SyntheticIds.mint(), null, Instant.parse("2026-11-10T00:00:00Z")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> wallet(SyntheticIds.mint(), "PHANTOM", Instant.parse("2026-11-10T00:00:00Z")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> wallet(null, null, null)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theBase58CheckStillHoldsWhenTheAddressExists() {
        assertThatThrownBy(() -> wallet("0OIl-not-base58-0OIl-not-base58-0OIl", "PHANTOM", null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void wallet(String address, String provider, Instant anonymizedAt) {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        jdbc.sql("""
                        update wallet set address = :address, provider = :provider, anonymized_at = :at
                        where user_id = :user
                        """)
                .param("address", address)
                .param("provider", provider)
                .param("at", anonymizedAt == null ? null : Timestamp.from(anonymizedAt))
                .param("user", person.userId())
                .update();
    }

    private static boolean functionExists(JdbcClient client) {
        return client.sql("select count(*) from pg_proc where proname = 'erase_feedback_of_user'")
                        .query(Long.class)
                        .single()
                > 0;
    }

    private static String nullable(JdbcClient client, String column) {
        return client.sql("""
                        select is_nullable from information_schema.columns
                        where table_name = 'wallet' and column_name = :c
                        """).param("c", column).query(String.class).single();
    }
}
