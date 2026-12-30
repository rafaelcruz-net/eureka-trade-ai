package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.domain.invite.Invite;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.invite.InviteStorageException;
import com.memetrade.identity.infra.InviteEmailPurgeJob;
import com.memetrade.identity.infra.InviteEmailPurgeMetrics;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestWallet;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.lang.reflect.Proxy;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U2, Step 6, written before the code (BR3.2, F7; NFR2.2, NFR2.3, NFR7.2, NFR7.6, NFR8.4): the
 * purge of the e-mails of the invitations that ended, on PostgreSQL and with the controlled clock.
 */
class InviteEmailPurgeIT extends AbstractU3IT {

    @Autowired
    private InviteEmailPurgeJob job;

    @Autowired
    private InviteRepository invites;

    @Autowired
    private LockingTaskExecutor locks;

    @Autowired
    private TransactionTemplate transactions;

    private Instant now;
    private UUID tenant;

    @BeforeEach
    void noEmailLeftByAnotherTest() {
        now = clock.instant();
        jdbc.sql("update invite set email = null where email is not null").update();
        tenant = TestInvites.tenant(jdbc, "ACTIVE");
    }

    @AfterEach
    void leaveNoManyInvitations() {
        jdbc.sql("delete from invite where tenant_id = :tenant")
                .param("tenant", tenant)
                .update();
    }

    /** SD-2: the comparison in SQL is the one of {@link Invite#statusAt}, at the exact instant too. */
    @Test
    void anExpiredInvitationLosesTheEmailAndAnOpenOneKeepsItUpToTheInstantOfItsExpiry() {
        UUID expired = expiringAt(now.minusNanos(1_000));
        UUID exact = expiringAt(now);
        UUID open = expiringAt(now.plusSeconds(1));

        InviteEmailPurgeJob.Round round = job.runOnce();

        assertThat(round.succeeded()).isTrue();
        assertThat(round.erased()).isEqualTo(1);
        for (UUID invite : List.of(expired, exact, open)) {
            Invite row = invites.findById(invite).orElseThrow();
            assertThat(row.email().isPresent()).isEqualTo(row.statusAt(now) == InviteStatus.PENDING);
        }
        assertThat(invites.findById(expired).orElseThrow().statusAt(now)).isEqualTo(InviteStatus.EXPIRED);
        // Still in the list: the page that starts right before it (other tests leave newer invitations here).
        Invite before = invites.findById(expired).orElseThrow();
        assertThat(invites.page(
                        java.util.Optional.of(new com.memetrade.identity.domain.invite.InviteCursor(
                                before.createdAt().plusSeconds(1), expired)),
                        100))
                .extracting(Invite::inviteId)
                .contains(expired);
    }

    /** What an earlier version of the api, back for a while, may leave behind (RD-4). */
    @Test
    void aUsedOrRevokedInvitationWithALeftoverEmailIsAlsoErased() {
        UUID revoked = TestInvites.pending(jdbc)
                .tenant(tenant)
                .expiresAt(now.plus(Duration.ofDays(1)))
                .revokedAt(now)
                .insert()
                .inviteId();
        UUID used = expiringAt(now.plus(Duration.ofDays(1)));
        jdbc.sql("update invite set status = 'USED', used_at = :now, used_by_user_id = :user where invite_id = :id")
                .param("now", Timestamp.from(now))
                .param(
                        "user",
                        TestAccounts.betaUser(jdbc, TestWallet.generate().address())
                                .userId())
                .param("id", used)
                .update();

        assertThat(job.runOnce().erased()).isEqualTo(2);

        assertThat(invites.findById(revoked).orElseThrow().email()).isEmpty();
        assertThat(invites.findById(used).orElseThrow().email()).isEmpty();
        assertThat(invites.findById(used).orElseThrow().storedStatus()).isEqualTo(InviteStatus.USED);
    }

