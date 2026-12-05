package com.memetrade.marketdata.infra.coingecko;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.decision.api.SelectionInput;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.DiscoverySelection;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery.ListedRisk;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketListingQuery.Position;
import com.memetrade.marketdata.api.MarketRiskInputs.TokenInputs;
import com.memetrade.marketdata.api.MarketSourceAdapter.FetchRequest;
import com.memetrade.marketdata.api.MarketSourceAdapter.FetchResult;
import com.memetrade.marketdata.api.MarketSourceAdapter.Observation;
import com.memetrade.marketdata.api.MarketSourceAdapter.TokenInfo;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.UnknownReason;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoCallException.Kind;
import com.memetrade.riskassessment.domain.RiskComputation;
import com.memetrade.riskassessment.domain.RiskEvaluator;
import com.memetrade.riskassessment.domain.WeightsV1;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 261201-bot-delete-discovery U5, Step 17 (FR3.5; BR5.1, BR5.2; NFR3.12, NFR7.2; security-design.md SD-6,
 * reliability-design.md RD-6): the recorded sample of the CoinGecko listing, shared by the manual recorder
 * ({@code CoinGeckoSampleRecorder}) and by the test that the founder commits with the sample
 * ({@code apps/api/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java}).
 *
 * <p>The file keeps only the JSON bodies of the public answers, the route and the path of each call and the time of the
 * recording; never the key nor a header. The replay goes through the REAL reader of the collector
 * ({@link CoinGeckoAdapter}) with an HTTP double that answers from the file, then through the selection of the
 * discovery ({@link DiscoverySelection}) with the default filter version 1 and the same {@code unknown} rule, and the
 * risk of each token is calculated with the weights version 1. No network, numbers as {@link BigDecimal}.
 */
public final class CoinGeckoSample {

    /** Where the founder's recording lives (LF line endings, .gitattributes). */
    public static final Path FILE = Path.of("src", "test", "resources", "discovery", "coingecko-sample.json");

    /** The header of the key of the plan; the sample test proves it never reaches the file. */
    public static final String KEY_HEADER = "x-cg-pro-api-key";

    private static final ObjectMapper JSON = CoinGeckoHttp.jsonMapper();
    private static final Pattern MINT_IN_PATH = Pattern.compile("/tokens/([1-9A-HJ-NP-Za-km-z]{32,44})/");
    private static final Pattern PRICE_MINTS = Pattern.compile("/token_price/([^?]+)");

