package com.memetrade.bots.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.decision.api.SelectionKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Step 3 of 261201-bot-delete-discovery U3, written BEFORE the code from the business rules (US4.1; BR1.1, BR1.2, BR1.4,
 * BR1.6, BR1.7, BR1.9; security-design.md SD-1): when the acceptance of a REAL bot in discovery is required, when it was
 * given, and the value of the field that the idempotency compares (BR1.10). Absent and {@code false} both count as not
 * accepted; an ignored field is normalised to {@code false}.
 */
class RealDiscoveryAcceptancePolicyTest {

    /** BR1.6: a PAPER bot never asks for the acceptance; a field sent anyway is normalised to false. */
    @Test
    void aPaperBotInDiscoveryNeverNeedsTheAcceptance() {
        AcceptanceDecision draft =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.PAPER, SelectionKind.DISCOVERY, 3, true);
        AcceptanceDecision selection =
                RealDiscoveryAcceptancePolicy.forSelection(BotMarket.PAPER, SelectionKind.DISCOVERY, true);
        AcceptanceDecision start =
                RealDiscoveryAcceptancePolicy.forActivation(BotMarket.PAPER, SelectionKind.DISCOVERY, false);

        assertThat(draft).isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(selection).isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(start).isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(draft.normalizedField()).isFalse();
        assertThat(selection.normalizedField()).isFalse();
    }

    /** BR1.6: a REAL bot with its own rules or chosen tokens never asks for it either. */
    @ParameterizedTest
    @EnumSource(
            value = SelectionKind.class,
            names = {"CUSTOM_RULES", "TOKENS"})
    void aRealBotOutsideTheDiscoveryNeverNeedsTheAcceptance(SelectionKind kind) {
        assertThat(RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, kind, 3, null))
                .isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, kind, true))
                .isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, kind, true)
                        .normalizedField())
                .isFalse();
        assertThat(RealDiscoveryAcceptancePolicy.forActivation(BotMarket.REAL, kind, false))
                .isEqualTo(AcceptanceDecision.NOT_REQUIRED);
    }

    /** BR1.6, BR1.7: only the validation (step 3) of the draft asks; steps 1, 2 and 4 ignore the field. */
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 4})
    void theOtherStepsOfTheDraftIgnoreTheField(int step) {
        AcceptanceDecision withoutField =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, SelectionKind.DISCOVERY, step, null);
        AcceptanceDecision withField =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, SelectionKind.DISCOVERY, step, true);

        assertThat(withoutField).isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(withField).isEqualTo(AcceptanceDecision.NOT_REQUIRED);
        assertThat(withField.normalizedField()).isFalse();
    }

    /** BR1.1: the validation of a REAL draft in discovery without the field, or with false, misses the acceptance. */
    @Test
    void theValidationOfARealDraftInDiscoveryWithoutTheAcceptanceIsMissing() {
        AcceptanceDecision absent =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, SelectionKind.DISCOVERY, 3, null);
        AcceptanceDecision refused =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, SelectionKind.DISCOVERY, 3, false);

        assertThat(absent).isEqualTo(AcceptanceDecision.MISSING);
        assertThat(refused).isEqualTo(AcceptanceDecision.MISSING);
        assertThat(absent.refused()).isTrue();
        assertThat(absent.normalizedField()).isFalse();
    }

    /** BR1.1, BR1.3: with true the acceptance is given, and recorded by the caller. */
    @Test
    void theValidationOfARealDraftInDiscoveryWithTheAcceptanceIsAccepted() {
        AcceptanceDecision accepted =
                RealDiscoveryAcceptancePolicy.forDraftStep(BotMarket.REAL, SelectionKind.DISCOVERY, 3, true);

        assertThat(accepted).isEqualTo(AcceptanceDecision.ACCEPTED);
        assertThat(accepted.refused()).isFalse();
        assertThat(accepted.normalizedField()).isTrue();
    }

    /**
     * BR1.2, BR1.4: every write of the edit that leaves a REAL bot in discovery needs the field, also when the selection
     * does not change (the policy never looks at the previous selection, so "Salvar" again asks again).
     */
    @Test
    void theEditOfTheSelectionToTheDiscoveryAlwaysNeedsTheAcceptance() {
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, null))
                .isEqualTo(AcceptanceDecision.MISSING);
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, false))
                .isEqualTo(AcceptanceDecision.MISSING);
        AcceptanceDecision again =
                RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, true);
        assertThat(again).isEqualTo(AcceptanceDecision.ACCEPTED);
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, true))
                .as("the same answer for a selection that does not change")
                .isEqualTo(again);
    }

    /** BR1.9: a REAL bot in discovery without any recorded acceptance is not activated; with one it is. */
    @Test
    void theActivationOfARealBotInDiscoveryNeedsARecordedAcceptance() {
        AcceptanceDecision none =
                RealDiscoveryAcceptancePolicy.forActivation(BotMarket.REAL, SelectionKind.DISCOVERY, false);
        AcceptanceDecision recorded =
                RealDiscoveryAcceptancePolicy.forActivation(BotMarket.REAL, SelectionKind.DISCOVERY, true);

        assertThat(none).isEqualTo(AcceptanceDecision.MISSING);
        assertThat(none.refused()).isTrue();
        assertThat(recorded).isEqualTo(AcceptanceDecision.ACCEPTED);
    }

    /** BR1.10: the normalised field is what the idempotency compares; absent and false are the same content. */
    @Test
    void theNormalisedFieldMakesAnIgnoredFieldTheSameContent() {
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.PAPER, SelectionKind.DISCOVERY, true)
                        .normalizedField())
                .isEqualTo(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.PAPER, SelectionKind.DISCOVERY, null)
                        .normalizedField());
        assertThat(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, false)
                        .normalizedField())
                .isEqualTo(RealDiscoveryAcceptancePolicy.forSelection(BotMarket.REAL, SelectionKind.DISCOVERY, null)
                        .normalizedField());
    }
}
