package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.domain.FieldResolver;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.DiscoveryRows;
import com.memetrade.testsupport.InMemoryLockProvider;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 12 of 261201-bot-delete-discovery U1 (US1.3; NFR4.3, NFR4.7; performance-design.md PD-1): the five cases of the
 * single writer of {@code market_token_resolved}, with the injectable clock.
 */
@Tag("discovery")
class MarketTokenResolvedRefresherIT extends AbstractPostgresIT {

    @Autowired
    private FieldResolver resolver;

    @Autowired
    private TransactionTemplate transactions;

    private DiscoveryRows rows;

    @BeforeEach
    void start() {
        rows = new DiscoveryRows(jdbc);
        rows.clearResolved();
    }

    /** PD-1: an observation recorded before the watermark but committed after a run enters the next run (margin). */
    @Test
    void aLateCommitBehindTheWatermarkEntersTheNextRunByTheMargin() {
        String source = rows.source("OK");
        refresher().run();
        Instant watermark = watermark();
        TokenId late = rows.token(clock.instant());
        rows.observation(late, source, "LIQUIDITY", "75000", clock.instant());
        jdbc.sql("update market_observation set recorded_at = :at where mint = :m")
                .param("at", Timestamp.from(watermark.minus(Duration.ofMinutes(2))))
                .param("m", late.mint())
                .update();

        MarketTokenResolvedRefresher.Outcome outcome = refresher().run();

        assertThat(outcome.fullFill()).isFalse();
        assertThat((BigDecimal) rows.resolvedLiquidity(late)).isEqualByComparingTo("75000");
    }

    /** PD-1: a source that becomes FAILED has its tokens resolved again; the field falls to NULL without another one. */
    @Test
    void aSourceThatFailsHasItsTokensResolvedAgain() {
        String source = rows.source("OK");
        TokenId token = rows.token(clock.instant());
        rows.observation(token, source, "LIQUIDITY", "80000", clock.instant());
        refresher().run();
        assertThat((BigDecimal) rows.resolvedLiquidity(token)).isEqualByComparingTo("80000");

        rows.sourceStatus(source, "FAILED");
        refresher().run();

        assertThat(rows.resolvedLiquidity(token)).isNull();
    }

    /** PD-1: an old observedAt of the source does not lose the row; the watermark is the database clock. */
    @Test
    void anObservationWithAnOldObservedAtIsNotLost() {
        String source = rows.source("OK");
        refresher().run();
        TokenId token = rows.token(clock.instant().minus(Duration.ofHours(1)));
        rows.observation(token, source, "LIQUIDITY", "60000", clock.instant().minus(Duration.ofMinutes(4)));

        refresher().run();

        assertThat((BigDecimal) rows.resolvedLiquidity(token)).isEqualByComparingTo("60000");
    }

    /** PD-1: a restart (a new instance) continues from the state row and does not fill everything again. */
    @Test
    void aRestartContinuesFromTheStateRow() {
        rows.source("OK");
        assertThat(refresher().run().fullFill()).isTrue();

        MarketTokenResolvedRefresher.Outcome again = refresher().run();

        assertThat(again.fullFill()).isFalse();
        assertThat(again.sweep()).isFalse();
    }

    /** PD-1: the 15-minute sweep corrects a row changed by hand. */
    @Test
    void theSweepCorrectsARowChangedByHand() {
        String source = rows.source("OK");
        TokenId token = rows.token(clock.instant());
        rows.observation(token, source, "LIQUIDITY", "90000", clock.instant());
        refresher().run();
        // Recorded long before the watermark, so only the sweep (not the 5-minute margin) can reach the token again.
        jdbc.sql("update market_observation set recorded_at = recorded_at - interval '1 hour' where mint = :m")
                .param("m", token.mint())
                .update();
        jdbc.sql("update market_token_resolved set liquidity = 1 where mint = :m")
                .param("m", token.mint())
                .update();
        assertThat(refresher().run().sweep()).isFalse();
        assertThat((BigDecimal) rows.resolvedLiquidity(token)).isEqualByComparingTo("1");

        clock.set(clock.instant().plus(Duration.ofMinutes(15)));
        MarketTokenResolvedRefresher.Outcome swept = refresher().run();

        assertThat(swept.sweep()).isTrue();
        assertThat((BigDecimal) rows.resolvedLiquidity(token)).isEqualByComparingTo("90000");
    }

    private MarketTokenResolvedRefresher refresher() {
        return new MarketTokenResolvedRefresher(
                jdbc,
                transactions,
                new DefaultLockingTaskExecutor(new InMemoryLockProvider()),
                resolver,
                clock,
                Duration.ofMinutes(15));
    }

    private Instant watermark() {
        return jdbc.sql("select watermark from market_resolved_refresh_state where id = 1")
                .query(Timestamp.class)
                .single()
                .toInstant();
    }
}
