package com.memetrade.administration.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The goals of the beta (261201-bot-delete-discovery U5; BR4.1 to BR4.6; NFR11.1; performance-design.md PD-2,
 * reliability-design.md RD-6). A PURE function of three reads (the first logins of the guests, the creation facts of
 * their bots and the first executed PAPER order of each bot) and of "now", which comes from the injectable clock.
 *
 * <ul>
 *   <li>the window is 30 days from the first login of the first guest (BR4.1);
 *   <li>the share in discovery counts the bots created in the window, PAPER and REAL, whose kind at creation is
 *       DISCOVERY, against the goal of at least 0.5 (BR4.2);
 *   <li>the first bot within 5 minutes is per guest, in whole minutes truncated; a guest without a bot does not meet it
 *       (BR4.3);
 *   <li>the first order within 24 hours is per PAPER bot in discovery; REAL bots are out (BR4.4).
 * </ul>
 *
 * Only the share in discovery has a threshold in the requirements; the other two indicators are {@code NO_THRESHOLD}
 * until the founder fixes one. Shares are exact decimals with 4 places, {@code HALF_EVEN}. Nothing adds a value of PAPER
 * to one of REAL: the share counts bots, not money.
 */
public final class BetaGoalsCalculator {

    /** BR4.1. */
    public static final Duration WINDOW = Duration.ofDays(30);

    /** BR4.2: at least half of the bots created in discovery. */
    public static final BigDecimal DISCOVERY_THRESHOLD = new BigDecimal("0.5");

    /** BR4.3. */
    public static final long FIRST_BOT_MINUTES = 5;

    /** BR4.4. */
    public static final Duration FIRST_ORDER_DEADLINE = Duration.ofHours(24);

    /** BR4.5: the short identifier of an account, the first 8 characters of its tenant id. */
    public static final int ACCOUNT_REF_LENGTH = 8;

    private static final int SHARE_SCALE = 4;

    private BetaGoalsCalculator() {}

    public record GuestLogin(UUID tenantId, Instant firstLoginAt) {

        public GuestLogin {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(firstLoginAt, "firstLoginAt");
        }
    }

    public enum Market {
        PAPER,
        REAL
    }

    public enum Kind {
        DISCOVERY,
        CUSTOM_RULES,
        TOKENS
    }

    public record BotFact(UUID botId, UUID tenantId, Market market, Kind kind, Instant createdAt) {

        public BotFact {
            Objects.requireNonNull(botId, "botId");
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(market, "market");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(createdAt, "createdAt");
        }
    }

    public record Window(Instant start, Instant end) {}

    public enum Status {
        MET,
        NOT_MET,
        NO_DATA,
        NO_THRESHOLD
    }

    public enum Traded {
        YES,
        NO,
        PENDING,
        NOT_APPLICABLE
    }

    /**
     * @param share {@code numerator / denominator}, 4 places HALF_EVEN; empty with a zero denominator
     * @param threshold only for the share in discovery
     * @param pending only for the first order: bots younger than 24 hours without an order
     */
    public record Indicator(
            int numerator,
            int denominator,
            Optional<BigDecimal> share,
            Optional<BigDecimal> threshold,
            Status status,
            Optional<Integer> pending) {}

    public record GuestRow(
            String accountRef,
            Instant firstLoginAt,
            Optional<Instant> firstBotAt,
            Optional<Long> minutesToFirstBot,
            Optional<Kind> firstBotSelectionKind,
            Traded firstDiscoveryBotTradedWithin24h) {}

    public record Report(
            Optional<Window> window,
            Indicator discoveryShare,
            Indicator firstBotWithinFiveMinutes,
            Indicator firstOrderWithin24h,
            List<GuestRow> guests,
            Instant computedAt) {

        public Report {
            guests = List.copyOf(guests);
        }
    }

    /** BR4.1: from the earliest first login, 30 days; empty without a guest. */
    public static Optional<Window> window(List<GuestLogin> logins) {
        return logins.stream()
                .map(GuestLogin::firstLoginAt)
                .min(Comparator.naturalOrder())
                .map(start -> new Window(start, start.plus(WINDOW)));
    }

    /** The guests whose first login is inside the window, oldest first. */
    public static List<GuestLogin> guestsIn(List<GuestLogin> logins, Window window) {
        return logins.stream()
                .filter(login -> !login.firstLoginAt().isAfter(window.end()))
                .sorted(Comparator.comparing(GuestLogin::firstLoginAt).thenComparing(GuestLogin::tenantId))
                .toList();
    }

    /** BR4.4: the bots whose first order is read: PAPER and created in discovery. */
    public static List<UUID> paperDiscoveryBots(List<BotFact> facts) {
        return facts.stream()
                .filter(BetaGoalsCalculator::paperDiscovery)
                .map(BotFact::botId)
                .toList();
    }

