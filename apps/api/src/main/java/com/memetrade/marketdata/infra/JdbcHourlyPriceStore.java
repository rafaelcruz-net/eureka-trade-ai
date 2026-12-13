package com.memetrade.marketdata.infra;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261211-canvas-charts U3, MarketPriceHistory (BR1.1 to BR1.6, BR2.1; performance-design.md "Gravação de uma hora";
 * NFR1.5, NFR5.4, NFR7.3, NFR7.5): the reads and writes of {@code hourly_token_price}. It takes part in the transaction
 * of the caller ({@link HourlyPricePass} opens one short transaction per hour and per purge batch).
 *
 * <ul>
 *   <li>One hour is written by ONE statement: the tokens of the scanner list at the instant of the pass
 *       ({@link ListingMembership}), each with the last valid sample of the hour chosen in the database
 *       ({@code DISTINCT ON}, the latest {@code observed_at}, the smallest source on a tie), among the PRICE samples
 *       KNOWN of the sources enabled at the pass; KNOWN with the exact value or UNKNOWN without a price;
 *       {@code ON CONFLICT DO NOTHING}, so a repeated hour writes nothing and changes nothing. No sample reaches the
 *       worker: the statement returns only the counts of the rows really inserted, by status.
 *   <li>The purge deletes one batch of the points with {@code hour_start < cutoff}.
 * </ul>
 *
 * Every value is a bind parameter; the sources travel as one {@code text[]}.
 */
@Repository
public class JdbcHourlyPriceStore {

    /** The single statement that writes one whole hour for every token of the list. */
    static final String WRITE_HOUR_SQL =
            """
            with live as (
              %s
            ),
            listed as (
              select t.chain, t.mint from token t
              where %s
            ),
            picked as (
              select distinct on (x.chain, x.mint) x.chain, x.mint, x.value
              from observation_sample x
              where x.field = 'PRICE' and x.status = 'KNOWN'
                and x.source_id = any(cast(:enabled as text[]))
                and x.observed_at >= :hourStart and x.observed_at < :hourEnd
              order by x.chain, x.mint, x.observed_at desc, x.source_id
            ),
            ins as (
              insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at)
              select l.chain, l.mint, :hourStart,
                     case when p.value is null then 'UNKNOWN' else 'KNOWN' end, p.value, :now
              from listed l
              left join picked p on p.chain = l.chain and p.mint = l.mint
              on conflict (chain, mint, hour_start) do nothing
              returning status
            )
            select status, count(*) as written from ins group by status""".formatted(ListingMembership.LIVE_SOURCES, ListingMembership.observedRecently(""));

    /** The counts of the points of one hour really inserted. */
    public record Written(int known, int unknown) {}

    private final JdbcClient jdbc;

    public JdbcHourlyPriceStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** {@code L}: the latest hour of the table, of every token; empty when the table is empty. */
    public Optional<Instant> latestHour() {
        return Optional.ofNullable(jdbc.sql("select max(hour_start) from hourly_token_price")
                        .query(Timestamp.class)
                        .optional()
                        .orElse(null))
                .map(Timestamp::toInstant);
    }

    /** BR1.1: the sources enabled in the configuration now, read once per pass; the FAILED state does not matter. */
    public List<String> enabledSources() {
        return jdbc.sql("select source_id from data_source where enabled order by source_id")
                .query(String.class)
                .list();
    }

    /** BR1.2 to BR1.6: writes the hour starting at {@code hourStart} for every token of the list at {@code now}. */
    public Written writeHour(Instant hourStart, Instant now, List<String> enabledSources) {
        int[] counts = new int[2];
        bind(jdbc.sql(WRITE_HOUR_SQL), hourStart, now, enabledSources).query(rs -> {
            if ("KNOWN".equals(rs.getString("status"))) {
                counts[0] = rs.getInt("written");
            } else {
                counts[1] = rs.getInt("written");
            }
        });
        return new Written(counts[0], counts[1]);
    }

    /** The plan of the write of one hour (performance-design.md: never a Seq Scan on the samples). */
    public String explainWriteHour(Instant hourStart, Instant now, List<String> enabledSources) {
        StringBuilder plan = new StringBuilder();
        bind(jdbc.sql("explain " + WRITE_HOUR_SQL), hourStart, now, enabledSources)
                .query(rs -> {
                    plan.append(rs.getString(1)).append('\n');
                });
        return plan.toString();
    }

    /** BR2.1: deletes at most {@code batch} points with {@code hour_start < cutoff}, of every token. */
    public int purgeBefore(Instant cutoff, int batch) {
        return jdbc.sql("""
                        delete from hourly_token_price where ctid in (
                          select ctid from hourly_token_price where hour_start < :cutoff limit :batch)""")
                .param("cutoff", Timestamp.from(cutoff))
                .param("batch", batch)
                .update();
    }

    /** NFR7.3: a statement of the current transaction waits at most 1 s for a lock. */
    public void lockTimeoutOfOneSecond() {
        jdbc.sql("set local lock_timeout = '1s'").update();
    }

    private static JdbcClient.StatementSpec bind(
            JdbcClient.StatementSpec statement, Instant hourStart, Instant now, List<String> enabledSources) {
        return statement
                .param("since", Timestamp.from(now.minus(ListingMembership.WINDOW)))
                .param("enabled", enabledSources.toArray(String[]::new))
                .param("hourStart", Timestamp.from(hourStart))
                .param("hourEnd", Timestamp.from(hourStart.plus(Duration.ofHours(1))))
                .param("now", Timestamp.from(now));
    }
}
