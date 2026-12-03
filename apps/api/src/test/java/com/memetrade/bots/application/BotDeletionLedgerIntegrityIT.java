package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.bots.api.BotState;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.PaperEnums.OrderSide;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 17 (SD-4; BR2.5; NFR1.1; AC2.1.3): no path of the deletion touches the ledger.
 * The {@code md5} of every table of entries, orders and positions, PAPER and REAL, is the same before and after deleting
 * three PAPER bots with history, undoing one of them and really deleting a draft; and the application login still
 * cannot delete an entry of either ledger.
 */
class BotDeletionLedgerIntegrityIT extends AbstractU5IT {

    /** The tables of entries, orders and positions of the two modes (pnl_daily is the daily summary of the PAPER). */
    private static final List<String> LEDGER_TABLES = List.of(
            "paper_account",
            "paper_order",
            "fill",
            "position",
            "ledger_entry",
            "pnl_daily",
            "real_order",
            "real_order_attempt",
            "real_ledger_entry",
            "real_position_epoch");

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private com.memetrade.bots.infra.JdbcBotRepository bots;

    @Autowired
    private PaperExecution paperExecution;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void theLedgersAreTheSameByteForByteAfterEveryPathOfTheDeletion() {
        Principal person = newPerson();
        U5Bots fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
        UUID first = withHistory(fixtures, person);
        UUID second = withHistory(fixtures, person);
        UUID third = withHistory(fixtures, person);
        UUID draft = fixtures.draft(person);
        Map<String, String> before = digests();

        for (UUID botId : List.of(first, second, third)) {
            assertThat(deletions
                            .delete(person, botId, Optional.empty(), U5Bots.key())
                            .body())
                    .contains("MARKED");
        }
        deletions.undo(person, second, U5Bots.key());
        assertThat(deletions
                        .delete(person, draft, Optional.empty(), U5Bots.key())
                        .body())
                .contains("HARD_DELETED");

        assertThat(digests()).isEqualTo(before);
    }

    @Test
    void theApplicationLoginStillCannotDeleteAnEntryOfEitherLedger() {
        Principal person = newPerson();
        UUID botId = withHistory(new U5Bots(commands, bots, CycleAuthContext::as), person);
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());

        assertThatThrownBy(() -> jdbc.sql("delete from ledger_entry where bot_id = :b")
                        .param("b", botId)
                        .update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.sql("delete from real_ledger_entry where reference = 'none'")
                        .update())
                .isInstanceOf(DataAccessException.class);
    }

    /** A PAPER bot STOPPED with orders: a buy through the public execution, then the stop closes the position. */
    private UUID withHistory(U5Bots fixtures, Principal person) {
        TokenId token = newToken();
        UUID botId = fixtures.active(person, token, U5Bots.wideLimits());
        market.values().set(token, "1.00", "100000000", 6);
        CycleAuthContext.as(person, () -> new TransactionTemplate(transactionManager)
                .execute(status -> paperExecution.execute(
                        new PaperExecution.PaperOrderRequest(
                                botId,
                                UUID.randomUUID(),
                                OrderSide.BUY,
                                token.chain(),
                                token.mint(),
                                new BigDecimal("50"),
                                1),
                        "test-buy:" + UUID.randomUUID())));
        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
        fixtures.as(person, () -> commands.stop(person, botId, U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.STOPPED);
        return botId;
    }

    private Map<String, String> digests() {
        Map<String, String> digests = new LinkedHashMap<>();
        for (String table : LEDGER_TABLES) {
            digests.put(
                    table,
                    jdbc.sql("select coalesce(md5(string_agg(t::text, '|' order by t::text)), '') from " + table + " t")
                            .query(String.class)
                            .single());
        }
        return digests;
    }
}