    /** The second batch fails: the 500 of the first stay erased, and the next round takes the rest. */
    @Test
    void eachBatchIsItsOwnTransaction() {
        insertMany(700, 700);
        AtomicInteger calls = new AtomicInteger();
        InviteRepository failing = (InviteRepository) Proxy.newProxyInstance(
                InviteRepository.class.getClassLoader(),
                new Class<?>[] {InviteRepository.class},
                (proxy, method, arguments) -> {
                    if (calls.incrementAndGet() == 2) {
                        throw new InviteStorageException("57014");
                    }
                    return method.invoke(invites, arguments);
                });

        InviteEmailPurgeJob.Round failed = jobWith(failing).runOnce();

        assertThat(failed.succeeded()).isFalse();
        assertThat(failed.erased()).isEqualTo(500);
        assertThat(emails()).isEqualTo(200);
        InviteEmailPurgeJob.Round next = job.runOnce();
        assertThat(next.erased()).isEqualTo(200);
        assertThat(emails()).isZero();
    }

    @Test
    void anInvitationHeldByAnotherTransactionIsSkippedAndTakenByTheNextRound() {
        UUID held = expiringAt(now.minusSeconds(60));
        expiringAt(now.minusSeconds(60));

        transactions.executeWithoutResult(status -> {
            invites.findByIdForUpdate(held).orElseThrow();
            List<Concurrently.Outcome<InviteEmailPurgeJob.Round>> outcome = Concurrently.run(job::runOnce);
            assertThat(outcome.getFirst().value().erased()).isEqualTo(1);
        });

        assertThat(invites.findById(held).orElseThrow().email()).isPresent();
        assertThat(job.runOnce().erased()).isEqualTo(1);
        assertThat(invites.findById(held).orElseThrow().email()).isEmpty();
    }

    /** NFR7.6, PD-2: the size the product expects for years, in at most 5 s. */
    @Test
    void tenThousandInvitationsWithAThousandExpiredTakeAtMostFiveSeconds() {
        insertMany(10_000, 1_000);

        long started = System.nanoTime();
        InviteEmailPurgeJob.Round round = job.runOnce();
        Duration took = Duration.ofNanos(System.nanoTime() - started);

        assertThat(round.erased()).isEqualTo(1_000);
        assertThat(emails()).isEqualTo(9_000);
        assertThat(took).isLessThanOrEqualTo(Duration.ofSeconds(5));
    }

    // ----- helpers -----

    private UUID expiringAt(Instant expiresAt) {
        return TestInvites.pending(jdbc)
                .tenant(tenant)
                .expiresAt(expiresAt)
                .insert()
                .inviteId();
    }

    /** {@code total} pending invitations with an e-mail, the first {@code expired} of them past their validity. */
    private void insertMany(int total, int expired) {
        jdbc.sql("""
                        insert into invite (invite_id, tenant_id, code_digest, code_suffix, status, issued_by,
                                            created_at, expires_at, email)
                        select gen_random_uuid(), :tenant,
                               encode(sha256(convert_to(cast(:tenant as text) || '-' || n, 'UTF8')), 'hex'), 'Ab1_',
                               'PENDING', 'Adm1…test', :created,
                               case when n <= :expired then cast(:past as timestamptz)
                                    else cast(:future as timestamptz) end,
                               'pessoa-' || n || '@example.test'
                        from generate_series(1, :total) n
                        """)
                .param("tenant", tenant)
                .param("total", total)
                .param("expired", expired)
                .param("created", Timestamp.from(now.minus(Duration.ofDays(5))))
                .param("past", Timestamp.from(now.minusSeconds(1)))
                .param("future", Timestamp.from(now.plus(Duration.ofDays(1))))
                .update();
    }

    private long emails() {
        return jdbc.sql("select count(*) from invite where tenant_id = :tenant and email is not null")
                .param("tenant", tenant)
                .query(Long.class)
                .single();
    }

    private InviteEmailPurgeJob jobWith(InviteRepository other) {
        return new InviteEmailPurgeJob(
                other, locks, new InviteEmailPurgeMetrics(new SimpleMeterRegistry(), clock), clock);
    }
}
