package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U1, Step 2 (FR1.1, FR2.2; BR2.5, BR5.6; RD-4; team.md Rollback): the migration 0040 creates
 * the registration of a person with exactly the columns of the plan, the optional e-mail of an invitation, one row per
 * CPF fingerprint, the three CPF fields together or none and only the privileges the application uses; it rolls back
 * alone and applies again.
 */
class Migration0040IT extends AbstractPostgresIT {

    private static final Timestamp NOW = Timestamp.from(Instant.parse("2026-12-29T12:00:00Z"));

    @Test
    void theTableAndTheColumnAreOnlyTheOnesOfThePlan() {
        assertThat(columns("user_registration"))
                .containsExactly(
                        "user_id uuid NO",
                        "tenant_id uuid NO",
                        "full_name character varying NO",
                        "email character varying NO",
                        "country character varying NO",
                        "birth_date date NO",
                        "cpf_encrypted bytea YES",
                        "cpf_key_version integer YES",
                        "cpf_fingerprint text YES",
                        "version integer NO",
                        "created_at timestamp with time zone NO",
                        "updated_at timestamp with time zone NO");
        assertThat(columns("invite")).contains("email character varying YES");
    }

    @Test
    void aFingerprintBelongsToOneAccountAndRowsWithoutACpfNeverCollide() {
        String fingerprint = "f".repeat(32) + UUID.randomUUID().toString().replace("-", "");
        insert(jdbc, person(jdbc), new byte[] {1}, 1, fingerprint);

        TestAccounts.Seeded other = person(jdbc);
        assertThatThrownBy(() -> insert(jdbc, other, new byte[] {2}, 1, fingerprint))
                .isInstanceOf(DuplicateKeyException.class);
        assertThatCode(() -> insert(jdbc, person(jdbc), null, null, null)).doesNotThrowAnyException();
        assertThatCode(() -> insert(jdbc, person(jdbc), null, null, null)).doesNotThrowAnyException();
    }

    @Test
    void theThreeFieldsOfTheCpfExistTogetherAndTheKeyVersionStartsAtOne() {
        TestAccounts.Seeded person = person(jdbc);
        assertThatThrownBy(() -> insert(jdbc, person, new byte[] {1}, 1, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(
                        jdbc, person, new byte[] {1}, null, UUID.randomUUID().toString()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, person, null, 1, UUID.randomUUID().toString()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(
                        jdbc, person, new byte[] {1}, 0, UUID.randomUUID().toString()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aRegistrationNeedsItsAccountAndThereIsOnePerAccount() {
        assertThatThrownBy(() -> insert(
                        jdbc,
                        new TestAccounts.Seeded(UUID.randomUUID(), UUID.randomUUID(), SyntheticIds.mint()),
                        null,
                        null,
                        null))
                .isInstanceOf(DataIntegrityViolationException.class);
        TestAccounts.Seeded person = person(jdbc);
        insert(jdbc, person, null, null, null);
        assertThatThrownBy(() -> insert(jdbc, person, null, null, null)).isInstanceOf(DuplicateKeyException.class);
        assertThat(jdbc.sql("select version from user_registration where user_id = :id")
                        .param("id", person.userId())
                        .query(Integer.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    void theApplicationLoginReadsInsertsUpdatesAndDeletesOnly() {
        assertThat(privileges(jdbc)).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
    }

    @Test
    @SuppressWarnings("deprecation")
    void theThreeChangesetsRollBackAndApplyAgain() throws Exception {
        String dbName = "u1reg_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded person = TestAccounts.betaUser(app, SyntheticIds.mint());
        // The seed may already store a registration of its own for the person.
        app.sql("delete from user_registration").update();
        insert(app, person, null, null, null);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0040-user-registration.sql");
            // The 3 of 0040, then the 3 of 0041 (U4), the 2 of 0042 (U6) and the 2 of 0043 (U7), with rollback.
            assertThat(changesets).isEqualTo(3 + 3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        JdbcClient owner = connect(OWNER, url);
        assertThat(owner.sql("select count(*) from information_schema.columns where table_name = 'user_registration'"
                                + " or (table_name = 'invite' and column_name = 'email')")
                        .query(Long.class)
                        .single())
                .isZero();
        // Only what the migration added leaves: the account stays.
        assertThat(owner.sql("select count(*) from app_user").query(Long.class).single())
                .isEqualTo(1);

        migrate(url);

        insert(app, person, null, null, null);
        assertThat(privileges(app)).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
    }

    /** An account of its own without any registration row, whatever the shared seed stores. */
    private static TestAccounts.Seeded person(JdbcClient client) {
        TestAccounts.Seeded person = TestAccounts.betaUser(client, SyntheticIds.mint());
        client.sql("delete from user_registration where user_id = :id")
                .param("id", person.userId())
                .update();
        return person;
    }

    private static void insert(
            JdbcClient client, TestAccounts.Seeded person, byte[] encrypted, Integer keyVersion, String fingerprint) {
        client.sql("""
                        insert into user_registration
                            (user_id, tenant_id, full_name, email, country, birth_date, cpf_encrypted, cpf_key_version,
                             cpf_fingerprint, created_at, updated_at)
                        values (:user, :tenant, 'Pessoa de Teste', 'pessoa@example.test', 'PT', :birth, :encrypted,
                                :keyVersion, :fingerprint, :now, :now)
                        """)
                .param("user", person.userId())
                .param("tenant", person.tenantId())
                .param("birth", LocalDate.parse("1990-01-01"))
                .param("encrypted", encrypted, java.sql.Types.BINARY)
                .param("keyVersion", keyVersion, java.sql.Types.INTEGER)
                .param("fingerprint", fingerprint, java.sql.Types.VARCHAR)
                .param("now", NOW)
                .update();
    }

    private List<String> columns(String table) {
        return jdbc.sql("""
                        select column_name || ' ' || data_type || ' ' || is_nullable from information_schema.columns
                        where table_name = :table order by ordinal_position
                        """).param("table", table).query(String.class).list();
    }

    private static List<String> privileges(JdbcClient client) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql(
                                "select has_table_privilege(current_user, 'user_registration', :privilege)")
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
