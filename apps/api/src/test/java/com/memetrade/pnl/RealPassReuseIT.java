package com.memetrade.pnl;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.api.RealBotPnlQuery;
import com.memetrade.pnl.api.RealModePnl;
import com.memetrade.pnl.application.PnlRealMetrics;
import com.memetrade.testsupport.AbstractPaperRealIT;
import com.memetrade.testsupport.SyntheticIds;
import java.sql.Timestamp;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261121-paper-real-unico U2, Etapa 31 (loop-back 2, decision F8; NFR1.6, NFR2.1, tenant isolation): on the real
 * database, the pass of a person is reused while the version of its data is the same, and each change of what the pass
 * reads (a sale, a slot recorded later for a row written before, an order changed, a new REAL bot) is in the very next
 * read. Two people of two tenants never get each other's pass.
 */
@Tag("u2-real-bot-pnl")
class RealPassReuseIT extends AbstractPaperRealIT {

    @Autowired
    private RealBotPnlQuery query;

    private record Seeded(Person person, UUID wallet, UUID bot, RealPnlSeed seed, String mint, UUID sale) {}

    private Seeded seeded(long firstSlot) throws Exception {
        Person person = signIn(true, true);
        UUID wallet = activeWallet(person, 5 * SOL);
        UUID bot = realBotRow(person.tenantId(), person.userId());
        String mint = SyntheticIds.mint();
        RealPnlSeed seed = new RealPnlSeed(
                jdbc,
                person.tenantId(),
                person.userId(),
                wallet,
                clock.instant().minusSeconds(7_200),
                firstSlot);
        seed.buy(bot, mint, 100, 100_000_000L, 1_000L);
        UUID sale = seed.sell(bot, mint, 40, 60_000_000L, 1_000L);
        return new Seeded(person, wallet, bot, seed, mint, sale);
    }

    private RealModePnl read(Seeded seeded) {
        return query.modePnl(seeded.person().tenantId(), seeded.person().userId(), PnlWindow.all());
    }

    private double reused(String outcome) {
        return meters.get(PnlRealMetrics.PASS_REUSE)
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    @Test
    void theSameDataReusesThePassAndANewSaleIsInTheNextRead() throws Exception {
        Seeded seeded = seeded(810_000);
        RealModePnl first = read(seeded);
        double hits = reused("HIT");

        assertThat(read(seeded)).isEqualTo(first);
        assertThat(reused("HIT")).isEqualTo(hits + 1);

        seeded.seed().sell(seeded.bot(), seeded.mint(), 10, 20_000_000L, 1_000L);
        RealModePnl after = read(seeded);

        assertThat(after.total().realizedLamports())
                .as("the new sale is in the next read")
                .isNotEqualTo(first.total().realizedLamports());
        assertThat(after.total().feesLamports()).isEqualTo(first.total().feesLamports() + 1_000L);
    }

    @Test
    void aSlotRecordedLaterForARowWrittenBeforeMakesANewPass() throws Exception {
        Seeded seeded = seeded(820_000);
        String signature = "late-" + UUID.randomUUID();
        jdbc.sql("""
                        insert into real_ledger_entry (entry_id, tenant_id, bot_wallet_id, entry_kind, lamports,
                          tx_signature, reference, idempotency_key, created_at)
                        values (gen_random_uuid(), :t, :w, 'NETWORK_FEE', -500, :sig, :ref, :key, :at)""")
                .param("t", seeded.person().tenantId())
                .param("w", seeded.wallet())
                .param("sig", signature)
                .param("ref", "order:" + seeded.sale())
                .param("key", "late:" + signature)
                .param("at", Timestamp.from(clock.instant().minusSeconds(60)))
                .update();
        read(seeded);
        double stale = reused("STALE");

        jdbc.sql("insert into real_entry_slot (tx_signature, slot, recorded_at) values (:sig, 829_999, :at)")
                .param("sig", signature)
                .param("at", Timestamp.from(clock.instant()))
                .update();
        read(seeded);

        assertThat(reused("STALE")).isEqualTo(stale + 1);
    }

    @Test
    void anOrderChangedMakesANewPass() throws Exception {
        Seeded seeded = seeded(830_000);
        read(seeded);
        double stale = reused("STALE");

        jdbc.sql("update real_order set updated_at = updated_at + interval '1 second' where real_order_id = :id")
                .param("id", seeded.sale())
                .update();
        read(seeded);

        assertThat(reused("STALE")).isEqualTo(stale + 1);
    }

    @Test
    void aNewRealBotMakesANewPassAndItsLineIsInTheNextRead() throws Exception {
        Seeded seeded = seeded(840_000);
        RealModePnl first = read(seeded);
        double stale = reused("STALE");

        UUID other = realBotRow(seeded.person().tenantId(), seeded.person().userId());
        RealModePnl after = read(seeded);

        assertThat(reused("STALE")).isEqualTo(stale + 1);
        assertThat(after.lines()).hasSize(first.lines().size() + 1);
        assertThat(after.lines()).anySatisfy(line -> assertThat(line.botId()).isEqualTo(other));
    }

    @Test
    void twoPeopleOfTwoTenantsNeverGetEachOthersPass() throws Exception {
        Seeded ana = seeded(850_000);
        Seeded bia = seeded(860_000);
        bia.seed().sell(bia.bot(), bia.mint(), 30, 90_000_000L, 2_000L);

        RealModePnl anaFirst = read(ana);
        RealModePnl biaFirst = read(bia);
        RealModePnl anaAgain = read(ana);
        RealModePnl biaAgain = read(bia);

        assertThat(ana.person().tenantId()).isNotEqualTo(bia.person().tenantId());
        assertThat(anaAgain).isEqualTo(anaFirst);
        assertThat(biaAgain).isEqualTo(biaFirst);
        assertThat(biaFirst.total().realizedLamports())
                .isNotEqualTo(anaFirst.total().realizedLamports());
        assertThat(anaAgain.lines()).allSatisfy(line -> assertThat(line.botId()).isEqualTo(ana.bot()));
        assertThat(biaAgain.lines()).allSatisfy(line -> assertThat(line.botId()).isEqualTo(bia.bot()));
    }
}
