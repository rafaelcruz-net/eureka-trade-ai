package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.Bot;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.DiscoverySelection;
import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Step 9 of 261201-bot-delete-discovery U3, written BEFORE the code (BR2.3, BR2.4; reliability-design.md RD-2;
 * NFR4.12): a position open in a blocked token is still evaluated for its exit, never bought again: with the list read
 * (the token leaves the candidates but stays EXIT_ONLY) and with the list failing (only the exits, the position among
 * them). The sell of a blocked token through the barrier is the rule of 261113-trading-real-bot (BR2.2), unchanged.
 */
class RealDiscoveryBlockedExitIT extends AbstractU5WorkerIT {

    @Autowired
    private DiscoverySelectionReader reader;

    @Autowired
    private DefaultFilterQuery filters;

    @Autowired
    private CycleMarketReader marketReader;

    @Autowired
    private RealRiskGate gate;

    @Autowired
    private PlatformTransactionManager manager;

    @Test
    void aPositionInABlockedTokenIsEvaluatedForItsExitWithTheListRead() {
        Principal person = newPerson();
        Bot bot = fixtures.bot(person, RealDiscoveryRows.activeRealDiscoveryBot(jdbc, person));
        clock.set(Instant.parse("2026-10-28T12:06:00Z"));
        TokenId held = newToken();
        gate.blockToken(held.chain(), held.mint(), "teste da U3", UUID.randomUUID());
        listing.tokens(List.of(DiscoveryFixtures.passing(held, "990000", clock.instant())));

        SelectionSnapshot snapshot = cycleAuth.as(person, () -> reader.read(bot));
        SelectionResult result = DiscoverySelection.select(CycleRunner.selectionInput(bot, snapshot, List.of(held)));

        assertThat(result.status()).isEqualTo(SelectionStatus.READ);
        assertThat(result.selected()).isEmpty();
        assertThat(result.marks()).containsEntry(held, SelectionResult.Mark.EXIT_ONLY);
    }

    @Test
    void aPositionInABlockedTokenIsEvaluatedForItsExitWithTheListFailing() {
        Principal person = newPerson();
        Bot bot = fixtures.bot(person, RealDiscoveryRows.activeRealDiscoveryBot(jdbc, person));
        clock.set(Instant.parse("2026-10-28T12:06:00Z"));
        TokenId held = newToken();
        gate.blockToken(held.chain(), held.mint(), "teste da U3", UUID.randomUUID());
        DiscoverySelectionReader failing = new DiscoverySelectionReader(
                bots, filters, marketReader, failingList(), jdbc, clock, manager, Duration.ofSeconds(1));

        SelectionSnapshot snapshot = cycleAuth.as(person, () -> failing.read(bot));
        SelectionResult result = DiscoverySelection.select(CycleRunner.selectionInput(bot, snapshot, List.of(held)));

        assertThat(result.status()).isEqualTo(SelectionStatus.BLOCKLIST_UNAVAILABLE);
        assertThat(result.selected()).isEmpty();
        assertThat(result.exitOnly()).containsExactly(held);
    }

    private RealRiskGate failingList() {
        return (RealRiskGate) Proxy.newProxyInstance(
                RealRiskGate.class.getClassLoader(), new Class<?>[] {RealRiskGate.class}, (proxy, method, args) -> {
                    if (method.getName().equals("blockedSolanaMints")) {
                        throw new IllegalStateException("block list down");
                    }
                    try {
                        return method.invoke(gate, args);
                    } catch (InvocationTargetException failure) {
                        throw failure.getCause();
                    }
                });
    }
}
