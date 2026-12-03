package com.memetrade.bots.infra;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.RateLimitedAuditPublisher;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.jdbc.ReadDeadline;
import com.memetrade.shared.web.CorrelationId;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLTransientConnectionException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U2 (security-design.md SD-3; NFR3.7, NFR3.8, NFR4.8): the limited audit of the refusals
 * of the deletion of a bot, OUT of the request thread, which only hands the task over and never waits:
 *
 * <ul>
 *   <li>one daemon thread {@code bot-deletion-audit-1} and a bounded queue of {@value #QUEUE}, refused at once when full
 *       ({@code QUEUE_FULL});
 *   <li>a task that waited more than {@link #MAX_WAIT} in the queue (by {@code System.nanoTime()} since it was handed
 *       over) is dropped ({@code DEADLINE}), so an event is never written more than 1 s after its refusal and the hour
 *       of its fingerprint never moves;
 *   <li>the write is {@link RateLimitedAuditPublisher#publishOncePerHour} in the lane {@code REFUSAL} (at most one
 *       connection of the pool {@code pnl-mismatch-audit} with the refusals of the P&L), with a deadline of
 *       {@link #BUDGET} counted from the start of the task by the injected clock;
 *   <li>the MDC of the request (the correlation id) travels to the task.
 * </ul>
 *
 * A lost event counts {@code bot_deletion_audit_failures{cause}} and logs {@code BOT_DELETION_AUDIT_FAILED} at ERROR
 * with the cause and the simple name of the class, never a message; the answer of the request never changes. The
 * details are ids, market, state, reason, path and fingerprint only: never a name, a key nor a header (NFR3.9).
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class DeletionAuditExecutor implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(DeletionAuditExecutor.class);

    static final int QUEUE = 64;
    static final Duration MAX_WAIT = Duration.ofSeconds(1);
    static final Duration BUDGET = Duration.ofMillis(200);

    /** The path of a 404 of a bot of another tenant, in {@code details.path}. */
    public enum NotFoundPath {
        BOT_DELETE,
        BOT_UNDO
    }

    /** What was refused: the deletion or the undo. */
    public enum RefusedOperation {
        DELETE(AuditActions.BOT_DELETE_REFUSED),
        UNDO(AuditActions.BOT_UNDO_REFUSED);

        private final String action;

        RefusedOperation(String action) {
            this.action = action;
        }

        public String action() {
            return action;
        }
    }

    private final RateLimitedAuditPublisher publisher;
    private final Clock clock;
    private final BotDeletionMetrics metrics;
    private final LongSupplier nanoTime;
    private final ThreadPoolExecutor executor;

    @Autowired
    public DeletionAuditExecutor(RateLimitedAuditPublisher publisher, Clock clock, BotDeletionMetrics metrics) {
        this(publisher, clock, metrics, System::nanoTime);
    }

    /** For the tests: the monotonic time of the wait in the queue. */
    DeletionAuditExecutor(
            RateLimitedAuditPublisher publisher, Clock clock, BotDeletionMetrics metrics, LongSupplier nanoTime) {
        this.publisher = publisher;
        this.clock = clock;
        this.metrics = metrics;
        this.nanoTime = nanoTime;
        AtomicInteger threads = new AtomicInteger();
        this.executor = new ThreadPoolExecutor(
                1,
                1,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(QUEUE),
                runnable -> {
                    Thread thread = new Thread(runnable, "bot-deletion-audit-" + threads.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());
    }

    /** BR5.2, NFR3.7: the 404 of a bot of another tenant on {@code path}; called only when the owner query said so. */
    public void tenantMismatch(Principal person, UUID botId, NotFoundPath path) {
        String fingerprint = sha256(AuditActions.TENANT_MISMATCH + "|" + path.name() + "|" + botId);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("path", path.name());
        details.put("fingerprint", fingerprint);
        submit(person, AuditActions.TENANT_MISMATCH, botId, details, fingerprint);
    }

    /** BR1.6, NFR3.8: a refusal of the deletion or of the undo, after the rollback of its transaction. */
    public void refused(
            Principal person, UUID botId, RefusedOperation operation, String reason, String market, String state) {
        String fingerprint = sha256(operation.action() + "|" + botId + "|" + reason);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("market", market);
        details.put("state", state);
        details.put("reason", reason);
        details.put("fingerprint", fingerprint);
        submit(person, operation.action(), botId, details, fingerprint);
    }

    private void submit(Principal person, String action, UUID botId, Map<String, String> details, String fingerprint) {
        AuditEventCommand command = AuditEventCommand.person(
                person.tenantId(),
                person.userId(),
                action,
                "bot:" + botId,
                CorrelationId.current(),
                clock.instant(),
                details);
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        long handedOver = nanoTime.getAsLong();
        pending.incrementAndGet();
        try {
            executor.execute(() -> {
                try {
                    write(command, fingerprint, handedOver, mdc);
                } finally {
                    pending.decrementAndGet();
                }
            });
        } catch (RejectedExecutionException full) {
            pending.decrementAndGet();
            failed("QUEUE_FULL", full);
        }
    }

    /** The tasks handed over and not finished yet (for {@link #awaitIdle}). */
    private final java.util.concurrent.atomic.AtomicLong pending = new java.util.concurrent.atomic.AtomicLong();

    private void write(AuditEventCommand command, String fingerprint, long handedOver, Map<String, String> mdc) {
        if (mdc == null) {
            MDC.clear();
        } else {
            MDC.setContextMap(mdc);
        }
        try {
            if (nanoTime.getAsLong() - handedOver > MAX_WAIT.toNanos()) {
                throw new RateLimitedAuditPublisher.DeadlinePassed();
            }
            Instant deadline = clock.instant().plus(BUDGET);
            publisher.publishOncePerHour(command, fingerprint, deadline, RateLimitedAuditPublisher.Lane.REFUSAL);
        } catch (RuntimeException failure) {
            failed(category(failure), failure);
        } finally {
            MDC.clear();
        }
    }

    private void failed(String cause, Throwable failure) {
        metrics.auditFailed(cause);
        log.error(
                "event=BOT_DELETION_AUDIT_FAILED cause={} exceptionClass={}",
                cause,
                failure.getClass().getSimpleName());
    }

    /** DEADLINE, CONNECTION_TIMEOUT or ERROR, from the chain of causes of a failed write. */
    static String category(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof RateLimitedAuditPublisher.DeadlinePassed) {
                return "DEADLINE";
            }
            if (t instanceof CannotGetJdbcConnectionException || t instanceof SQLTransientConnectionException) {
                return "CONNECTION_TIMEOUT";
            }
            if (ReadDeadline.isTimeout(t)) {
                return "DEADLINE";
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return "ERROR";
    }

    /** SHA-256 in lower-case hexadecimal of the canonical text of the event. */
    static String sha256(String text) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", impossible);
        }
    }

    /** For the tests: waits until every task handed over so far has finished, up to {@code timeout}. */
    boolean awaitIdle(Duration timeout) {
        long until = System.nanoTime() + timeout.toNanos();
        while (pending.get() > 0) {
            if (System.nanoTime() > until) {
                return false;
            }
            Thread.onSpinWait();
        }
        return true;
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
