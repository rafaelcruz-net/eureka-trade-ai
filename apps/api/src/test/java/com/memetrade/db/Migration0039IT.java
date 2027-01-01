package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Connection;
import java.sql.DriverManager;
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
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261221-site-comercial U6, Step 3 (FR5.1; BR1.1, BR1.2; SD-4, SD-7; team.md Rollback): the migration 0039 creates only
 * the total of visits per UTC day, with no column for anything about the visitor, and the application login can neither
 * delete nor truncate it; it rolls back and applies again.
 */
class Migration0039IT extends AbstractPostgresIT {

    private static final LocalDate DAY = LocalDate.parse("2001-01-01");

    @Test
    void theTableHasOnlyTheDayAndTheNumber() {
        assertThat(jdbc.sql("""
                                select column_name || ' ' || data_type || ' ' || is_nullable
                                from information_schema.columns
                                where table_name = 'site_visit_day' order by ordinal_position
                                """).query(String.class).list()).containsExactly("day date NO", "visits bigint NO");
    }

    @Test
    void aDayHasOneRowAndANumberThatIsNeverNegative() {
        insert(jdbc, DAY, Long.MAX_VALUE);
        try {
            assertThatThrownBy(() -> insert(jdbc, DAY, 1)).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> insert(jdbc, DAY.plusDays(1), -1))
                    .isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            connect(SUPERUSER)
                    .sql("delete from site_visit_day where day = :day")
                    .param("day", DAY)
                    .update();
        }
    }

    @Test
    void theApplicationLoginReadsInsertsAndUpdatesOnly() {
        assertThat(privileges(jdbc)).containsExactly("SELECT", "INSERT", "UPDATE");
    }

    @Test
    @SuppressWarnings("deprecation")
    void theTwoChangesetsRollBackAloneAndApplyAgain() throws Exception {
        String dbName = "u6visit_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        insert(app, DAY, 3);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0039-site-visits.sql");
            // The 2 of 0039, then the 3 of 0040, the 3 of 0041, the 2 of 0042 and the 2 of 0043
            // (261229-cadastro-usuario), with rollback.
            assertThat(changesets).isEqualTo(2 + 3 + 3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        assertThat(connect(OWNER, url)
                        .sql("select tablename from pg_tables where tablename in"
                                + " ('site_visit_day', 'waitlist_request', 'waitlist_daily_total') order by 1")
                        .query(String.class)
                        .list())
                .containsExactly("waitlist_daily_total", "waitlist_request");

        migrate(url);

        insert(app, DAY, 1);
        assertThat(privileges(app)).containsExactly("SELECT", "INSERT", "UPDATE");
    }

    private static void insert(JdbcClient client, LocalDate day, long visits) {
        client.sql("insert into site_visit_day (day, visits) values (:day, :visits)")
                .param("day", day)
                .param("visits", visits)
                .update();
    }

    private static List<String> privileges(JdbcClient client) {
        return List.of("SELECT", "INSERT", "UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER").stream()
                .filter(privilege -> client.sql(
                                "select has_table_privilege(current_user, 'site_visit_day', :privilege)")
                        .param("privilege", privilege)
                        .query(Boolean.class)
                        .single())
                .toList();
    }
}
