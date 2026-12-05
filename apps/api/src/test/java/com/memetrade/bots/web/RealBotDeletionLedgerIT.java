package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 13 (rules.md BR4.5; security-design.md SD-6; NFR1.1, NFR2.1; AC4.3.3; team.md
 * mandatory tests "excluir um bot nunca altera nem apaga lançamento do ledger" and "separação entre REAL e PAPER"): the
 * deletion of a REAL bot only writes its mark, the REAL ledger stays byte for byte, the bot stays in the lines of the
 * P&L REAL with {@code deletedAt} and {@code linkable: false}, in lamports, and never in the PAPER block; a close request
 * of a PAPER bot is refused before any read of positions.
 */
class RealBotDeletionLedgerIT extends AbstractRealCloseRoutesIT {

    @Test
    void theDeletionOfARealBotLeavesTheRealLedgerByteForByteAndKeepsItsLineInTheRealPnl() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        UUID requestId = UUID.fromString(
                body(requestClose(bearer, stopped.botId())).get("requestId").asText());
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source).runOnce();
        settle(orderOf(requestId, stopped.mint()), UNITS);
        job(source).runOnce();
        String ledgerBefore = ledger(stopped);
        String ordersBefore = orders(stopped);

        MockHttpServletResponse deletion = deleteBot(bearer, stopped.botId());

        assertThat(deletion.getStatus()).isEqualTo(200);
        assertThat(ledger(stopped)).as("the REAL ledger, byte for byte").isEqualTo(ledgerBefore);
        assertThat(orders(stopped)).as("the REAL orders of the person").isEqualTo(ordersBefore);
        JsonNode byMode = body(call(bearer, UUID.randomUUID().toString(), get("/api/v1/pnl/by-mode")));
        JsonNode line = line(byMode.get("real").get("bots"), stopped.botId());
        assertThat(line)
                .as("the deleted REAL bot keeps its line in the REAL block")
                .isNotNull();
        assertThat(line.get("deletedAt").isNull()).isFalse();
        assertThat(line.get("linkable").asBoolean()).isFalse();
        assertThat(line.has("realizedLamports"))
                .as("in lamports (SOL), never in US$")
                .isTrue();
        assertThat(line(byMode.get("paper").get("bots"), stopped.botId()))
                .as("never in the PAPER block")
                .isNull();
    }

    @Test
    void aCloseRequestOfAPaperBotIsRefusedBeforeAnyReadOfPositions() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID paper = paperBotRow(stopped.tenantId(), stopped.userId(), "STOPPED");

        // With the read switched to unavailable any read of positions would answer 503: the 409 proves that nothing
        // was read.
        MockHttpServletResponse response = withHoldingsUnavailable(() -> requestClose(bearer, paper));

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(body(response).get("code").asText()).isEqualTo("BOT_STATE_FORBIDS_CLOSE");
    }

    private String ledger(Stopped stopped) {
        return jdbc.sql("""
                        select coalesce(string_agg(e::text, '|' order by e.entry_id), '')
                          from real_ledger_entry e where e.bot_wallet_id = :w""")
                .param("w", stopped.setup().botWalletId())
                .query(String.class)
                .single();
    }

    private String orders(Stopped stopped) {
        return jdbc.sql("""
                        select coalesce(string_agg(o::text, '|' order by o.real_order_id), '')
                          from real_order o where o.user_id = :u""").param("u", stopped.userId()).query(String.class).single();
    }

    private static JsonNode line(JsonNode bots, UUID botId) {
        if (bots == null) {
            return null;
        }
        for (JsonNode bot : bots) {
            if (botId.toString().equals(bot.path("botId").asText())) {
                return bot;
            }
        }
        return null;
    }
}
