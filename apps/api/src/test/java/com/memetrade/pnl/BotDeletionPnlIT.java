package com.memetrade.pnl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.AbstractPaperRealIT;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U2, Step 15: WRITTEN BEFORE THE CHANGE of the P&L (US3.1; BR6.1 to BR6.3; NFR2.1; AC3.1.1
 * to AC3.1.4), scenarios of known result in exact decimal and in lamports, in the two modes:
 *
 * <ul>
 *   <li>a deleted bot with orders keeps its line in its own mode, with {@code deletedAt} and {@code linkable = false};
 *   <li>a deleted bot without any order has no line;
 *   <li>the total of each mode is the one of its ledger, the same before and after the deletion;
 *   <li>PAPER and REAL are never added up;
 *   <li>the undo takes the mark away from the line.
 * </ul>
 *
 * The bots stop and are marked by rows of the bots module (the route of the deletion is covered by its own tests, and a
 * REAL bot cannot be deleted before the U4): the P&L only reads the mark.
 */
@Tag("u2-bot-deletion")
class BotDeletionPnlIT extends AbstractPaperRealIT {

    private static final long SOL = 1_000_000_000L;

    private record Seeded(
            Person person,
            UUID paperDeleted,
            UUID paperDeletedEmpty,
            UUID paperKept,
            UUID realDeleted,
            UUID realEmpty) {}

    @Test
    void aDeletedBotWithOrdersKeepsItsLineMarkedAndWithoutLinkInBothModes() throws Exception {
        Seeded seeded = seed();
        Instant deletedAt = clock.instant().minus(Duration.ofMinutes(3));
        mark(seeded.paperDeleted(), deletedAt, "PAPER");
        mark(seeded.realDeleted(), deletedAt, "REAL");

        JsonNode byMode = ok(seeded.person(), "/api/v1/pnl/by-mode");

        JsonNode paper = PnlRangeBoundaryIT.line(byMode.get("paper").get("bots"), seeded.paperDeleted());
        assertThat(paper.get("deletedAt").asText()).isEqualTo(deletedAt.toString());
        assertThat(paper.get("linkable").asBoolean()).isFalse();
        assertThat(new BigDecimal(paper.get("realized").asText())).isEqualByComparingTo("8.250000");
        assertThat(new BigDecimal(paper.get("fees").asText())).isEqualByComparingTo("0.300000");
        JsonNode real = PnlRangeBoundaryIT.line(byMode.get("real").get("bots"), seeded.realDeleted());
        assertThat(real.get("deletedAt").asText()).isEqualTo(deletedAt.toString());
        assertThat(real.get("linkable").asBoolean()).isFalse();
        JsonNode kept = PnlRangeBoundaryIT.line(byMode.get("paper").get("bots"), seeded.paperKept());
        assertThat(kept.get("linkable").asBoolean()).isTrue();
        assertThat(kept.has("deletedAt") && !kept.get("deletedAt").isNull()).isFalse();
    }

    @Test
    void aDeletedBotWithoutAnyOrderHasNoLine() throws Exception {
        Seeded seeded = seed();
        mark(seeded.paperDeletedEmpty(), clock.instant(), "PAPER");
        mark(seeded.realEmpty(), clock.instant(), "REAL");

        JsonNode byMode = ok(seeded.person(), "/api/v1/pnl/by-mode");

        assertThat(ids(byMode.get("paper").get("bots")))
                .doesNotContain(seeded.paperDeletedEmpty().toString());
        assertThat(ids(byMode.get("real").get("bots")))
                .doesNotContain(seeded.realEmpty().toString());
        assertThat(ids(byMode.get("paper").get("bots")))
                .contains(seeded.paperKept().toString());
    }

    @Test
    void theTotalOfEachModeIsTheOneOfItsLedgerBeforeAndAfterTheDeletion() throws Exception {
        Seeded seeded = seed();
        JsonNode before = ok(seeded.person(), "/api/v1/pnl/by-mode");

        mark(seeded.paperDeleted(), clock.instant(), "PAPER");
        mark(seeded.paperDeletedEmpty(), clock.instant(), "PAPER");
        mark(seeded.realDeleted(), clock.instant(), "REAL");
        mark(seeded.realEmpty(), clock.instant(), "REAL");
        JsonNode after = ok(seeded.person(), "/api/v1/pnl/by-mode");

        assertThat(after.get("paper").get("total"))
                .isEqualTo(before.get("paper").get("total"));
        assertThat(after.get("paper").get("realized"))
                .isEqualTo(before.get("paper").get("realized"));
        assertThat(new BigDecimal(after.get("paper").get("realized").asText())).isEqualByComparingTo("11.583333");
        assertThat(after.get("real").get("totalLamports"))
                .isEqualTo(before.get("real").get("totalLamports"));
        assertThat(after.get("real").get("realizedLamports"))
                .isEqualTo(before.get("real").get("realizedLamports"));
    }

