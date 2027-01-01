package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.RiskRows;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U4, Step 2 (NFR2.3, NFR7.7, NFR8.7; RD-4): the migration 0041 creates the mark of a refused
 * registration with only the four columns of the plan, one per account, and widens every closed list a refused buy is
 * written to without losing a value; it rolls back alone and applies again.
 */
class Migration0041IT extends AbstractPostgresIT {

    @Test
    void theRefusalKeepsOnlyTheAccountTheReasonAndTheInstant() {
        assertThat(jdbc.sql("""
                                select column_name || ' ' || data_type || ' ' || is_nullable
                                from information_schema.columns where table_name = 'registration_refusal'
                                order by ordinal_position
                                """).query(String.class).list())
                .containsExactly(
                        "user_id uuid NO",
                        "tenant_id uuid NO",
                        "reason character varying NO",
                        "refused_at timestamp with time zone NO");
    }

    @Test
    void thereIsOneRefusalPerAccountOfARealAccountAndOnlyWithTheTwoReasons() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        refuse(jdbc, person, "UNDERAGE");

        assertThatThrownBy(() -> refuse(jdbc, person, "CPF_IN_USE")).isInstanceOf(DuplicateKeyException.class);
        assertThatThrownBy(() -> refuse(jdbc, TestAccounts.betaUser(jdbc, SyntheticIds.mint()), "OTHER"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("registration_refusal_reason_ck");
        assertThatThrownBy(() -> refuse(
                        jdbc,
                        new TestAccounts.Seeded(UUID.randomUUID(), UUID.randomUUID(), SyntheticIds.mint()),
                        "UNDERAGE"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("registration_refusal_user_fk");
    }

    @Test
    void theApplicationLoginReadsInsertsUpdatesAndDeletesOnly() {
        assertThat(privileges(jdbc)).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
    }

    @Test
    void theBarrierRecordsTheRestrictedAccountAndStillRefusesAnUnknownReason() {
        Principal person = principal(TestAccounts.betaUser(jdbc, SyntheticIds.mint()));
        RiskRows rows = new RiskRows(jdbc);
        UUID bot = UUID.randomUUID();
        UUID evaluation = rows.evaluation(person, bot, "REJECTED", "1 hour");

        UUID rejection = rows.rejection(person, bot, evaluation, "ACCOUNT_RESTRICTED");
        assertThatCode(() -> detail(person, rejection, "ACCOUNT_RESTRICTED", "RESTRICTED"))
                .doesNotThrowAnyException();
        assertThatCode(() -> rows.rejection(person, bot, evaluation, "ORDER_SIZE,DRAWDOWN"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> rows.rejection(person, bot, evaluation, "ACCOUNT_BLOCKED"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("order_rejection_reasons_ck");
        assertThatThrownBy(() -> detail(person, rejection, "DRAWDOWN", "UNDERAGE"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("rejection_reason_detail_measured_ck");
    }

    /** The query of the runbook, run as it is written, counts who the previous image cannot show. */
    @Test
    void theQueryOfTheRunbookCountsEachRestrictedAccountOnce() throws Exception {
        String runbook = Files.readString(Path.of("../../docs/runbooks/cadastro-publicacao.md"));
        String query = runbook.substring(runbook.indexOf("```sql\nselect count(distinct tenant_id)") + 6);
        String count = query.substring(0, query.indexOf("```")).strip().replaceAll(";$", "");
        RiskRows rows = new RiskRows(jdbc);
        UUID bot = UUID.randomUUID();
        Principal other = principal(TestAccounts.betaUser(jdbc, SyntheticIds.mint()));
        rows.rejection(other, bot, rows.evaluation(other, bot, "REJECTED", "1 hour"), "ORDER_SIZE");
        long before = jdbc.sql(count).query(Long.class).single();

        Principal person = principal(TestAccounts.betaUser(jdbc, SyntheticIds.mint()));
        UUID evaluation = rows.evaluation(person, bot, "REJECTED", "1 hour");
        rows.rejection(person, bot, evaluation, "ACCOUNT_RESTRICTED");
        rows.rejection(person, bot, evaluation, "ORDER_SIZE,ACCOUNT_RESTRICTED");

        assertThat(jdbc.sql(count).query(Long.class).single()).isEqualTo(before + 1);
    }

    /** Every value the previous image writes is still in its list, and the new one is there once. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            real_risk_evaluation_code_value_ck | REAL_PAUSED,SIMULATED_SOURCE_ACTIVE,TOKEN_NOT_ELIGIBLE,STALE_DATA,REAL_LIMIT_EXCEEDED,REAL_CAP_EXCEEDED,ACCOUNT_RESTRICTED
            real_decision_request_discard_value_ck | RESERVATION_EXPIRED,BOT_NOT_OWNED,ORDER_IN_PROGRESS,STATE_CHANGED,LIQUIDATION_ACTIVE,REAL_DISABLED,EXIT_CANCEL_TIMEOUT,NOTHING_TO_SELL,ACCOUNT_RESTRICTED
            real_order_failure_value_ck | QUOTE_EXPIRED,UPSTREAM_UNAVAILABLE,SIGNING_REFUSED,SLIPPAGE_EXCEEDED,BLOCKHASH_EXPIRED,CHAIN_REJECTED,SIGNING_DEADLINE_EXPIRED,USER_REJECTED,MODE_LOWERED,REAL_DISABLED,PAUSED,KILL_SWITCH,RISK_REJECTED,ROUTE_TOO_LARGE,LIQUIDATION,NO_ROUTE,ACCOUNT_RESTRICTED
            """)
    void theListsOfTheRealOnlyGrow(String constraint, String values) {
        assertThat(listOf(jdbc, constraint)).containsExactly(values.split(","));
    }

    @Test
    @SuppressWarnings("deprecation")
    void theChangesetsRollBackAloneAndApplyAgain() throws Exception {
        String dbName = "u4std_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded person = TestAccounts.betaUser(app, SyntheticIds.mint());
        refuse(app, person, "UNDERAGE");

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0041-account-standing.sql");
            // The 3 of 0041, then the 2 of 0042 (U6) and the 2 of 0043 (U7).
            assertThat(changesets).isEqualTo(3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        JdbcClient owner = connect(OWNER, url);
        assertThat(owner.sql("select to_regclass('public.registration_refusal') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        assertThat(listOf(owner, "real_order_failure_value_ck"))
                .contains("NO_ROUTE")
                .doesNotContain("ACCOUNT_RESTRICTED");
        // Only what the migration added leaves: the account and its registration stay.
        assertThat(owner.sql("select count(*) from user_registration")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);

        migrate(url);

        refuse(app, person, "CPF_IN_USE");
        assertThat(listOf(owner, "real_order_failure_value_ck")).contains("ACCOUNT_RESTRICTED");
        assertThat(privileges(app)).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
    }

    /** NFR7.7: the account is the key and there is no other index to keep. */
    @Test
    void theAccountIsTheOnlyIndexOfTheRefusals() {
        assertThat(jdbc.sql("select indexdef from pg_indexes where tablename = 'registration_refusal'")
                        .query(String.class)
                        .list())
                .singleElement()
                .satisfies(index -> assertThat(index).contains("UNIQUE", "(user_id)"));
    }

    static void refuse(JdbcClient client, TestAccounts.Seeded person, String reason) {
        client.sql("""
                        insert into registration_refusal (user_id, tenant_id, reason, refused_at)
                        values (:user, :tenant, :reason, now())
                        """)
                .param("user", person.userId())
                .param("tenant", person.tenantId())
                .param("reason", reason)
                .update();
    }

    private void detail(Principal person, UUID rejection, String reason, String measured) {
        jdbc.sql("""
                        insert into rejection_reason_detail (rejection_id, tenant_id, owner_user_id, mode, reason,
                            measured, limit_value, unit)
                        values (:rejection, :tenant, :owner, 'PAPER', :reason, :measured, 'ACTIVE', 'REFERENCE')
                        """)
                .param("rejection", rejection)
                .param("tenant", person.tenantId())
                .param("owner", person.userId())
                .param("reason", reason)
                .param("measured", measured)
                .update();
    }

    private static Principal principal(TestAccounts.Seeded person) {
        return new Principal(person.tenantId(), person.userId(), Role.BETA_USER);
    }

    /** The values a CHECK of the form {@code column IS NULL OR column IN (...)} accepts, in its own order. */
    private static List<String> listOf(JdbcClient client, String constraint) {
        String definition = client.sql("select pg_get_constraintdef(oid) from pg_constraint where conname = :name")
                .param("name", constraint)
                .query(String.class)
                .single();
        return java.util.regex.Pattern.compile("'([A-Z_]+)'")
                .matcher(definition)
                .results()
                .map(match -> match.group(1))
                .toList();
    }

    private static List<String> privileges(JdbcClient client) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql(
                                "select has_table_privilege(current_user, 'registration_refusal', :privilege)")
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
