package com.memetrade.decision.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 9 of 261201-bot-delete-discovery U3, written BEFORE the code (BR2.6; reliability-design.md RD-4; NFR10.1,
 * NFR4.11): a cycle whose block list could not be read is recorded as {@code LISTING_UNAVAILABLE} with the detail
 * {@code BLOCKLIST} and read back as {@code BLOCKLIST_UNAVAILABLE}, with the count of the blocked tokens; the mapping of
 * the image of before the U3 ({@code SelectionStatus.valueOf} over the values of before) reads every row without
 * error, so a rolling update and a rollback never break the read of the last cycle.
 */
class CycleSelectionRecordCompatibilityIT extends AbstractPostgresIT {

    /** The values of {@code SelectionStatus} of the image of before the U3. */
    enum PreviousSelectionStatus {
        READ,
        FILTER_UNAVAILABLE,
        LISTING_UNAVAILABLE,
        SELECTION_CHANGED
    }

    @Autowired
    private CycleSelectionHistory history;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void aBlockListUnavailableIsStoredAsListingUnavailableWithItsDetailAndReadBack() {
        Bot bot = realDiscoveryBot();
        TokenId held = new TokenId("solana", SyntheticIds.mint());

        record(bot, new SelectionResult(SelectionStatus.BLOCKLIST_UNAVAILABLE, List.of(), List.of(held), 0), 0);

        Map<String, Object> row = row(bot);
        assertThat(row.get("outcome")).isEqualTo("LISTING_UNAVAILABLE");
        assertThat(row.get("unavailable_detail")).isEqualTo("BLOCKLIST");
        assertThat(((Number) row.get("blocked_removed")).intValue()).isZero();
        CycleSelectionHistory.LastCycle last =
                history.lastCycle(bot.botId(), bot.tenantId()).orElseThrow();
        assertThat(last.outcome()).isEqualTo(SelectionStatus.BLOCKLIST_UNAVAILABLE);
        assertThat(last.selected()).isEmpty();
        assertThat(last.openPositionMints()).containsExactly(held.mint());
    }

    /** BR2.6: the count of the blocked tokens of a read cycle is stored; the other states keep no detail. */
    @Test
    void theCountOfTheBlockedIsStoredAndTheOtherStatesKeepNoDetail() {
        Bot bot = realDiscoveryBot();

        record(bot, new SelectionResult(SelectionStatus.READ, List.of(), List.of(), 0), 6);

        Map<String, Object> row = row(bot);
        assertThat(row.get("outcome")).isEqualTo("SELECTED");
        assertThat(row.get("unavailable_detail")).isNull();
        assertThat(((Number) row.get("blocked_removed")).intValue()).isEqualTo(6);
        assertThat(history.lastCycle(bot.botId(), bot.tenantId()).orElseThrow().outcome())
                .isEqualTo(SelectionStatus.READ);
    }

    /** RD-4: the mapping of the previous image reads the new rows (it sees LISTING_UNAVAILABLE) without any error. */
    @Test
    void theMappingOfThePreviousImageReadsEveryRow() {
        Bot bot = realDiscoveryBot();
        record(bot, new SelectionResult(SelectionStatus.BLOCKLIST_UNAVAILABLE, List.of(), List.of(), 0), 0);
        record(bot, new SelectionResult(SelectionStatus.READ, List.of(), List.of(), 0), 3);
        record(bot, new SelectionResult(SelectionStatus.FILTER_UNAVAILABLE, List.of(), List.of(), 0), 0);

        List<String> outcomes = jdbc.sql("select outcome from cycle_selection_record where bot_id = :b")
                .param("b", bot.botId())
                .query(String.class)
                .list();

        assertThat(outcomes).hasSize(3);
        assertThat(outcomes.stream()
                        .map(outcome -> "SELECTED".equals(outcome)
                                ? PreviousSelectionStatus.READ
                                : PreviousSelectionStatus.valueOf(outcome))
                        .toList())
                .containsExactlyInAnyOrder(
                        PreviousSelectionStatus.LISTING_UNAVAILABLE,
                        PreviousSelectionStatus.READ,
                        PreviousSelectionStatus.FILTER_UNAVAILABLE);
    }

    private record Bot(UUID botId, UUID tenantId) {}

    private void record(Bot bot, SelectionResult result, int blockedRemoved) {
        clock.advance(java.time.Duration.ofSeconds(1));
        transactions.executeWithoutResult(status -> history.record(new CycleSelectionHistory.NewRecord(
                bot.botId(),
                bot.tenantId(),
                "REAL",
                clock.instant(),
                SelectionKind.DISCOVERY,
                Optional.of(1),
                Optional.of(69),
                result,
                blockedRemoved)));
    }

    private Map<String, Object> row(Bot bot) {
        return jdbc.sql("select outcome, unavailable_detail, blocked_removed from cycle_selection_record"
                        + " where bot_id = :b order by cycle_at desc limit 1")
                .param("b", bot.botId())
                .query()
                .singleRow();
    }

    private Bot realDiscoveryBot() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          token_selection, created_at, updated_at, market)
                        values (:b, :t, :u, 'robo real', 'MOMENTUM_VOLUME', 'v1', 'ACTIVE',
                          cast('{"kind":"DISCOVERY","tokens":[],"rules":[]}' as jsonb), now(), now(), 'REAL')""")
                .param("b", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        return new Bot(botId, person.tenantId());
    }
}
