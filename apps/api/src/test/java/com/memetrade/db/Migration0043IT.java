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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U7, Step 2 (NFR7.8, NFR8.7; RD-4, ED-1; C12): the migration 0043 creates the block of an
 * account with the columns of the contract, at most one for an account and never changeable by the application; it rolls
 * back alone and applies again.
 */
class Migration0043IT extends AbstractPostgresIT {

    /** The database is shared: a block left behind would be counted by the tests of the gauge and of the list. */
    @AfterEach
    void noBlockStays() {
        jdbc.sql("delete from account_block").update();
    }

    @Test
    void theBlockHasTheColumnsOfTheContract() {
        assertThat(jdbc.sql("""
                                select column_name || ' ' || data_type || ' ' || is_nullable
                                from information_schema.columns where table_name = 'account_block'
                                order by ordinal_position
                                """).query(String.class).list())
                .containsExactly(
                        "user_id uuid NO",
                        "tenant_id uuid NO",
                        "reason character varying NO",
                        "admin_id uuid NO",
                        "blocked_at timestamp with time zone NO");
    }

    /** NFR7.8: one at most, found by the key of the account, and no other index. */
    @Test
    void anAccountHasAtMostOneBlockWithAReasonOfOneToFiveHundred() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestAccounts.Seeded other = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        insert(jdbc, person, other.userId(), "a".repeat(500));
        assertThatThrownBy(() -> insert(jdbc, person, other.userId(), "a")).isInstanceOf(DuplicateKeyException.class);
        assertThatThrownBy(() -> insert(jdbc, other, person.userId(), ""))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("account_block_reason_ck");
        assertThatThrownBy(() -> insert(jdbc, other, person.userId(), "a".repeat(501)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.sql("select indexdef from pg_indexes where tablename = 'account_block'")
                        .query(String.class)
                        .list())
                .singleElement()
                .satisfies(index -> assertThat(index).contains("UNIQUE", "(user_id)"));
    }

    @Test
    void theAccountAndTheAdministratorExist() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestAccounts.Seeded nobody = new TestAccounts.Seeded(UUID.randomUUID(), UUID.randomUUID(), SyntheticIds.mint());

        assertThatThrownBy(() -> insert(jdbc, nobody, person.userId(), "a"))
                .hasMessageContaining("account_block_user_fk");
        assertThatThrownBy(() -> insert(jdbc, person, nobody.userId(), "a"))
                .hasMessageContaining("account_block_admin_fk");
    }

    @Test
    void theApplicationReadsInsertsAndDeletesAndNeverChangesABlock() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        insert(jdbc, person, person.userId(), "Motivo de teste");

        assertThat(privileges(jdbc)).containsExactly("SELECT", "INSERT", "DELETE");
        assertThatThrownBy(() -> jdbc.sql("update account_block set reason = 'outro' where user_id = :u")
                        .param("u", person.userId())
                        .update())
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @SuppressWarnings("deprecation")
    void theTwoChangesetsRollBackAloneAndApplyAgain() throws Exception {
        String dbName = "u7block_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        TestAccounts.Seeded person = TestAccounts.betaUser(app, SyntheticIds.mint());
        insert(app, person, person.userId(), "Motivo de teste");

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0043-account-block.sql");
            assertThat(changesets).isEqualTo(2);
            liquibase.rollback(changesets, "");
        }
        JdbcClient owner = connect(OWNER, url);
        assertThat(owner.sql("select to_regclass('public.account_block') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        // Only what the migration added leaves: the account, its registration and the reasons of the 0042 stay.
        assertThat(owner.sql("select count(*) from user_registration")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(owner.sql("select to_regclass('public.admin_action_reason') is not null")
                        .query(Boolean.class)
                        .single())
                .isTrue();

        migrate(url);

        assertThatCode(() -> insert(app, person, person.userId(), "Motivo de teste"))
                .doesNotThrowAnyException();
        assertThat(privileges(app)).containsExactly("SELECT", "INSERT", "DELETE");
    }

    private static void insert(JdbcClient client, TestAccounts.Seeded person, UUID admin, String reason) {
        client.sql("""
                        insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)
                        values (:user, :tenant, :reason, :admin, now())
                        """)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("reason", reason)
                .param("admin", admin)
                .update();
    }

    private static List<String> privileges(JdbcClient client) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql("select has_table_privilege(current_user, 'account_block', :privilege)")
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
