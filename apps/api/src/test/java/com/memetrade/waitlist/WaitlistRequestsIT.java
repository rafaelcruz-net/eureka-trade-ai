package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.waitlist.api.WaitlistPageView;
import com.memetrade.waitlist.api.WaitlistRequestView;
import com.memetrade.waitlist.api.WaitlistRequests;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261221-site-comercial U1, Step 8, written before the code (BR3.3, BR3.6; C5; RD-5): the interface other modules use
 * to read and delete requests, always inside their own transaction.
 */
class WaitlistRequestsIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2027-03-01T12:00:00Z");

    @Autowired
    private WaitlistRequests requests;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void emptyListAtAKnownInstant() {
        WaitlistTables.clear();
        clock.set(NOW);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void everyMethodIsRefusedWithoutATransactionOfTheCaller() {
        UUID id = WaitlistTables.insert(jdbc, "kept@example.com", NOW);

        assertThatThrownBy(() -> requests.list(Optional.empty(), 10))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> requests.find(id)).isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> requests.delete(id)).isInstanceOf(IllegalTransactionStateException.class);
        assertThat(WaitlistTables.exists(jdbc, id)).isTrue();
    }

    @Test
    void theListGoesFromTheOldestToTheNewestAndTheCursorNeitherRepeatsNorSkips() {
        for (int n = 0; n < 7; n++) {
            // Three of the seven share one instant: the identifier breaks the tie.
            Instant at = NOW.minus(Duration.ofHours(n < 3 ? 10 : 10L - n));
            WaitlistTables.insert(jdbc, "page" + n + "@example.com", at);
        }

        List<WaitlistRequestView> read = new ArrayList<>();
        Optional<String> cursor = Optional.empty();
        int pages = 0;
        do {
            Optional<String> from = cursor;
            WaitlistPageView page = inTransaction(() -> requests.list(from, 2));
            read.addAll(page.items());
            // Deleting the last request read moves nothing of the next page.
            UUID last = page.items().getLast().requestId();
            inTransaction(() -> requests.delete(last));
            cursor = page.nextCursor();
            pages++;
        } while (cursor.isPresent());

        assertThat(pages).isEqualTo(4);
        assertThat(read)
                .extracting(WaitlistRequestView::requestId)
                .doesNotHaveDuplicates()
                .hasSize(7);
        assertThat(read).extracting(WaitlistRequestView::requestedAt).isSorted();
        assertThat(read.subList(0, 3).stream().map(view -> view.requestId().toString()))
                .isSorted();
    }

    @Test
    void aFullLastPageHasNoNextCursor() {
        WaitlistTables.insert(jdbc, "one@example.com", NOW.minusSeconds(2));
        WaitlistTables.insert(jdbc, "two@example.com", NOW.minusSeconds(1));

        WaitlistPageView page = inTransaction(() -> requests.list(Optional.empty(), 2));

        assertThat(page.items())
                .extracting(WaitlistRequestView::email)
                .containsExactly("one@example.com", "two@example.com");
        assertThat(page.nextCursor()).isEmpty();
    }

    @Test
    void theLimitIsFromOneToOneHundredAndTheCursorIsItsOwn() {
        WaitlistTables.insertMany(jdbc, "many", 101, NOW);

        assertThat(inTransaction(() -> requests.list(Optional.empty(), 1)).items())
                .hasSize(1);
        assertThat(inTransaction(() -> requests.list(Optional.empty(), 100)).items())
                .hasSize(100);
        for (int limit : new int[] {0, -1, 101}) {
            assertValidation("limit", () -> requests.list(Optional.empty(), limit));
        }
        assertValidation("cursor", () -> requests.list(Optional.of("not-a-cursor"), 10));
    }

    @Test
    void anExpiredRequestIsNeitherListedNorFoundEvenBeforeThePurge() {
        UUID expired = WaitlistTables.insert(jdbc, "expired@example.com", NOW.minus(Duration.ofDays(90)));
        UUID valid = WaitlistTables.insert(
                jdbc, "valid@example.com", NOW.minus(Duration.ofDays(90)).plusSeconds(60));

        assertThat(inTransaction(() -> requests.list(Optional.empty(), 100)).items())
                .extracting(WaitlistRequestView::requestId)
                .containsExactly(valid);
        assertThat(inTransaction(() -> requests.find(expired))).isEmpty();
        assertThat(inTransaction(() -> requests.find(valid)))
                .hasValueSatisfying(view -> assertThat(view.email()).isEqualTo("valid@example.com"));
        assertThat(inTransaction(() -> requests.find(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void deletingTellsWhetherTheRequestExistedAndARollbackKeepsIt() {
        UUID id = WaitlistTables.insert(jdbc, "invited@example.com", NOW);

        boolean deleted = Boolean.TRUE.equals(new TransactionTemplate(transactionManager).execute(status -> {
            boolean existed = requests.delete(id);
            status.setRollbackOnly();
            return existed;
        }));

        assertThat(deleted).isTrue();
        assertThat(WaitlistTables.exists(jdbc, id)).isTrue();
        assertThat(inTransaction(() -> requests.delete(id))).isTrue();
        assertThat(inTransaction(() -> requests.delete(id))).isFalse();
        assertThat(WaitlistTables.exists(jdbc, id)).isFalse();
    }

    @Test
    void aViewNeverShowsTheEmailAsText() {
        WaitlistRequestView view = new WaitlistRequestView(UUID.randomUUID(), "hidden@example.com", NOW);

        assertThat(view.toString()).doesNotContain("hidden");
        assertThat(new WaitlistPageView(List.of(view), Optional.empty()).toString())
                .doesNotContain("hidden");
    }

    private void assertValidation(String field, Supplier<?> call) {
        assertThatThrownBy(() -> inTransaction(call)).isInstanceOfSatisfying(ApiException.class, refused -> {
            assertThat(refused.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
            assertThat(refused.fields()).extracting(FieldViolation::field).containsExactly(field);
        });
    }

    private <T> T inTransaction(Supplier<T> call) {
        return new TransactionTemplate(transactionManager).execute(status -> call.get());
    }
}
