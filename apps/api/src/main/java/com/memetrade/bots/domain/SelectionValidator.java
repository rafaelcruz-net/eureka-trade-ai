package com.memetrade.bots.domain;

import com.memetrade.bots.domain.BotConfigValidator.RawRule;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.bots.domain.BotConfigValidator.RawToken;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.shared.error.ErrorCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The validation of every NEW write of a token selection (261201-bot-delete-discovery U1; BR1.2, BR1.3, BR4.1;
 * security-design.md SD-3): the {@code PUT /draft} step 1, the {@code PUT /selection} and the validation of the draft.
 * A refusal names its field with a short pt-BR message and the code {@link Violation.Code#SELECTION_INVALID}
 * ({@code 422 BOT_SELECTION_INVALID}); the values received never go to a log.
 *
 * <p>A request without a kind (the clients of before the U1) has it derived from what it carries; an empty one keeps
 * the refusal of before the U1 ({@code VALIDATION_FAILED}). Bots already stored with a repeated rule are read as they
 * are ({@link TokenSelection}); only a new write is held to one rule per field.
 */
public final class SelectionValidator {

    private static final Pattern DECIMAL = Pattern.compile("^-?\\d+(\\.\\d+)?$");
    private static final Pattern BASE58 =
            Pattern.compile("^[123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz]{32,44}$");

    /** The code of the API for a list of violations of a selection, empty when none is a selection violation. */
    public static Optional<ErrorCode> errorCode(List<Violation> violations) {
        return violations.stream().anyMatch(v -> v.code() == Violation.Code.SELECTION_INVALID)
                ? Optional.of(ErrorCode.BOT_SELECTION_INVALID)
                : Optional.empty();
    }

    public List<Violation> validate(RawSelection raw, BotMarket market) {
        List<RawToken> tokens = raw == null || raw.tokens() == null ? List.of() : raw.tokens();
        List<RawRule> rules = raw == null || raw.rules() == null ? List.of() : raw.rules();
        String stated = raw == null ? null : raw.kind();
        if (stated == null && tokens.isEmpty() && rules.isEmpty()) {
            return List.of(new Violation(
                    "tokenSelection",
                    Violation.Code.VALIDATION_FAILED,
                    "Escolha pelo menos um token ou uma regra de seleção."));
        }
        Optional<SelectionKind> kind = stated == null ? Optional.of(derive(tokens, rules)) : kindOf(stated);
        if (kind.isEmpty()) {
            return List.of(
                    invalid("tokenSelection.kind", "Escolha descoberta automática, filtros próprios ou tokens."));
        }
        List<Violation> violations = new ArrayList<>();
        switch (kind.get()) {
            case DISCOVERY -> discovery(tokens, rules, market, violations);
            case CUSTOM_RULES -> customRules(tokens, rules, violations);
            case TOKENS -> tokens(tokens, rules, violations);
        }
        return violations;
    }

    /** BR1.2, BR1.3: no tokens nor rules; refused in the REAL until the U3. */
    private static void discovery(List<RawToken> tokens, List<RawRule> rules, BotMarket market, List<Violation> out) {
        if (market == BotMarket.REAL) {
            out.add(invalid("tokenSelection.kind", "A descoberta automática ainda não está disponível no modo real."));
            return;
        }
        if (!tokens.isEmpty()) {
            out.add(invalid("tokenSelection.tokens", "A descoberta automática não usa tokens escolhidos."));
        }
        if (!rules.isEmpty()) {
            out.add(invalid("tokenSelection.rules", "A descoberta automática usa o filtro padrão."));
        }
    }

    /** BR4.1: 1 to 5 rules, one per field, no mints. */
    private static void customRules(List<RawToken> tokens, List<RawRule> rules, List<Violation> out) {
        if (!tokens.isEmpty()) {
            out.add(invalid("tokenSelection.tokens", "Filtros próprios não usam tokens escolhidos."));
        }
        if (rules.isEmpty() || rules.size() > TokenSelection.MAX_RULES) {
            out.add(invalid("tokenSelection.rules", "Use de 1 a 5 regras."));
            return;
        }
        checkRules(rules, out);
    }

    /** At least one and at most 10 mints without repetition; rules as the complement, checked like the own ones. */
    private static void tokens(List<RawToken> tokens, List<RawRule> rules, List<Violation> out) {
        if (tokens.isEmpty() || tokens.size() > TokenSelection.MAX_TOKENS) {
            out.add(invalid("tokenSelection.tokens", "Escolha de 1 a 10 tokens."));
        } else {
            checkTokens(tokens, out);
        }
        if (rules.size() > TokenSelection.MAX_RULES) {
            out.add(invalid("tokenSelection.rules", "Use no máximo 5 regras."));
        } else {
            checkRules(rules, out);
        }
    }

    private static void checkTokens(List<RawToken> tokens, List<Violation> out) {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < tokens.size(); i++) {
            RawToken token = tokens.get(i);
            String field = "tokenSelection.tokens[" + i + "]";
            if (token == null || !"solana".equals(token.chain())) {
                out.add(invalid(field + ".chain", "Só a rede solana está disponível."));
            } else if (token.mint() == null || !BASE58.matcher(token.mint()).matches()) {
                out.add(invalid(field + ".mint", "Endereço do token inválido."));
            } else if (!seen.add(token.chain() + ":" + token.mint())) {
                out.add(invalid(field, "Token repetido na lista."));
            }
        }
    }

    private static void checkRules(List<RawRule> rules, List<Violation> out) {
        Set<String> fields = new HashSet<>();
        for (int i = 0; i < rules.size(); i++) {
            RawRule rule = rules.get(i);
            String field = "tokenSelection.rules[" + i + "]";
            if (rule == null || !isEnum(SelectionRule.Field.class, rule.field())) {
                out.add(invalid(field + ".field", "Campo de filtro inválido."));
            } else if (!fields.add(rule.field())) {
                out.add(invalid(field + ".field", "Use no máximo uma regra por campo."));
            } else if (!isEnum(SelectionRule.Operator.class, rule.operator())) {
                out.add(invalid(field + ".operator", "Use maior ou igual (GTE) ou menor ou igual (LTE)."));
            } else if (rule.value() == null
                    || !DECIMAL.matcher(rule.value().trim()).matches()
                    || new BigDecimal(rule.value().trim()).signum() < 0) {
                out.add(invalid(field + ".value", "Informe um número decimal não negativo."));
            }
        }
    }

    private static SelectionKind derive(List<RawToken> tokens, List<RawRule> rules) {
        if (!tokens.isEmpty()) {
            return SelectionKind.TOKENS;
        }
        return rules.isEmpty() ? SelectionKind.DISCOVERY : SelectionKind.CUSTOM_RULES;
    }

    private static Optional<SelectionKind> kindOf(String value) {
        return isEnum(SelectionKind.class, value) ? Optional.of(SelectionKind.valueOf(value)) : Optional.empty();
    }

    private static <E extends Enum<E>> boolean isEnum(Class<E> type, String value) {
        if (value == null) {
            return false;
        }
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(value)) {
                return true;
            }
        }
        return false;
    }

    private static Violation invalid(String field, String message) {
        return new Violation(field, Violation.Code.SELECTION_INVALID, message);
    }
}
