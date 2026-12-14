package com.memetrade.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketSourceAdapter.TokenInfo;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.SourceRef;
import com.memetrade.marketdata.api.SourceStatus.State;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.domain.MarketStore;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261213-canvas-fidelity U2, Step 3 (C1, C2; BR1.1 to BR1.8; NFR8.2, NFR8.3, NFR8.5, NFR8.7, NFR8.8): the token search
 * of the scanner list through the whole chain over real PostgreSQL with the migrations of the application. Every token
 * comes from a source of its own, so each request narrows to this test with {@code sourceId}; symbols and mints are
 * fictitious.
 */
class ScannerSearchIT extends AbstractPostgresIT {

    private static final String BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private MarketStore store;

    private AuthFlow auth;
    private String guest;
    private SourceRef source;

    @BeforeEach
    void signIn() throws Exception {
        auth = new AuthFlow(mvc, json);
        guest = signInNewGuest();
        source = new SourceRef("sr-" + UUID.randomUUID().toString().substring(0, 8), "Busca", true);
        store.registerSource(source, Duration.ofSeconds(30));
        store.updateSourceStatus(
                source.sourceId(), State.OK, Optional.empty(), clock.instant(), Optional.of(clock.instant()));
    }

    private String signInNewGuest() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        return auth.accessToken(auth.login(wallet));
    }

    /** A listed token of the source of this test with a known price and, when given, a known liquidity. */
    private TokenId token(String symbol, String liquidity) {
        TokenId token = new TokenId("solana", SyntheticIds.mint());
        Instant now = clock.instant();
        store.upsertToken(new TokenInfo(token, symbol, null, 6), now);
        observe(token, MarketField.PRICE, "0.01");
        if (liquidity != null) {
            observe(token, MarketField.LIQUIDITY, liquidity);
        }
        return token;
    }

    private void observe(TokenId token, MarketField field, String value) {
        Instant at = clock.instant().minusSeconds(10);
        store.upsertObservation(
                token, source.sourceId(), field, new MarketValue.Known(new BigDecimal(value), source, at, false), at);
    }

    /**
     * A read of the list narrowed to the source of this test; {@code pairs} are name and value, set as request
     * parameters (never written in the address by hand, so {@code $}, spaces and {@code +} travel as they are).
     */
    private MockHttpServletResponse list(String token, String... pairs) throws Exception {
        java.util.Map<String, String> params = new java.util.LinkedHashMap<>();
        params.put("limit", "100");
        params.put("sourceId", source.sourceId());
        for (int i = 0; i < pairs.length; i += 2) {
            params.put(pairs[i], pairs[i + 1]);
        }
        var request = get("/api/v1/scanner/tokens").header("Authorization", "Bearer " + token);
        params.forEach(request::param);
        return mvc.perform(request).andReturn().getResponse();
    }

    private JsonNode page(String search, String... extra) throws Exception {
        String[] pairs = new String[extra.length + 2];
        pairs[0] = "search";
        pairs[1] = search;
        System.arraycopy(extra, 0, pairs, 2, extra.length);
        MockHttpServletResponse response = list(guest, pairs);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return json.readTree(response.getContentAsString());
    }

    private List<String> symbols(String search) throws Exception {
        List<String> symbols = new ArrayList<>();
        page(search).get("items").forEach(row -> symbols.add(row.get("symbol").asText()));
        return symbols;
    }

    private List<String> mints(String search) throws Exception {
        List<String> mints = new ArrayList<>();
        page(search).get("items").forEach(row -> mints.add(row.get("mint").asText()));
        return mints;
    }

    @Test
    void theTermMatchesTheStartOfTheSymbolWithoutCaseAndNeverTheSymbolUnknown() throws Exception {
        token("BONK", null);
        token("BOME", null);
        token("XBONK", null);
        token("unknown", null);
        token("UNKNOWN", null);

        assertThat(symbols("bo")).containsExactlyInAnyOrder("BONK", "BOME");
        assertThat(symbols("BoN")).containsExactly("BONK");
        assertThat(symbols(" bonk ")).as("the server trims the term").containsExactly("BONK");
        assertThat(symbols("onk")).as("only the start of the symbol").isEmpty();
        assertThat(symbols("unk")).as("the symbol unknown never matches").isEmpty();
        assertThat(symbols("unknown")).isEmpty();
    }

    @Test
    void theSignsAreLiteralsNeverWildcards() throws Exception {
        token("A_B", null);
        token("AXB", null);
        token("W.IF", null);
        token("WXIF", null);
        token("$WIF", null);
        token("XWIF", null);

        assertThat(symbols("a_")).containsExactly("A_B");
        assertThat(symbols("w.")).containsExactly("W.IF");
        assertThat(symbols("$")).containsExactly("$WIF");
    }

    @Test
    void aMintTermMatchesTheExactMintWithItsCase() throws Exception {
        TokenId wanted = token("MNTA", null);
        token("MNTB", null);
        String swapped = swapOneCase(wanted.mint());

        assertThat(mints(wanted.mint())).containsExactly(wanted.mint());
        assertThat(mints(swapped))
                .as("the same mint in another case does not match by the mint")
                .isEmpty();
        assertThat(mints(SyntheticIds.mint())).as("a mint that does not exist").isEmpty();
    }

    @Test
    void aMatchingTokenWithAnUnknownFieldIsNeverAFind() throws Exception {
        token("SRCHA", "5000");
        TokenId withoutLiquidity = token("SRCHB", null);

        JsonNode filtered = page("srch", "minLiquidity", "1000");
        JsonNode plain = page("srch");

        assertThat(filtered.get("items"))
                .extracting(row -> row.get("symbol").asText())
                .containsExactly("SRCHA");
        assertThat(filtered.get("total").asLong()).isEqualTo(1);
        assertThat(filtered.get("excludedByUnknown").asLong()).isEqualTo(1);
        JsonNode unknownRow = null;
        for (JsonNode row : plain.get("items")) {
            if (row.get("mint").asText().equals(withoutLiquidity.mint())) {
                unknownRow = row;
            }
        }
        assertThat(unknownRow)
                .as("without a filter it shows, with the field unknown")
                .isNotNull();
        assertThat(unknownRow.get("liquidity").get("status").asText()).isEqualTo("UNKNOWN");
        assertThat(plain.get("total").asLong()).isEqualTo(2);
    }

    @Test
    void twoAccountsGetTheSameAnswerAndATenantIdChangesNothing() throws Exception {
        token("ISOA", "10");
        token("ISOB", "20");
        String other = signInNewGuest();

        MockHttpServletResponse first = list(guest, "search", "iso");
        MockHttpServletResponse second =
                list(other, "search", "iso", "tenantId", UUID.randomUUID().toString());

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(200);
        JsonNode a = json.readTree(first.getContentAsString());
        JsonNode b = json.readTree(second.getContentAsString());
        assertThat(b.get("items")).isEqualTo(a.get("items"));
        assertThat(b.get("total")).isEqualTo(a.get("total"));
        assertThat(a.get("items").size()).isEqualTo(2);
    }

    @Test
    void anInvalidTermIsTheProblemDetailOfTodayWithoutTheValue() throws Exception {
        String term = "bo nk;--";

        MockHttpServletResponse refused = list(guest, "search", term, "minLiquidity", "-1");

        assertThat(refused.getStatus()).isEqualTo(400);
        assertThat(refused.getContentType()).contains("application/problem+json");
        JsonNode problem = json.readTree(refused.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(problem.get("correlationId").asText()).isNotBlank();
        assertThat(refused.getContentAsString()).doesNotContain("bo nk").doesNotContain(";--");
        assertThat(problem.get("fields").toString()).contains("search").contains("minLiquidity");
    }

    @Test
    void theNextPageOfASearchKeepsTheSearch() throws Exception {
        token("PAGA", null);
        token("PAGB", null);
        token("PAGC", null);

        JsonNode first = page("pag", "limit", "2");
        String cursor = first.get("nextCursor").asText();
        MockHttpServletResponse next = list(guest, "limit", "2", "search", "pag", "cursor", cursor);
        MockHttpServletResponse otherSearch = list(guest, "limit", "2", "search", "pa", "cursor", cursor);

        assertThat(next.getStatus()).isEqualTo(200);
        assertThat(json.readTree(next.getContentAsString()).get("items").size()).isEqualTo(1);
        assertThat(otherSearch.getStatus()).as("a cursor of another search").isEqualTo(400);
    }

    /** The same text with one letter of another case that is still Base58. */
    private static String swapOneCase(String mint) {
        char[] chars = mint.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            char swapped = Character.isUpperCase(c) ? Character.toLowerCase(c) : Character.toUpperCase(c);
            if (swapped != c && BASE58.indexOf(swapped) >= 0) {
                chars[i] = swapped;
                return new String(chars);
            }
        }
        throw new IllegalStateException("No letter of the mint can change its case");
    }
}
