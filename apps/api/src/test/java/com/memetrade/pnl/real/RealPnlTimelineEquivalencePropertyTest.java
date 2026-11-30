package com.memetrade.pnl.real;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.ledger.api.NetworkOrderedEntry;
import com.memetrade.pnl.api.BotPnlStatus;
import com.memetrade.pnl.api.PnlWindow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 261121-paper-real-unico U2, Etapa 29 (loop-back 2, decision F8; WRITTEN BEFORE THE CODE; NFR1.6, NFR2.1, BR9.2,
 * BR9.5): ONE pass without a window answers every window exactly as a pass made for that window. Random REAL ledgers of
 * the generator of {@link RealPnlPropertyTest} (the same three FIXED seeds, 350 sequences each), and for each one:
 *
 * <ul>
 *   <li>the window ALL and 5 random ranges (one ending 1 ms after an event, one starting at an event, one ending at an
 *       event, two anywhere) give the same {@link RealPnlResult} as {@link RealPnlEngine} made with that window: lines,
 *       "Sem bot", total, positions and reconciliation, by exact equality;
 *   <li>the windows answered in the reverse order give the same results (answering a window changes nothing);
 *   <li>other prices change nothing but the unrealized, and still give the result of a pass made with them;
 *   <li>the lines collected by the pass without a window are the lines of the pass with the window ALL.
 * </ul>
 *
 * The seed and the index of the sequence are in every failure message.
 */
class RealPnlTimelineEquivalencePropertyTest {

    private static final long[] SEEDS = {20261123L, 7_777_777L, 424_242L};
    private static final int SEQUENCES_PER_SEED = 350;
    private static final List<String> MINTS = List.of("XYZ", "ABC");

    @Test
    void onePassWithoutAWindowAnswersEveryWindowAsAPassMadeForIt() {
        int checked = 0;
        int narrower = 0;
        for (long seed : SEEDS) {
            Random random = new Random(seed);
            for (int index = 0; index < SEQUENCES_PER_SEED; index++) {
                narrower += check(random, "seed " + seed + ", sequence " + index);
                checked++;
            }
        }
        assertThat(checked).isGreaterThanOrEqualTo(1_000);
        // The ranges really cut the history: most of them give another total than ALL.
        assertThat(narrower).isGreaterThan(checked);
    }

    /** @return how many ranges gave another total of the mode than ALL */
    private static int check(Random random, String where) {
        PnlScenario ledger = new PnlScenario()
                .bot(RealCostBasisTest.A)
                .bot(RealCostBasisTest.B, random.nextBoolean() ? BotPnlStatus.REMOVED : BotPnlStatus.PAUSED)
                .bot(RealCostBasisTest.C);
        int events = 10 + random.nextInt(51);
        for (int i = 0; i < events; i++) {
            RealPnlPropertyTest.event(ledger, random);
        }
        Map<String, Optional<BigDecimal>> prices = prices(random);
        List<PnlWindow> windows = windows(ledger, random);

        List<RealPnlEngine.CollectedLine> collected = new ArrayList<>();
        RealPnlEngine pass = ledger.timeline(collected::add);
        List<RealPnlResult> answered = new ArrayList<>();
        int narrower = 0;
        for (PnlWindow window : windows) {
            RealPnlResult expected = ledger.run(window, prices);
            RealPnlResult actual = pass.finish(window, prices, PnlScenario.NOW);
            assertThat(actual).as("%s, window %s", where, window).isEqualTo(expected);
            answered.add(actual);
            if (!actual.pnl().total().equals(answered.getFirst().pnl().total())) {
                narrower++;
            }
        }
        List<PnlWindow> reversed = new ArrayList<>(windows);
        Collections.reverse(reversed);
        List<RealPnlResult> again = new ArrayList<>();
        for (PnlWindow window : reversed) {
            again.add(pass.finish(window, prices, PnlScenario.NOW));
        }
        Collections.reverse(again);
        assertThat(again)
                .as("%s: the windows answered in the reverse order", where)
                .isEqualTo(answered);

        Map<String, Optional<BigDecimal>> other = prices(random);
        for (PnlWindow window : List.of(windows.get(0), windows.get(1))) {
            assertThat(pass.finish(window, other, PnlScenario.NOW))
                    .as("%s: other prices, window %s", where, window)
                    .isEqualTo(ledger.run(window, other));
        }

        List<RealPnlEngine.CollectedLine> expectedLines = new ArrayList<>();
        ledger.run(PnlWindow.all(), prices, expectedLines::add);
        assertThat(collected).as("%s: the lines collected", where).isEqualTo(expectedLines);
        return narrower;
    }

    private static Map<String, Optional<BigDecimal>> prices(Random random) {
        Map<String, Optional<BigDecimal>> prices = new HashMap<>();
        for (String mint : MINTS) {
            prices.put(
                    mint,
                    random.nextInt(4) == 0
                            ? Optional.empty()
                            : Optional.of(BigDecimal.valueOf(random.nextInt(5_000_000))
                                    .divide(BigDecimal.valueOf(1 + random.nextInt(7)), 18, RoundingMode.DOWN)));
        }
        return prices;
    }

    /** ALL, then ranges with an edge on the instant of an event (BR9.5) and anywhere around the events. */
    private static List<PnlWindow> windows(PnlScenario ledger, Random random) {
        List<Instant> instants = ledger.entriesInNetworkOrder().stream()
                .map(NetworkOrderedEntry::createdAt)
                .sorted()
                .toList();
        Instant first = instants.getFirst();
        Instant last = instants.getLast();
        Instant some = instants.get(random.nextInt(instants.size()));
        Instant other = instants.get(random.nextInt(instants.size()));
        Duration span = Duration.between(first, last).plusMinutes(2);
        List<PnlWindow> windows = new ArrayList<>();
        windows.add(PnlWindow.all());
        windows.add(new PnlWindow.Range(first.minusSeconds(60), some.plusMillis(1)));
        windows.add(new PnlWindow.Range(some, last.plusSeconds(60)));
        windows.add(new PnlWindow.Range(first.minusSeconds(60), other));
        for (int i = 0; i < 2; i++) {
            Instant from = first.minusSeconds(60).plusMillis(random.nextLong(span.toMillis()));
            windows.add(new PnlWindow.Range(from, from.plusMillis(1 + random.nextLong(span.toMillis()))));
        }
        return windows;
    }
}
