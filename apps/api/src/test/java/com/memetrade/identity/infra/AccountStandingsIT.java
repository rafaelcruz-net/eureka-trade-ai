package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.OwnTestDatabase;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U4, Step 3, written before the code (BR3.1, BR3.2, BR5.7, BR7.2; NFR4.6, NFR7.2, NFR8.6,
 * NFR8.8, NFR10.4; SD-1, RD-2): the only door to the standing of an account, on PostgreSQL, with and without the lock.
 */
@ExtendWith(OutputCaptureExtension.class)
class AccountStandingsIT extends AbstractPostgresIT {

    @Autowired
    private AccountStandings standings;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void readsTheThreeStatesOfAnAccountWithAndWithoutTheLock() {
        TestAccounts.Seeded active = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        // BR3.2: the image before the registration creates exactly these rows.
        TestAccounts.Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        TestAccounts.Seeded refused = refused("CPF_IN_USE");

        assertThat(state(active)).isEqualTo(State.ACTIVE);
        assertThat(state(pending)).isEqualTo(State.REGISTRATION_PENDING);
        assertThat(standings.standing(refused.tenantId(), refused.userId()))
                .extracting(AccountStanding::state, standing -> standing.refusalReason()
                        .orElseThrow())
                .containsExactly(State.REGISTRATION_REFUSED, AccountStanding.RefusalReason.NOT_ACCEPTED);

        inTransaction(() -> {
            assertThat(standings.botsMayBuyLocked(pending.tenantId(), pending.userId()))
                    .isTrue();
            assertThat(standings.personMaySignBuyLocked(pending.tenantId(), pending.userId()))
                    .isFalse();
            assertThat(standings.botsMayBuyLocked(refused.tenantId(), refused.userId()))
                    .isFalse();
        });
        assertThat(standings.botsMayBuy(refused.tenantId(), refused.userId())).isFalse();
        assertThat(standings.personMaySignBuy(active.tenantId(), active.userId()))
                .isTrue();
    }

    @Test
    void anAdministratorIsAlwaysActive() {
        TestAccounts.Seeded admin = refused("UNDERAGE");
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :id")
                .param("id", admin.userId())
                .update();

        assertThat(state(admin)).isEqualTo(State.ACTIVE);
    }

