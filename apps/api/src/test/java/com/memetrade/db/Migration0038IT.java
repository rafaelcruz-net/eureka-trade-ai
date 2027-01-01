package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261221-site-comercial U1, Step 3 (BR1.3, BR1.4, BR1.6; PD-2, SD-7; team.md Rollback): the migration 0038 creates the
 * two tables of the waitlist with exactly the columns of the plan, one request per e-mail, the index of the list and of
 * the purge, and the privileges each table uses; it rolls back and applies again.
 */
class Migration0038IT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");

    @Test
    void theTwoTablesHaveOnlyTheColumnsOfThePlan() {
        assertThat(columns("waitlist_request"))
                .containsExactly(
                        "request_id uuid NO", "email character varying NO", "requested_at timestamp with time zone NO");
        assertThat(columns("waitlist_daily_total")).containsExactly("day date NO", "new_requests integer NO");
        assertThat(jdbc.sql("select indexdef from pg_indexes where indexname = 'waitlist_request_requested_idx'")
                        .query(String.class)
                        .single())
                .contains("(requested_at, request_id)");
    }

    @Test
    void anEmailHasAtMostOneRequestOfAtMost254Characters() {
        String email = "migration-" + UUID.randomUUID() + "@example.com";
        insert(jdbc, email);

        assertThatThrownBy(() -> insert(jdbc, email)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, "a".repeat(243) + "@example.com"))
                .isInstanceOf(DataIntegrityViolationException.class);

        jdbc.sql("delete from waitlist_request where email = :email")
                .param("email", email)
                .update();
    }

    @Test
    void theDailyTotalIsNeverNegative() {
        assertThatThrownBy(() -> jdbc.sql(
                                "insert into waitlist_daily_total (day, new_requests) values (date '2001-01-01', -1)")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theApplicationLoginKeepsOnlyThePrivilegesEachTableUses() {
        assertThat(privileges(jdbc, "waitlist_request")).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
        assertThat(privileges(jdbc, "waitlist_daily_total")).containsExactly("SELECT", "INSERT", "UPDATE");
    }

    @Test
    @SuppressWarnings("deprecation")
    void theThreeChangesetsRollBackAndApplyAgain() throws Exception {
        String dbName = "u1wait_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        insert(app, "before@example.com");

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0038-waitlist.sql");
            // The 3 of 0038, then the 2 of 0039 (U6: the visits of the site) and the 3 of 0040
            // and the 3 of 0041, the 2 of 0042 and the 2 of 0043 (261229-cadastro-usuario), with rollback.
            assertThat(changesets).isEqualTo(3 + 2 + 3 + 3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        assertThat(connect(OWNER, url)
                        .sql("select count(*) from pg_tables where tablename like 'waitlist%'")
                        .query(Long.class)
                        .single())
                .isZero();

        migrate(url);

        insert(app, "after@example.com");
        assertThat(privileges(app, "waitlist_request")).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
        assertThat(privileges(app, "waitlist_daily_total")).containsExactly("SELECT", "INSERT", "UPDATE");
    }

    private static void insert(JdbcClient client, String email) {
        client.sql("insert into waitlist_request (request_id, email, requested_at) values (:id, :email, :at)")
                .param("id", UUID.randomUUID())
                .param("email", email)
                .param("at", Timestamp.from(NOW))
                .update();
    }

    private List<String> columns(String table) {
        return jdbc.sql("""
                        select column_name || ' ' || data_type || ' ' || is_nullable from information_schema.columns
                        where table_name = :table order by ordinal_position
                        """).param("table", table).query(String.class).list();
    }

    private static List<String> privileges(JdbcClient client, String table) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql("select has_table_privilege(current_user, :table, :privilege)")
                        .param("table", table)
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
