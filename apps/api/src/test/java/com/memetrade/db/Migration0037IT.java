package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261216-web-canvas-fidelity U2, Step 2 (NFR8.6, NFR8.13; team.md Rollback): the migration 0037 has one changeset, the
 * partial index of the last CONFIRMED order of a REAL bot, the last before the 0038. It is additive (no column
 * nor index removed) and its rollback drops only that index; the migration applies again.
 */
class Migration0037IT extends AbstractPostgresIT {

    @Test
    void theOneChangesetIsTheLastBeforeThe0038() throws Exception {
        // 261221-site-comercial U1: the 0038 (three: the two tables of the waitlist and their privileges) comes after
        // it, and U6 the 0039 (two: the table of the visits and its privileges);
        // 261229-cadastro-usuario U1: the 0040 (three), U4 the 0041 (three), U6 the 0042 (two) and U7 the 0043 (two).
        assertThat(AnonymizationMigrationIT.changesetsFrom("0037-u2-last-order-index.sql"))
                .isEqualTo(1 + 3 + 2 + 3 + 3 + 2 + 2);
    }

    @Test
    void theIndexIsPartialOnTheConfirmedOrdersByBotAndNewestUpdateFirst() {
        String definition = jdbc.sql("select indexdef from pg_indexes where indexname = 'real_order_bot_confirmed_idx'")
                .query(String.class)
                .single();

        assertThat(definition)
                .contains("ON public.real_order")
                .contains("(bot_id, updated_at DESC)")
                .contains("WHERE ((state)::text = 'CONFIRMED'::text)");
    }

    @Test
    @SuppressWarnings("deprecation")
    void theRollbackDropsOnlyTheIndexAndTheMigrationAppliesAgain() throws Exception {
        String dbName = "u2order_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient owner = connect(OWNER, url);
        long indexesBefore = indexesOfRealOrder(owner);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            liquibase.rollback(AnonymizationMigrationIT.changesetsFrom("0037-u2-last-order-index.sql"), "");
        }

        assertThat(owner.sql("select to_regclass('public.real_order_bot_confirmed_idx') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        assertThat(indexesOfRealOrder(owner)).as("only the new index went away").isEqualTo(indexesBefore - 1);
        assertThat(owner.sql("select to_regclass('public.real_order') is not null")
                        .query(Boolean.class)
                        .single())
                .isTrue();

        migrate(url);

        assertThat(indexesOfRealOrder(owner)).isEqualTo(indexesBefore);
    }

    private static long indexesOfRealOrder(JdbcClient owner) {
        return owner.sql("select count(*) from pg_indexes where tablename = 'real_order'")
                .query(Long.class)
                .single();
    }
}
