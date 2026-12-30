package com.memetrade.waitlist.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 261221-site-comercial U1, Step 4, written before the code (BR1.3, BR1.6, BR1.8, BR3.1; SD-5): what the service asks
 * of the store, without a database.
 */
class WaitlistServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T12:00:00Z");

    private final RecordingStore store = new RecordingStore();
    private final MutableClock clock = new MutableClock();
    private final WaitlistService service = new WaitlistService(store, Duration.ofDays(90), clock);

    @Test
    void theRequestHasANewIdTheInstantOfTheClockAndTheLimitOfTheRetention() {
        clock.set(NOW);

        service.request(EmailAddress.parse("  Person@Example.com ").orElseThrow());
        service.request(EmailAddress.parse("other@example.com").orElseThrow());

        assertThat(store.saved)
                .extracting(request -> request.email().value())
                .containsExactly("person@example.com", "other@example.com");
        assertThat(store.saved).extracting(InviteRequest::requestedAt).containsOnly(NOW);
        assertThat(store.saved)
                .extracting(InviteRequest::requestId)
                .doesNotContainNull()
                .doesNotHaveDuplicates();
        assertThat(store.limits).containsOnly(Instant.parse("2026-10-12T12:00:00Z"));
    }

    @Test
    void aFailureOfTheStoreReachesTheCaller() {
        store.failure = new WaitlistStorageException("57014");

        assertThatThrownBy(() ->
                        service.request(EmailAddress.parse("person@example.com").orElseThrow()))
                .isSameAs(store.failure);
    }

    @Test
    void theRequestAndTheEmailNeverShowTheEmailAsText() {
        EmailAddress email = EmailAddress.parse("person@example.com").orElseThrow();
        InviteRequest request = new InviteRequest(java.util.UUID.randomUUID(), email, NOW);

        assertThat(email.toString()).doesNotContain("person").doesNotContain("example");
        assertThat(request.toString()).doesNotContain("person").doesNotContain("example");
    }

    @Test
    void theRetentionIsPositive() {
        assertThatThrownBy(() -> new WaitlistService(store, Duration.ZERO, clock))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static final class RecordingStore implements WaitlistStore {
        private final List<InviteRequest> saved = new ArrayList<>();
        private final List<Instant> limits = new ArrayList<>();
        private RuntimeException failure;

        @Override
        public boolean save(InviteRequest request, Instant expiredAt) {
            if (failure != null) {
                throw failure;
            }
            saved.add(request);
            limits.add(expiredAt);
            return true;
        }

        @Override
        public int deleteExpired(Instant expiredAt, int limit) {
            throw new UnsupportedOperationException("not used by the service");
        }
    }
}
