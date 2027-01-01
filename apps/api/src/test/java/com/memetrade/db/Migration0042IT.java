package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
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
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U6, Step 2 (NFR7.9, NFR8.7; RD-4, ED-3; C12): the migration 0042 creates the reasons of an
 * administrator with the columns of the contract, searchable by account and never changeable by the application; it
 * rolls back alone and applies again.
 */
class Migration0042IT extends AbstractPostgresIT {

    @Test
    void theReasonHasTheColumnsOfTheContract() {
        assertThat(jdbc.sql("""
                                select column_name || ' ' || data_type || ' ' || is_nullable
                                from information_schema.columns where table_name = 'admin_action_reason'
                                order by ordinal_position
                                """).query(String.class).list())
                .containsExactly(
                        "reason_id uuid NO",
                        "tenant_id uuid NO",
                        "user_id uuid NO",
                        "action character varying NO",
                        "reason character varying NO",
                        "admin_id uuid NO",
                        "created_at timestamp with time zone NO");
    }

    @Test
    void onlyTheTwoActionsAndATextOfOneToFiveHundredEnter() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        UUID admin = TestAccounts.betaUser(jdbc, SyntheticIds.mint()).userId();
        for (String action : List.of("REGISTRATION_CORRECTED", "ACCOUNT_UNBLOCKED")) {
            assertThatCode(() -> insert(jdbc, person, admin, action, "a")).doesNotThrowAnyException();
        }
        assertThatCode(() -> insert(jdbc, person, admin, "ACCOUNT_UNBLOCKED", "a".repeat(500)))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> insert(jdbc, person, admin, "ACCOUNT_BLOCKED", "a"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("admin_action_reason_action_ck");
        assertThatThrownBy(() -> insert(jdbc, person, admin, "ACCOUNT_UNBLOCKED", ""))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("admin_action_reason_text_ck");
        assertThatThrownBy(() -> insert(jdbc, person, admin, "ACCOUNT_UNBLOCKED", "a".repeat(501)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theAccountAndTheAdministratorExist() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestAccounts.Seeded nobody = new TestAccounts.Seeded(UUID.randomUUID(), UUID.randomUUID(), SyntheticIds.mint());

        assertThatThrownBy(() -> insert(jdbc, nobody, person.userId(), "ACCOUNT_UNBLOCKED", "a"))
                .hasMessageContaining("admin_action_reason_user_fk");
        assertThatThrownBy(() -> insert(jdbc, person, nobody.userId(), "ACCOUNT_UNBLOCKED", "a"))
                .hasMessageContaining("admin_action_reason_admin_fk");
    }

    @Test
    void theApplicationReadsInsertsAndDeletesAndNeverChangesAReason() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        insert(jdbc, person, person.userId(), "ACCOUNT_UNBLOCKED", "Motivo de teste");

        assertThat(privileges(jdbc)).containsExactly("SELECT", "INSERT", "DELETE");
        assertThatThrownBy(() -> jdbc.sql("update admin_action_reason set reason = 'outro' where user_id = :u")
                        .param("u", person.userId())
                        .update())
                .isInstanceOf(DataAccessException.class);
    }

    /** ED-3: the deletion finds the reasons by account. */
    @Test
    void theReasonsAreIndexedByAccount() {
        assertThat(jdbc.sql("select indexdef from pg_indexes where tablename = 'admin_action_reason'")
                        .query(String.class)
                        .list())
                .hasSize(2)
                .anySatisfy(index -> assertThat(index).contains("(tenant_id, user_id)"))
                .anySatisfy(index -> assertThat(index).contains("UNIQUE", "(reason_id)"));
    }

    @Test
    @SuppressWarnings("deprecation")
    void theTwoChangesetsRollBackAloneAndApplyAgain() throws Exception {
        String dbName = "u6reason_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded person = TestAccounts.betaUser(app, SyntheticIds.mint());
        insert(app, person, person.userId(), "REGISTRATION_CORRECTED", "Motivo de teste");

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0042-admin-action-reason.sql");
            // The 2 of 0042, then the 2 of 0043 (U7).
            assertThat(changesets).isEqualTo(2 + 2);
            liquibase.rollback(changesets, "");
        }
        JdbcClient owner = connect(OWNER, url);
        assertThat(owner.sql("select to_regclass('public.admin_action_reason') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        // Only what the migration added leaves: the account, its registration and the refusals of the 0041 stay.
        assertThat(owner.sql("select count(*) from user_registration")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(owner.sql("select to_regclass('public.registration_refusal') is not null")
                        .query(Boolean.class)
                        .single())
                .isTrue();

        migrate(url);

        insert(app, person, person.userId(), "REGISTRATION_CORRECTED", "Motivo de teste");
        assertThat(privileges(app)).containsExactly("SELECT", "INSERT", "DELETE");
    }

    private static void insert(
            JdbcClient client, TestAccounts.Seeded person, UUID admin, String action, String reason) {
        client.sql("""
                        insert into admin_action_reason
                            (reason_id, tenant_id, user_id, action, reason, admin_id, created_at)
                        values (:id, :tenant, :user, :action, :reason, :admin, now())
                        """)
                .param("id", UUID.randomUUID())
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("action", action)
                .param("reason", reason)
                .param("admin", admin)
                .update();
    }

    private static List<String> privileges(JdbcClient client) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql(
                                "select has_table_privilege(current_user, 'admin_action_reason', :privilege)")
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
