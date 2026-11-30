package com.memetrade.pnl.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.infra.PnlRealProperties;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261121-paper-real-unico U2, Etapa 29 (loop-back 2, decision F8; WRITTEN BEFORE THE CODE): the passes kept in memory.
 * One pass per person, keyed by tenant AND person; reused only with the same version and inside its validity; the least
 * recently used person leaves first when the people or the events pass their limits; {@code max-people = 0} keeps
 * nothing. Every outcome is counted in {@code pnl.real.pass.reuse} and the events kept in {@code pnl.real.pass.cache.events}.
 */
class RealPassCacheTest {

    private static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final UUID OTHER_TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000e9");
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID BIA = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
    private static final UUID CAIO = UUID.fromString("00000000-0000-0000-0000-0000000000a3");

    private final MutableClock clock = new MutableClock();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PnlRealMetrics metrics = new PnlRealMetrics(registry);

    private RealPassCache<String> cache(Integer maxPeople, Long maxEvents, Duration ttl) {
        return new RealPassCache<>(new PnlRealProperties.PassCache(maxPeople, maxEvents, ttl), clock, metrics);
    }

    private double reused(String outcome) {
        return registry.get("pnl.real.pass.reuse")
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    @Test
    void theSameVersionReusesThePassAndAnotherVersionDoesNot() {
        RealPassCache<String> cache = cache(null, null, null);

        assertThat(cache.reuse(TENANT, ANA, "v1")).isEmpty();
        cache.keep(TENANT, ANA, "v1", "pass of Ana", 100);

        assertThat(cache.reuse(TENANT, ANA, "v1")).contains("pass of Ana");
        assertThat(cache.reuse(TENANT, ANA, "v2")).as("the data changed").isEmpty();
        assertThat(cache.reuse(TENANT, ANA, "v1"))
                .as("a version that changed forgets the pass")
                .isEmpty();
        assertThat(reused("HIT")).isEqualTo(1);
        assertThat(reused("MISS")).isEqualTo(2);
        assertThat(reused("STALE")).isEqualTo(1);
    }

    @Test
    void thePassIsThePersonsOwnInItsTenantOnly() {
        RealPassCache<String> cache = cache(null, null, null);
        cache.keep(TENANT, ANA, "v1", "pass of Ana", 100);

        assertThat(cache.reuse(TENANT, BIA, "v1"))
                .as("another person of the tenant")
                .isEmpty();
        assertThat(cache.reuse(OTHER_TENANT, ANA, "v1"))
                .as("the same person id in another tenant")
                .isEmpty();
        assertThat(cache.reuse(TENANT, ANA, "v1")).contains("pass of Ana");
    }

    @Test
    void anUnknownVersionNeverReusesNorKeeps() {
        RealPassCache<String> cache = cache(null, null, null);

        cache.keep(TENANT, ANA, null, "pass of Ana", 100);

        assertThat(cache.people()).isZero();
        assertThat(cache.reuse(TENANT, ANA, null)).isEmpty();
    }

    @Test
    void aPassOlderThanItsValidityIsMadeAgain() {
        RealPassCache<String> cache = cache(null, null, Duration.ofSeconds(60));
        cache.keep(TENANT, ANA, "v1", "pass of Ana", 100);

        clock.advance(Duration.ofSeconds(59));
        assertThat(cache.reuse(TENANT, ANA, "v1")).contains("pass of Ana");
        clock.advance(Duration.ofSeconds(1));
        assertThat(cache.reuse(TENANT, ANA, "v1")).isEmpty();
        assertThat(reused("EXPIRED")).isEqualTo(1);
        assertThat(cache.people()).isZero();
    }

    /**
     * After the load of c5b3a66 (founder decision; WRITTEN BEFORE THE CODE): with a refresh, a pass past its validity
     * whose version is still the same is reused (counted REFRESH) and made again off the read, once per validity; a pass
     * of another version is never reused, valid or not.
     */
    @Test
    void anExpiredPassOfTheSameVersionIsReusedWhileItIsMadeAgain() {
        RealPassCache<String> cache = cache(null, null, Duration.ofSeconds(1));
        java.util.concurrent.atomic.AtomicInteger refreshes = new java.util.concurrent.atomic.AtomicInteger();
        cache.keep(TENANT, ANA, "v1", "pass of Ana", 10);
        clock.advance(Duration.ofSeconds(1));

        assertThat(cache.reuse(TENANT, ANA, "v1", refreshes::incrementAndGet)).contains("pass of Ana");
        assertThat(cache.reuse(TENANT, ANA, "v1", refreshes::incrementAndGet)).contains("pass of Ana");

        assertThat(refreshes.get()).as("one refresh per validity").isEqualTo(1);
        assertThat(reused("REFRESH")).isEqualTo(1);
        assertThat(reused("HIT")).isEqualTo(1);
        assertThat(reused("EXPIRED")).isZero();

        clock.advance(Duration.ofSeconds(1));
        assertThat(cache.reuse(TENANT, ANA, "v2", refreshes::incrementAndGet)).isEmpty();
        assertThat(reused("STALE")).isEqualTo(1);
        assertThat(refreshes.get()).isEqualTo(1);
        assertThat(cache.people()).isZero();
    }

    @Test
    void theLeastRecentlyUsedPersonLeavesFirstAboveMaxPeople() {
        RealPassCache<String> cache = cache(2, null, null);
        cache.keep(TENANT, ANA, "v", "Ana", 10);
        cache.keep(TENANT, BIA, "v", "Bia", 10);
        assertThat(cache.reuse(TENANT, ANA, "v")).contains("Ana");

        cache.keep(TENANT, CAIO, "v", "Caio", 10);

        assertThat(cache.people()).isEqualTo(2);
        assertThat(cache.reuse(TENANT, BIA, "v"))
                .as("Bia was used least recently")
                .isEmpty();
        assertThat(cache.reuse(TENANT, ANA, "v")).contains("Ana");
        assertThat(cache.reuse(TENANT, CAIO, "v")).contains("Caio");
        assertThat(reused("EVICTED")).isEqualTo(1);
    }

    @Test
    void theEventsKeptStayBelowMaxEvents() {
        RealPassCache<String> cache = cache(null, 10_000L, null);
        cache.keep(TENANT, ANA, "v", "Ana", 6_000);
        cache.keep(TENANT, BIA, "v", "Bia", 6_000);

        assertThat(cache.events()).isEqualTo(6_000);
        assertThat(cache.reuse(TENANT, ANA, "v")).isEmpty();
        assertThat(cache.reuse(TENANT, BIA, "v")).contains("Bia");
        assertThat(registry.get("pnl.real.pass.cache.events").gauge().value()).isEqualTo(6_000);

        cache.keep(TENANT, CAIO, "v", "Caio", 10_001);
        assertThat(cache.reuse(TENANT, CAIO, "v"))
                .as("one pass alone above the limit")
                .isEmpty();
        assertThat(cache.reuse(TENANT, BIA, "v")).contains("Bia");
    }

    @Test
    void keepingAgainReplacesThePassAndItsEvents() {
        RealPassCache<String> cache = cache(null, null, null);
        cache.keep(TENANT, ANA, "v1", "old", 500);
        cache.keep(TENANT, ANA, "v2", "new", 300);

        assertThat(cache.events()).isEqualTo(300);
        assertThat(cache.reuse(TENANT, ANA, "v2")).contains("new");
    }

    @Test
    void forgetRemovesThePassOfThePerson() {
        RealPassCache<String> cache = cache(null, null, null);
        cache.keep(TENANT, ANA, "v", "Ana", 100);

        cache.forget(TENANT, ANA);

        assertThat(cache.people()).isZero();
        assertThat(cache.events()).isZero();
        assertThat(cache.reuse(TENANT, ANA, "v")).isEmpty();
    }

    /**
     * Loop-back 2, after the load of 5f18a57 (WRITTEN BEFORE THE CODE): the reads of one person that find no pass while
     * one is being made for the same version wait for it instead of making their own; each one is counted JOINED.
     */
    @Test
    void theReadsOfAPersonWaitForThePassBeingMadeForTheSameVersion() throws Exception {
        RealPassCache<String> cache = cache(null, null, null);

        RealPassCache.Flight<String> first = cache.flight(TENANT, ANA, "v1");
        RealPassCache.Flight<String> second = cache.flight(TENANT, ANA, "v1");

        assertThat(first.leader()).isTrue();
        assertThat(second.leader()).isFalse();
        assertThat(reused("JOINED")).isEqualTo(1);
        first.land(java.util.Optional.of("pass of Ana"));
        assertThat(second.await(Duration.ofSeconds(1))).contains(java.util.Optional.of("pass of Ana"));
        assertThat(cache.flight(TENANT, ANA, "v1").leader())
                .as("a flight that landed is over")
                .isTrue();
    }

    @Test
    void anotherVersionAnotherPersonOrAnUnknownVersionFliesAlone() {
        RealPassCache<String> cache = cache(null, null, null);
        cache.flight(TENANT, ANA, "v1");

        assertThat(cache.flight(TENANT, ANA, "v2").leader()).isTrue();
        assertThat(cache.flight(TENANT, BIA, "v1").leader()).isTrue();
        assertThat(cache.flight(OTHER_TENANT, ANA, "v1").leader()).isTrue();
        assertThat(cache.flight(TENANT, CAIO, null).leader()).isTrue();
        assertThat(cache.flight(TENANT, CAIO, null).leader()).isTrue();
    }

    @Test
    void whenTheFirstReadFailsTheOthersMakeTheirOwnPass() throws Exception {
        RealPassCache<String> cache = cache(null, null, null);
        RealPassCache.Flight<String> first = cache.flight(TENANT, ANA, "v1");
        RealPassCache.Flight<String> second = cache.flight(TENANT, ANA, "v1");

        first.crash();

        assertThat(second.await(Duration.ofSeconds(1))).isEmpty();
        assertThat(cache.flight(TENANT, ANA, "v1").leader()).isTrue();
    }

    /**
     * After the load of 0a3e933 (WRITTEN BEFORE THE CODE): the pass is made off the reads; when it fails, every read
     * waiting for it gets that same failure (a TIMEOUT stays a TIMEOUT), and the next read flies again.
     */
    @Test
    void whenThePassFailsTheReadsWaitingGetItsFailure() {
        RealPassCache<String> cache = cache(null, null, null);
        RealPassCache.Flight<String> first = cache.flight(TENANT, ANA, "v1");
        RealPassCache.Flight<String> second = cache.flight(TENANT, ANA, "v1");
        RuntimeException failure = new com.memetrade.shared.jdbc.ReadDeadlineExceeded(Duration.ofSeconds(10));

        first.fail(failure);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> first.await(Duration.ofSeconds(1)))
                .isSameAs(failure);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> second.await(Duration.ofSeconds(1)))
                .isSameAs(failure);
        assertThat(cache.flight(TENANT, ANA, "v1").leader()).isTrue();
    }

    @Test
    void aReadWaitsAtMostWhatIsLeftOfItsDeadline() {
        RealPassCache<String> cache = cache(null, null, null);
        cache.flight(TENANT, ANA, "v1");
        RealPassCache.Flight<String> second = cache.flight(TENANT, ANA, "v1");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> second.await(Duration.ofMillis(20)))
                .isInstanceOf(com.memetrade.shared.jdbc.ReadDeadlineExceeded.class);
    }

    @Test
    void maxPeopleZeroKeepsNothing() {
        RealPassCache<String> cache = cache(0, null, null);
        cache.keep(TENANT, ANA, "v", "Ana", 100);

        assertThat(cache.people()).isZero();
        assertThat(cache.reuse(TENANT, ANA, "v")).isEmpty();
    }
}
