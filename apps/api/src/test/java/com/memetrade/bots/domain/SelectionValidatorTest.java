package com.memetrade.bots.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.BotConfigValidator.RawRule;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.bots.domain.BotConfigValidator.RawToken;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.shared.error.ErrorCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Step 7 of 261201-bot-delete-discovery U1, written BEFORE the code from the business rules (US1.1, US1.4; BR1.2, BR1.3,
 * BR4.1, BR4.4): which selections a new write accepts, in the PAPER and in the REAL, and the code of a refusal.
 */
class SelectionValidatorTest {

    private static final String MINT_A = "DiscA111111111111111111111111111111111111";
    private static final String MINT_B = "DiscB111111111111111111111111111111111111";

    private final SelectionValidator validator = new SelectionValidator();

    /** BR1.2: an empty DISCOVERY is accepted in the PAPER. */
    @Test
    void anEmptyDiscoveryIsAcceptedInThePaper() {
        assertThat(validator.validate(discovery(List.of(), List.of()), BotMarket.PAPER))
                .isEmpty();
    }

    /**
     * 261201-bot-delete-discovery U3 (BR1.7): the refusal of the U1 is gone; an empty DISCOVERY is valid in the REAL
     * too (the acceptance is asked at the validation, the edit and the activation), and keeps its malformed refusals.
     */
    @Test
    void anEmptyDiscoveryIsAcceptedInTheRealSinceTheU3() {
        assertThat(validator.validate(discovery(List.of(), List.of()), BotMarket.REAL))
                .isEmpty();
        assertThat(validator.validate(discovery(List.of(token(MINT_A)), List.of()), BotMarket.REAL))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.tokens");
    }

    /** BR1.2: DISCOVERY never carries tokens nor rules. */
    @Test
    void aDiscoveryWithTokensOrRulesIsRefused() {
        assertThat(validator.validate(discovery(List.of(token(MINT_A)), List.of()), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.tokens");
        assertThat(validator.validate(discovery(List.of(), List.of(rule("LIQUIDITY", "GTE", "1"))), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.rules");
    }

    /** BR4.1: CUSTOM_RULES needs 1 to 5 rules. */
    @Test
    void customRulesNeedOneToFiveRules() {
        assertThat(validator.validate(custom(List.of()), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.rules");
        List<RawRule> six = new ArrayList<>();
        for (String field : List.of("LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE")) {
            six.add(rule(field, "GTE", "1"));
        }
        assertThat(validator.validate(custom(six), BotMarket.PAPER)).isEmpty();
        six.add(rule("LIQUIDITY", "LTE", "9"));
        assertThat(validator.validate(custom(six), BotMarket.PAPER))
                .extracting(Violation::field)
                .contains("tokenSelection.rules");
    }

    /** BR4.1: one rule per field and no negative value in a new write. */
    @Test
    void customRulesRefuseARepeatedFieldAndANegativeValue() {
        List<Violation> repeated = validator.validate(
                custom(List.of(rule("LIQUIDITY", "GTE", "1"), rule("LIQUIDITY", "LTE", "9"))), BotMarket.PAPER);
        assertThat(repeated).extracting(Violation::field).containsExactly("tokenSelection.rules[1].field");

        List<Violation> negative = validator.validate(custom(List.of(rule("HOLDERS", "GTE", "-1"))), BotMarket.PAPER);
        assertThat(negative).extracting(Violation::field).containsExactly("tokenSelection.rules[0].value");
        assertThat(negative).allMatch(v -> v.code() == Violation.Code.SELECTION_INVALID);
    }

    /** BR4.1: CUSTOM_RULES has no mints; BR1.3 lets a REAL bot keep its own rules. */
    @Test
    void customRulesHaveNoMintsAndAreAcceptedInTheReal() {
        RawSelection withMint =
                new RawSelection("CUSTOM_RULES", List.of(token(MINT_A)), List.of(rule("LIQUIDITY", "GTE", "1")));
        assertThat(validator.validate(withMint, BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.tokens");
        assertThat(validator.validate(custom(List.of(rule("LIQUIDITY", "GTE", "1"))), BotMarket.REAL))
                .isEmpty();
    }

    /** TOKENS: 1 to 10 mints, never repeated. */
    @Test
    void tokensRefuseMoreThanTenOrARepeatedMint() {
        List<RawToken> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add(token("Disc" + (char) ('A' + i) + "211111111111111111111111111111111111"));
        }
        assertThat(validator.validate(tokens(eleven), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.tokens");
        assertThat(validator.validate(tokens(List.of(token(MINT_A), token(MINT_A))), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.tokens[1]");
        assertThat(validator.validate(tokens(List.of(token(MINT_A), token(MINT_B))), BotMarket.REAL))
                .isEmpty();
    }

    /** An unknown kind is refused on its field. */
    @Test
    void anUnknownKindIsRefused() {
        assertThat(validator.validate(new RawSelection("EVERYTHING", List.of(), List.of()), BotMarket.PAPER))
                .extracting(Violation::field)
                .containsExactly("tokenSelection.kind");
    }

    /** BR4.4: a bot of before the U1 with a repeated field is still read, with its kind derived and no rule lost. */
    @Test
    void anExistingBotWithARepeatedRuleIsStillRead() {
        List<SelectionRule> repeated = List.of(
                new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, BigDecimal.ONE),
                new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.LTE, BigDecimal.TEN));

        TokenSelection read = new TokenSelection(List.of(), repeated);

        assertThat(read.kind()).isEqualTo(SelectionKind.CUSTOM_RULES);
        assertThat(read.rules()).hasSize(2);
        assertThat(new TokenSelection(List.of(new TokenId("solana", MINT_A)), repeated).kind())
                .isEqualTo(SelectionKind.TOKENS);
        assertThat(TokenSelection.empty().kind()).isEqualTo(SelectionKind.DISCOVERY);
    }

    /** The refusal of a selection is 422 BOT_SELECTION_INVALID with the field in errors[]. */
    @Test
    void aSelectionRefusalIsBotSelectionInvalid() {
        List<Violation> violations = validator.validate(discovery(List.of(token(MINT_A)), List.of()), BotMarket.REAL);

        assertThat(SelectionValidator.errorCode(violations)).contains(ErrorCode.BOT_SELECTION_INVALID);
        assertThat(ErrorCode.BOT_SELECTION_INVALID.status()).isEqualTo(422);
        assertThat(SelectionValidator.errorCode(List.of(new Violation("name", Violation.Code.VALIDATION_FAILED, "x"))))
                .isEmpty();
    }

    private static RawSelection discovery(List<RawToken> tokens, List<RawRule> rules) {
        return new RawSelection("DISCOVERY", tokens, rules);
    }

    private static RawSelection custom(List<RawRule> rules) {
        return new RawSelection("CUSTOM_RULES", List.of(), rules);
    }

    private static RawSelection tokens(List<RawToken> tokens) {
        return new RawSelection("TOKENS", tokens, List.of());
    }

    private static RawToken token(String mint) {
        return new RawToken("solana", mint);
    }

    private static RawRule rule(String field, String operator, String value) {
        return new RawRule(field, operator, value);
    }
}
