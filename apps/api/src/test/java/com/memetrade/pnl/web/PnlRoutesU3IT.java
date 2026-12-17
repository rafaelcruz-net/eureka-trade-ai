package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperCountRead;
import com.memetrade.ledger.application.LedgerTokenSymbols;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.infra.JdbcMarketDataQuery;
import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.application.PaperOrders;
import com.memetrade.pnl.application.PaperOrdersQuery;
import com.memetrade.pnl.application.PaperPeriodComparison;
import com.memetrade.testsupport.AbstractPaperRealIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261216-web-canvas-fidelity U3, Step 8 (test after the layer; C2, F2, F4; BR3.3, BR3.5, BR3.6, BR3.8, BR3.9; NFR8.18
 * to NFR8.22, NFR8.25, NFR8.27): the new reads of the U3 through the real filters on the real PostgreSQL.
 *
 * <ul>
 *   <li>each invalid previous window is 400 with its reason, and a parameter outside the closed list (a userId or a
 *       tenantId too) is 400 on the routes of the P&L and of the ledger;
 *   <li>two accounts: the count, the symbols of the ledger and the creation of the account of the other one never
 *       appear;
 *   <li>the statement timeout (57014) forced on the comparison, on the count and on the symbols becomes unknown, is
 *       counted, and the next read of the same transaction still answers;
 *   <li>the statements, by the counting data source of the U2: at most two for the comparison, one for the count, one
 *       read of symbols per page with 1 and with 100 entries.
 * </ul>
 */
@Import(CountingDataSourceConfig.class)
class PnlRoutesU3IT extends AbstractPaperRealIT {

    @Autowired
    private PaperOrdersQuery paperOrders;

    @Autowired
    private LedgerReadModel readModel;

    @Autowired
    private LedgerTokenSymbols symbols;

    @Autowired
    private JdbcMarketDataQuery marketData;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ---------------------------------------------------------------- the previous window and the closed lists

    @Test
    void eachInvalidPreviousWindowIs400WithItsReasonAndNoValue() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        String route = "/api/v1/pnl?from=" + now.minus(Duration.ofHours(2)) + "&to=" + now;
        Map<String, String> cases = Map.of(
                "&previousFrom=" + now.minus(Duration.ofHours(26)), "PREVIOUS_WINDOW_INCOMPLETE",
                "&previousFrom=" + now.minus(Duration.ofHours(1)) + "&previousTo=" + now.minus(Duration.ofHours(2)),
                        "PREVIOUS_WINDOW_INVERTED",
                "&previousFrom=" + now.minus(Duration.ofHours(1)) + "&previousTo=" + now.plusSeconds(60),
                        "PREVIOUS_WINDOW_FUTURE",
                "&previousFrom=" + now.minus(Duration.ofDays(9)) + "&previousTo=" + now.minus(Duration.ofDays(1)),
                        "PREVIOUS_WINDOW_TOO_LONG",
                "&previousFrom=" + now.minus(Duration.ofDays(32)) + "&previousTo=" + now.minus(Duration.ofDays(31)),
                        "PREVIOUS_WINDOW_OUT_OF_RETENTION");

        for (Map.Entry<String, String> each : cases.entrySet()) {
            MockHttpServletResponse response = read(person, get(route + each.getKey()));
            JsonNode body = body(response);
            assertThat(response.getStatus()).as(each.getValue()).isEqualTo(400);
            assertThat(body.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            assertThat(body.get("reason").asText()).isEqualTo(each.getValue());
            assertThat(body.has("realized")).isFalse();
            assertThat(body.has("comparison")).isFalse();
        }
    }

