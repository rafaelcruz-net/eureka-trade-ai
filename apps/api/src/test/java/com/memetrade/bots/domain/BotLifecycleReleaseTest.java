package com.memetrade.bots.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.api.PauseReason;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** 261229-cadastro-usuario U7, Step 5, written before the rule (BR2.4, BR2.5, NFR8.11). */
class BotLifecycleReleaseTest {

    /** Every set of the other reasons, none included, stays as it was. */
    @Test
    void anActiveOrPausedBotGetsTheReasonAndKeepsTheOthers() {
        PauseReason[] all = PauseReason.values();
        for (int set = 0; set < 1 << all.length; set++) {
            EnumSet<PauseReason> reasons = EnumSet.noneOf(PauseReason.class);
            for (int i = 0; i < all.length; i++) {
                if ((set & 1 << i) != 0) {
                    reasons.add(all[i]);
                }
            }
            BotStatus before = reasons.isEmpty() ? BotStatus.of(BotState.ACTIVE) : BotStatus.paused(reasons);
            EnumSet<PauseReason> expected = EnumSet.copyOf(reasons);
            expected.add(PauseReason.ADMIN_RELEASED);

            BotStateMachine.Change change = BotStateMachine.releaseByAdmin(before);

            assertThat(change.after()).as("from %s", before).isEqualTo(BotStatus.paused(expected));
            assertThat(change.changed()).as("from %s", before).isEqualTo(!reasons.contains(PauseReason.ADMIN_RELEASED));
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = BotState.class,
            names = {"ACTIVE", "PAUSED"},
            mode = EnumSource.Mode.EXCLUDE)
    void aBotThatIsNotRunningDoesNotChange(BotState state) {
        BotStateMachine.Change change = BotStateMachine.releaseByAdmin(BotStatus.of(state));

        assertThat(change.changed()).isFalse();
        assertThat(change.after()).isEqualTo(BotStatus.of(state));
    }

    /** NFR8.11: neither the turn of the day nor the end of the kill switch takes the bot out of the pause. */
    @Test
    void onlyThePersonTakesTheBotOutOfThePause() {
        BotStatus released = BotStateMachine.releaseByAdmin(
                        BotStatus.paused(Set.of(PauseReason.DAILY_LOSS, PauseReason.SYSTEM)))
                .after();

        BotStatus later = BotStateMachine.midnight(
                        BotStateMachine.liftSystem(released).after(), 0)
                .after();

        assertThat(later).isEqualTo(BotStatus.of(BotState.PAUSED, PauseReason.ADMIN_RELEASED));
        assertThat(BotStateMachine.resume(
                                later,
                                new BotStateMachine.ResumeCheck(false, 0, java.math.BigDecimal.ONE, Optional.empty()))
                        .after())
                .isEqualTo(BotStatus.of(BotState.ACTIVE));
    }
}
