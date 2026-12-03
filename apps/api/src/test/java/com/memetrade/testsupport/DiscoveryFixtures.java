package com.memetrade.testsupport;

import com.memetrade.bots.application.DraftInput;
import com.memetrade.bots.domain.BotConfigValidator.RawRule;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery.ListedRisk;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketListingQuery.Position;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.SourceRef;
import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Bots and scanner candidates of the discovery tests (261201-bot-delete-discovery U1): a PAPER bot in DISCOVERY created
 * through the real commands, and candidates that pass the default filter v1 with every field KNOWN and fresh. Synthetic
 * mints only.
 */
public final class DiscoveryFixtures {

    private static final SourceRef SOURCE = new SourceRef("simulated", "Simulada", true);

    private DiscoveryFixtures() {}

    /** The step 1 of the wizard with the parameters of the U5 tests and the given selection. */
    public static DraftInput step1(RawSelection selection) {
        return new DraftInput(1, U5Bots.step1(null).parameters(), selection, null, null);
    }

    public static RawSelection discovery() {
        return new RawSelection("DISCOVERY", List.of(), List.of());
    }

    public static RawSelection customRules(RawRule... rules) {
        return new RawSelection("CUSTOM_RULES", List.of(), List.of(rules));
    }

    /** A VALIDATED PAPER bot with {@code selection}. */
    public static UUID validated(
            U5Bots fixtures,
            com.memetrade.bots.application.BotCommandService commands,
            Principal person,
            RawSelection selection) {
        UUID botId = fixtures.draft(person);
        fixtures.as(person, () -> commands.saveDraft(person, botId, step1(selection), U5Bots.key()));
        fixtures.as(
                person,
                () -> commands.saveDraft(
                        person, botId, U5Bots.step2(U5Bots.wideLimits(), "1000.000000"), U5Bots.key()));
        fixtures.as(
                person,
                () -> commands.saveDraft(person, botId, new DraftInput(3, null, null, null, null), U5Bots.key()));
        return botId;
    }

    /** An ACTIVE, funded PAPER bot with {@code selection}. */
    public static UUID active(
            U5Bots fixtures,
            com.memetrade.bots.application.BotCommandService commands,
            Principal person,
            RawSelection selection) {
        UUID botId = validated(fixtures, commands, person, selection);
        fixtures.as(person, () -> commands.start(person, botId, U5Bots.key()));
        return botId;
    }

    /** A candidate passing the default filter v1 at {@code at}, with {@code liquidity}. */
    public static ListedToken passing(TokenId token, String liquidity, Instant at) {
        Map<MarketField, ResolvedField> fields = new EnumMap<>(MarketField.class);
        fields.put(MarketField.LIQUIDITY, known(liquidity, at));
        fields.put(MarketField.VOLUME_24H, known("900000", at));
        fields.put(MarketField.HOLDERS, known("900", at));
        fields.put(
                MarketField.CREATED_AT,
                known(String.valueOf(at.minusSeconds(86_400).getEpochSecond()), at));
        fields.put(MarketField.PRICE, known("1.02", at));
        return new ListedToken(
                token,
                "DSC",
                "Discovery",
                fields,
                new ListedRisk(
                        Optional.of("AVAILABLE"),
                        Optional.of(10),
                        Optional.of("LOW"),
                        Optional.empty(),
                        Optional.of(1)),
                new Position(Optional.of(new BigDecimal(liquidity)), token.mint(), token.chain()));
    }

    private static ResolvedField known(String value, Instant at) {
        return ResolvedField.of(new MarketValue.Known(new BigDecimal(value), SOURCE, at, false));
    }
}