    public static Report report(
            List<GuestLogin> logins, List<BotFact> facts, Map<UUID, Instant> firstOrders, Instant now) {
        Optional<Window> window = window(logins);
        if (window.isEmpty()) {
            Indicator none = new Indicator(0, 0, Optional.empty(), Optional.empty(), Status.NO_DATA, Optional.empty());
            Indicator share = new Indicator(
                    0, 0, Optional.empty(), Optional.of(DISCOVERY_THRESHOLD), Status.NO_DATA, Optional.empty());
            Indicator orders = new Indicator(0, 0, Optional.empty(), Optional.empty(), Status.NO_DATA, Optional.of(0));
            return new Report(Optional.empty(), share, none, orders, List.of(), now);
        }
        List<GuestLogin> guests = guestsIn(logins, window.get());
        Set<UUID> tenants = guests.stream().map(GuestLogin::tenantId).collect(Collectors.toSet());
        List<BotFact> inWindow = facts.stream()
                .filter(fact -> tenants.contains(fact.tenantId()))
                .filter(fact -> !fact.createdAt().isBefore(window.get().start())
                        && !fact.createdAt().isAfter(window.get().end()))
                .sorted(Comparator.comparing(BotFact::createdAt).thenComparing(BotFact::botId))
                .toList();
        List<GuestRow> rows = new ArrayList<>();
        int metFirstBot = 0;
        for (GuestLogin guest : guests) {
            GuestRow row = row(guest, inWindow, firstOrders, now);
            rows.add(row);
            if (row.minutesToFirstBot()
                    .filter(minutes -> minutes <= FIRST_BOT_MINUTES)
                    .isPresent()) {
                metFirstBot++;
            }
        }
        return new Report(
                window,
                discoveryShare(inWindow),
                new Indicator(
                        metFirstBot,
                        guests.size(),
                        share(metFirstBot, guests.size()),
                        Optional.empty(),
                        guests.isEmpty() ? Status.NO_DATA : Status.NO_THRESHOLD,
                        Optional.empty()),
                firstOrders(inWindow, firstOrders, now),
                rows,
                now);
    }

    /** BR4.2. */
    private static Indicator discoveryShare(List<BotFact> facts) {
        int denominator = facts.size();
        int numerator = (int)
                facts.stream().filter(fact -> fact.kind() == Kind.DISCOVERY).count();
        Optional<BigDecimal> share = share(numerator, denominator);
        Status status = share.map(value -> value.compareTo(DISCOVERY_THRESHOLD) >= 0 ? Status.MET : Status.NOT_MET)
                .orElse(Status.NO_DATA);
        return new Indicator(numerator, denominator, share, Optional.of(DISCOVERY_THRESHOLD), status, Optional.empty());
    }

    /** BR4.4: YES over YES + NO; the bots still inside their 24 hours are pending. */
    private static Indicator firstOrders(List<BotFact> facts, Map<UUID, Instant> firstOrders, Instant now) {
        int yes = 0;
        int no = 0;
        int pending = 0;
        List<BotFact> bots =
                facts.stream().filter(BetaGoalsCalculator::paperDiscovery).toList();
        for (BotFact bot : bots) {
            switch (traded(bot, firstOrders, now)) {
                case YES -> yes++;
                case NO -> no++;
                case PENDING -> pending++;
                case NOT_APPLICABLE -> throw new IllegalStateException("A PAPER bot in discovery always applies");
            }
        }
        return new Indicator(
                yes,
                yes + no,
                share(yes, yes + no),
                Optional.empty(),
                bots.isEmpty() ? Status.NO_DATA : Status.NO_THRESHOLD,
                Optional.of(pending));
    }

    private static Traded traded(BotFact bot, Map<UUID, Instant> firstOrders, Instant now) {
        Instant deadline = bot.createdAt().plus(FIRST_ORDER_DEADLINE);
        Instant first = firstOrders.get(bot.botId());
        if (first != null && !first.isAfter(deadline)) {
            return Traded.YES;
        }
        if (first != null || !now.isBefore(deadline)) {
            return Traded.NO;
        }
        return Traded.PENDING;
    }

    /** BR4.3 to BR4.5: one row per guest, by its short identifier only. */
    private static GuestRow row(GuestLogin guest, List<BotFact> facts, Map<UUID, Instant> firstOrders, Instant now) {
        List<BotFact> own = facts.stream()
                .filter(fact -> fact.tenantId().equals(guest.tenantId()))
                .toList();
        Optional<BotFact> firstBot = own.stream().findFirst();
        Optional<Long> minutes = firstBot.map(bot -> Math.max(
                0L, Duration.between(guest.firstLoginAt(), bot.createdAt()).toMinutes()));
        Traded traded = own.stream()
                .filter(BetaGoalsCalculator::paperDiscovery)
                .findFirst()
                .map(bot -> traded(bot, firstOrders, now))
                .orElse(Traded.NOT_APPLICABLE);
        return new GuestRow(
                guest.tenantId().toString().substring(0, ACCOUNT_REF_LENGTH),
                guest.firstLoginAt(),
                firstBot.map(BotFact::createdAt),
                minutes,
                firstBot.map(BotFact::kind),
                traded);
    }

    private static boolean paperDiscovery(BotFact fact) {
        return fact.market() == Market.PAPER && fact.kind() == Kind.DISCOVERY;
    }

    private static Optional<BigDecimal> share(int numerator, int denominator) {
        if (denominator == 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), SHARE_SCALE, RoundingMode.HALF_EVEN));
    }
}
