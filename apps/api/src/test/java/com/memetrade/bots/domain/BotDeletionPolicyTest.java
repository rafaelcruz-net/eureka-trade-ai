package com.memetrade.bots.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotState;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 261201-bot-delete-discovery U2, Step 3: written BEFORE {@link BotDeletionPolicy}, from the business rules BR1.2 to
 * BR1.5, BR2.3 and BR3.1 (rules.md). The policy is pure: it receives the facts of the bot read under its lock, a lazy
 * count of the open PAPER positions, the instant of the injectable clock and the undo window.
 */
class BotDeletionPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final Duration WINDOW = Duration.ofSeconds(15);
    private static final IntSupplier NO_POSITION = () -> 0;

    private static DeletionFacts paper(BotState state, boolean limitsVersion, boolean orders) {
        return new DeletionFacts(BotMarket.PAPER, state, limitsVersion, orders, Optional.empty());
    }

    private static DeletionFacts real(BotState state) {
        return new DeletionFacts(BotMarket.REAL, state, false, false, Optional.empty());
    }

    // ----- BR1.2: the states that may be deleted -----

    @ParameterizedTest
    @EnumSource(
            value = BotState.class,
            names = {"VALIDATED", "STOPPED"})
    void aValidatedOrStoppedBotWithoutPositionIsMarkedWithTheWindowOfTheServer(BotState state) {
        DeletionOutcome outcome = BotDeletionPolicy.decide(paper(state, true, true), NO_POSITION, NOW, WINDOW);

        assertThat(outcome).isInstanceOf(DeletionOutcome.Marked.class);
        DeletionOutcome.Marked marked = (DeletionOutcome.Marked) outcome;
        assertThat(marked.deletedAt()).isEqualTo(NOW);
        assertThat(marked.undoDeadline()).isEqualTo(NOW.plusSeconds(15));
        assertThat(marked.stateBeforeDeletion()).isEqualTo(state);
        assertThat(marked.alreadyMarked()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(
            value = BotState.class,
            names = {"ACTIVE", "PAUSED", "CLOSING_PENDING"})
    void anActivePausedOrClosingBotIsRefusedWithTheReasonOfItsState(BotState state) {
        DeletionOutcome outcome = BotDeletionPolicy.decide(paper(state, true, true), () -> 2, NOW, WINDOW);

        DeletionRefusal refusal = ((DeletionOutcome.Refused) outcome).refusal();
        assertThat(refusal.code()).isEqualTo(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED);
        assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.valueOf("STATE_" + state.name()));
        assertThat(refusal.state()).isEqualTo(state);
    }

    @Test
    void aClosingPendingBotSaysHowManyPositionsAreStillBeingClosed() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.CLOSING_PENDING, true, true), () -> 3, NOW, WINDOW);

        DeletionRefusal refusal = ((DeletionOutcome.Refused) outcome).refusal();
        assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.STATE_CLOSING_PENDING);
        assertThat(refusal.openPositions()).isEqualTo(3);
    }

    @Test
    void anActiveBotIsRefusedWithoutReadingThePositions() {
        AtomicInteger reads = new AtomicInteger();
        DeletionOutcome outcome = BotDeletionPolicy.decide(
                paper(BotState.ACTIVE, true, true), () -> reads.incrementAndGet(), NOW, WINDOW);

        assertThat(((DeletionOutcome.Refused) outcome).refusal().openPositions())
                .isZero();
        assertThat(reads).hasValue(0);
    }

    // ----- BR1.2, BR1.5: an open position (OPEN or CLOSE_PENDING) refuses the deletion -----

    @Test
    void aStoppedBotWithAnOpenPositionIsRefusedWithTheCount() {
        DeletionOutcome outcome = BotDeletionPolicy.decide(paper(BotState.STOPPED, true, true), () -> 2, NOW, WINDOW);

        DeletionRefusal refusal = ((DeletionOutcome.Refused) outcome).refusal();
        assertThat(refusal.code()).isEqualTo(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED);
        assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.OPEN_POSITION);
        assertThat(refusal.state()).isEqualTo(BotState.STOPPED);
        assertThat(refusal.openPositions()).isEqualTo(2);
    }

    @Test
    void aSinglePositionWithAPendingCloseIsStillAnOpenPosition() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.VALIDATED, true, false), () -> 1, NOW, WINDOW);

        assertThat(((DeletionOutcome.Refused) outcome).refusal().reason())
                .isEqualTo(DeletionRefusal.Reason.OPEN_POSITION);
    }

    // ----- BR1.4: REAL is refused until the U4, without reading positions -----

    @ParameterizedTest
    @EnumSource(BotState.class)
    void aRealBotIsRefusedInEveryStateWithoutReadingPositions(BotState state) {
        AtomicInteger reads = new AtomicInteger();
        DeletionOutcome outcome = BotDeletionPolicy.decide(real(state), () -> reads.incrementAndGet(), NOW, WINDOW);

        DeletionRefusal refusal = ((DeletionOutcome.Refused) outcome).refusal();
        assertThat(refusal.code()).isEqualTo(DeletionRefusal.Code.REAL_DELETE_NOT_AVAILABLE);
        assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.REAL_NOT_AVAILABLE);
        assertThat(refusal.state()).isEqualTo(state);
        assertThat(refusal.openPositions()).isZero();
        assertThat(reads).hasValue(0);
    }

    // ----- BR1.3: only the draft without limits and without orders is really deleted -----

    @Test
    void aDraftWithoutLimitsAndWithoutOrdersIsHardDeleted() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.DRAFT, false, false), NO_POSITION, NOW, WINDOW);

        assertThat(outcome).isInstanceOf(DeletionOutcome.HardDeleted.class);
    }

    @Test
    void aDraftWithAVersionOfLimitsIsMarkedNotDeleted() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.DRAFT, true, false), NO_POSITION, NOW, WINDOW);

        assertThat(outcome).isInstanceOf(DeletionOutcome.Marked.class);
        assertThat(((DeletionOutcome.Marked) outcome).stateBeforeDeletion()).isEqualTo(BotState.DRAFT);
    }

    @Test
    void aDraftWithAnOrderIsMarkedNeverDeleted() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.DRAFT, false, true), NO_POSITION, NOW, WINDOW);

        assertThat(outcome).isInstanceOf(DeletionOutcome.Marked.class);
    }

    @Test
    void aValidatedBotWithoutOrdersIsMarkedBecauseItIsNotADraft() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.VALIDATED, true, false), NO_POSITION, NOW, WINDOW);

        assertThat(outcome).isInstanceOf(DeletionOutcome.Marked.class);
    }

    // ----- BR2.3: a bot already marked answers MARKED with its existing deadline -----

    @Test
    void aBotAlreadyMarkedAnswersMarkedWithTheExistingDeadlineAndNoNewEffect() {
        Instant deletedAt = NOW.minusSeconds(4);
        DeletionFacts facts = new DeletionFacts(
                BotMarket.PAPER,
                BotState.STOPPED,
                true,
                true,
                Optional.of(new DeletionFacts.ExistingMark(deletedAt, deletedAt.plusSeconds(15))));

        DeletionOutcome outcome = BotDeletionPolicy.decide(facts, () -> 9, NOW, WINDOW);

        DeletionOutcome.Marked marked = (DeletionOutcome.Marked) outcome;
        assertThat(marked.alreadyMarked()).isTrue();
        assertThat(marked.deletedAt()).isEqualTo(deletedAt);
        assertThat(marked.undoDeadline()).isEqualTo(deletedAt.plusSeconds(15));
    }

    @Test
    void anOldMarkAnswersMarkedEvenAfterItsDeadline() {
        Instant deletedAt = NOW.minus(Duration.ofDays(3));
        DeletionFacts facts = new DeletionFacts(
                BotMarket.PAPER,
                BotState.STOPPED,
                true,
                true,
                Optional.of(new DeletionFacts.ExistingMark(deletedAt, deletedAt.plusSeconds(15))));

        assertThat(((DeletionOutcome.Marked) BotDeletionPolicy.decide(facts, NO_POSITION, NOW, WINDOW)).alreadyMarked())
                .isTrue();
    }

    // ----- BR3.1: the undo is accepted until the deadline, inclusive -----

    @Test
    void theUndoIsAcceptedAtExactlyFifteenSeconds() {
        Instant deadline = NOW.plusSeconds(15);

        assertThat(BotDeletionPolicy.undoAllowed(deadline, NOW.plusSeconds(15))).isTrue();
        assertThat(BotDeletionPolicy.undoAllowed(deadline, NOW)).isTrue();
    }

    @Test
    void theUndoIsRefusedOneMillisecondAfterTheDeadline() {
        Instant deadline = NOW.plusSeconds(15);

        assertThat(BotDeletionPolicy.undoAllowed(deadline, NOW.plusSeconds(15).plusMillis(1)))
                .isFalse();
    }

    @Test
    void theDeadlineOfANewMarkUsesTheConfiguredWindow() {
        DeletionOutcome outcome =
                BotDeletionPolicy.decide(paper(BotState.STOPPED, true, true), NO_POSITION, NOW, Duration.ofSeconds(30));

        assertThat(((DeletionOutcome.Marked) outcome).undoDeadline()).isEqualTo(NOW.plusSeconds(30));
    }

    // ----- C5: the kind of deletion shown by the list and the screen of the bot (read time) -----

    @Test
    void theKindOfDeletionShownByTheListFollowsTheSameRules() {
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.DRAFT, false))
                .isEqualTo(DeletionKind.HARD_DELETE);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.DRAFT, true))
                .isEqualTo(DeletionKind.MARK);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.VALIDATED, true))
                .isEqualTo(DeletionKind.MARK);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.STOPPED, true))
                .isEqualTo(DeletionKind.MARK);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.ACTIVE, true))
                .isEqualTo(DeletionKind.REFUSED);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.PAUSED, true))
                .isEqualTo(DeletionKind.REFUSED);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.PAPER, BotState.CLOSING_PENDING, true))
                .isEqualTo(DeletionKind.REFUSED);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.REAL, BotState.STOPPED, false))
                .isEqualTo(DeletionKind.REFUSED);
        assertThat(BotDeletionPolicy.kindOf(BotMarket.REAL, BotState.DRAFT, false))
                .isEqualTo(DeletionKind.REFUSED);
    }
}
