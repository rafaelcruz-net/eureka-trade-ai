package com.memetrade.administration.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.administration.domain.BetaGoalsCalculator.BotFact;
import com.memetrade.administration.domain.BetaGoalsCalculator.GuestLogin;
import com.memetrade.administration.domain.BetaGoalsCalculator.GuestRow;
import com.memetrade.administration.domain.BetaGoalsCalculator.Indicator;
import com.memetrade.administration.domain.BetaGoalsCalculator.Kind;
import com.memetrade.administration.domain.BetaGoalsCalculator.Market;
import com.memetrade.administration.domain.BetaGoalsCalculator.Report;
import com.memetrade.administration.domain.BetaGoalsCalculator.Status;
import com.memetrade.administration.domain.BetaGoalsCalculator.Traded;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Step 9 of 261201-bot-delete-discovery U5 (BR4.1 to BR4.6; NFR11.1; reliability-design.md RD-6): the pure calculation of
 * the goals of the beta with a fixed "now" (no clock is read) and fixed ids.
 */
class BetaGoalsCalculatorTest {

    private static final Instant START = Instant.parse("2026-12-10T12:00:00Z");
    private static final Instant NOW = START.plus(Duration.ofDays(3));

    private static UUID id(int n) {
        return UUID.fromString(String.format("%08d-0000-4000-8000-000000000000", n));
    }

    private static GuestLogin guest(int n, Instant firstLogin) {
        return new GuestLogin(id(n), firstLogin);
    }

    private static BotFact bot(int botN, int tenantN, Market market, Kind kind, Instant createdAt) {
        return new BotFact(id(1000 + botN), id(tenantN), market, kind, createdAt);
    }

    @Test
    void withoutAGuestEveryIndicatorHasNoData() {
        Report report = BetaGoalsCalculator.report(List.of(), List.of(), Map.of(), NOW);

        assertThat(report.window()).isEmpty();
        assertThat(report.guests()).isEmpty();
        assertThat(List.of(report.discoveryShare(), report.firstBotWithinFiveMinutes(), report.firstOrderWithin24h()))
                .extracting(Indicator::status)
                .containsOnly(Status.NO_DATA);
        assertThat(report.computedAt()).isEqualTo(NOW);
    }

    @Test
    void theWindowIsThirtyDaysFromTheFirstLoginOfTheFirstGuestAndLaterGuestsAreOut() {
        List<GuestLogin> logins = List.of(
                guest(2, START.plus(Duration.ofDays(1))), guest(1, START), guest(3, START.plus(Duration.ofDays(31))));

        Report report = BetaGoalsCalculator.report(logins, List.of(), Map.of(), NOW);

        assertThat(report.window()).hasValueSatisfying(window -> {
            assertThat(window.start()).isEqualTo(START);
            assertThat(window.end()).isEqualTo(START.plus(Duration.ofDays(30)));
        });
        assertThat(report.guests()).extracting(GuestRow::accountRef).containsExactly("00000001", "00000002");
        assertThat(report.firstBotWithinFiveMinutes().denominator()).isEqualTo(2);
    }

    @Test
    void aShareOfExactlyOneHalfInDiscoveryMeetsTheGoal() {
        List<BotFact> facts = List.of(
                bot(1, 1, Market.PAPER, Kind.DISCOVERY, START.plusSeconds(60)),
                bot(2, 1, Market.REAL, Kind.TOKENS, START.plusSeconds(120)),
                bot(3, 1, Market.PAPER, Kind.CUSTOM_RULES, START.plusSeconds(180)),
                bot(4, 1, Market.REAL, Kind.DISCOVERY, START.plusSeconds(240)));

        Indicator share = BetaGoalsCalculator.report(List.of(guest(1, START)), facts, Map.of(), NOW)
                .discoveryShare();

        assertThat(share.numerator()).isEqualTo(2);
        assertThat(share.denominator()).isEqualTo(4);
        assertThat(share.share()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("0.5000"));
        assertThat(share.share().orElseThrow().scale()).isEqualTo(4);
        assertThat(share.threshold())
                .hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("0.5"));
        assertThat(share.status()).isEqualTo(Status.MET);

