package com.memetrade.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.infra.PriceSamples;
import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261211-canvas-charts U3, Step 5 (reliability-design.md "Recuperação"; team.md Rollback): the migration 0036 has two
 * changesets, the table of the hourly price and its privileges, the last of the master changelog; both roll back
 * (dropping only that table) and apply again with the same privileges.
 */
class Migration0036IT extends AbstractPostgresIT {

    private static final Instant HOUR = Instant.parse("2026-12-10T10:00:00Z");

    @Test
    void theTwoChangesetsComeLastBeforeTheIndexOf0037() throws Exception {
        // 261216-web-canvas-fidelity U2: the 0037 (one changeset, the partial index of real_order) comes after it, and
        // 261221-site-comercial the 0038 (three) and the 0039 (two), 261229-cadastro-usuario the 0040 and the
        // 0041 (three each), the 0042 and the 0043 (two each).
        assertThat(AnonymizationMigrationIT.changesetsFrom("0036-hourly-token-price.sql"))
                .isEqualTo(2 + 1 + 3 + 2 + 3 + 3 + 2 + 2);
    }

    @Test
    @SuppressWarnings("deprecation")
    void theTwoChangesetsRollBackAndApplyAgain() throws Exception {
        String dbName = "u3price_" + UUID.randomUUID().toString().replace("-", "");
        connect(SUPERUSER).sql("create database " + dbName).update();
        String url = POSTGRES.getJdbcUrl().replace("/memetrade", "/" + dbName);
        bootstrap(dbName);
        migrate(url);
        JdbcClient app = connect(APP, url);
        TokenId token = PriceSamples.token(app, HOUR.minusSeconds(86_400));
        PriceSamples.hourly(app, token, HOUR, "1.5");

        try (Connection connection = DriverManager.getConnection(url, OWNER.user(), OWNER.password())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            Liquibase liquibase =
                    new Liquibase("db/changelog/db.changelog-master.yaml", new ClassLoaderResourceAccessor(), database);
            liquibase.rollback(AnonymizationMigrationIT.changesetsFrom("0036-hourly-token-price.sql"), "");
        }
        assertThat(connect(OWNER, url)
                        .sql("select to_regclass('public.hourly_token_price') is null")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        assertThat(connect(OWNER, url)
                        .sql("select count(*) from token where mint = :m")
                        .param("m", token.mint())
                        .query(Long.class)
                        .single())
                .as("the rollback touches no other table")
                .isEqualTo(1);

        migrate(url);

        assertThat(app.sql("select has_table_privilege(current_user, 'hourly_token_price', 'UPDATE')")
                        .query(Boolean.class)
                        .single())
                .isFalse();
        assertThatCode(() -> PriceSamples.hourly(app, token, HOUR, null)).doesNotThrowAnyException();
    }
}
