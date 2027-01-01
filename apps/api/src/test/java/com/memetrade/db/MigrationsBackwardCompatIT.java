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
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import liquibase.Contexts;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * U8 rollback test (infrastructure-specification.md "Rollback (Q4)", review R-09 of the Infrastructure Design): a
 * database in the format of the previous image (U5, changelog 0001 to 0010) gets 0011 applied by db-migrate, and
 *
 * <ul>
 *   <li>no column of the previous tables disappears or changes type or nullability (expand only);
 *   <li>the writes and reads of the previous image (guest session, account seed, bots, the U5 copy of the kill switch)
 *       keep working with the application login;
 *   <li>an ADMIN session row, written by U8, is accepted by the widened check and is simply not readable as a guest by
 *       the previous image (it filters nothing by role, the role column only gains a value).
 * </ul>
 *
 * The previous image itself is not started here: its SQL, verbatim from the U5 repositories, runs on the migrated
 * schema, which is what the previous context does at start-up and on the first requests.
 */
@Tag("u8")
class MigrationsBackwardCompatIT extends AbstractPostgresIT {

    private static String url;
    private static Set<String> previousColumns;

    @BeforeAll
    @SuppressWarnings("deprecation")
    static void migrateAPreviousDatabaseToU8() throws Exception {
        String dbName = "u5_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        try (Connection owner = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(owner));
            new Liquibase("db/changelog/u5-only.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts());
        }
        previousColumns = columns(connect(OWNER, url));
        migrate(url);
    }

    @Test
    void noPreviousColumnDisappearsOrChangesItsTypeOrNullability() {
        Set<String> now = columns(connect(OWNER, url));

        assertThat(previousColumns).isNotEmpty();
        // u3-reacceptance (NFR5.1, reliability-design.md): the ONLY designed relaxation, invite_id accepts null for a
        // REACCEPTANCE; the previous image never writes null there, so it keeps working. Nothing else may change.
        assertThat(previousColumns).contains("terms_acceptance.invite_id:uuid:NO");
        assertThat(now).contains("terms_acceptance.invite_id:uuid:YES");
        Set<String> expectedNow = new java.util.TreeSet<>(previousColumns);
        expectedNow.remove("terms_acceptance.invite_id:uuid:NO");
        expectedNow.add("terms_acceptance.invite_id:uuid:YES");
        // u5-anonymization (NFR5.3, cicd-pipeline.md): the second designed relaxation, the wallet of an anonymized
        // account loses its address and provider. The previous image never writes null there and never reads
        // anonymized_at, so it keeps working while no account was anonymized.
        assertThat(previousColumns)
                .contains("wallet.address:character varying:NO", "wallet.provider:character varying:NO");
        assertThat(now).contains("wallet.address:character varying:YES", "wallet.provider:character varying:YES");
        expectedNow.remove("wallet.address:character varying:NO");
        expectedNow.remove("wallet.provider:character varying:NO");
        expectedNow.add("wallet.address:character varying:YES");
        expectedNow.add("wallet.provider:character varying:YES");
        assertThat(now).containsAll(expectedNow);
        assertThat(now)
                .anyMatch(column -> column.startsWith("kill_switch_state.pending_bots:"))
                .anyMatch(column -> column.startsWith("feedback_entry.text:"));
    }

    @Test
    void thePreviousGuestSessionAndAccountWritesStillWork() {
        JdbcClient app = connect(APP, url);
        String address = SyntheticIds.mint();
        TestAccounts.Seeded guest = TestAccounts.betaUser(app, address);

        // JdbcSessionRepository.insert of the previous image, verbatim.
        assertThatCode(() -> app.sql("""
                                insert into user_session
                                  (session_id, user_id, tenant_id, role, refresh_token_digest, created_at,
                                   refresh_expires_at, absolute_expires_at, state, revoked_at)
                                values (:id, :user, :tenant, :role, :digest, :created, :refresh, :absolute, :state,
                                        null)
                                """)
                        .param("id", UUID.randomUUID())
                        .param("user", guest.userId())
                        .param("tenant", guest.tenantId())
                        .param("role", "BETA_USER")
                        .param("digest", "a".repeat(64))
                        .param("created", Timestamp.from(Instant.parse("2026-11-01T00:00:00Z")))
                        .param("refresh", Timestamp.from(Instant.parse("2026-11-01T08:00:00Z")))
                        .param("absolute", Timestamp.from(Instant.parse("2026-11-01T12:00:00Z")))
                        .param("state", "ACTIVE")
                        .update())
                .doesNotThrowAnyException();
        assertThat(app.sql("""
                                select u.role from wallet w join app_user u on u.user_id = w.user_id
                                where w.address = :address
                                """).param("address", address).query(String.class).single())
                .isEqualTo("BETA_USER");
    }