        Indicator below = BetaGoalsCalculator.report(List.of(guest(1, START)), facts.subList(1, 4), Map.of(), NOW)
                .discoveryShare();
        assertThat(below.share()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("0.3333"));
        assertThat(below.status()).isEqualTo(Status.NOT_MET);
    }

    @Test
    void aGuestWithoutABotDoesNotMeetTheFiveMinutes() {
        List<GuestLogin> logins = List.of(guest(1, START), guest(2, START));
        List<BotFact> facts = List.of(bot(1, 1, Market.PAPER, Kind.DISCOVERY, START.plusSeconds(120)));

        Report report = BetaGoalsCalculator.report(logins, facts, Map.of(), NOW);

        Indicator five = report.firstBotWithinFiveMinutes();
        assertThat(five.numerator()).isEqualTo(1);
        assertThat(five.denominator()).isEqualTo(2);
        assertThat(five.status()).isEqualTo(Status.NO_THRESHOLD);
        assertThat(five.threshold()).isEmpty();
        GuestRow without = report.guests().get(1);
        assertThat(without.firstBotAt()).isEmpty();
        assertThat(without.minutesToFirstBot()).isEmpty();
        assertThat(without.firstDiscoveryBotTradedWithin24h()).isEqualTo(Traded.NOT_APPLICABLE);
    }

    /** BR4.3: whole minutes, truncated: 5 min 59 s is 5 and meets; 6 minutes does not. */
    @Test
    void fiveMinutesMeetAndSixDoNot() {
        List<GuestLogin> logins = List.of(guest(1, START), guest(2, START));
        List<BotFact> facts = List.of(
                bot(1, 1, Market.PAPER, Kind.DISCOVERY, START.plusSeconds(5 * 60 + 59)),
                bot(2, 2, Market.REAL, Kind.TOKENS, START.plusSeconds(6 * 60)));

        Report report = BetaGoalsCalculator.report(logins, facts, Map.of(), NOW);

        assertThat(report.guests())
                .extracting(row -> row.minutesToFirstBot().orElseThrow())
                .containsExactly(5L, 6L);
        assertThat(report.guests().get(1).firstBotSelectionKind()).contains(Kind.TOKENS);
        assertThat(report.firstBotWithinFiveMinutes().numerator()).isEqualTo(1);
    }

    /** BR4.4: YES within 24 hours, NO after them or without an order once they passed, PENDING inside them. */
    @Test
    void theFirstOrderIsYesNoOrPendingAroundTheTwentyFourHours() {
        Instant now = START.plus(Duration.ofHours(30));
        List<GuestLogin> logins = List.of(guest(1, START), guest(2, START), guest(3, START), guest(4, START));
        BotFact inTime = bot(1, 1, Market.PAPER, Kind.DISCOVERY, START);
        BotFact late = bot(2, 2, Market.PAPER, Kind.DISCOVERY, START);
        BotFact never = bot(3, 3, Market.PAPER, Kind.DISCOVERY, START);
        BotFact young = bot(4, 4, Market.PAPER, Kind.DISCOVERY, now.minus(Duration.ofHours(2)));
        Map<UUID, Instant> firstOrders = Map.of(
                inTime.botId(), START.plus(Duration.ofHours(24)),
                late.botId(), START.plus(Duration.ofHours(24)).plusSeconds(1));

        Report report = BetaGoalsCalculator.report(logins, List.of(inTime, late, never, young), firstOrders, now);

        assertThat(report.guests())
                .extracting(GuestRow::firstDiscoveryBotTradedWithin24h)
                .containsExactly(Traded.YES, Traded.NO, Traded.NO, Traded.PENDING);
        Indicator orders = report.firstOrderWithin24h();
        assertThat(orders.numerator()).isEqualTo(1);
        assertThat(orders.denominator()).isEqualTo(3);
        assertThat(orders.pending()).contains(1);
        assertThat(orders.status()).isEqualTo(Status.NO_THRESHOLD);
        assertThat(orders.share()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("0.3333"));
    }

    @Test
    void aRealBotIsOutOfTheTwentyFourHourIndicator() {
        BotFact real = bot(1, 1, Market.REAL, Kind.DISCOVERY, START);
        BotFact paperTokens = bot(2, 1, Market.PAPER, Kind.TOKENS, START.plusSeconds(1));

        Report report = BetaGoalsCalculator.report(
                List.of(guest(1, START)), List.of(real, paperTokens), Map.of(real.botId(), START), NOW);

        assertThat(report.firstOrderWithin24h().denominator()).isZero();
        assertThat(report.firstOrderWithin24h().pending()).contains(0);
        assertThat(report.firstOrderWithin24h().status()).isEqualTo(Status.NO_DATA);
        assertThat(report.guests().getFirst().firstDiscoveryBotTradedWithin24h())
                .isEqualTo(Traded.NOT_APPLICABLE);
        assertThat(BetaGoalsCalculator.paperDiscoveryBots(List.of(real, paperTokens)))
                .isEmpty();
    }

    /** NFR2: no part of the report adds a value of one mode to the other; there is no total and no amount. */
    @Test
    void noPartOfTheReportIsATotalOfTheTwoModes() {
        List<String> names = new ArrayList<>();
        for (Class<?> type : List.of(Report.class, Indicator.class, GuestRow.class)) {
            Arrays.stream(type.getRecordComponents())
                    .map(RecordComponent::getName)
                    .forEach(names::add);
        }

        assertThat(names)
                .noneMatch(name -> name.toLowerCase(java.util.Locale.ROOT).contains("total")
                        || name.toLowerCase(java.util.Locale.ROOT).contains("amount")
                        || name.toLowerCase(java.util.Locale.ROOT).contains("pnl")
                        || name.toLowerCase(java.util.Locale.ROOT).contains("wallet"));
        Report report = BetaGoalsCalculator.report(
                List.of(guest(1, START)),
                List.of(bot(1, 1, Market.PAPER, Kind.DISCOVERY, START), bot(2, 1, Market.REAL, Kind.DISCOVERY, START)),
                Map.of(),
                NOW);
        assertThat(report.guests().getFirst().accountRef()).hasSize(8);
        assertThat(report.window())
                .isEqualTo(Optional.of(new BetaGoalsCalculator.Window(START, START.plus(Duration.ofDays(30)))));
    }
}
