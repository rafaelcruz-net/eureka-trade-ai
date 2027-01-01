package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U3, Step 2 (RD-4, SD-4; NFR10.1, NFR3.5): the migration 0033 adds the table of the
 * acceptances (append-only: the application login inserts and reads, an UPDATE, a direct DELETE or a TRUNCATE fails),
 * the two columns of the cycle selection record with the old records at 0 and without detail, and keeps the check of
 * the outcome. Every changeset has its rollback; the acceptances go with a draft really deleted (cascade).
 */
class Migration0033IT extends AbstractPostgresIT {

    @Test
    void theApplicationLoginReadsAndInsertsAnAcceptanceButNeverChangesIt() {
        UUID bot = Migration0026IT.bot(jdbc);
        assertThatCode(() -> accept(jdbc, bot, "WIZARD_VALIDATE")).doesNotThrowAnyException();

        assertThat(privilege(jdbc, "SELECT")).isTrue();
        assertThat(privilege(jdbc, "INSERT")).isTrue();
        assertThat(privilege(jdbc, "UPDATE")).isFalse();
        assertThat(privilege(jdbc, "DELETE")).isFalse();
        assertThat(privilege(jdbc, "TRUNCATE")).isFalse();
        assertThatThrownBy(() -> jdbc.sql("update bot_real_discovery_acceptance set origin = 'EDIT_SELECTION'"
                                + " where bot_id = :b")
                        .param("b", bot)
                        .update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.sql("delete from bot_real_discovery_acceptance where bot_id = :b")
                        .param("b", bot)
                        .update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(
                        () -> jdbc.sql("truncate bot_real_discovery_acceptance").update())
                .isInstanceOf(DataAccessException.class);
        assertThat(acceptances(jdbc, bot)).isEqualTo(1);
    }

    @Test
    void evenTheOwnerCannotUpdateNorTruncateAnAcceptance() {
        UUID bot = Migration0026IT.bot(jdbc);
        accept(jdbc, bot, "EDIT_SELECTION");

        assertThatThrownBy(() -> connect(OWNER)
                        .sql("update bot_real_discovery_acceptance set origin = 'WIZARD_VALIDATE' where bot_id = :b")
                        .param("b", bot)
                        .update())
                .isInstanceOf(DataAccessException.class)
                .hasStackTraceContaining("append-only");
        assertThatThrownBy(() -> connect(OWNER)
                        .sql("truncate bot_real_discovery_acceptance")
                        .update())
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void theOriginIsOneOfTheTwoKnownValues() {
        UUID bot = Migration0026IT.bot(jdbc);

        assertThatThrownBy(() -> accept(jdbc, bot, "API")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> accept(jdbc, bot, "EDIT_SELECTION")).doesNotThrowAnyException();
    }

    @Test
    void theAcceptancesGoWithTheirBotByTheCascade() {
        UUID bot = Migration0026IT.bot(jdbc);
        accept(jdbc, bot, "WIZARD_VALIDATE");
        accept(jdbc, bot, "EDIT_SELECTION");

        connect(OWNER).sql("delete from bot where bot_id = :b").param("b", bot).update();

        assertThat(acceptances(jdbc, bot)).isZero();
    }

    @Test
    void theTableIsIndexedByBotAndByTenant() {
        assertThat(jdbc.sql(
                                "select count(*) from pg_indexes where indexname in"
                                        + " ('bot_real_discovery_acceptance_bot_idx', 'bot_real_discovery_acceptance_tenant_idx')")
                        .query(Long.class)
                        .single())
                .isEqualTo(2);
    }

    @Test
    void theCycleRecordKeepsItsOutcomeCheckAndAcceptsTheBlockListDetailOnly() {
        UUID bot = Migration0026IT.bot(jdbc);

        assertThatCode(() -> record(jdbc, bot, "LISTING_UNAVAILABLE", 0, "BLOCKLIST"))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> record(jdbc, bot, "BLOCKLIST_UNAVAILABLE", 0, null))
                .as("the check of the outcome does not change")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> record(jdbc, bot, "SELECTED", 0, "FILTER"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> record(jdbc, bot, "SELECTED", -1, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @SuppressWarnings("deprecation")
    void undoingAndApplyingAgainKeepsTheOldRecordsAtZeroWithoutDetail() throws Exception {
        String dbName = "u3disc_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        UUID bot = Migration0026IT.bot(app);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0033-real-discovery-acceptance.sql");
            // The 4 of 0033, the 8 of 0034, the 2 of 0035 (261211-canvas-charts U1), the 2 of 0036 (U3) and the 1 of
            // 0037, and the 3 of 0038 and the 2 of 0039 (261221-site-comercial) and the 3 of 0040
            // and the 3 of 0041, the 2 of 0042 and the 2 of 0043 (261229-cadastro-usuario).
            assertThat(changesets).isEqualTo(4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        assertThat(connect(OWNER, url)
                        .sql("select to_regclass('public.bot_real_discovery_acceptance') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        // A record of before the U3, written with the columns of before.
        app.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                          filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints)
                        select gen_random_uuid(), bot_id, tenant_id, 'REAL', now(), 'TOKENS', null, null,
                          'LISTING_UNAVAILABLE', 0, '[]'::jsonb, '[]'::jsonb
                        from bot where bot_id = :b""").param("b", bot).update();

        migrate(url);

        assertThat(app.sql("select blocked_removed || '|' || coalesce(unavailable_detail, '-')"
                                + " from cycle_selection_record where bot_id = :b")
                        .param("b", bot)
                        .query(String.class)
                        .single())
                .isEqualTo("0|-");
        assertThatCode(() -> accept(app, bot, "WIZARD_VALIDATE")).doesNotThrowAnyException();
        assertThat(privilege(app, "UPDATE")).isFalse();
    }

    static void accept(JdbcClient client, UUID bot, String origin) {
        client.sql("""
                        insert into bot_real_discovery_acceptance (acceptance_id, bot_id, tenant_id, user_id, accepted_at,
                          origin)
                        select gen_random_uuid(), bot_id, tenant_id, owner_user_id, now(), :origin
                        from bot where bot_id = :b""").param("b", bot).param("origin", origin).update();
    }

    private static void record(JdbcClient client, UUID bot, String outcome, int blocked, String detail) {
        client.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                          filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints,
                          blocked_removed, unavailable_detail)
                        select gen_random_uuid(), bot_id, tenant_id, 'REAL', now(), 'TOKENS', null, null, :outcome, 0,
                          '[]'::jsonb, '[]'::jsonb, :blocked, :detail
                        from bot where bot_id = :b""")
                .param("b", bot)
                .param("outcome", outcome)
                .param("blocked", blocked)
                .param("detail", detail, java.sql.Types.VARCHAR)
                .update();
    }

    private static long acceptances(JdbcClient client, UUID bot) {
        return client.sql("select count(*) from bot_real_discovery_acceptance where bot_id = :b")
                .param("b", bot)
                .query(Long.class)
                .single();
    }

    private static boolean privilege(JdbcClient client, String privilege) {
        return Boolean.TRUE.equals(
                client.sql("select has_table_privilege(current_user, 'bot_real_discovery_acceptance', :p)")
                        .param("p", privilege)
                        .query(Boolean.class)
                        .single());
    }
}
