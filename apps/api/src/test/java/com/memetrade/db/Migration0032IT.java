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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U2, Step 5 (RD-4, SD-5; NFR10.5, NFR3.10, NFR4.6): the migration 0032 only adds the table
 * {@code bot_deletion}, its index and its privileges; every changeset has its rollback; undoing and applying it again on
 * a base with bots and their cycles changes no row of {@code bot}; the application login reads, inserts and deletes a
 * mark but never updates it; the mark goes with its bot (cascade) and accepts only the states that may be deleted.
 */
class Migration0032IT extends AbstractPostgresIT {

    @Test
    void theApplicationLoginReadsInsertsAndDeletesButNeverUpdatesAMark() {
        for (String privilege : new String[] {"SELECT", "INSERT", "DELETE"}) {
            assertThat(privilege(jdbc, privilege)).as(privilege).isTrue();
        }
        assertThat(privilege(jdbc, "UPDATE")).isFalse();
        assertThat(privilege(jdbc, "TRUNCATE")).isFalse();
    }

    @Test
    void aMarkAcceptsOnlyTheStatesThatMayBeDeletedAndAKnownMarket() {
        UUID bot = Migration0026IT.bot(jdbc);

        assertThatThrownBy(() -> mark(jdbc, bot, "ACTIVE", "PAPER"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> mark(jdbc, bot, "STOPPED", "DEVNET"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> mark(jdbc, bot, "STOPPED", "REAL")).doesNotThrowAnyException();
        assertThatThrownBy(() -> mark(jdbc, bot, "DRAFT", "REAL"))
                .as("one mark per bot")
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theMarkGoesWithItsBot() {
        UUID bot = Migration0026IT.bot(jdbc);
        mark(jdbc, bot, "STOPPED", "REAL");

        connect(OWNER).sql("delete from bot where bot_id = :b").param("b", bot).update();

        assertThat(jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                        .param("b", bot)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void theTableIsIndexedByTenant() {
        assertThat(jdbc.sql("select count(*) from pg_indexes where indexname = 'bot_deletion_tenant_idx'")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    @SuppressWarnings("deprecation")
    void undoingAndApplyingAgainChangesNoRowOfBot() throws Exception {
        String dbName = "u2del_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        UUID first = Migration0026IT.bot(app);
        UUID second = Migration0026IT.bot(app);
        Migration0026IT.cycle(app, first, "FILLED");
        Migration0026IT.cycle(app, second, "NO_ORDER");
        mark(app, first, "STOPPED", "REAL");
        String before = botDigest(app);

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            int changesets = AnonymizationMigrationIT.changesetsFrom("0032-bot-deletion.sql");
            // the 3 of 0032, the 4 of 0033 (261201-bot-delete-discovery U3) and the 8 of 0034 (U4) that come after
            // it, the 2 of 0035 (261211-canvas-charts U1), the 2 of 0036 (U3) and the 1 of 0037 (261216 U2), all with
            // rollback; and the 3 of 0038 and the 2 of 0039 (261221-site-comercial) and the 3 of 0040
            // and the 3 of 0041, the 2 of 0042 and the 2 of 0043 (261229-cadastro-usuario).
            assertThat(changesets).isEqualTo(3 + 4 + 8 + 2 + 2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
            liquibase.rollback(changesets, "");
        }
        assertThat(botDigest(app)).isEqualTo(before);
        assertThat(connect(OWNER, url)
                        .sql("select to_regclass('public.bot_deletion') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();

        migrate(url);

        assertThat(botDigest(app)).isEqualTo(before);
        assertThat(privilege(app, "UPDATE")).isFalse();
        assertThat(privilege(app, "INSERT")).isTrue();
        assertThatCode(() -> mark(app, second, "STOPPED", "REAL")).doesNotThrowAnyException();
    }

    private static boolean privilege(JdbcClient client, String privilege) {
        return Boolean.TRUE.equals(client.sql("select has_table_privilege(current_user, 'bot_deletion', :p)")
                .param("p", privilege)
                .query(Boolean.class)
                .single());
    }

    static void mark(JdbcClient client, UUID bot, String stateBefore, String market) {
        client.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                          market, actor_user_id)
                        select bot_id, tenant_id, now(), now() + interval '15 seconds', :state, :market, owner_user_id
                        from bot where bot_id = :b""")
                .param("b", bot)
                .param("state", stateBefore)
                .param("market", market)
                .update();
    }

    private static String botDigest(JdbcClient client) {
        return client.sql("select coalesce(md5(string_agg(b::text, '|' order by bot_id)), '') from bot b")
                .query(String.class)
                .single();
    }
}