    /**
     * u5-anonymization (cicd-pipeline.md "Rollback da imagem antes da primeira anonimização"): the login read and the
     * per-request session read of the previous image, verbatim, still work on the schema of 0015 while no account was
     * anonymized (every wallet keeps its address and provider).
     */
    @Test
    void thePreviousLoginAndSessionReadsStillWorkWithoutAnAnonymizedAccount() {
        JdbcClient app = connect(APP, url);
        String address = SyntheticIds.mint();
        TestAccounts.Seeded guest = TestAccounts.betaUser(app, address);

        // JdbcAccountRepository.findByWallet of the previous image, verbatim.
        String status = app.sql("""
                        select u.user_id, u.tenant_id, u.role, u.status as user_status, t.status as tenant_status
                        from wallet w
                        join app_user u on u.user_id = w.user_id
                        join tenant t on t.tenant_id = u.tenant_id
                        where w.address = :address
                        """)
                .param("address", address)
                .query((rs, n) -> rs.getString("user_status"))
                .single();
        // JdbcIdentityDirectory.walletOf of the previous image, verbatim.
        String wallet = app.sql("select address from wallet where user_id = :id")
                .param("id", guest.userId())
                .query(String.class)
                .single();

        assertThat(status).isEqualTo("ACTIVE");
        assertThat(wallet).isEqualTo(address);
        assertThat(app.sql("select count(*) from wallet where address is null")
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void thePreviousReadsOfBotsAndTheSystemPauseStillRun() {
        JdbcClient app = connect(APP, url);
        for (String query : List.of(
                "select * from system_pause_state",
                "select * from bot order by bot_id limit 1",
                "select * from login_challenge where nonce = 'x'",
                "select * from invite order by created_at desc, invite_id limit 1",
                "select count(*) from audit_outbox where delivered_at is null")) {
            assertThatCode(() -> app.sql(query).query().listOfRows()).as(query).doesNotThrowAnyException();
        }
    }

    /**
     * 261229-cadastro-usuario U1 (BR5.6, NFR8.4): the previous image inserts an invitation without the new column and an
     * account without a registration; both writes and the reads by name still work on the schema of 0040.
     */
    @Test
    void thePreviousImageStillCreatesInvitationsAndAccountsWithoutTheRegistration() {
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded guest = TestAccounts.accountOfThePreviousImage(app, SyntheticIds.mint());
        UUID inviteId = UUID.randomUUID();

        // JdbcInviteRepository.insert of the previous image, verbatim.
        assertThatCode(() -> app.sql("""
                                insert into invite (invite_id, tenant_id, code_digest, code_suffix, status, issued_by,
                                                    created_at, expires_at)
                                values (:id, :tenant, :digest, 'abcd', 'PENDING', 'previous', :created, :expires)
                                """)
                        .param("id", inviteId)
                        .param("tenant", guest.tenantId())
                        .param("digest", "b".repeat(64))
                        .param("created", Timestamp.from(Instant.parse("2026-11-01T00:00:00Z")))
                        .param("expires", Timestamp.from(Instant.parse("2026-11-02T00:00:00Z")))
                        .update())
                .doesNotThrowAnyException();

        assertThat(app.sql("select count(*) from invite where invite_id = :id and email is null")
                        .param("id", inviteId)
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(app.sql("select count(*) from user_registration where user_id = :id")
                        .param("id", guest.userId())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    /**
     * 261229-cadastro-usuario U4 (NFR8.7): on the schema of 0041 the previous image creates an account without a
     * registration, opens a session for it and records a withdrawal to the main wallet, with its own SQL and without
     * knowing the refusals; the refused buys it writes keep the reasons it knows.
     */
    @Test
    void thePreviousImageStillCreatesAnAccountLogsInAndWithdrawsOnTheSchemaOfTheStanding() {
        JdbcClient app = connect(APP, url);
        String address = SyntheticIds.mint();
        TestAccounts.Seeded guest = TestAccounts.accountOfThePreviousImage(app, address);
        assertThatCode(() -> insertSession(app, guest, "BETA_USER")).doesNotThrowAnyException();
        Timestamp now = Timestamp.from(Instant.parse("2026-11-01T00:00:00Z"));
        UUID botWallet = UUID.randomUUID();
        UUID withdrawal = UUID.randomUUID();

        // JdbcBotWalletRepository.insert and insertWithdrawal of the previous image, verbatim.
        app.sql("insert into bot_wallet_account (bot_wallet_id, tenant_id, user_id, public_address, "
                        + "main_wallet_address, network, status, deposit_cursor, policy_reset_required, created_at)"
                        + " values (:id, :tenant, :user, :address, :main, :network, 'ACTIVE', null, false, :at)")
                .param("id", botWallet)
                .param("tenant", guest.tenantId())
                .param("user", guest.userId())
                .param("address", SyntheticIds.mint())
                .param("main", address)
                .param("network", "LOCALNET")
                .param("at", now)
                .update();
        app.sql("insert into withdrawal (withdrawal_id, tenant_id, bot_wallet_id, kind, lamports, fee_lamports, "
                        + "state, idempotency_key, signing_request_id, blockhash, last_valid_height, signed_transaction, "
                        + "message_digest, tx_signature, failure_code, attempts, next_attempt_at, requested_at, "
                        + "updated_at) values (:id, :tenant, :wallet, :kind, :lamports, :fee, :state, :key, :signing, "
                        + "null, null, null, null, null, null, 0, :next, :requested, :updated)")
                .param("id", withdrawal)
                .param("tenant", guest.tenantId())
                .param("wallet", botWallet)
                .param("kind", "PARTIAL")
                .param("lamports", 1_000_000L)
                .param("fee", 5_000L)
                .param("state", "REQUESTED")
                .param("key", UUID.randomUUID())
                .param("signing", UUID.randomUUID())
                .param("next", now)
                .param("requested", now)
                .param("updated", now)
                .update();

        assertThat(app.sql("select state from withdrawal where withdrawal_id = :id")
                        .param("id", withdrawal)
                        .query(String.class)
                        .single())
                .isEqualTo("REQUESTED");
        assertThat(app.sql("select count(*) from registration_refusal where user_id = :id")
                        .param("id", guest.userId())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    /**
     * 261229-cadastro-usuario U6 (NFR8.7): on the schema of 0042 the previous image anonymizes an account that has a
     * reason of an administrator, without knowing that table; what stays is what the query of the runbook finds.
     */
    @Test
    void thePreviousImageStillAnonymizesAnAccountThatHasAReason() {
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded guest = TestAccounts.accountOfThePreviousImage(app, SyntheticIds.mint());
        app.sql("""
                        insert into admin_action_reason
                            (reason_id, tenant_id, user_id, action, reason, admin_id, created_at)
                        values (:id, :tenant, :user, 'REGISTRATION_CORRECTED', 'Motivo de teste', :user, now())
                        """)
                .param("id", UUID.randomUUID())
                .param("tenant", guest.tenantId())
                .param("user", guest.userId())
                .update();

        assertThatCode(() -> app.sql("update app_user set status = 'ANONYMIZED' where user_id = :id")
                        .param("id", guest.userId())
                        .update())
                .doesNotThrowAnyException();

        assertThat(app.sql("select count(*) from admin_action_reason where user_id = :id")
                        .param("id", guest.userId())
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    /**
     * 261229-cadastro-usuario U7 (NFR8.7): on the schema of 0043 the previous image opens a session for a blocked
     * account and anonymizes it, without knowing the block; the row that stays is what the runbook finds.
     */
    @Test
    void thePreviousImageStillLogsInAndAnonymizesABlockedAccount() {
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded guest = TestAccounts.accountOfThePreviousImage(app, SyntheticIds.mint());
        app.sql("""
                        insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)
                        values (:user, :tenant, 'Motivo de teste', :user, now())
                        """)
                .param("tenant", guest.tenantId())
                .param("user", guest.userId())
                .update();

        assertThatCode(() -> insertSession(app, guest, "BETA_USER")).doesNotThrowAnyException();
        assertThatCode(() -> app.sql("update app_user set status = 'ANONYMIZED' where user_id = :id")
                        .param("id", guest.userId())
                        .update())
                .doesNotThrowAnyException();

        assertThat(app.sql("select count(*) from account_block where user_id = :id")
                        .param("id", guest.userId())
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    void theWidenedRoleCheckAcceptsAdminAndStillRefusesAnythingElse() {
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded someone = TestAccounts.betaUser(app, SyntheticIds.mint());

        assertThatCode(() -> insertSession(app, someone, "ADMIN")).doesNotThrowAnyException();
        assertThatThrownBy(() -> insertSession(app, someone, "OWNER"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("user_session_role_ck");
    }

    private static void insertSession(JdbcClient app, TestAccounts.Seeded who, String role) {
        app.sql("""
                        insert into user_session
                          (session_id, user_id, tenant_id, role, refresh_token_digest, created_at,
                           refresh_expires_at, absolute_expires_at, state, revoked_at)
                        values (:id, :user, :tenant, :role, :digest, now(), now() + interval '8 hours',
                                now() + interval '8 hours', 'ACTIVE', null)
                        """)
                .param("id", UUID.randomUUID())
                .param("user", who.userId())
                .param("tenant", who.tenantId())
                .param("role", role)
                .param("digest", UUID.randomUUID().toString().replace("-", "") + "0".repeat(32))
                .update();
    }

    /** {@code table.column:type:nullable} of every column of the public schema. */
    private static Set<String> columns(JdbcClient jdbc) {
        return new TreeSet<>(jdbc.sql("""
                        select table_name || '.' || column_name || ':' || data_type || ':' || is_nullable
                        from information_schema.columns
                        where table_schema = 'public' and table_name not like 'databasechangelog%'
                        """).query(String.class).list());
    }
}
