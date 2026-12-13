package com.memetrade.marketdata.infra;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261211-canvas-charts U2: test fixtures of the price samples, kept inside the MarketData test package (only MarketData
 * names {@code observation_sample}, U4ArchitectureTest). Synthetic mints and sources only, never real ones.
 */
public final class PriceSamples {

    private PriceSamples() {}

    /** A simulated source enabled now, in the state {@code OK}. */
    public static String source(JdbcClient jdbc) {
        String id = "u2-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.sql("""
                        insert into data_source (source_id, name, simulated, status, enabled)
                        values (:id, :id, true, 'OK', true)""").param("id", id).update();
        return id;
    }

    /** A token with a synthetic mint. */
    public static TokenId token(JdbcClient jdbc, Instant firstSeen) {
        TokenId token = new TokenId("solana", SyntheticIds.mint());
        jdbc.sql("""
                        insert into token (chain, mint, symbol, decimals, first_seen_at)
                        values (:chain, :mint, 'TST', 6, :at)""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("at", Timestamp.from(firstSeen))
                .update();
        return token;
    }

    /** Work run while the samples are locked. */
    @FunctionalInterface
    public interface LockedWork {
        void run() throws Exception;
    }

    /**
     * Runs {@code work} while another connection holds an ACCESS EXCLUSIVE lock on the samples, so a read of them waits
     * until its {@code statement_timeout} cancels it (SQLState {@code 57014}).
     */
    public static void whileSamplesLocked(String jdbcUrl, String user, String password, LockedWork work)
            throws Exception {
        java.util.concurrent.CountDownLatch locked = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        Thread holder = new Thread(() -> {
            try (java.sql.Connection connection = java.sql.DriverManager.getConnection(jdbcUrl, user, password)) {
                connection.setAutoCommit(false);
                try (java.sql.Statement statement = connection.createStatement()) {
                    statement.execute("lock table observation_sample in access exclusive mode");
                    locked.countDown();
                    release.await(30, java.util.concurrent.TimeUnit.SECONDS);
                }
                connection.rollback();
            } catch (Exception failure) {
                locked.countDown();
                throw new IllegalStateException(failure);
            }
        });
        holder.start();
        try {
            if (!locked.await(30, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new IllegalStateException("the samples were not locked in 30 s");
            }
            work.run();
        } finally {
            release.countDown();
            holder.join(30_000);
        }
    }

    /** A KNOWN PRICE sample of {@code source} observed at {@code at}, in its 5-minute bucket. */
    public static void price(JdbcClient jdbc, TokenId token, String source, Instant at, String value) {
        Instant bucket = Instant.ofEpochSecond(at.getEpochSecond() - Math.floorMod(at.getEpochSecond(), 300));
        jdbc.sql("""
                        insert into observation_sample (sample_id, chain, mint, source_id, field, status, value,
                          unknown_reason, observed_at, bucket_start)
                        values (:id, :chain, :mint, :source, 'PRICE', 'KNOWN', :value, null, :at, :bucket)""")
                .param("id", UUID.randomUUID())
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("source", source)
                .param("value", new BigDecimal(value))
                .param("at", Timestamp.from(at))
                .param("bucket", Timestamp.from(bucket))
                .update();
    }
}
