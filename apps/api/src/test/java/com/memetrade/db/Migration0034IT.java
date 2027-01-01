package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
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
 * 261201-bot-delete-discovery U4, Step 2 (reliability-design.md RD-5; NFR10.1): the migration 0034 adds the request
 * (append-only), the items (with the closed lists of the wait and of the end), the receipt, the column
 * {@code real_order.close_request_id} and the four checks of the origin with {@code CLOSE_REQUEST}. The rows of the
 * shapes of today stay valid; a CLOSE_REQUEST order without its request, or a buy, is refused. Every changeset has its
 * rollback.
 */
class Migration0034IT extends AbstractPostgresIT {

    @Test
    void theEightChangesetsCreateTheThreeTablesAndTheColumn() throws Exception {
        // 261211-canvas-charts U1: the 0035 (two: the table of the snapshots and its privileges) comes after it, and
        // U3 the 0036 (two: the table of the hourly price and its privileges); 261216-web-canvas-fidelity U2 the 0037
        // (one); 261221-site-comercial the 0038 (three: the waitlist) and the 0039 (two: the visits of the site);
        // 261229-cadastro-usuario U1 the 0040 (three: the registration, the e-mail of the invitation, the privileges)
        // and U4 the 0041 (three: the refusals, the wider lists, the privileges), U6 the 0042 and U7 the 0043 (two
        // each).
        assertThat(AnonymizationMigrationIT.changesetsFrom("0034-real-close-request.sql"))
                .isEqualTo(8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
        assertThat(jdbc.sql("select count(*) from pg_tables where tablename in ('bot_position_close_request',"
                                + " 'real_close_item', 'real_close_outcome')")
                        .query(Long.class)
                        .single())
                .isEqualTo(3);
        assertThat(jdbc.sql("select count(*) from information_schema.columns where table_name = 'real_order'"
                                + " and column_name = 'close_request_id'")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(jdbc.sql("select count(*) from pg_indexes where indexname in ('bot_position_close_request_bot_idx',"
                                + " 'real_close_item_open_bot_idx', 'real_order_close_request_idx')")
                        .query(Long.class)
                        .single())
                .isEqualTo(3);
    }

    @Test
    void theRequestIsReadAndInsertedButNeverChangedNorDeletedByTheApplication() {
        UUID bot = Migration0026IT.bot(jdbc);
        UUID request = request(jdbc, bot);

        assertThat(privilege(jdbc, "bot_position_close_request", "INSERT")).isTrue();
        assertThat(privilege(jdbc, "bot_position_close_request", "UPDATE")).isFalse();
        assertThat(privilege(jdbc, "bot_position_close_request", "DELETE")).isFalse();
        assertThat(privilege(jdbc, "real_close_item", "UPDATE")).isTrue();
        assertThat(privilege(jdbc, "real_close_item", "DELETE")).isFalse();
        assertThat(privilege(jdbc, "real_close_outcome", "UPDATE")).isFalse();
        assertThatThrownBy(() -> jdbc.sql(
                                "update bot_position_close_request set requested_at = now()" + " where request_id = :r")
                        .param("r", request)
                        .update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> connect(OWNER)
                        .sql("update bot_position_close_request set requested_at = now() where request_id = :r")
                        .param("r", request)
                        .update())
                .isInstanceOf(DataAccessException.class)
                .hasStackTraceContaining("append-only");
        assertThatThrownBy(
                        () -> connect(OWNER).sql("truncate real_close_outcome").update())
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void theRequestGoesWithItsBotByTheCascade() {
        UUID bot = Migration0026IT.bot(jdbc);
        request(jdbc, bot);

        connect(OWNER).sql("delete from bot where bot_id = :b").param("b", bot).update();

        assertThat(jdbc.sql("select count(*) from bot_position_close_request where bot_id = :b")
                        .param("b", bot)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void theShapesOfTodayStayValidAndCloseRequestIsASellOfABotWithItsRequest() {
        UUID bot = Migration0026IT.bot(jdbc);
        Owner owner = owner(jdbc, bot);

        assertThatCode(() -> order(owner, "BOT", bot, null, null, "BUY")).doesNotThrowAnyException();
        assertThatCode(() -> order(owner, "USER_LIQUIDATION", null, UUID.randomUUID(), null, "SELL"))
                .doesNotThrowAnyException();
        assertThatCode(() -> order(owner, "CLOSE_REQUEST", bot, null, UUID.randomUUID(), "SELL"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> order(owner, "CLOSE_REQUEST", bot, null, null, "SELL"))
                .as("a CLOSE_REQUEST order without its request")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> order(owner, "CLOSE_REQUEST", bot, null, UUID.randomUUID(), "BUY"))
                .as("a CLOSE_REQUEST buy")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> order(owner, "CLOSE_REQUEST", null, null, UUID.randomUUID(), "SELL"))
                .as("a CLOSE_REQUEST order without its bot")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> order(owner, "BOT", bot, null, UUID.randomUUID(), "SELL"))
                .as("a BOT order never names a close request")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> order(owner, "USER_LIQUIDATION", null, UUID.randomUUID(), UUID.randomUUID(), "SELL"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> order(owner, "MANUAL", bot, null, null, "SELL"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theEvaluationOfACloseRequestCarriesItsBotAndItsDecision() {
        UUID bot = Migration0026IT.bot(jdbc);
        Owner owner = owner(jdbc, bot);

        assertThatCode(() -> evaluation(owner, "CLOSE_REQUEST", bot, UUID.randomUUID()))
                .doesNotThrowAnyException();
        assertThatCode(() -> evaluation(owner, "USER_LIQUIDATION", null, null)).doesNotThrowAnyException();
        assertThatCode(() -> evaluation(owner, "BOT", bot, UUID.randomUUID())).doesNotThrowAnyException();
        assertThatThrownBy(() -> evaluation(owner, "CLOSE_REQUEST", bot, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> evaluation(owner, "CLOSE_REQUEST", null, UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> evaluation(owner, "BOT", null, UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anItemEndsWithAReasonOfTheClosedListAndWaitsWithAReasonOfItsOwnList() {
        UUID bot = Migration0026IT.bot(jdbc);
        UUID request = request(jdbc, bot);
        item(jdbc, request, bot, "MINT1", 5);

        assertThatThrownBy(() -> item(jdbc, request, bot, "MINT2", 0))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> end(request, "MINT1", "NOT_A_REASON"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("update real_close_item set ended_at = now() where request_id = :r")
                        .param("r", request)
                        .update())
                .as("an end without its reason")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("update real_close_item set wait_started_at = now(),"
                                + " last_wait_reason = 'NOTHING_TO_SELL' where request_id = :r")
                        .param("r", request)
                        .update())
                .as("NOTHING_TO_SELL is an end, never a wait")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> end(request, "MINT1", "NOTHING_TO_SELL")).doesNotThrowAnyException();
    }

    @Test
    @SuppressWarnings("deprecation")
    void undoingAndApplyingAgainBringsBackTheChecksOfTodayAndThenTheNewOnes() throws Exception {
        String dbName = "u4close_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        UUID bot = Migration0026IT.bot(app);
        Owner owner = owner(app, bot);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            liquibase.rollback(AnonymizationMigrationIT.changesetsFrom("0034-real-close-request.sql"), "");
        }
        assertThat(connect(OWNER, url)
                        .sql("select to_regclass('public.real_close_item') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        assertThatCode(() -> owner.with(app).orderOfToday(bot)).doesNotThrowAnyException();

        migrate(url);

        assertThatCode(() -> owner.with(app).order("CLOSE_REQUEST", bot, null, UUID.randomUUID(), "SELL"))
                .doesNotThrowAnyException();
        assertThat(privilege(app, "bot_position_close_request", "UPDATE")).isFalse();
    }

    // ----- helpers -----

    /** The tenant and the person of a bot, and the client that writes their rows. */
    record Owner(JdbcClient client, UUID tenantId, UUID userId) {

        Owner with(JdbcClient other) {
            return new Owner(other, tenantId, userId);
        }

        void order(String origin, UUID bot, UUID liquidation, UUID closeRequest, String side) {
            boolean buy = "BUY".equals(side);
            client.sql("""
                            insert into real_order (real_order_id, tenant_id, user_id, bot_id, liquidation_id,
                              close_request_id, origin, idempotency_key, side, mint, input_lamports, input_base_units,
                              operation_mode, signing_mode, max_slippage_bps, reason, state, failure_code, created_at,
                              updated_at)
                            values (gen_random_uuid(), :tenant, :user, :bot, :liquidation, :close, :origin, :key,
                              :side, :mint, :lamports, :units, 'AUTO_FULL', 'AUTO_FULL', 100, 'teste', 'FAILED',
                              'NO_ROUTE', now(), now())""")
                    .param("tenant", tenantId)
                    .param("user", userId)
                    .param("bot", bot, java.sql.Types.OTHER)
                    .param("liquidation", liquidation, java.sql.Types.OTHER)
                    .param("close", closeRequest, java.sql.Types.OTHER)
                    .param("origin", origin)
                    .param("key", UUID.randomUUID().toString())
                    .param("side", side)
                    .param("mint", SyntheticIds.mint())
                    .param("lamports", buy ? 1_000L : null, java.sql.Types.BIGINT)
                    .param("units", buy ? null : 1_000L, java.sql.Types.BIGINT)
                    .update();
        }

        /** An order with the columns of before the U4 (no close_request_id). */
        void orderOfToday(UUID bot) {
            client.sql("""
                            insert into real_order (real_order_id, tenant_id, user_id, bot_id, origin, idempotency_key,
                              side, mint, input_base_units, operation_mode, signing_mode, max_slippage_bps, reason,
                              state, failure_code, created_at, updated_at)
                            values (gen_random_uuid(), :tenant, :user, :bot, 'BOT', :key, 'SELL', :mint, 10,
                              'AUTO_FULL', 'AUTO_FULL', 100, 'teste', 'FAILED', 'NO_ROUTE', now(), now())""")
                    .param("tenant", tenantId)
                    .param("user", userId)
                    .param("bot", bot)
                    .param("key", UUID.randomUUID().toString())
                    .param("mint", SyntheticIds.mint())
                    .update();
        }
    }

    private static Owner owner(JdbcClient client, UUID bot) {
        return client.sql("select tenant_id, owner_user_id from bot where bot_id = :b")
                .param("b", bot)
                .query((rs, row) -> new Owner(
                        client, rs.getObject("tenant_id", UUID.class), rs.getObject("owner_user_id", UUID.class)))
                .single();
    }

    private static void order(Owner owner, String origin, UUID bot, UUID liquidation, UUID close, String side) {
        owner.order(origin, bot, liquidation, close, side);
    }

    private static void evaluation(Owner owner, String origin, UUID bot, UUID decision) {
        owner.client()
                .sql("""
                        insert into real_risk_evaluation (evaluation_id, tenant_id, user_id, bot_id, decision_id, origin,
                          side, chain, mint, token_base_units, outcome, evaluated_at, evaluated_day)
                        values (gen_random_uuid(), :tenant, :user, :bot, :decision, :origin, 'SELL', 'solana', :mint,
                          10, 'APPROVED', now(), (now() at time zone 'UTC')::date)""")
                .param("tenant", owner.tenantId())
                .param("user", owner.userId())
                .param("bot", bot, java.sql.Types.OTHER)
                .param("decision", decision, java.sql.Types.OTHER)
                .param("origin", origin)
                .param("mint", SyntheticIds.mint())
                .update();
    }

    static UUID request(JdbcClient client, UUID bot) {
        UUID request = UUID.randomUUID();
        client.sql("""
                        insert into bot_position_close_request (request_id, bot_id, tenant_id, user_id, requested_at)
                        select :r, bot_id, tenant_id, owner_user_id, now() from bot where bot_id = :b""").param("r", request).param("b", bot).update();
        return request;
    }

    private static void item(JdbcClient client, UUID request, UUID bot, String mint, long planned) {
        client.sql("""
                        insert into real_close_item (request_id, mint, tenant_id, user_id, bot_id, planned_base_units,
                          created_at)
                        select :r, :mint, tenant_id, owner_user_id, bot_id, :planned, now() from bot where bot_id = :b""")
                .param("r", request)
                .param("mint", mint)
                .param("planned", planned)
                .param("b", bot)
                .update();
    }

    private void end(UUID request, String mint, String reason) {
        jdbc.sql("update real_close_item set ended_at = now(), end_reason = :reason where request_id = :r"
                        + " and mint = :m")
                .param("reason", reason)
                .param("r", request)
                .param("m", mint)
                .update();
    }

    private static boolean privilege(JdbcClient client, String table, String privilege) {
        return Boolean.TRUE.equals(client.sql("select has_table_privilege(current_user, :t, :p)")
                .param("t", table)
                .param("p", privilege)
                .query(Boolean.class)
                .single());
    }
}