    /** SD-1: not a failure of the database, so the metric stays, but never a "may". */
    @Test
    void anAccountOutOfUseOrOfAnotherTenantIsUnavailableAndIsNotCountedAsAFailure() {
        double before = failures(registry);
        TestAccounts.Seeded disabled = TestAccounts.seed(jdbc, SyntheticIds.mint(), "ACTIVE", "DISABLED");
        TestAccounts.Seeded other = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        assertThatThrownBy(() -> state(disabled)).isInstanceOf(AccountStandingUnavailable.class);
        assertThatThrownBy(() -> standings.standing(disabled.tenantId(), other.userId()))
                .isInstanceOf(AccountStandingUnavailable.class);
        assertThatThrownBy(() -> standings.botsMayBuy(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(AccountStandingUnavailable.class);

        assertThat(failures(registry)).isEqualTo(before);
    }

    /** NFR4.6, NFR10.4, OD-2: counted, logged once with the class of the error and the place, never with the account. */
    @Test
    void aFailureOfTheDatabaseIsCountedAndNeverBecomesAPermission(CapturedOutput output) {
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        DriverManagerDataSource down = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/none", "x", "x");
        JdbcAccountStandings broken =
                new JdbcAccountStandings(JdbcClient.create(down), true, new AccountStandingFailures(meters));
        assertThat(failures(meters)).isZero();
        UUID tenant = UUID.randomUUID();
        UUID user = UUID.randomUUID();

        assertThatThrownBy(() -> broken.standing(tenant, user)).isInstanceOf(AccountStandingUnavailable.class);
        assertThatThrownBy(() -> broken.botsMayBuy(tenant, user)).isInstanceOf(AccountStandingUnavailable.class);

        assertThat(failures(meters)).isEqualTo(2);
        assertThat(output)
                .contains("Account standing could not be read: place=read, error=")
                .contains("sqlState=08001")
                .doesNotContain(user.toString())
                .doesNotContain(tenant.toString());
    }

    /** NFR8.6: the wait ends after the 2 s the cycles already use, it is counted and nobody buys. */
    @Test
    void aLongWaitForTheLockOfTheAccountIsUnavailable() throws Exception {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        double before = failures(registry);
        try (HeldAccount ignored = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            long started = System.nanoTime();
            assertThatThrownBy(
                            () -> inTransaction(() -> standings.botsMayBuyLocked(person.tenantId(), person.userId())))
                    .isInstanceOf(AccountStandingUnavailable.class);
            assertThat(Duration.ofNanos(System.nanoTime() - started))
                    .isBetween(Duration.ofMillis(1_500), Duration.ofSeconds(6));
            // The simple read never waits for the lock.
            assertThat(state(person)).isEqualTo(State.ACTIVE);
        }
        assertThat(failures(registry)).isEqualTo(before + 1);
        inTransaction(() -> assertThat(standings.botsMayBuyLocked(person.tenantId(), person.userId()))
                .isTrue());
    }

    /** RD-2: the lock and the read are two statements, so who waited sees the refusal written meanwhile. */
    @Test
    void whoWaitedForTheLockReadsTheAccountAsItIsAfterTheWait() throws Exception {
        TestAccounts.Seeded person = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        CompletableFuture<Boolean> buyer;
        try (HeldAccount refusal = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            buyer = CompletableFuture.supplyAsync(() -> new TransactionTemplate(transactionManager)
                    .execute(status -> standings.botsMayBuyLocked(person.tenantId(), person.userId())));
            refusal.awaitAWaiter();
            refusal.run(() -> refuse(jdbc, person, "UNDERAGE"));
        }
        assertThat(buyer.get(10, TimeUnit.SECONDS)).isFalse();
    }

    @Test
    void theBuyersDoNotWaitForEachOtherAndTheLockNeedsATransaction() throws Exception {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        assertThatThrownBy(() -> standings.botsMayBuyLocked(person.tenantId(), person.userId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> standings.lockForBuyer(person.tenantId(), person.userId()))
                .isInstanceOf(IllegalStateException.class);

        inTransaction(() -> {
            standings.lockForBuyer(person.tenantId(), person.userId());
            Boolean other = CompletableFuture.supplyAsync(() -> new TransactionTemplate(transactionManager)
                            .execute(status -> standings.botsMayBuyLocked(person.tenantId(), person.userId())))
                    .join();
            assertThat(other).isTrue();
        });
    }

    /** NFR8.8, BR7.2: the same rows, the switch both ways; off, nothing is read and nothing is locked. */
    @Test
    void withTheRegistrationOffEveryAccountIsActiveWithoutAReadOrALock() throws Exception {
        TestAccounts.Seeded refused = refused("UNDERAGE");
        DriverManagerDataSource down = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/none", "x", "x");
        JdbcAccountStandings off = new JdbcAccountStandings(
                JdbcClient.create(down), false, new AccountStandingFailures(new SimpleMeterRegistry()));

        assertThat(off.standing(refused.tenantId(), refused.userId()).state()).isEqualTo(State.ACTIVE);
        inTransaction(() -> {
            off.lockForBuyer(refused.tenantId(), refused.userId());
            assertThat(off.botsMayBuyLocked(refused.tenantId(), refused.userId()))
                    .isTrue();
            assertThat(off.personMaySignBuyLocked(refused.tenantId(), refused.userId()))
                    .isTrue();
        });
        assertThat(state(refused)).isEqualTo(State.REGISTRATION_REFUSED);
    }

    /** NFR7.2, NFR7.7: 10,000 accounts, after the warm-up and by the best of three rounds. */
    @Test
    void theReadStaysUnderTenMillisecondsWithTenThousandAccounts() {
        String prefix = "u4stand_";
        JdbcClient owner = OwnTestDatabase.connect(prefix, OWNER);
        JdbcClient app = OwnTestDatabase.connect(prefix, APP);
        UUID tenant = UUID.randomUUID();
        app.sql("insert into tenant (tenant_id, name, status, created_at) values (:id, 'Volume', 'ACTIVE', now())")
                .param("id", tenant)
                .update();
        app.sql("""
                        insert into app_user (user_id, tenant_id, role, status, created_at)
                        select gen_random_uuid(), :tenant, 'BETA_USER', 'ACTIVE', now() from generate_series(1, 10000)
                        """).param("tenant", tenant).update();
        app.sql("""
                        insert into registration_refusal (user_id, tenant_id, reason, refused_at)
                        select user_id, tenant_id, 'UNDERAGE', now() from app_user order by user_id limit 5000
                        """).update();
        OwnTestDatabase.analyze(prefix);
        List<UUID> people = owner.sql("select user_id from app_user order by user_id limit 200")
                .query(UUID.class)
                .list();
        JdbcAccountStandings volume =
                new JdbcAccountStandings(app, true, new AccountStandingFailures(new SimpleMeterRegistry()));
        people.forEach(person -> volume.standing(tenant, person));

        double best = IntStream.range(0, 3)
                .mapToDouble(round -> {
                    double[] millis = people.stream()
                            .mapToDouble(person -> {
                                long started = System.nanoTime();
                                volume.standing(tenant, person);
                                return (System.nanoTime() - started) / 1_000_000.0;
                            })
                            .sorted()
                            .toArray();
                    return millis[(int) Math.ceil(millis.length * 0.95) - 1];
                })
                .min()
                .orElseThrow();
        assertThat(best).as("p95 in ms, best of three rounds").isLessThanOrEqualTo(10.0);
    }

    private State state(TestAccounts.Seeded person) {
        return standings.standing(person.tenantId(), person.userId()).state();
    }

    private TestAccounts.Seeded refused(String reason) {
        TestAccounts.Seeded person = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        refuse(jdbc, person, reason);
        return person;
    }

    static void refuse(JdbcClient client, TestAccounts.Seeded person, String reason) {
        client.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:user, :tenant, :reason, now())")
                .param("user", person.userId())
                .param("tenant", person.tenantId())
                .param("reason", reason)
                .update();
    }

    private void inTransaction(Runnable work) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> work.run());
    }

    private static double failures(MeterRegistry meters) {
        return meters.get("memetrade.account.standing.failures").counter().count();
    }
}
