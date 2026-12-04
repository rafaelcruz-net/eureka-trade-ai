package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.Bot;
import com.memetrade.decision.api.CycleSelectionHistory;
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
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 9 of 261201-bot-delete-discovery U3, written BEFORE the code (US4.2; BR2.1, BR2.2, BR2.4, BR2.6;
 * reliability-design.md RD-1; NFR4.11): the read before the cycle of a REAL bot in discovery against the real
 * database, each step failing on its own (the filter, the block list, the candidates) and the filter with the list. Each
 * failure is recorded with its state, no candidate reaches a buy and the open position is still evaluated for its exit;
 * with the list read, a blocked candidate leaves and is counted in the record.
 *
 * <p>With the default configuration (REAL off) the cycle of a REAL bot skips before its decision (BR2.9), so the read,
 * the selection of the decision and the record of the cycle are driven here as the cycle drives them; the buy through
 * the barrier is proved by {@code RealDiscoveryBuyThroughBarrierIT} and by the spec of Step 19.
 */
class RealDiscoverySelectionFailuresIT extends AbstractU5WorkerIT {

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

    @Autowired
    private CycleSelectionHistory history;

    @Test
    void aFailedFilterIsFilterUnavailableWithOnlyTheExits() {
        Scenario scenario = scenario();
        DefaultFilterQuery failing = () -> {
            throw new IllegalStateException("filter down");
        };

        SelectionResult result = cycle(scenario, readerWith(failing, gate));

        assertOnlyExits(scenario, result, SelectionStatus.FILTER_UNAVAILABLE);
        assertThat(row(scenario).get("outcome")).isEqualTo("FILTER_UNAVAILABLE");
        assertThat(listing.selects()).isZero();
    }

    @Test
    void aFailedBlockListIsBlocklistUnavailableWithOnlyTheExits() {
        Scenario scenario = scenario();

        SelectionResult result = cycle(scenario, readerWith(filters, failingList()));

        assertOnlyExits(scenario, result, SelectionStatus.BLOCKLIST_UNAVAILABLE);
        assertThat(row(scenario).get("outcome")).isEqualTo("LISTING_UNAVAILABLE");
        assertThat(row(scenario).get("unavailable_detail")).isEqualTo("BLOCKLIST");
        assertThat(history.lastCycle(scenario.bot().botId(), scenario.person().tenantId())
                        .orElseThrow()
                        .outcome())
                .isEqualTo(SelectionStatus.BLOCKLIST_UNAVAILABLE);
        assertThat(listing.selects())
                .as("the candidates are never read without the list")
                .isZero();
    }

    @Test
    void failedCandidatesAreListingUnavailableWithOnlyTheExits() {
        Scenario scenario = scenario();
        listing.beforeSelect(() -> {
            throw new IllegalStateException("listing down");
        });

        SelectionResult result = cycle(scenario, reader);

        assertOnlyExits(scenario, result, SelectionStatus.LISTING_UNAVAILABLE);
        assertThat(row(scenario).get("unavailable_detail")).isNull();
    }

    @Test
    void theFilterAndTheListFailingTogetherIsFilterUnavailable() {
        Scenario scenario = scenario();
        DefaultFilterQuery failing = () -> {
            throw new IllegalStateException("filter down");
        };

        SelectionResult result = cycle(scenario, readerWith(failing, failingList()));

        assertOnlyExits(scenario, result, SelectionStatus.FILTER_UNAVAILABLE);
    }

    /** BR2.2, BR2.6: with the list read, a blocked candidate never reaches the selection and is counted in the record. */
    @Test
    void aBlockedCandidateLeavesAndIsCountedInTheRecord() {
        Scenario scenario = scenario();
        TokenId blocked = newToken();
        gate.blockToken(blocked.chain(), blocked.mint(), "teste da U3", UUID.randomUUID());
        TokenId free = newToken();
        listing.tokens(List.of(
                DiscoveryFixtures.passing(blocked, "990000", clock.instant()),
                DiscoveryFixtures.passing(free, "900000", clock.instant())));

        SelectionResult result = cycle(scenario, reader);

        assertThat(result.status()).isEqualTo(SelectionStatus.READ);
        assertThat(result.selected())
                .extracting(SelectionResult.SelectedToken::token)
                .containsExactly(free);
        assertThat(((Number) row(scenario).get("blocked_removed")).intValue()).isEqualTo(1);
    }

    private record Scenario(Principal person, Bot bot, TokenId held) {}

    private Scenario scenario() {
        Principal person = newPerson();
        UUID botId = RealDiscoveryRows.activeRealDiscoveryBot(jdbc, person);
        clock.set(Instant.parse("2026-10-28T12:06:00Z"));
        return new Scenario(person, fixtures.bot(person, botId), newToken());
    }

    /** The read before the cycle, the selection of the decision and the record, as the cycle runs them. */
    private SelectionResult cycle(Scenario scenario, DiscoverySelectionReader using) {
        SelectionSnapshot snapshot = cycleAuth.as(scenario.person(), () -> using.read(scenario.bot()));
        SelectionResult result = DiscoverySelection.select(
                CycleRunner.selectionInput(scenario.bot(), snapshot, List.of(scenario.held())));
        Optional<SelectionSnapshot.Read> read = Optional.of(snapshot)
                .filter(SelectionSnapshot.Read.class::isInstance)
                .map(SelectionSnapshot.Read.class::cast);
        new TransactionTemplate(manager)
                .executeWithoutResult(status -> history.record(new CycleSelectionHistory.NewRecord(
                        scenario.bot().botId(),
                        scenario.person().tenantId(),
                        "REAL",
                        clock.instant(),
                        scenario.bot().selection().kind(),
                        read.flatMap(SelectionSnapshot.Read::filterVersion),
                        read.flatMap(SelectionSnapshot.Read::riskScoreMax),
                        result,
                        read.map(SelectionSnapshot.Read::blockedRemoved).orElse(0))));
        return result;
    }

    private void assertOnlyExits(Scenario scenario, SelectionResult result, SelectionStatus status) {
        assertThat(result.status()).isEqualTo(status);
        assertThat(result.selected()).as("no candidate for a buy").isEmpty();
        assertThat(result.exitOnly())
                .as("the open position is evaluated for its exit")
                .containsExactly(scenario.held());
    }

    private Map<String, Object> row(Scenario scenario) {
        return jdbc.sql("select outcome, unavailable_detail, blocked_removed from cycle_selection_record"
                        + " where bot_id = :b order by cycle_at desc limit 1")
                .param("b", scenario.bot().botId())
                .query()
                .singleRow();
    }

    private DiscoverySelectionReader readerWith(DefaultFilterQuery filter, RealRiskGate list) {
        return new DiscoverySelectionReader(
                bots, filter, marketReader, list, jdbcClient(), clock, manager, Duration.ofSeconds(1));
    }

    private JdbcClient jdbcClient() {
        return jdbc;
    }

    /** The real barrier whose block list fails; every other method goes to the real one. */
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
