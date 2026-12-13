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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261211-canvas-charts U2, Step 7 (C2; BR1.2 to BR1.5, BR1.7; NFR2.3): the list of the scanner through the whole chain
 * over real PostgreSQL: every line carries {@code change24h}, KNOWN with the ratio of 8 decimals and the reference of
 * the source of the price shown, or UNKNOWN with the reason; the accepted orders do not change.
 */
class ScannerListChange24hIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private MarketStore store;

    private String guest;
    private SourceRef source;

    @BeforeEach
    void signIn() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        guest = auth.accessToken(auth.login(wallet));
        source = new SourceRef("ch-" + UUID.randomUUID().toString().substring(0, 8), "Variação", true);
        store.registerSource(source, Duration.ofSeconds(30));
        store.updateSourceStatus(
                source.sourceId(), State.OK, Optional.empty(), clock.instant(), Optional.of(clock.instant()));
    }

    /** A listed token whose current price is {@code price} observed {@code age} ago. */
    private TokenId token(String price, Duration age) {
        TokenId token = new TokenId("solana", SyntheticIds.mint());
        Instant now = clock.instant();
        store.upsertToken(new TokenInfo(token, "CHG", null, 6), now);
        Instant at = now.minus(age);
        store.upsertObservation(
                token,
                source.sourceId(),
                MarketField.PRICE,
                new MarketValue.Known(new BigDecimal(price), source, at, false),
                at);
        return token;
    }

    private void sample(TokenId token, String value, Duration age) {
        Instant at = clock.instant().minus(age);
        store.insertSample(
                token,
                source.sourceId(),
                MarketField.PRICE,
                new MarketValue.Known(new BigDecimal(value), source, at, false),
                at);
    }

    private MockHttpServletResponse list(String query) throws Exception {
        return mvc.perform(get("/api/v1/scanner/tokens" + query).header("Authorization", "Bearer " + guest))
                .andReturn()
                .getResponse();
    }

    private Map<String, JsonNode> changesByMint() throws Exception {
        MockHttpServletResponse response = list("?limit=100&sourceId=" + source.sourceId());
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        Map<String, JsonNode> changes = new HashMap<>();
        json.readTree(response.getContentAsString())
                .get("items")
                .forEach(row -> changes.put(row.get("mint").asText(), row.get("change24h")));
        return changes;
    }

    @Test
    void everyLineCarriesTheChangeKnownOrUnknownWithItsReason() throws Exception {
        TokenId rising = token("0.0110", Duration.ofSeconds(30));
        sample(rising, "0.0100", Duration.ofHours(23).plusMinutes(55));
        TokenId withoutReference = token("0.0110", Duration.ofSeconds(30));
        sample(withoutReference, "0.0100", Duration.ofHours(23).plusMinutes(40));
        TokenId stale = token("0.0110", Duration.ofMinutes(6));
        sample(stale, "0.0100", Duration.ofHours(23).plusMinutes(55));
        TokenId zero = token("0.0110", Duration.ofSeconds(30));
        sample(zero, "0", Duration.ofHours(24));

        Map<String, JsonNode> changes = changesByMint();

        assertThat(changes.get(rising.mint()).get("status").asText()).isEqualTo("KNOWN");
        assertThat(changes.get(rising.mint()).get("ratio").asText()).isEqualTo("0.10000000");
        assertThat(Instant.parse(
                        changes.get(rising.mint()).get("referenceObservedAt").asText()))
                .isEqualTo(clock.instant().minus(Duration.ofHours(23).plusMinutes(55)));
        assertThat(changes.get(withoutReference.mint()).get("reason").asText()).isEqualTo("NO_REFERENCE");
        assertThat(changes.get(stale.mint()).get("reason").asText()).isEqualTo("NO_CURRENT_PRICE");
        assertThat(changes.get(zero.mint()).get("reason").asText()).isEqualTo("NON_POSITIVE_REFERENCE");
        assertThat(changes.values())
                .allSatisfy(change -> assertThat(change.get("status").asText()).isIn("KNOWN", "UNKNOWN"));
        assertThat(changes.get(withoutReference.mint()).has("ratio")).isFalse();
    }

    @Test
    void theChangeIsNoNewOrderOfTheList() throws Exception {
        token("0.0110", Duration.ofSeconds(30));

        MockHttpServletResponse refused = list("?sort=CHANGE_24H");

        assertThat(refused.getStatus()).isEqualTo(400);
        assertThat(json.readTree(refused.getContentAsString()).get("code").asText())
                .isEqualTo("VALIDATION_FAILED");
        for (String sort : new String[] {"AGE", "LIQUIDITY", "VOLUME_24H", "HOLDERS", "RISK_SCORE"}) {
            assertThat(list("?sort=" + sort + "&sourceId=" + source.sourceId()).getStatus())
                    .as(sort)
                    .isEqualTo(200);
        }
    }
}
