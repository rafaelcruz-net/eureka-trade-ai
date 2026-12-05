package com.memetrade.administration.application;

import com.memetrade.administration.domain.BetaGoalsCalculator;
import com.memetrade.administration.domain.BetaGoalsCalculator.BotFact;
import com.memetrade.administration.domain.BetaGoalsCalculator.GuestLogin;
import com.memetrade.administration.domain.BetaGoalsCalculator.Kind;
import com.memetrade.administration.domain.BetaGoalsCalculator.Market;
import com.memetrade.administration.domain.BetaGoalsCalculator.Report;
import com.memetrade.administration.domain.BetaGoalsCalculator.Window;
import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.identity.api.FirstLogin;
import com.memetrade.ledger.api.PaperFirstOrder;
import com.memetrade.shared.config.ProcessRole;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The goals of the beta for the administrator (261201-bot-delete-discovery U5; F6; BR4.1 to BR4.6; performance-design.md
 * PD-2): at most THREE reads, whatever the number of guests (NFR4.6): the first logins of the guests
 * ({@link FirstLogin}), the creation facts of the bots of the guests of the window ({@link DiscoveryUsage}) and the first
 * executed order of their PAPER bots in discovery ({@link PaperFirstOrder}, the only type of the ledger the
 * administration may use). The calculation is the pure {@link BetaGoalsCalculator}; "now" is the injectable clock.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class BetaGoalsQuery {

    private final FirstLogin firstLogin;
    private final DiscoveryUsage usage;
    private final PaperFirstOrder firstOrders;
    private final Clock clock;

    public BetaGoalsQuery(FirstLogin firstLogin, DiscoveryUsage usage, PaperFirstOrder firstOrders, Clock clock) {
        this.firstLogin = firstLogin;
        this.usage = usage;
        this.firstOrders = firstOrders;
        this.clock = clock;
    }

    public Report report() {
        Instant now = clock.instant();
        List<GuestLogin> logins = firstLogin.guestFirstLogins().stream()
                .map(login -> new GuestLogin(login.tenantId(), login.firstLoginAt()))
                .toList();
        Optional<Window> window = BetaGoalsCalculator.window(logins);
        if (window.isEmpty()) {
            return BetaGoalsCalculator.report(List.of(), List.of(), Map.of(), now);
        }
        List<GuestLogin> guests = BetaGoalsCalculator.guestsIn(logins, window.get());
        List<BotFact> facts = usage
                .creationFacts(
                        guests.stream().map(GuestLogin::tenantId).toList(),
                        window.get().start(),
                        window.get().end())
                .stream()
                .map(fact -> new BotFact(
                        fact.botId(),
                        fact.tenantId(),
                        Market.valueOf(fact.market().name()),
                        Kind.valueOf(fact.selectionKind().name()),
                        fact.createdAt()))
                .toList();
        List<UUID> paperDiscovery = BetaGoalsCalculator.paperDiscoveryBots(facts);
        Map<UUID, Instant> first = firstOrders.firstOrderAt(paperDiscovery);
        return BetaGoalsCalculator.report(guests, facts, first, now);
    }
}
