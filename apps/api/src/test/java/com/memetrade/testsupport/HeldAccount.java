package com.memetrade.testsupport;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/**
 * 261229-cadastro-usuario U4 (RD-2): the row of one account held by another transaction, on a thread and a connection of
 * its own, until {@link #close} commits it. {@link #awaitAWaiter} is the meeting point: it returns when PostgreSQL says
 * that someone waits for this very transaction, so no test sleeps for a guessed time.
 */
public final class HeldAccount implements AutoCloseable {

    private static final Duration PATIENCE = Duration.ofSeconds(10);

    private final ExecutorService thread = Executors.newSingleThreadExecutor();
    private final PlatformTransactionManager transactions;
    private final JdbcClient jdbc;
    private TransactionStatus transaction;
    private int backend;

    private HeldAccount(PlatformTransactionManager transactions, JdbcClient jdbc) {
        this.transactions = transactions;
        this.jdbc = jdbc;
    }

    /** Held like a registration, a refusal or a deletion holds it. */
    public static HeldAccount exclusively(PlatformTransactionManager transactions, JdbcClient jdbc, UUID userId) {
        return held(transactions, jdbc, userId, "for no key update");
    }

    /** Held like a buyer holds it. */
    public static HeldAccount shared(PlatformTransactionManager transactions, JdbcClient jdbc, UUID userId) {
        return held(transactions, jdbc, userId, "for share");
    }

    /** A transaction that holds nothing yet; {@link #run} gives it what to hold. */
    public static HeldAccount nothingYet(PlatformTransactionManager transactions, JdbcClient jdbc) {
        HeldAccount held = new HeldAccount(transactions, jdbc);
        held.begin();
        return held;
    }

    private void begin() {
        run(() -> {
            transaction = transactions.getTransaction(new DefaultTransactionDefinition());
            backend = jdbc.sql("select pg_backend_pid()").query(Integer.class).single();
        });
    }

    private static HeldAccount held(
            PlatformTransactionManager transactions, JdbcClient jdbc, UUID userId, String clause) {
        HeldAccount held = nothingYet(transactions, jdbc);
        held.run(() -> jdbc.sql("select 1 from app_user where user_id = :user " + clause)
                .param("user", userId)
                .query(Integer.class)
                .single());
        return held;
    }

    /** Runs {@code work} inside the transaction that holds the account. */
    public void run(Runnable work) {
        try {
            CompletableFuture.runAsync(work, thread).join();
        } catch (CompletionException failed) {
            throw failed.getCause() instanceof RuntimeException cause ? cause : failed;
        }
    }

    /** Returns when another connection waits for a lock this transaction holds. */
    public void awaitAWaiter() {
        long deadline = System.nanoTime() + PATIENCE.toNanos();
        while (System.nanoTime() < deadline) {
            boolean waiting = jdbc.sql(
                            "select exists (select 1 from pg_stat_activity where :me = any (pg_blocking_pids(pid)))")
                    .param("me", backend)
                    .query(Boolean.class)
                    .single();
            if (waiting) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Nobody waited for the account");
    }

    @Override
    public void close() {
        try {
            run(() -> transactions.commit(transaction));
        } finally {
            thread.shutdownNow();
        }
    }
}