    @Test
    void aUserIdOrATenantIdIsRefusedOnTheRoutesOfThePnlAndOfTheLedger() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        Instant now = clock.instant();
        for (String route : java.util.List.of(
                "/api/v1/pnl?from=" + now.minus(Duration.ofHours(2)) + "&to=" + now + "&",
                "/api/v1/pnl/by-mode?",
                "/api/v1/ledger?")) {
            for (String parameter : java.util.List.of("userId=" + other.userId(), "tenantId=" + other.tenantId())) {
                MockHttpServletResponse response = read(person, get(route + parameter));
                assertThat(response.getStatus()).as(route + parameter).isEqualTo(400);
                assertThat(body(response).get("code").asText()).isEqualTo("VALIDATION_FAILED");
            }
        }
    }

    // ---------------------------------------------------------------- the comparison

    @Test
    void theComparisonThatRunsOutOfTimeIsUnavailableCountedAndTheReportThatFollowsStillAnswers() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        snapshot(person, now.minus(Duration.ofHours(26)), "1.000000");
        double before = meters.counter(PaperPeriodComparison.UNKNOWN_COUNTER, "reason", "TIMEOUT")
                .count();

        MockHttpServletResponse response;
        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table pnl_snapshot in access exclusive mode");
            }
            response = read(person, get(comparisonRoute(now)));
            blocker.rollback();
        }

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        JsonNode body = body(response);
        assertThat(body.get("comparison").get("current").get("reason").asText()).isEqualTo("UNAVAILABLE");
        assertThat(body.get("comparison").get("previous").get("reason").asText())
                .isEqualTo("UNAVAILABLE");
        assertThat(body.get("comparison").toString()).doesNotContain("amount");
        assertThat(body.get("realized").asText())
                .as("the report read after it in the same transaction")
                .isNotBlank();
        assertThat(meters.counter(PaperPeriodComparison.UNKNOWN_COUNTER, "reason", "TIMEOUT")
                        .count())
                .isEqualTo(before + 1);
    }

    @Test
    void theComparisonReadsTheSnapshotsInAtMostTwoStatementsWhateverTheWindow() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        for (int hour = 0; hour < 200; hour++) {
            snapshot(person, now.minus(Duration.ofHours(hour)), String.valueOf(hour) + ".000000");
        }

        CountingDataSourceConfig.LOG.clear();
        MockHttpServletResponse today = read(person, get(comparisonRoute(now)));
        long forToday = CountingDataSourceConfig.LOG.count("from pnl_snapshot");
        CountingDataSourceConfig.LOG.clear();
        MockHttpServletResponse week = read(
                person,
                get("/api/v1/pnl?from=" + now.minus(Duration.ofDays(7)) + "&to=" + now + "&previousFrom="
                        + now.minus(Duration.ofDays(8)) + "&previousTo=" + now.minus(Duration.ofDays(7))));
        long forTheWeek = CountingDataSourceConfig.LOG.count("from pnl_snapshot");
        CountingDataSourceConfig.LOG.clear();
        read(person, get("/api/v1/pnl?from=" + now.minus(Duration.ofHours(2)) + "&to=" + now));
        long without = CountingDataSourceConfig.LOG.count("from pnl_snapshot");

        assertThat(today.getStatus()).isEqualTo(200);
        assertThat(week.getStatus()).isEqualTo(200);
        assertThat(forToday).isLessThanOrEqualTo(2);
        assertThat(forTheWeek).isLessThanOrEqualTo(2);
        assertThat(without).as("no comparison, no read of the snapshots").isZero();
        assertThat(body(week).get("comparison").get("current").get("amount").asText())
                .isEqualTo("-168.000000");
    }

    // ---------------------------------------------------------------- the count of the PAPER orders

    @Test
    void thePaperBlockCountsTheExecutionsOfThePersonInOneStatementAndNeverThoseOfAnother() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        Instant now = clock.instant();
        UUID bot = paperAccount(person);
        UUID theirs = paperAccount(other);
        fill(person, bot, "MintU3Count", now.minus(Duration.ofHours(3)));
        fill(person, bot, "MintU3Count", now.minus(Duration.ofHours(1)));
        fill(other, theirs, "MintU3Count", now.minus(Duration.ofHours(1)));
        fill(other, theirs, "MintU3Count", now.minus(Duration.ofHours(1)));
        fill(other, theirs, "MintU3Count", now.minus(Duration.ofHours(1)));

        CountingDataSourceConfig.LOG.clear();
        JsonNode all = body(read(person, get("/api/v1/pnl/by-mode?market=PAPER")));
        long statements = CountingDataSourceConfig.LOG.count("select count(*) from fill f");
        JsonNode range = body(read(
                person,
                get("/api/v1/pnl/by-mode?market=PAPER&period=RANGE&from=" + now.minus(Duration.ofHours(2)) + "&to="
                        + now)));

        assertThat(all.get("paper").get("paperOrders").get("kind").asText()).isEqualTo("KNOWN");
        assertThat(all.get("paper").get("paperOrders").get("count").asLong()).isEqualTo(2);
        assertThat(range.get("paper").get("paperOrders").get("count").asLong()).isEqualTo(1);
        assertThat(statements).isEqualTo(1);
    }

    @Test
    void theCountThatRunsOutOfTimeIsUnknownCountedAndTheNextReadOfTheTransactionAnswers() throws Exception {
        Principal person = principal(signIn(false, false));
        double before = meters.counter(PaperOrdersQuery.UNKNOWN_COUNTER).count();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table fill in access exclusive mode");
            }
            Object[] seen = transaction.execute(status -> {
                PaperOrders orders = paperOrders.count(person, PnlWindow.all());
                long tenants = jdbc.sql("select count(*) from tenant where tenant_id = :t")
                        .param("t", person.tenantId())
                        .query(Long.class)
                        .single();
                return new Object[] {orders, tenants};
            });
            blocker.rollback();

            assertThat(seen[0]).isEqualTo(new PaperOrders.Unknown("TIMEOUT"));
            assertThat(seen[1]).as("the transaction of the caller goes on").isEqualTo(1L);
        }
        assertThat(meters.counter(PaperOrdersQuery.UNKNOWN_COUNTER).count()).isEqualTo(before + 1);
        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.empty(), Optional.empty()))
                .isEqualTo(new PaperCountRead.Available(0));
    }

    // ---------------------------------------------------------------- the symbols of the ledger

    @Test
    void theLedgerCarriesTheKnownSymbolTheUnknownOneAndNothingOnTheUsdEntryNeverAnotherPersons() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        Instant now = clock.instant();
        String knownMint = SyntheticIds.mint();
        String unknownMint = SyntheticIds.mint();
        String theirMint = SyntheticIds.mint();
        token(knownMint, "TOKA");
        token(theirMint, "THEIRS");
        UUID bot = paperAccount(person);
        UUID theirs = paperAccount(other);
        entry(person, bot, "FUNDING", "1000.000000", "FUNDING:" + bot, now.minusSeconds(300));
        UUID known = fill(person, bot, knownMint, now.minusSeconds(200));
        entry(person, bot, "TRADE_COST", "-10.000000", known.toString(), now.minusSeconds(200));
        UUID unknown = fill(person, bot, unknownMint, now.minusSeconds(100));
        entry(person, bot, "TRADE_COST", "-5.000000", unknown.toString(), now.minusSeconds(100));
        UUID their = fill(other, theirs, theirMint, now.minusSeconds(50));
        entry(other, theirs, "TRADE_COST", "-7.000000", their.toString(), now.minusSeconds(50));

        MockHttpServletResponse response = read(person, get("/api/v1/ledger?limit=100"));
        JsonNode items = body(response).get("items");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).doesNotContain("THEIRS").doesNotContain(theirMint);
        assertThat(items).hasSize(3);
        assertThat(items.get(0).get("tokenSymbol").get("kind").asText()).isEqualTo("UNKNOWN");
        assertThat(items.get(0).get("tokenSymbol").has("symbol")).isFalse();
        assertThat(items.get(1).get("tokenSymbol").get("kind").asText()).isEqualTo("KNOWN");
        assertThat(items.get(1).get("tokenSymbol").get("symbol").asText()).isEqualTo("TOKA");
        assertThat(items.get(2).get("type").asText()).isEqualTo("FUNDING");
        assertThat(items.get(2).has("tokenSymbol"))
                .as("an entry in US$ has no symbol")
                .isFalse();
    }

    @Test
    void theSymbolsAreOneReadPerPageWithOneAndWithAHundredEntries() throws Exception {
        Person one = signIn(false, false);
        Person hundred = signIn(false, false);
        Instant now = clock.instant();
        UUID single = paperAccount(one);
        UUID oneOrder = fill(one, single, SyntheticIds.mint(), now.minusSeconds(10));
        entry(one, single, "TRADE_COST", "-1.000000", oneOrder.toString(), now.minusSeconds(10));
        UUID many = paperAccount(hundred);
        for (int index = 0; index < 100; index++) {
            String mint = SyntheticIds.mint();
            token(mint, "T" + index);
            UUID order = fill(hundred, many, mint, now.minusSeconds(1_000 - index));
            entry(hundred, many, "TRADE_COST", "-1.000000", order.toString(), now.minusSeconds(1_000 - index));
        }

        CountingDataSourceConfig.LOG.clear();
        assertThat(read(one, get("/api/v1/ledger?limit=100")).getStatus()).isEqualTo(200);
        long withOne = CountingDataSourceConfig.LOG.count("from token t");
        CountingDataSourceConfig.LOG.clear();
        JsonNode page = body(read(hundred, get("/api/v1/ledger?limit=100")));
        long withHundred = CountingDataSourceConfig.LOG.count("from token t");

        assertThat(withOne).isEqualTo(1);
        assertThat(withHundred).isEqualTo(1);
        assertThat(page.get("items")).hasSize(100);
        page.get("items")
                .forEach(item ->
                        assertThat(item.get("tokenSymbol").get("kind").asText()).isEqualTo("KNOWN"));
    }

    @Test
    void theReadOfSymbolsThatRunsOutOfTimeIsUnknownCountedAndTheNextReadOfTheTransactionAnswers() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        String mint = SyntheticIds.mint();
        token(mint, "TOKB");
        UUID bot = paperAccount(person);
        UUID order = fill(person, bot, mint, now.minusSeconds(10));
        entry(person, bot, "TRADE_COST", "-1.000000", order.toString(), now.minusSeconds(10));
        Principal principal = principal(person);
        double before = meters.counter(LedgerTokenSymbols.UNKNOWN_COUNTER, "reason", "TIMEOUT")
                .count();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        MockHttpServletResponse response;
        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table token in access exclusive mode");
            }
            Object[] seen = transaction.execute(status -> {
                var entries = readModel
                        .entries(principal.tenantId(), principal.userId(), Optional.empty(), Optional.empty(), 20)
                        .items();
                Optional<Map<TokenId, String>> read = symbols.of(entries);
                long tenants = jdbc.sql("select count(*) from tenant where tenant_id = :t")
                        .param("t", principal.tenantId())
                        .query(Long.class)
                        .single();
                return new Object[] {read, tenants};
            });
            response = read(person, get("/api/v1/ledger"));
            blocker.rollback();

            assertThat(seen[0]).isEqualTo(Optional.empty());
            assertThat(seen[1]).as("the transaction of the caller goes on").isEqualTo(1L);
        }

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response)
                        .get("items")
                        .get(0)
                        .get("tokenSymbol")
                        .get("kind")
                        .asText())
                .isEqualTo("UNKNOWN");
        assertThat(meters.counter(LedgerTokenSymbols.UNKNOWN_COUNTER, "reason", "TIMEOUT")
                        .count())
                .isEqualTo(before + 2);
        assertThat(body(read(person, get("/api/v1/ledger")))
                        .get("items")
                        .get(0)
                        .get("tokenSymbol")
                        .get("symbol")
                        .asText())
                .as("once the lock is gone the symbol is known again")
                .isEqualTo("TOKB");
    }

    @Test
    void symbolsOfOrFailLetsTheFailureGoUpWhileTheSymbolsOfTheFiscalExportStillSwallowIt() throws Exception {
        String mint = SyntheticIds.mint();
        token(mint, "TOKC");
        TokenId token = new TokenId("solana", mint);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        assertThat(marketData.symbolsOfOrFail(Set.of(token))).containsEntry(token, "TOKC");
        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table token in access exclusive mode");
            }
            Object failed = transaction.execute(status -> {
                jdbc.sql("set local statement_timeout = 200").update();
                try {
                    marketData.symbolsOfOrFail(Set.of(token));
                    return "no failure";
                } catch (DataAccessException failure) {
                    return failure;
                }
            });
            Object swallowed = transaction.execute(status -> {
                jdbc.sql("set local statement_timeout = 200").update();
                return marketData.symbolsOf(Set.of(token));
            });
            blocker.rollback();

            assertThat(failed).isInstanceOf(DataAccessException.class);
            assertThat(swallowed).isEqualTo(Map.of());
        }
    }

    // ---------------------------------------------------------------- the creation of the account

    @Test
    void theAccountCarriesTheCreationOfThePersonOfTheTokenOnly() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        jdbc.sql("update app_user set created_at = :at where user_id = :u")
                .param("at", Timestamp.from(Instant.parse("2026-10-01T09:30:00Z")))
                .param("u", other.userId())
                .update();
        Instant created = jdbc.sql("select created_at from app_user where user_id = :u")
                .param("u", person.userId())
                .query(Timestamp.class)
                .single()
                .toInstant();

        MockHttpServletResponse response = read(person, get("/api/v1/account"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(Instant.parse(body(response).get("createdAt").asText())).isEqualTo(created);
        assertThat(response.getContentAsString()).doesNotContain("2026-10-01T09:30");
    }

    // ---------------------------------------------------------------- rows

    private static String comparisonRoute(Instant now) {
        return "/api/v1/pnl?from=" + now.minus(Duration.ofHours(2)) + "&to=" + now + "&previousFrom="
                + now.minus(Duration.ofHours(26)) + "&previousTo=" + now.minus(Duration.ofHours(24));
    }

    private void snapshot(Person person, Instant hour, String amount) {
        jdbc.sql("""
                        insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason,
                          recorded_at)
                        values (:tenant, :user, :hour, 'PAPER', 'KNOWN', :amount, null, :hour)""")
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("hour", Timestamp.from(hour))
                .param("amount", new BigDecimal(amount))
                .update();
    }

    private UUID paperAccount(Person person) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into paper_account (bot_id, tenant_id, owner_user_id, mode, status, created_at)
                        values (:bot, :tenant, :user, 'PAPER', 'OPEN', :at)""")
                .param("bot", botId)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("at", Timestamp.from(clock.instant().minus(Duration.ofDays(1))))
                .update();
        return botId;
    }

    /** A filled PAPER buy of {@code mint} at {@code at}; returns its order id (the reference of its entries). */
    private UUID fill(Person person, UUID botId, String mint, Instant at) {
        UUID orderId = UUID.randomUUID();
        jdbc.sql("""
                        insert into paper_order (order_id, tenant_id, owner_user_id, bot_id, mode, decision_id,
                          idempotency_key, content_digest, kind, side, chain, token_mint, requested_quantity,
                          limits_version, status, not_filled_reason, created_at)
                        values (:order, :tenant, :user, :bot, 'PAPER', :decision, :key, :digest, 'TRADE', 'BUY',
                          'solana', :mint, 1, 1, 'FILLED', null, :at)""")
                .param("order", orderId)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("bot", botId)
                .param("decision", UUID.randomUUID())
                .param("key", "u3-reads-" + orderId)
                .param("digest", "0".repeat(64))
                .param("mint", mint)
                .param("at", Timestamp.from(at))
                .update();
        jdbc.sql("""
                        insert into fill (fill_id, order_id, tenant_id, owner_user_id, bot_id, mode, chain, token_mint,
                          filled_quantity, reference_price, quoted_price, fill_price, spread_pct, impact_pct,
                          slippage_pct, liquidity_consumed_pct, liquidity_used, gross_amount, fees, realized,
                          market_source, market_observed_at, simulation_policy_version, filled_at)
                        values (gen_random_uuid(), :order, :tenant, :user, :bot, 'PAPER', 'solana', :mint, 1, 1, 1,
                          1, 0, 0, 0, 0, 1000, 1, 0.010000, null, 'sim-u3', :at, 'v1', :at)""")
                .param("order", orderId)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("bot", botId)
                .param("mint", mint)
                .param("at", Timestamp.from(at))
                .update();
        return orderId;
    }

    private void entry(Person person, UUID botId, String type, String amount, String reference, Instant at) {
        jdbc.sql("""
                        insert into ledger_entry (entry_id, tenant_id, owner_user_id, bot_id, mode, type, asset, amount,
                          reference_id, compensates_entry_id, created_at)
                        values (gen_random_uuid(), :tenant, :user, :bot, 'PAPER', :type, 'USDC', :amount, :reference,
                          null, :at)""")
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("bot", botId)
                .param("type", type)
                .param("amount", new BigDecimal(amount))
                .param("reference", reference)
                .param("at", Timestamp.from(at))
                .update();
    }

    private void token(String mint, String symbol) {
        jdbc.sql("""
                        insert into token (chain, mint, symbol, decimals, first_seen_at)
                        values ('solana', :mint, :symbol, 6, :at)""")
                .param("mint", mint)
                .param("symbol", symbol)
                .param("at", Timestamp.from(clock.instant().minus(Duration.ofDays(1))))
                .update();
    }
}
