package com.memetrade.marketdata.infra.simulated;

import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketSourceAdapter;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.SourceRef;
import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Simulated market source (FR4.1, C19): identifies itself as simulated, is fully deterministic for a seed and the
 * request time, never touches the network and only formats random bytes as SYNTHETIC mints.
 *
 * <p>U4: two instances, {@code sim-a} and {@code sim-b}. The first {@value #COMMON_TOKENS} tokens (or all, when fewer)
 * are the same in both (same chain + mint, generated from the shared seed) with the same base values; on those, sim-b
 * differs on purpose: every common token {@code k} with {@code k % 10 == 3} has a price 10% higher (beyond the 5%
 * tolerance), {@code k % 10 == 6} a liquidity 2% higher (within it) and {@code k % 10 == 7} no holders. The other
 * tokens belong to one source only. Mandatory cases of each source (kept from U1): token #0 without holders, token #1
 * with liquidity informed as 0, token #2 without creation time, tokens #3 and #4 sharing a symbol with different mints.
 * All values are exact decimals (never floating point).
 *
 * <p>U5 (load scenario {@code u5}, test profile only): with {@link Scenario#FREQUENT_SIGNALS} every token {@code i >= 5}
 * with {@code i % 10} in {1, 5, 9} (never a mandatory case nor a divergent one) follows a 30-minute saw: price +1% and
 * volume +5% of its own base per minute of the phase, with a liquidity of at least 1.000.000 USDC, then back to the
 * base. A 15-minute window then sees about +15% of price and +75% of volume (momentum entries) and the drop at the end
 * of the phase reaches the stop loss (exits). Same values in sim-a and sim-b for common tokens; {@link
 * Scenario#STANDARD} keeps the behaviour of U1 and U4 unchanged.
 *
 * <p>261113-trading-real-bot U4 (test profile only, {@code MarketDataConfig}): a source may also carry {@link Pinned}
 * tokens, appended AFTER the generated ones (so every index rule above is unchanged), each with the same fixed price,
 * liquidity, 24 h volume, holders and creation time on every fetch, observed at the time of the fetch (always fresh).
 * Used only to publish the mint of the recorded swap and the wrapped SOL in {@code sim-a}.
 */
public class SimulatedMarketSource implements MarketSourceAdapter {

    /** The values the simulated source produces; FREQUENT_SIGNALS exists only for the load scenario u5. */
    public enum Scenario {
        STANDARD,
        FREQUENT_SIGNALS
    }

    /**
     * A token with fixed values, published on every fetch after the generated tokens (U4, test profile only).
     *
     * @param info the identity, symbol, name and decimals of the token
     * @param price the dollar price of one whole token, above zero
     * @param liquidity the liquidity in dollars
     * @param volume24h the 24 h volume in dollars
     * @param holders the holders
     * @param age how long before the creation of the source the token was created
     */
    public record Pinned(
            TokenInfo info,
            BigDecimal price,
            BigDecimal liquidity,
            BigDecimal volume24h,
            BigDecimal holders,
            java.time.Duration age) {

        public Pinned {
            java.util.Objects.requireNonNull(info, "info");
            java.util.Objects.requireNonNull(age, "age");
            if (price == null || price.signum() <= 0) {
                throw new IllegalArgumentException("A pinned token needs a price above zero");
            }
            if (liquidity == null || volume24h == null || holders == null) {
                throw new IllegalArgumentException("A pinned token needs its liquidity, volume and holders");
            }
        }
    }

    static final int SIGNAL_PHASE_MINUTES = 30;
    static final long DISCOVERY_MIN_HOLDERS = 1_000L;
    private static final BigDecimal SIGNAL_MIN_LIQUIDITY = new BigDecimal("1000000.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public static final SourceRef SOURCE_A = new SourceRef("sim-a", "Fonte simulada A", true);
    public static final SourceRef SOURCE_B = new SourceRef("sim-b", "Fonte simulada B", true);

    /** The source of the U1 constructor; kept as sim-a so the U1 behaviour is unchanged. */
    public static final SourceRef SOURCE = SOURCE_A;

    public static final Map<String, SourceRef> KNOWN = Map.of("sim-a", SOURCE_A, "sim-b", SOURCE_B);
    public static final String CHAIN = "solana";
    public static final int COMMON_TOKENS = 50;
    static final int MIN_TOKENS = 5;

    private static final String[] SYMBOLS = {
        "BONK", "MOON", "WIF", "PEPE", "PEPE", "CAT", "FROG", "SHIB2", "TURBO", "GIGA"
    };
    private static final BigDecimal DIVERGENT_PRICE = new BigDecimal("1.10");
    private static final BigDecimal CLOSE_LIQUIDITY = new BigDecimal("1.02");

    private final SourceRef source;
    private final long seed;
    private final boolean isB;
    private final List<TokenInfo> tokens;
    private final List<Instant> creationTimes;
    private final Scenario scenario;
    private final List<Pinned> pinned;
    private final List<Instant> pinnedCreationTimes;

    /** U1 constructor: the sim-a source. */
    public SimulatedMarketSource(long seed, int tokenCount, Clock clock) {
        this(SOURCE_A, seed, tokenCount, clock);
    }

    public SimulatedMarketSource(SourceRef source, long seed, int tokenCount, Clock clock) {
        this(source, seed, tokenCount, clock, Scenario.STANDARD);
    }

    public SimulatedMarketSource(SourceRef source, long seed, int tokenCount, Clock clock, Scenario scenario) {
        this(source, seed, tokenCount, clock, scenario, List.of());
    }

    /** U4 (test profile only): with {@code pinned} tokens after the generated ones. */
    public SimulatedMarketSource(
            SourceRef source, long seed, int tokenCount, Clock clock, Scenario scenario, List<Pinned> pinned) {
        if (pinned == null) {
            throw new IllegalArgumentException("The pinned tokens are a list, possibly empty");
        }
        if (scenario == null) {
            throw new IllegalArgumentException("The simulated source needs a scenario");
        }
        this.scenario = scenario;
        if (tokenCount < MIN_TOKENS) {
            throw new IllegalArgumentException("The simulated source needs at least " + MIN_TOKENS + " tokens");
        }
        if (!KNOWN.containsValue(source)) {
            throw new IllegalArgumentException("Unknown simulated source " + source.sourceId());
        }
        this.source = source;
        this.seed = seed;
        this.isB = SOURCE_B.equals(source);
        Instant anchor = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Random common = new Random(seed);
        Random own = new Random(seed * 31 + source.sourceId().hashCode());
        List<TokenInfo> generated = new ArrayList<>();
        List<Instant> created = new ArrayList<>();
        int shared = Math.min(COMMON_TOKENS, tokenCount);
        for (int i = 0; i < tokenCount; i++) {
            Random random = i < shared ? common : own;
            byte[] mint = new byte[32];
            random.nextBytes(mint);
            mint[0] = (byte) (mint[0] | 0x01);
            String symbol = SYMBOLS[i % SYMBOLS.length];
            generated.add(new TokenInfo(
                    new TokenId(CHAIN, SyntheticMintEncoder.encode(mint)), symbol, symbol + " (simulado)", 6));
            created.add(i == 2 ? null : anchor.minus(3L + 7L * i + random.nextInt(5), ChronoUnit.MINUTES));
        }
        this.pinned = List.copyOf(pinned);
        List<Instant> pinnedCreated = new ArrayList<>();
        for (Pinned token : this.pinned) {
            if (generated.stream().anyMatch(t -> t.token().equals(token.info().token()))) {
                throw new IllegalArgumentException("A pinned token repeats a generated token");
            }
            generated.add(token.info());
            pinnedCreated.add(anchor.minus(token.age()));
        }
        this.tokens = List.copyOf(generated);
        this.creationTimes = created;
        this.pinnedCreationTimes = List.copyOf(pinnedCreated);
    }

    public static SimulatedMarketSource forSource(String sourceId, long seed, int tokenCount, Clock clock) {
        return forSource(sourceId, seed, tokenCount, clock, Scenario.STANDARD);
    }

    public static SimulatedMarketSource forSource(
            String sourceId, long seed, int tokenCount, Clock clock, Scenario scenario) {
        SourceRef ref = KNOWN.get(sourceId);
        if (ref == null) {
            throw new IllegalArgumentException("Unknown simulated source " + sourceId);
        }
        return new SimulatedMarketSource(ref, seed, tokenCount, clock, scenario);
    }

    /** U4 (test profile only): {@link #forSource(String, long, int, Clock, Scenario)} with pinned tokens. */
    public static SimulatedMarketSource forSource(
            String sourceId, long seed, int tokenCount, Clock clock, Scenario scenario, List<Pinned> pinned) {
        SourceRef ref = KNOWN.get(sourceId);
        if (ref == null) {
            throw new IllegalArgumentException("Unknown simulated source " + sourceId);
        }
        return new SimulatedMarketSource(ref, seed, tokenCount, clock, scenario, pinned);
    }

    /** Whether token {@code i} follows the saw of {@link Scenario#FREQUENT_SIGNALS}. */
    static boolean isSignalToken(int i) {
        int last = i % 10;
        return i >= MIN_TOKENS && (last == 1 || last == 5 || last == 9);
    }

    /** 261201-bot-delete-discovery U1 (performance-design.md PD-3): the first index of the discovery tokens. */
    static final int DISCOVERY_FIRST = 9;

    /** The index after the last discovery token: the signal tokens in [9, 90) are exactly 25. */
    static final int DISCOVERY_END = 90;

    /**
     * 261201-bot-delete-discovery U1 (PD-3, NFR4.1; load scenario {@code u5}, test profile only): the 25 signal tokens
     * of {@code [9, 90)}, which with {@link Scenario#FREQUENT_SIGNALS} always have 200 holders or more. Their liquidity
     * (at least 1.000.000), their volume (at least 1.000.000) and their age (at least 66 minutes) already pass the
     * default filter v1, so the discovery bots of the scenario always have candidates, observed on every fetch.
     */
    static boolean isDiscoveryToken(int i) {
        return isSignalToken(i) && i >= DISCOVERY_FIRST && i < DISCOVERY_END;
    }

    @Override
    public SourceRef source() {
        return source;
    }

    @Override
    public FetchResult fetch(FetchRequest request) {
        Instant observedAt = request.requestedAt().truncatedTo(ChronoUnit.SECONDS);
        List<Observation> observations = new ArrayList<>();
        int generatedCount = creationTimes.size();
        int shared = Math.min(COMMON_TOKENS, generatedCount);
        for (int i = 0; i < generatedCount; i++) {
            boolean isCommon = i < shared;
            long salt = isCommon ? 0 : source.sourceId().hashCode();
            Random random = new Random(seed * 1_000_003L + observedAt.getEpochSecond() * 7_919L + i * 31L + salt);
            observations.addAll(observe(i, tokens.get(i).token(), random, observedAt, isCommon && isB));
        }
        for (int p = 0; p < pinned.size(); p++) {
            observations.addAll(observePinned(pinned.get(p), pinnedCreationTimes.get(p), observedAt));
        }
        return new FetchResult(tokens, observations);
    }

    /** U4: the fixed values of a pinned token, observed now (always fresh). */
    private List<Observation> observePinned(Pinned token, Instant created, Instant at) {
        TokenId id = token.info().token();
        return List.of(
                known(id, MarketField.PRICE, token.price(), at),
                known(id, MarketField.LIQUIDITY, token.liquidity(), at),
                known(id, MarketField.VOLUME_24H, token.volume24h(), at),
                known(id, MarketField.HOLDERS, token.holders(), at),
                known(id, MarketField.CREATED_AT, BigDecimal.valueOf(created.getEpochSecond()), at));
    }

    private List<Observation> observe(int i, TokenId token, Random random, Instant at, boolean divergeAsB) {
        List<Observation> out = new ArrayList<>();
        BigDecimal price = decimal(1 + random.nextInt(9_999_999), 9);
        BigDecimal liquidity = i == 1 ? BigDecimal.ZERO : decimal(random.nextInt(20_000_000), 2);
        BigDecimal volume = decimal(random.nextInt(200_000_000), 2);
        BigDecimal holders = BigDecimal.valueOf(10L + random.nextInt(6_000));
        if (scenario == Scenario.FREQUENT_SIGNALS && isSignalToken(i)) {
            // The base of the token never depends on time; only the phase of the saw does.
            Random base = new Random(seed * 7_777L + i);
            long phase = (at.getEpochSecond() / 60) % SIGNAL_PHASE_MINUTES;
            BigDecimal basePrice = decimal(1_000 + base.nextInt(9_000_000), 9);
            BigDecimal baseVolume = decimal(100_000_000L + base.nextInt(100_000_000), 2);
            price = basePrice
                    .multiply(HUNDRED.add(BigDecimal.valueOf(phase)))
                    .divide(HUNDRED, 9, java.math.RoundingMode.HALF_EVEN);
            volume = baseVolume
                    .multiply(HUNDRED.add(BigDecimal.valueOf(5 * phase)))
                    .divide(HUNDRED, 2, java.math.RoundingMode.HALF_EVEN);
            liquidity = SIGNAL_MIN_LIQUIDITY.add(decimal(base.nextInt(100_000_000), 2));
            if (isDiscoveryToken(i)) {
                // 261201-bot-delete-discovery U1 (PD-3): a fixed number of holders, never below the filter v1.
                holders = BigDecimal.valueOf(DISCOVERY_MIN_HOLDERS + base.nextInt(4_000));
            }
        }
        if (divergeAsB && i % 10 == 3) {
            price = price.multiply(DIVERGENT_PRICE);
        }
        if (divergeAsB && i % 10 == 6) {
            liquidity = liquidity.multiply(CLOSE_LIQUIDITY).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        out.add(known(token, MarketField.PRICE, price, at));
        out.add(known(token, MarketField.LIQUIDITY, liquidity, at));
        out.add(known(token, MarketField.VOLUME_24H, volume, at));
        if (i == 0 || (divergeAsB && i % 10 == 7)) {
            out.add(new Observation(token, MarketField.HOLDERS, MarketValue.Unknown.notProvided(source)));
        } else {
            out.add(known(token, MarketField.HOLDERS, holders, at));
        }
        Instant created = creationTimes.get(i);
        if (created != null) {
            out.add(known(token, MarketField.CREATED_AT, BigDecimal.valueOf(created.getEpochSecond()), at));
        }
        return out;
    }

    private Observation known(TokenId token, MarketField field, BigDecimal value, Instant observedAt) {
        return new Observation(token, field, new MarketValue.Known(value, source, observedAt, false));
    }

    private static BigDecimal decimal(long unscaled, int scale) {
        return BigDecimal.valueOf(unscaled, scale);
    }
}
