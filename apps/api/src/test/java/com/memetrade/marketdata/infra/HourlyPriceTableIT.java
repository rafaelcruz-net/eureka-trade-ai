package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261211-canvas-charts U3, Step 5 (BR1.3, BR1.6, BR2.3; NFR5.1, NFR13.1): the table of the hourly price created by the
 * migration 0036 on the real PostgreSQL. One point per token and hour (the key refuses a second one and
 * {@code ON CONFLICT DO NOTHING} keeps the first), KNOWN only with a price and UNKNOWN only without one, a whole UTC hour,
 * only the six market columns (no account, no personal data), and the application login reads, inserts and deletes but
 * never updates. The rollback of the two changesets is in {@code com.memetrade.db.Migration0036IT}.
 */
class HourlyPriceTableIT extends AbstractPostgresIT {

    private static final Instant HOUR = Instant.parse("2026-12-10T10:00:00Z");

    private TokenId token() {
        return PriceSamples.token(jdbc, HOUR.minusSeconds(86_400));
    }

    static void insert(JdbcClient client, TokenId token, Instant hour, String status, String price) {
        client.sql("""
                        insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at)
                        values (:chain, :mint, :hour, :status, :price, :recorded)""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("hour", Timestamp.from(hour))
                .param("status", status)
                .param("price", price == null ? null : new java.math.BigDecimal(price))
                .param("recorded", Timestamp.from(hour.plusSeconds(3_900)))
                .update();
    }

    @Test
    void theTableHasOnlyTheSixMarketColumns() {
        List<String> columns = jdbc.sql("""
                        select column_name from information_schema.columns
                        where table_name = 'hourly_token_price' order by column_name""").query(String.class).list();

        assertThat(columns).containsExactly("chain", "hour_start", "mint", "price", "recorded_at", "status");
    }

    @Test
    void thereIsOnePointPerTokenAndHourAndARepeatedWriteKeepsTheFirst() {
        TokenId token = token();
        insert(jdbc, token, HOUR, "KNOWN", "0.0104");

        assertThatThrownBy(() -> insert(jdbc, token, HOUR, "KNOWN", "0.0200"))
                .isInstanceOf(DataIntegrityViolationException.class);
        int written = jdbc.sql("""
                        insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at)
                        values (:chain, :mint, :hour, 'UNKNOWN', null, :recorded)
                        on conflict (chain, mint, hour_start) do nothing""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("hour", Timestamp.from(HOUR))
                .param("recorded", Timestamp.from(HOUR.plusSeconds(7_200)))
                .update();

        assertThat(written).isZero();
        assertThat(jdbc.sql("select price from hourly_token_price where mint = :m")
                        .param("m", token.mint())
                        .query(java.math.BigDecimal.class)
                        .single())
                .isEqualByComparingTo("0.0104");
    }

    @Test
    void knownNeedsAPriceUnknownHasNoneAndTheHourIsWholeAndNeverNegative() {
        TokenId token = token();

        assertThatThrownBy(() -> insert(jdbc, token, HOUR, "KNOWN", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, token, HOUR, "UNKNOWN", "0"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, token, HOUR.plusSeconds(60), "KNOWN", "1"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, token, HOUR, "KNOWN", "-1"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(jdbc, token, HOUR, "MAYBE", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> insert(jdbc, token, HOUR, "UNKNOWN", null)).doesNotThrowAnyException();
    }

    @Test
    void theApplicationLoginReadsInsertsAndDeletesButNeverUpdatesAndTheHourIsIndexed() {
        for (String privilege : new String[] {"SELECT", "INSERT", "DELETE"}) {
            assertThat(privilege(jdbc, privilege)).as(privilege).isTrue();
        }
        assertThat(privilege(jdbc, "UPDATE")).isFalse();
        assertThat(privilege(jdbc, "TRUNCATE")).isFalse();
        assertThat(jdbc.sql("select count(*) from pg_indexes where indexname = 'hourly_token_price_hour_idx'")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    static boolean privilege(JdbcClient client, String privilege) {
        return Boolean.TRUE.equals(client.sql("select has_table_privilege(current_user, 'hourly_token_price', :p)")
                .param("p", privilege)
                .query(Boolean.class)
                .single());
    }
}