    @Test
    void thePaperAndTheRealAreNeverAddedUp() throws Exception {
        Seeded seeded = seed();
        mark(seeded.paperDeleted(), clock.instant(), "PAPER");
        mark(seeded.realDeleted(), clock.instant(), "REAL");

        JsonNode byMode = ok(seeded.person(), "/api/v1/pnl/by-mode");

        List<String> fields = new ArrayList<>();
        byMode.fieldNames().forEachRemaining(fields::add);
        assertThat(fields).doesNotContain("total", "totalLamports", "grandTotal");
        assertThat(ids(byMode.get("paper").get("bots")))
                .doesNotContain(seeded.realDeleted().toString());
        assertThat(ids(byMode.get("real").get("bots")))
                .doesNotContain(seeded.paperDeleted().toString());
        assertThat(byMode.get("paper").get("currency").asText()).isEqualTo("USD");
        assertThat(byMode.get("real").get("currency").asText()).isEqualTo("SOL");
    }

    @Test
    void theUndoTakesTheMarkAwayFromTheLine() throws Exception {
        Seeded seeded = seed();
        mark(seeded.paperDeleted(), clock.instant(), "PAPER");
        jdbc.sql("delete from bot_deletion where bot_id = :b")
                .param("b", seeded.paperDeleted())
                .update();

        JsonNode line = PnlRangeBoundaryIT.line(
                ok(seeded.person(), "/api/v1/pnl/by-mode").get("paper").get("bots"), seeded.paperDeleted());

        assertThat(line.get("linkable").asBoolean()).isTrue();
        assertThat(line.has("deletedAt") && !line.get("deletedAt").isNull()).isFalse();
    }

    @Test
    void theLinesOfADeletedRealBotSayItWasDeleted() throws Exception {
        Seeded seeded = seed();
        Instant deletedAt = clock.instant();
        mark(seeded.realDeleted(), deletedAt, "REAL");

        JsonNode page = ok(seeded.person(), "/api/v1/bots/" + seeded.realDeleted() + "/pnl/lines");

        assertThat(page.get("deletedAt").asText()).isEqualTo(deletedAt.toString());
        assertThat(page.get("linkable").asBoolean()).isFalse();
        assertThat(page.get("items").size()).isPositive();
    }

    /** Known results: PAPER realized 9.5 - 1.25 = 8.25 (fees 0.3) for the deleted bot and 3.333333 for the kept one. */
    private Seeded seed() throws Exception {
        Person person = signIn(true, true);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID paperDeleted =
                rows.paperBot(person.tenantId(), person.userId(), "Simulado excluido", PnlViewsRows.STRATEGY);
        UUID paperDeletedEmpty =
                rows.paperBot(person.tenantId(), person.userId(), "Simulado vazio", PnlViewsRows.STRATEGY);
        UUID paperKept = rows.paperBot(person.tenantId(), person.userId(), "Simulado mantido", PnlViewsRows.STRATEGY);
        UUID realDeleted = rows.realBot(person.tenantId(), person.userId(), "Real excluido", PnlViewsRows.STRATEGY);
        UUID realEmpty = rows.realBot(person.tenantId(), person.userId(), "Real vazio", PnlViewsRows.STRATEGY);
        Instant now = clock.instant();
        // The fills are rows of the current UTC day (the days before it are read from the daily summary of the ledger,
        // which these rows do not write).
        rows.paperFill(
                person.tenantId(), person.userId(), paperDeleted, now.minus(Duration.ofHours(5)), "9.500000", "0.1");
        rows.paperFill(
                person.tenantId(), person.userId(), paperDeleted, now.minus(Duration.ofHours(2)), "-1.250000", "0.2");
        rows.paperFill(
                person.tenantId(), person.userId(), paperKept, now.minus(Duration.ofHours(3)), "3.333333", "0.3");
        UUID wallet = activeWallet(person, 5 * SOL);
        String mint = SyntheticIds.mint();
        RealPnlSeed seed = new RealPnlSeed(
                jdbc, person.tenantId(), person.userId(), wallet, now.minus(Duration.ofDays(10)), 980_000);
        seed.buy(realDeleted, mint, 300, 300_000_000L, 5_000L);
        seed.at(now.minus(Duration.ofDays(4))).sell(realDeleted, mint, 100, 130_000_000L, 2_000L);
        for (UUID bot : List.of(paperDeleted, paperDeletedEmpty, paperKept, realDeleted, realEmpty)) {
            jdbc.sql("update bot set state = 'STOPPED', stopped_at = now() where bot_id = :b")
                    .param("b", bot)
                    .update();
        }
        return new Seeded(person, paperDeleted, paperDeletedEmpty, paperKept, realDeleted, realEmpty);
    }

    /** The mark of the bots module, as the deletion writes it (the P&L only reads it). */
    private void mark(UUID botId, Instant deletedAt, String market) {
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                                                  market, actor_user_id)
                        select bot_id, tenant_id, :at, :deadline, 'STOPPED', :market, owner_user_id
                        from bot where bot_id = :b""")
                .param("b", botId)
                .param("at", Timestamp.from(deletedAt))
                .param("deadline", Timestamp.from(deletedAt.plusSeconds(15)))
                .param("market", market)
                .update();
    }

    private static List<String> ids(JsonNode bots) {
        List<String> ids = new ArrayList<>();
        bots.forEach(bot -> ids.add(bot.get("botId").asText()));
        return ids;
    }

    private JsonNode ok(Person person, String route) throws Exception {
        MockHttpServletResponse response = read(person, get(route));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return body(response);
    }
}