    /** The default filter version 1 of the migration 0028 (BR3.1 of the U1). */
    public static final List<SelectionRule> VERSION_ONE = List.of(
            new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, new BigDecimal("50000")),
            new SelectionRule(SelectionRule.Field.VOLUME_24H, SelectionRule.Operator.GTE, new BigDecimal("100000")),
            new SelectionRule(SelectionRule.Field.HOLDERS, SelectionRule.Operator.GTE, new BigDecimal("200")),
            new SelectionRule(SelectionRule.Field.AGE_MINUTES, SelectionRule.Operator.GTE, new BigDecimal("60")),
            new SelectionRule(SelectionRule.Field.RISK_SCORE, SelectionRule.Operator.LTE, new BigDecimal("69")));

    private CoinGeckoSample() {}

    /** One recorded call: its route, the path and query it asked for, and the body it got. */
    public record Call(String route, String path, JsonNode body) {}

    /**
     * What the replay gives.
     *
     * @param tokens every token the reader built from the sample, with its risk
     * @param coverage per market field of the filter, how many tokens have it known
     * @param selection the selection of the discovery with the version 1
     */
    public record Replay(List<ListedToken> tokens, Map<MarketField, Integer> coverage, SelectionResult selection) {}

    /** Writes the sample with LF line endings and nothing but the public bodies. */
    public static void write(Path file, Instant recordedAt, List<Call> calls) throws IOException {
        ObjectNode root = JSON.createObjectNode();
        root.put("recordedAt", recordedAt.toString());
        root.put("source", "coingecko");
        ArrayNode list = root.putArray("calls");
        for (Call call : calls) {
            ObjectNode node = list.addObject();
            node.put("route", call.route());
            node.put("path", call.path());
            node.set("body", call.body());
        }
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter().withObjectIndenter(new DefaultIndenter("  ", "\n"));
        printer.indentArraysWith(new DefaultIndenter("  ", "\n"));
        Files.createDirectories(file.getParent());
        Files.writeString(file, JSON.writer(printer).writeValueAsString(root) + "\n", StandardCharsets.UTF_8);
    }

    public static List<Call> read(Path file) throws IOException {
        JsonNode root = JSON.readTree(Files.readString(file, StandardCharsets.UTF_8));
        List<Call> calls = new ArrayList<>();
        for (JsonNode call : root.path("calls")) {
            calls.add(new Call(call.path("route").asText(), call.path("path").asText(), call.path("body")));
        }
        return calls;
    }

    public static Instant recordedAt(Path file) throws IOException {
        return Instant.parse(JSON.readTree(Files.readString(file, StandardCharsets.UTF_8))
                .path("recordedAt")
                .asText());
    }

    /**
     * Runs the reader of the collector over the sample until every detail was read, then the selection of the
     * discovery. "Now" is the time of the recording, so the ages are the ones of the day of the recording.
     */
    public static Replay replay(Path file) throws IOException {
        List<Call> calls = read(file);
        Instant start = recordedAt(file);
        MutableClock clock = new MutableClock(start);
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        // The limits of the plan per minute are not what the replay measures: room for every call of the sample in one
        // round, and the monthly budget of the plan (an unlimited one would never leave the conservative mode).
        CallBudget budget =
                new CallBudget("coingecko", 1_000, 1_000, 450_000, new CallBudgetTest.MemoryUsage(), clock, meters);
        CoinGeckoAdapter adapter = new CoinGeckoAdapter(
                CoinGeckoProperties.defaults(),
                new ReplayHttp(calls),
                budget,
                clock,
                new CoinGeckoMetrics(meters, "coingecko"));
        Map<TokenId, Map<MarketField, MarketValue>> observed = new LinkedHashMap<>();
        Map<TokenId, TokenInfo> infos = new HashMap<>();
        for (int round = 0; round < 3; round++) {
            FetchResult result = adapter.fetch(new FetchRequest(clock.instant()));
            result.tokens().forEach(info -> infos.put(info.token(), info));
            for (Observation observation : result.observations()) {
                observed.computeIfAbsent(observation.token(), token -> new EnumMap<>(MarketField.class))
                        .put(observation.field(), observation.value());
            }
            clock.advance(Duration.ofSeconds(1));
        }
        Instant now = clock.instant();
        List<ListedToken> tokens = new ArrayList<>();
        Map<MarketField, Integer> coverage = new EnumMap<>(MarketField.class);
        for (MarketField field :
                List.of(MarketField.LIQUIDITY, MarketField.VOLUME_24H, MarketField.HOLDERS, MarketField.CREATED_AT)) {
            coverage.put(field, 0);
        }
        observed.forEach((token, values) -> {
            Map<MarketField, ResolvedField> fields = new EnumMap<>(MarketField.class);
            values.forEach((field, value) -> fields.put(field, ResolvedField.of(value)));
            coverage.replaceAll((field, total) -> values.get(field) instanceof MarketValue.Known ? total + 1 : total);
            tokens.add(listed(token, infos.get(token), fields));
        });
        SelectionResult selection = DiscoverySelection.select(new SelectionInput(
                SelectionKind.DISCOVERY,
                SelectionStatus.READ,
                Optional.of(1),
                VERSION_ONE,
                List.of(),
                tokens,
                List.of(),
                now));
        return new Replay(List.copyOf(tokens), coverage, selection);
    }

    /** A token as the listing gives it to the cycle, with the risk calculated by the weights version 1. */
    private static ListedToken listed(TokenId token, TokenInfo info, Map<MarketField, ResolvedField> fields) {
        RiskComputation risk = RiskEvaluator.evaluate(
                        WeightsV1.weights(),
                        new TokenInputs(
                                token,
                                false,
                                fields,
                                new MarketValue.Unknown(UnknownReason.NOT_YET_OBSERVED, Optional.empty())))
                .computation();
        ListedRisk listedRisk = new ListedRisk(
                Optional.of(risk.available() ? "AVAILABLE" : "UNAVAILABLE"),
                risk.score(),
                risk.band().map(Enum::name),
                risk.unavailableReason().map(Enum::name),
                Optional.of(risk.weightSetVersion()));
        return new ListedToken(
                token,
                info == null ? null : info.symbol(),
                info == null ? null : info.name(),
                fields,
                listedRisk,
                new Position(Optional.empty(), token.mint(), token.chain()));
    }

    /** The real client of the collector, answering from the sample: no network. */
    static final class ReplayHttp extends CoinGeckoHttp {

        private final List<Call> calls;

        ReplayHttp(List<Call> calls) {
            super(
                    "http://sample.invalid/api/v3",
                    KEY_HEADER,
                    "sample-replay-not-a-key",
                    Duration.ofSeconds(1),
                    Duration.ofSeconds(1));
            this.calls = List.copyOf(calls);
        }

        @Override
        JsonNode get(Route route, String pathAndQuery) {
            for (Call call : calls) {
                if (call.route().equals(route.label()) && call.path().equals(pathAndQuery)) {
                    return call.body();
                }
            }
            if (route == Route.TOKEN_PRICES) {
                return prices(pathAndQuery);
            }
            Matcher mint = MINT_IN_PATH.matcher(pathAndQuery);
            if (mint.find()) {
                for (Call call : calls) {
                    if (call.route().equals(route.label()) && call.path().contains("/" + mint.group(1) + "/")) {
                        return call.body();
                    }
                }
            }
            throw CoinGeckoCallException.of(Kind.CLIENT_ERROR, route.label(), "not in the sample");
        }

        /** A price batch that the recording made in another grouping: the recorded values of each mint, merged. */
        private JsonNode prices(String pathAndQuery) {
            Matcher matcher = PRICE_MINTS.matcher(pathAndQuery);
            if (!matcher.find()) {
                throw CoinGeckoCallException.of(Kind.CLIENT_ERROR, Route.TOKEN_PRICES.label(), "no mints");
            }
            ObjectNode root = JSON.createObjectNode();
            ObjectNode attributes = root.putObject("data").putObject("attributes");
            for (String map : List.of("h24_volume_usd", "total_reserve_in_usd", "token_prices")) {
                ObjectNode merged = attributes.putObject(map);
                for (String mint : matcher.group(1).split(",")) {
                    for (Call call : calls) {
                        JsonNode value = call.body()
                                .path("data")
                                .path("attributes")
                                .path(map)
                                .path(mint);
                        if (call.route().equals(Route.TOKEN_PRICES.label()) && !value.isMissingNode()) {
                            merged.set(mint, value);
                        }
                    }
                }
            }
            return root;
        }
    }

    /** The real client that keeps each answer for the sample; the key goes only in its header. */
    static final class RecordingHttp extends CoinGeckoHttp {

        private final List<Call> recorded = new ArrayList<>();

        RecordingHttp(String baseUrl, String apiKey) {
            super(baseUrl, KEY_HEADER, apiKey, Duration.ofSeconds(2), Duration.ofSeconds(10));
        }

        @Override
        JsonNode get(Route route, String pathAndQuery) {
            JsonNode body = super.get(route, pathAndQuery);
            recorded.add(new Call(route.label(), pathAndQuery, body));
            return body;
        }

        List<Call> recorded() {
            return List.copyOf(recorded);
        }
    }
}
