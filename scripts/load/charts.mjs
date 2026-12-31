// 261211-canvas-charts U1 (US4.3; BR3.3, BR6.2; NFR1.1 to NFR1.3, NFR5.3, NFR7.5; team.md "Portão de carga das rotas
// novas"): the scenario charts of scripts/load/load-test.mjs. Two measures:
//   - the route of the series of the P&L PAPER, GET /api/v1/pnl/paper/history, read by 20 people over the three
//     periods (1D, 7D, 30D), one read every 2.5 s each (24 per minute, under the limit of 30 per person and minute of
//     the route), for DURATION_S after the warm-up: p95 at most 1 s per period (nearest rank, timed by the client),
//     0 answers other than 200, and every container (api, worker) below 900 MB;
//   - the hourly pass of the snapshots in the worker over the 20 people plus 1 000 synthetic accounts with a PAPER bot
//     and 30 days of snapshots each (seeded here by SQL, synthetic identifiers only): its duration, read from the
//     metrics of the worker (charts_pass_duration_seconds), must stay below 5 minutes. Above 200 ms per account or above
//     4 minutes, the report says to review the batch and to parallelize the accounts inside the pass before the
//     publication (review finding of the plan).
// U2 adds the list and the trend of the scanner and U3 the price series of the token detail with its hourly pass (see
// the sections below).
// The pauses of the GC and the heap in use are recorded without a gate (project.md). Everything that touches the
// network or the database comes through io, so scripts/load/load-test-charts.test.mjs checks the gates without a server.
import { BIRTH_DATE, FULL_NAME } from './registration.mjs';

export const CHARTS_LIMITS = {
  seriesP95Seconds: 1.0,
  memoryMb: 900,
  passSeconds: 300,
  passPerAccountMs: 200,
  passReviewSeconds: 240,
};

export const CHART_PERIODS = ['1D', '7D', '30D'];

/** One read every 2.5 s per person: 24 per minute, under the 30 per minute of the limiter of the route (NFR4.4). */
export const CHARTS_PACE_MS = 2_500;

/** NFR7.5, BR3.3: the pass is measured over 1 000 accounts besides the people of the run. */
export const CHARTS_ACCOUNTS = 1_000;

/** NFR5.3: 30 days of hourly snapshots per account (the purge keeps 31). */
export const CHARTS_SNAPSHOT_DAYS = 30;

/** The route a person reads on its n-th request: the three periods in turn. */
export function chartsRoute(step) {
  return `/api/v1/pnl/paper/history?period=${CHART_PERIODS[step % CHART_PERIODS.length]}`;
}

/** Nearest-rank quantile in seconds; null without samples. */
export function nearestRank(values, q) {
  if (values.length === 0) return null;
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.max(0, Math.ceil(q * sorted.length) - 1)];
}

/**
 * The 1 000 synthetic accounts, each with one STOPPED PAPER bot (it enters the pass and runs no cycle). The identifiers
 * are derived from the number of the account, so a second run writes nothing more. No wallet; every account has the
 * invented registration of the load (Portugal, no CPF), because one without it is pending (261229-cadastro-usuario U4,
 * BR8.1, NFR7.3).
 */
export function chartsAccountsSql(count = CHARTS_ACCOUNTS) {
  if (!Number.isInteger(count) || count < 1 || count > 10_000) throw new Error('count must be 1 to 10000 accounts');
  const ids = (kind) => `md5('charts-${kind}-' || g)::uuid`;
  return [
    `insert into tenant (tenant_id, name, status, created_at) select ${ids('tenant')}, 'Carga graficos ' || g, 'ACTIVE', now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into app_user (user_id, tenant_id, role, status, created_at) select ${ids('user')}, ${ids('tenant')}, 'BETA_USER', 'ACTIVE', now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into user_registration (user_id, tenant_id, full_name, email, country, birth_date, created_at, updated_at) select ${ids('user')}, ${ids('tenant')}, '${FULL_NAME}', 'carga@example.test', 'PT', date '${BIRTH_DATE}', now(), now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into bot_owner (tenant_id, owner_user_id, created_at) select ${ids('tenant')}, ${ids('user')}, now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state, created_at, updated_at, stopped_at, market) select ${ids('bot')}, ${ids('tenant')}, ${ids('user')}, 'Bot carga ' || g, 'MOMENTUM_VOLUME', 'v1', 'STOPPED', now(), now(), now(), 'PAPER' from generate_series(1, ${count}) g on conflict do nothing;`,
  ].join('\n');
}

/**
 * NFR5.3: CHARTS_SNAPSHOT_DAYS days of closed hours of snapshots for every account with a PAPER bot (about 720 per
 * account), KNOWN with a synthetic exact amount, written as the pass writes them (never replacing one).
 */
export function chartsSnapshotsSql(days = CHARTS_SNAPSHOT_DAYS) {
  if (!Number.isInteger(days) || days < 1 || days > 31) throw new Error('days must be 1 to 31');
  return `insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason, recorded_at)
select a.tenant_id, a.owner_user_id, h, 'PAPER', 'KNOWN', round((extract(epoch from h)::numeric % 1000) / 7, 6), null, h + interval '5 minutes'
from (select distinct tenant_id, owner_user_id from bot where market = 'PAPER' and state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')) a
cross join generate_series(date_trunc('hour', now()) - interval '${days} days', date_trunc('hour', now()) - interval '1 hour', interval '1 hour') h
on conflict (tenant_id, user_id, hour_start) do nothing;`;
}

/** The SQL that counts the accounts the pass walks (with a PAPER bot), for the report. */
export const CHARTS_ACCOUNTS_COUNT_SQL =
  "select count(*) from (select distinct tenant_id, owner_user_id from bot where market = 'PAPER' and state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')) a;";

/**
 * The traffic of the route: each person reads the three periods in turn, one read every CHARTS_PACE_MS; the times are
 * counted only after the warm-up. `io` = { now, sleep, get(route, person) -> { status } }.
 */
export async function chartsTraffic({ people, warmupS, durationS, io }) {
  const warmupEnd = io.now() + warmupS * 1_000;
  const end = warmupEnd + durationS * 1_000;
  const counts = {
    times: Object.fromEntries(CHART_PERIODS.map((period) => [period, []])),
    non200: 0,
    rateLimited: 0,
  };
  const reader = async (person, index) => {
    for (let step = index; io.now() < end; step++) {
      const started = io.now();
      const route = chartsRoute(step);
      const response = await io.get(route, person);
      if (started >= warmupEnd) {
        if (response.status === 200) {
          counts.times[CHART_PERIODS[step % CHART_PERIODS.length]].push((io.now() - started) / 1_000);
        } else {
          counts.non200 += 1;
          if (response.status === 429) counts.rateLimited += 1;
        }
      }
      await io.sleep(Math.max(0, CHARTS_PACE_MS - (io.now() - started)));
    }
  };
  await Promise.all(people.map((person, index) => reader(person, index)));
  return counts;
}

/** The value of the series of the Prometheus text (summed over its labels that match), or 0 when it is absent. */
export function metric(text, name, labels = {}) {
  let total = 0;
  for (const line of String(text ?? '').split('\n')) {
    if (!line.startsWith(`${name}{`) && !line.startsWith(`${name} `)) continue;
    const open = line.indexOf('{');
    const close = line.indexOf('}');
    const inside = open >= 0 && close > open ? line.slice(open + 1, close) : '';
    if (Object.entries(labels).every(([key, value]) => inside.includes(`${key}="${value}"`))) {
      total += Number(line.slice((close >= 0 ? close : name.length) + 1).trim().split(' ')[0]);
    }
  }
  return total;
}

/**
 * What the passes of the P&L did between two readings of the worker metrics: completed runs, points written and the
 * longest duration (charts_pass_duration_seconds_max of the last reading). Since 261211-canvas-charts U3 the name of the
 * pass is an optional argument (`pnl` by default; `price` for the hourly price).
 */
export function passBetween(before, after, passName = 'pnl') {
  const labels = { pass: passName };
  return {
    runs: metric(after, 'charts_pass_runs_total', { ...labels, result: 'ok' })
      - metric(before, 'charts_pass_runs_total', { ...labels, result: 'ok' }),
    pointsWritten: metric(after, 'charts_pass_points_written_total', labels)
      - metric(before, 'charts_pass_points_written_total', labels),
    accountFailures: metric(after, 'charts_pass_account_failures_total', labels)
      - metric(before, 'charts_pass_account_failures_total', labels),
    maxDurationSeconds: metric(after, 'charts_pass_duration_seconds_max', labels),
  };
}

/** The review finding of the plan: above 200 ms per account or above 4 minutes, what to do before the publication. */
export function passAdvice(pass, accounts) {
  if (!pass || pass.maxDurationSeconds === 0 || !accounts) return null;
  const perAccountMs = (pass.maxDurationSeconds * 1_000) / accounts;
  if (perAccountMs > CHARTS_LIMITS.passPerAccountMs || pass.maxDurationSeconds > CHARTS_LIMITS.passReviewSeconds) {
    return (
      `A passada mediu ${pass.maxDurationSeconds.toFixed(1)} s para ${accounts} contas (${perAccountMs.toFixed(0)} ms por conta):`
      + ' rever o tamanho do lote e paralelizar as contas dentro da passada antes da publicação.'
    );
  }
  return null;
}

// 261211-canvas-charts U2 (US4.3; BR5.2; NFR1.1 to NFR1.5, NFR5.4): the scanner part of the scenario. In the same
// window as the series of the P&L, the 20 people read the list of the scanner every 15 s (its refresh) and the trend of
// 100 tokens once a minute (the timer of 5 minutes plus the changes of page, NFR5.4), always 100 distinct tokens. Before
// the measure, 24 hours of 5-minute samples of 100 synthetic tokens in the two simulated sources are seeded by SQL
// (the heaviest case, two sources). Gates: p95 at most 1 s for the list and for the trend, and every answer of the trend
// with the 100 items (the URL of about 6 KB is never cut on its way to the api). The list and the trend share the 60
// reads per minute of the group scanner: 4 + 1 per person and minute.

/** The list of the scanner is read again every 15 s (its quiet refresh). */
export const SCANNER_LIST_PACE_MS = 15_000;

/** One read of the trend per person and minute: the timer of 5 minutes plus the changes of page (NFR5.4). */
export const CHARTS_TREND_PACE_MS = 60_000;

/** The trend is always asked for 100 distinct tokens (C3 maximum, NFR1.2). */
export const CHARTS_TREND_TOKENS = 100;

/** 24 hours of 5-minute samples (288 per token and source). */
export const CHARTS_SAMPLE_BUCKETS = 288;

/** The two simulated sources of the local environment (the heaviest case, NFR5.2). */
export const CHARTS_SAMPLE_SOURCES = ['sim-a', 'sim-b'];

export const SCANNER_LIST_ROUTE = '/api/v1/scanner/tokens?limit=100';

const BASE58 = '123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz';

/**
 * The synthetic mint of the n-th token of the scenario: a fixed Base58 prefix and the number in Base58, padded to 44
 * characters, so the trend route accepts it (32 to 44 Base58 characters). Never a real mint.
 */
export function chartsMint(index) {
  if (!Number.isInteger(index) || index < 0) throw new Error('index must be a non-negative integer');
  let digits = '';
  let value = index;
  do {
    digits = BASE58[value % 58] + digits;
    value = Math.floor(value / 58);
  } while (value > 0);
  const prefix = 'ChartsLoadTrend';
  return prefix + digits.padStart(44 - prefix.length, '1');
}

/** The mints of the 100 tokens of the trend. */
export function chartsMints(count = CHARTS_TREND_TOKENS) {
  return Array.from({ length: count }, (_, index) => chartsMint(index));
}

/** The route of the trend of `mints`, as the screen asks it: one `tokens` value with the chain:mint items. */
export function chartsTrendRoute(mints, chain = 'solana') {
  const items = mints.map((mint) => `${chain}:${mint}`).join(',');
  return `/api/v1/scanner/trends?${new URLSearchParams({ tokens: items }).toString()}`;
}

/**
 * The seed of the trend: the synthetic tokens and 24 hours of 5-minute PRICE samples of each one in the two simulated
 * sources (288 x 2 per token), with a deterministic exact price; a second run writes nothing more.
 */
export function chartsSamplesSql(mints = chartsMints()) {
  if (!Array.isArray(mints) || mints.length === 0 || mints.length > CHARTS_TREND_TOKENS) {
    throw new Error('mints must hold 1 to 100 tokens');
  }
  const values = mints.map((mint) => `('solana', '${mint}')`).join(', ');
  const sources = CHARTS_SAMPLE_SOURCES.map((source) => `'${source}'`).join(', ');
  return [
    `insert into token (chain, mint, symbol, decimals, first_seen_at) select k.chain, k.mint, 'CHRT', 6, now() - interval '2 days' from (values ${values}) as k(chain, mint) on conflict do nothing;`,
    `insert into observation_sample (sample_id, chain, mint, source_id, field, status, value, unknown_reason, observed_at, bucket_start) select gen_random_uuid(), k.chain, k.mint, s.source_id, 'PRICE', 'KNOWN', round(1 + ((g * 7 + length(k.mint) + ascii(right(k.mint, 1))) % 100)::numeric / 1000, 8), null, b, b from (values ${values}) as k(chain, mint) cross join (select source_id from data_source where source_id in (${sources})) s cross join generate_series(0, ${CHARTS_SAMPLE_BUCKETS - 1}) g cross join lateral (select to_timestamp(floor(extract(epoch from now()) / 300) * 300) - g * interval '5 minutes' as b) t on conflict do nothing;`,
  ].join('\n');
}

// 261213-canvas-fidelity U2 (US2.5; BR7.1 to BR7.3; NFR5.5, NFR5.6; performance-design.md): the token search in the
// list. Half of the list reads go without search, a quarter with a symbol prefix and a quarter with an exact mint, by
// the counter n of the measured reads of each person (n mod 4: 0 and 2 plain, 1 prefix, 3 mint); half of the reads with
// a search also carry minLiquidity, alternating inside each kind by the parity of floor(n / 4). The 1st and 2nd prefix
// reads of each person use the control prefix CH (the 100 CHRT), the 3rd and 4th the broad prefix PR (the 5 000 PRCE,
// the worst case of the search), the next ones the term taken from the first page. Each person also reads the list of
// the dashboard (limit=4) once a minute. Before the measure a probe checks the universe; below the floors the run is an
// INVALID MEASURE. A DURATION_S below 270 s is refused before any seed.

/** The list of the card "Do scanner" of the dashboard (BR5.8). */
export const SCANNER_DASHBOARD_ROUTE = '/api/v1/scanner/tokens?limit=4';

/** One read of the dashboard list per person and minute (BR7.1). */
export const SCANNER_DASHBOARD_PACE_MS = 60_000;

/** The control prefix (the 100 CHRT) and the broad prefix (the 5 000 PRCE). */
export const SEARCH_CONTROL_PREFIX = 'CH';
export const SEARCH_BROAD_PREFIX = 'PR';

/** The minimum liquidity of the reads with a filter (BR7.1). */
export const SEARCH_MIN_LIQUIDITY = '1000';

/** 4 crossings and 4 fixed prefix reads need 16 measured list reads per person, one every 15 s (R-04). */
export const CHARTS_MIN_DURATION_S = 270;

const SEARCH_TERM = /^[A-Za-z0-9$._-]+$/;
const BASE58_MINT = /^[1-9A-HJ-NP-Za-km-z]{32,44}$/;

/** The refusal of a run too short to measure every crossing, or null (BR7.1, R-04). */
export function chartsDurationProblem(durationS) {
  if (typeof durationS !== 'number' || !Number.isFinite(durationS) || durationS < CHARTS_MIN_DURATION_S) {
    return `DURATION_S must be at least ${CHARTS_MIN_DURATION_S} s for the scenario charts (16 measured reads of the list per person, one every 15 s); got ${durationS}`;
  }
  return null;
}

/**
 * The seed of the search (R-01): a recent KNOWN PRICE in market_observation for each CHRT, without liquidity, volume,
 * holders nor creation, so they are in the list and, with minLiquidity, take the path of the unknowns. Idempotent.
 */
export function chartsSearchSeedSql(mints = chartsMints()) {
  if (!Array.isArray(mints) || mints.length === 0 || mints.length > CHARTS_TREND_TOKENS) {
    throw new Error('mints must hold 1 to 100 tokens');
  }
  const values = mints.map((mint) => `('solana', '${mint}')`).join(', ');
  return `insert into market_observation (observation_id, chain, mint, source_id, field, status, value, unknown_reason, observed_at) select gen_random_uuid(), k.chain, k.mint, '${CHARTS_SAMPLE_SOURCES[0]}', 'PRICE', 'KNOWN', 1, null, now() from (values ${values}) as k(chain, mint) on conflict (chain, mint, source_id, field) do update set status = 'KNOWN', value = excluded.value, unknown_reason = null, observed_at = excluded.observed_at;`;
}

/**
 * The terms taken from the first page (NFR5.6): the first 2 characters of the first symbol that is not unknown, has 2
 * characters or more and whose first 2 match the accepted format; the mint of the first line with a Base58 mint of 32
 * to 44 characters. Without a line that serves: CH and chartsMint(0), both seeded.
 */
export function scannerSearchTerms(items) {
  const rows = Array.isArray(items) ? items : [];
  const symbol = rows
    .map((row) => (typeof row?.symbol === 'string' ? row.symbol : ''))
    .find((text) => text.toLowerCase() !== 'unknown' && text.length >= 2 && SEARCH_TERM.test(text.slice(0, 2)));
  const mint = rows
    .map((row) => (typeof row?.mint === 'string' ? row.mint : ''))
    .find((text) => BASE58_MINT.test(text));
  return { prefix: symbol ? symbol.slice(0, 2) : SEARCH_CONTROL_PREFIX, mint: mint ?? chartsMint(0) };
}

/** The prefix of the k-th measured prefix read of a person: CH, CH, PR, PR, then the term taken (BR7.1). */
export function searchPrefixOf(k, terms) {
  if (k < 2) return SEARCH_CONTROL_PREFIX;
  if (k < 4) return SEARCH_BROAD_PREFIX;
  return terms.prefix;
}

/**
 * The n-th measured list read of a person (BR7.1): its kind, whether it carries minLiquidity and its route. `k` is the
 * number of prefix reads of the person before it.
 */
export function scannerListRead(n, terms, k = 0) {
  if (!Number.isInteger(n) || n < 0) throw new Error('n must be a non-negative integer');
  const kind = n % 4 === 1 ? 'prefix' : n % 4 === 3 ? 'mint' : 'plain';
  const minLiquidity = kind !== 'plain' && Math.floor(n / 4) % 2 === 1;
  if (kind === 'plain') return { kind, minLiquidity, term: null, route: SCANNER_LIST_ROUTE };
  const term = kind === 'prefix' ? searchPrefixOf(k, terms) : terms.mint;
  const query = new URLSearchParams({ search: term });
  if (minLiquidity) query.set('minLiquidity', SEARCH_MIN_LIQUIDITY);
  return { kind, minLiquidity, term, route: `${SCANNER_LIST_ROUTE}&${query.toString()}` };
}

/** The probe before the measure (R-01): what fails among the universe, CH and PR, by the matched totals. */
export function chartsSearchSeedProblems({ universe, ch, broad }) {
  const problems = [];
  if (!(universe >= CHARTS_PRICE_TOKENS + CHARTS_TREND_TOKENS)) {
    problems.push(`universe of the list below ${CHARTS_PRICE_TOKENS + CHARTS_TREND_TOKENS} (${universe})`);
  }
  if (!(ch >= CHARTS_TREND_TOKENS)) problems.push(`prefix CH below ${CHARTS_TREND_TOKENS} (${ch})`);
  if (!(broad >= CHARTS_PRICE_TOKENS)) problems.push(`prefix PR below ${CHARTS_PRICE_TOKENS} (${broad})`);
  return problems;
}

/** The matched total of a list answer: every candidate that matches, with or without the filter. */
export function matchedOf(body) {
  return (body?.total ?? 0) + (body?.excludedByUnknown ?? 0) + (body?.pendingNewTokens ?? 0);
}

/**
 * The traffic of the scanner: each person reads the list every SCANNER_LIST_PACE_MS (with the mix of the search, BR7.1),
 * the trend of `mints` every CHARTS_TREND_PACE_MS and the list of the dashboard every SCANNER_DASHBOARD_PACE_MS; times
 * are counted after the warm-up (the reads of the warm-up go without search). `io.get(route, person)` ->
 * { status, items, matched } where `items` is the number of items of a trend answer and `matched` the matched total of
 * a list answer.
 */
export async function scannerTraffic({
  people,
  warmupS,
  durationS,
  io,
  mints = chartsMints(),
  terms = { prefix: SEARCH_CONTROL_PREFIX, mint: chartsMint(0) },
}) {
  const warmupEnd = io.now() + warmupS * 1_000;
  const end = warmupEnd + durationS * 1_000;
  const trendRoute = chartsTrendRoute(mints);
  const counts = {
    list: [],
    listPlain: [],
    listSearch: [],
    listCh: [],
    listBroad: [],
    dashboard: [],
    trend: [],
    crossings: { prefixWithout: 0, prefixWith: 0, mintWithout: 0, mintWith: 0 },
    matchedMin: { ch: null, broad: null },
    termsMatched: {},
    non200: 0,
    rateLimited: 0,
    trendIncomplete: 0,
  };
  const failed = (response) => {
    counts.non200 += 1;
    if (response.status === 429) counts.rateLimited += 1;
  };
  const keepMin = (key, matched) => {
    if (typeof matched !== 'number') return;
    counts.matchedMin[key] = counts.matchedMin[key] === null ? matched : Math.min(counts.matchedMin[key], matched);
  };
  const loop = (person, route, pace, times, offset) => async () => {
    await io.sleep(offset);
    while (io.now() < end) {
      const started = io.now();
      const response = await io.get(route, person);
      if (started >= warmupEnd) {
        if (response.status === 200) {
          times.push((io.now() - started) / 1_000);
          if (route === trendRoute && response.items !== mints.length) counts.trendIncomplete += 1;
        } else {
          failed(response);
        }
      }
      await io.sleep(Math.max(0, pace - (io.now() - started)));
    }
  };
  const listLoop = (person, offset) => async () => {
    await io.sleep(offset);
    let n = 0;
    let prefixReads = 0;
    while (io.now() < end) {
      const started = io.now();
      const measured = started >= warmupEnd;
      const read = measured ? scannerListRead(n, terms, prefixReads) : scannerListRead(0, terms);
      const response = await io.get(read.route, person);
      if (measured) {
        n += 1;
        if (read.kind === 'prefix') prefixReads += 1;
        if (response.status === 200) {
          const seconds = (io.now() - started) / 1_000;
          counts.list.push(seconds);
          if (read.kind === 'plain') counts.listPlain.push(seconds);
          else {
            counts.listSearch.push(seconds);
            counts.crossings[`${read.kind}${read.minLiquidity ? 'With' : 'Without'}`] += 1;
            if (!read.minLiquidity && typeof response.matched === 'number') {
              counts.termsMatched[read.term] = response.matched;
            }
          }
          if (read.kind === 'prefix' && read.term === SEARCH_CONTROL_PREFIX) {
            counts.listCh.push(seconds);
            keepMin('ch', response.matched);
          } else if (read.kind === 'prefix' && read.term === SEARCH_BROAD_PREFIX) {
            counts.listBroad.push(seconds);
            keepMin('broad', response.matched);
          }
        } else {
          failed(response);
        }
      }
      await io.sleep(Math.max(0, SCANNER_LIST_PACE_MS - (io.now() - started)));
    }
  };
  await Promise.all(
    people.flatMap((person, index) => [
      listLoop(person, (index * 250) % SCANNER_LIST_PACE_MS)(),
      loop(person, trendRoute, CHARTS_TREND_PACE_MS, counts.trend, (index * 3_000) % CHARTS_TREND_PACE_MS)(),
      loop(
        person,
        SCANNER_DASHBOARD_ROUTE,
        SCANNER_DASHBOARD_PACE_MS,
        counts.dashboard,
        (index * 2_000) % SCANNER_DASHBOARD_PACE_MS,
      )(),
    ]),
  );
  return counts;
}

/**
 * count, p50, p95 and p99 (seconds) of the list (all, plain, with search, CH, PR), of the dashboard and of the trend,
 * plus the crossings, the smallest matched totals and the length of the URL of the trend.
 */
export function scannerReadStats(counts, mints = chartsMints()) {
  const stats = (values = []) => ({
    count: values.length,
    p50: nearestRank(values, 0.5),
    p95: nearestRank(values, 0.95),
    p99: nearestRank(values, 0.99),
  });
  return {
    list: stats(counts.list),
    listPlain: stats(counts.listPlain),
    listSearch: stats(counts.listSearch),
    listCh: stats(counts.listCh),
    listBroad: stats(counts.listBroad),
    dashboard: stats(counts.dashboard),
    trend: stats(counts.trend),
    crossings: { prefixWithout: 0, prefixWith: 0, mintWithout: 0, mintWith: 0, ...(counts.crossings ?? {}) },
    matchedMin: { ch: null, broad: null, ...(counts.matchedMin ?? {}) },
    termsMatched: counts.termsMatched ?? {},
    non200: counts.non200,
    rateLimited: counts.rateLimited,
    trendIncomplete: counts.trendIncomplete,
    trendUrlLength: chartsTrendRoute(mints).length,
  };
}

/** The routes of the scanner part with a gate of p95 at most 1 s (BR7.2). */
const SCANNER_GATED = ['list', 'listPlain', 'listSearch', 'listCh', 'listBroad', 'dashboard', 'trend'];

/**
 * The gates of the scanner part: p95 at most 1 s per route, every trend answer with its 100 items, every crossing of
 * the search measured and the smallest matched totals of CH and PR at their floors (otherwise an invalid measure).
 */
export function scannerFailures(scanner) {
  const failures = [];
  for (const route of SCANNER_GATED) {
    const p95 = scanner[route]?.p95 ?? null;
    if (p95 === null) failures.push(`no sample of the scanner ${route}`);
    else if (p95 > CHARTS_LIMITS.seriesP95Seconds) failures.push(`p95 of the scanner ${route} above 1 s`);
  }
  for (const [crossing, count] of Object.entries(scanner.crossings ?? {})) {
    if (!(count > 0)) failures.push(`no measured read of the crossing ${crossing}`);
  }
  if (!(scanner.matchedMin?.ch >= CHARTS_TREND_TOKENS)) {
    failures.push(`invalid measure: a read of CH matched below ${CHARTS_TREND_TOKENS}`);
  }
  if (!(scanner.matchedMin?.broad >= CHARTS_PRICE_TOKENS)) {
    failures.push(`invalid measure: a read of PR matched below ${CHARTS_PRICE_TOKENS}`);
  }
  if (scanner.non200 > 0) failures.push('scanner answers other than 200');
  if (scanner.trendIncomplete > 0) failures.push('trend answers without the 100 items (URL cut?)');
  return failures;
}

// 261211-canvas-charts U3 (US4.3; BR6.3; NFR1.1 to NFR1.4, NFR5.4 to NFR5.6, NFR7.4; performance-design.md "Cenário de
// carga"): the price series of the token detail. Before the measure, 5 000 synthetic tokens are seeded by SQL with 24 h
// of 5-minute samples in the two simulated sources (about 2.9 million samples), the current observation that puts them
// in the list of the scanner, and 4 hours of hourly points older than 7 days (20 000 rows, more than one batch of the
// purge). At the end of the warm-up the recent hourly points are deleted, so the first pass of the worker recovers 23
// hours while the 20 people read. Each person opens the detail of one token and reads 1h, 4h and 1D in turn, one read
// every 10 s (6 per minute; with the list and the trend, 11 of the 60 reads of the group scanner). Gates: p95 at most 1 s
// per window and no answer other than 200; the run is an INVALID MEASURE when no price pass that wrote more than one hour
// ended in the window. The duration of the pass, the slowest hour and purge batch (log charts_price_pass_catchup), the
// rows purged and pg_total_relation_size of the hourly table only go to the report.

/** NFR5.4: the tokens of the list of the price scenario. */
export const CHARTS_PRICE_TOKENS = 5_000;

/** The windows of the detail, in the order a person reads them. */
export const PRICE_WINDOWS = ['1h', '4h', '1D'];

/** One read of the price series every 10 s per person (6 per minute). */
export const CHARTS_PRICE_PACE_MS = 10_000;

/** Hours of hourly points older than 7 days per token: 4 x 5 000 = 20 000 rows, two batches of the purge. */
export const CHARTS_PRICE_OLD_HOURS = 4;

const PRICE_MINT_PREFIX = 'ChartsLoadPrice';
const PRICE_DIGITS = 'abcdefghij';

/**
 * The synthetic mint of the n-th token of the price scenario: a fixed Base58 prefix and the decimal number with its
 * digits written as the letters a to j (all Base58), padded with 1 to 44 characters, so the SQL of the seed builds the
 * same mint (translate and lpad). Never a real mint.
 */
export function chartsPriceMint(index) {
  if (!Number.isInteger(index) || index < 1) throw new Error('index must be a positive integer');
  const digits = String(index).replace(/\d/g, (digit) => PRICE_DIGITS[Number(digit)]);
  return PRICE_MINT_PREFIX + digits.padStart(44 - PRICE_MINT_PREFIX.length, '1');
}

/** The mints of the tokens 1 to `count` of the price scenario. */
export function chartsPriceMints(count = CHARTS_PRICE_TOKENS) {
  return Array.from({ length: count }, (_, index) => chartsPriceMint(index + 1));
}

const PRICE_MINT_SQL = `'${PRICE_MINT_PREFIX}' || lpad(translate(g::text, '0123456789', '${PRICE_DIGITS}'), ${44 - PRICE_MINT_PREFIX.length}, '1')`;

/**
 * The seed of the price scenario, one statement per line, idempotent: the tokens, 24 h of 5-minute PRICE samples in the
 * two simulated sources, the current observation that keeps each token in the list, and the old hourly points.
 */
export function chartsPriceSeedSql(count = CHARTS_PRICE_TOKENS) {
  if (!Number.isInteger(count) || count < 1 || count > 10_000) throw new Error('count must be 1 to 10000 tokens');
  const tokens = `generate_series(1, ${count}) g`;
  const sources = CHARTS_SAMPLE_SOURCES.map((source) => `'${source}'`).join(', ');
  return [
    `insert into token (chain, mint, symbol, decimals, first_seen_at) select 'solana', ${PRICE_MINT_SQL}, 'PRCE', 6, now() - interval '2 days' from ${tokens} on conflict do nothing;`,
    `insert into observation_sample (sample_id, chain, mint, source_id, field, status, value, unknown_reason, observed_at, bucket_start) select gen_random_uuid(), 'solana', ${PRICE_MINT_SQL}, s.source_id, 'PRICE', 'KNOWN', round(1 + ((g * 7 + i) % 100)::numeric / 1000, 8), null, b, b from ${tokens} cross join (select source_id from data_source where source_id in (${sources})) s cross join generate_series(0, ${CHARTS_SAMPLE_BUCKETS - 1}) i cross join lateral (select to_timestamp(floor(extract(epoch from now()) / 300) * 300) - i * interval '5 minutes' as b) t on conflict do nothing;`,
    `insert into market_observation (observation_id, chain, mint, source_id, field, status, value, unknown_reason, observed_at) select gen_random_uuid(), 'solana', ${PRICE_MINT_SQL}, '${CHARTS_SAMPLE_SOURCES[0]}', 'PRICE', 'KNOWN', 1, null, now() from ${tokens} on conflict (chain, mint, source_id, field) do update set status = 'KNOWN', value = excluded.value, unknown_reason = null, observed_at = excluded.observed_at;`,
    `insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at) select 'solana', ${PRICE_MINT_SQL}, h, 'KNOWN', 1, h + interval '65 minutes' from ${tokens} cross join generate_series(date_trunc('hour', now()) - interval '8 days' - interval '${CHARTS_PRICE_OLD_HOURS - 1} hours', date_trunc('hour', now()) - interval '8 days', interval '1 hour') h on conflict do nothing;`,
  ].join('\n');
}

/** At the end of the warm-up: the recent hourly points go, so the next pass recovers 23 hours. */
export const CHARTS_PRICE_RESET_SQL = "delete from hourly_token_price where hour_start >= now() - interval '7 days';";

/** NFR5.2: the size of the hourly table, for the report. */
export const CHARTS_PRICE_SIZE_SQL = "select pg_total_relation_size('hourly_token_price');";

/** The route of the price series of `mint` in `window`. */
export function chartsPriceRoute(mint, window, chain = 'solana') {
  return `/api/v1/tokens/${chain}/${mint}/price-history?window=${encodeURIComponent(window)}`;
}

/**
 * The traffic of the detail: each person reads the three windows of its token in turn, one read every
 * CHARTS_PRICE_PACE_MS; times are counted per window after the warm-up. `io.get(route, person)` -> { status }.
 */
export async function priceTraffic({ people, warmupS, durationS, io, mints = chartsPriceMints() }) {
  const warmupEnd = io.now() + warmupS * 1_000;
  const end = warmupEnd + durationS * 1_000;
  const counts = {
    times: Object.fromEntries(PRICE_WINDOWS.map((window) => [window, []])),
    non200: 0,
    rateLimited: 0,
  };
  const reader = async (person, index) => {
    const mint = mints[(index * 37) % mints.length];
    await io.sleep((index * 500) % CHARTS_PRICE_PACE_MS);
    for (let step = 0; io.now() < end; step++) {
      const window = PRICE_WINDOWS[step % PRICE_WINDOWS.length];
      const started = io.now();
      const response = await io.get(chartsPriceRoute(mint, window), person);
      if (started >= warmupEnd) {
        if (response.status === 200) {
          counts.times[window].push((io.now() - started) / 1_000);
        } else {
          counts.non200 += 1;
          if (response.status === 429) counts.rateLimited += 1;
        }
      }
      await io.sleep(Math.max(0, CHARTS_PRICE_PACE_MS - (io.now() - started)));
    }
  };
  await Promise.all(people.map((person, index) => reader(person, index)));
  return counts;
}

/** count, p50, p95 and p99 (seconds) of the reads of each window. */
export function priceReadStats(counts) {
  return {
    reads: Object.fromEntries(
      PRICE_WINDOWS.map((window) => {
        const values = counts.times[window] ?? [];
        return [
          window,
          {
            count: values.length,
            p50: nearestRank(values, 0.5),
            p95: nearestRank(values, 0.95),
            p99: nearestRank(values, 0.99),
          },
        ];
      }),
    ),
    non200: counts.non200,
    rateLimited: counts.rateLimited,
  };
}

/** What the price passes did between two readings of the worker metrics, with the rows purged. */
export function pricePassBetween(before, after) {
  const labels = { pass: 'price' };
  return {
    ...passBetween(before, after, 'price'),
    purgedRows: metric(after, 'charts_pass_purged_rows_total', labels) - metric(before, 'charts_pass_purged_rows_total', labels),
  };
}

/**
 * The run is a valid measure only when a price pass that wrote more than one hour ended in the window: with `tokens`
 * in the list, at least two hours of points (2 x tokens).
 */
export function pricePassValid(pass, tokens = CHARTS_PRICE_TOKENS) {
  return Boolean(pass) && pass.runs > 0 && pass.pointsWritten >= 2 * tokens;
}

/** The slowest hour and purge batch of the catch-up lines of the worker log (NFR1.4, NFR7.4). */
export function priceCatchup(logText) {
  const result = { lines: 0, hoursWritten: 0, slowestHourMillis: 0, purgeBatches: 0, slowestPurgeBatchMillis: 0 };
  for (const line of String(logText ?? '').split('\n')) {
    if (!line.includes('event=charts_price_pass_catchup')) continue;
    const field = (name) => Number(new RegExp(`${name}=(\\d+)`).exec(line)?.[1] ?? 0);
    result.lines += 1;
    result.hoursWritten = Math.max(result.hoursWritten, field('hoursWritten'));
    result.slowestHourMillis = Math.max(result.slowestHourMillis, field('slowestHourMillis'));
    result.purgeBatches = Math.max(result.purgeBatches, field('purgeBatches'));
    result.slowestPurgeBatchMillis = Math.max(result.slowestPurgeBatchMillis, field('slowestPurgeBatchMillis'));
  }
  return result;
}

/** The gates of the price part: p95 at most 1 s per window, only 200 answers, and a valid measure. */
export function priceFailures(price) {
  const failures = [];
  for (const window of PRICE_WINDOWS) {
    const p95 = price.reads?.[window]?.p95 ?? null;
    if (p95 === null) failures.push(`no sample of the price series ${window}`);
    else if (p95 > CHARTS_LIMITS.seriesP95Seconds) failures.push(`p95 of the price series ${window} above 1 s`);
  }
  if (price.non200 > 0) failures.push('price series answers other than 200');
  if (!pricePassValid(price.pass, price.tokens)) {
    failures.push('invalid measure: no price pass that wrote more than one hour ended in the window');
  }
  return failures;
}

/** The section of the price series in the report (pt-BR); empty without the price part. */
export function priceMarkdown(price) {
  if (!price) return '';
  const seconds = (value) => (value === null || value === undefined ? 'sem dado' : `${value.toFixed(3)} s`);
  const rows = PRICE_WINDOWS.map((window) => {
    const read = price.reads?.[window] ?? { count: 0, p50: null, p95: null, p99: null };
    return `| ${window} | ${read.count} | ${seconds(read.p50)} | ${seconds(read.p95)} | ${seconds(read.p99)} | 1 s |`;
  }).join('\n');
  const catchup = price.catchup ?? priceCatchup('');
  return `
## Série de preço do detalhe (U3)

| Janela | Leituras | p50 | p95 | p99 | Meta do p95 |
|---|---|---|---|---|---|
${rows}

- Respostas diferentes de 200: ${price.non200} (das quais 429: ${price.rateLimited})
- Tokens na lista do cenário: ${price.tokens} sintéticos, com 24 h de amostras de 5 min nas duas fontes simuladas
- Passadas do preço na janela: ${price.pass?.runs ?? 'sem dado'}; pontos gravados: ${price.pass?.pointsWritten ?? 'sem dado'}; linhas apagadas pela limpeza: ${price.pass?.purgedRows ?? 'sem dado'}
- Medida válida (uma passada com mais de uma hora gravada): ${pricePassValid(price.pass, price.tokens) ? 'sim' : 'não'}
- Maior duração da passada do preço: ${price.pass ? `${price.pass.maxDurationSeconds.toFixed(1)} s` : 'sem dado'} (sem portão; referência de 5 min do C5)
- Recuperação (log \`charts_price_pass_catchup\`): ${catchup.hoursWritten} horas numa passada; hora mais lenta ${catchup.slowestHourMillis} ms; ${catchup.purgeBatches} lotes de limpeza; lote mais lento ${catchup.slowestPurgeBatchMillis} ms (gatilho de revisão: 20 000 ms)
- Tamanho da tabela horária (\`pg_total_relation_size\`): ${price.relationBytes ?? 'sem dado'} bytes
- Nota: a lista e a tendência rodam com ${price.tokens} tokens a mais na lista, um volume maior que o do relatório da U2; os números delas não se comparam diretamente com os da U2.
`;
}

/** The gates of the scenario; the GC and the heap are only recorded. */
export function chartsFailures(report) {
  const failures = [];
  if (report.scanner) failures.push(...scannerFailures(report.scanner));
  if (report.price) failures.push(...priceFailures(report.price));
  for (const period of CHART_PERIODS) {
    const p95 = report.reads?.[period]?.p95 ?? null;
    if (p95 === null) failures.push(`no sample of ${period}`);
    else if (p95 > CHARTS_LIMITS.seriesP95Seconds) failures.push(`p95 ${period} above 1 s`);
  }
  if (report.non200 > 0) failures.push('answers other than 200');
  for (const [container, megabytes] of Object.entries(report.maxMemoryMb ?? {})) {
    if (['api', 'worker'].includes(container) && megabytes >= CHARTS_LIMITS.memoryMb) {
      failures.push(`memory of ${container} at or above 900 MB`);
    }
  }
  if (!report.pass || report.pass.pointsWritten <= 0) failures.push('no writing pass measured');
  else if (report.pass.maxDurationSeconds >= CHARTS_LIMITS.passSeconds) failures.push('pass of 5 minutes or more');
  return failures;
}

/** count, p50, p95 and p99 (seconds) of the reads of each period. */
export function chartsReadStats(times) {
  return Object.fromEntries(
    CHART_PERIODS.map((period) => {
      const values = times[period] ?? [];
      return [
        period,
        {
          count: values.length,
          p50: nearestRank(values, 0.5),
          p95: nearestRank(values, 0.95),
          p99: nearestRank(values, 0.99),
        },
      ];
    }),
  );
}

/** 261211-canvas-charts U2: the section of the scanner in the report (pt-BR); empty without the scanner part. */
export function scannerMarkdown(scanner) {
  if (!scanner) return '';
  const seconds = (value) => (value === null || value === undefined ? 'sem dado' : `${value.toFixed(3)} s`);
  const row = (name, read) =>
    `| ${name} | ${read?.count ?? 0} | ${seconds(read?.p50)} | ${seconds(read?.p95)} | ${seconds(read?.p99)} | 1 s |`;
  return `
## Scanner: lista com a variação de 24 h e tendência de ${CHARTS_TREND_TOKENS} tokens (U2)

| Rota | Leituras | p50 | p95 | p99 | Meta do p95 |
|---|---|---|---|---|---|
${row('Lista (a cada 15 s)', scanner.list)}
${row('Lista sem busca', scanner.listPlain)}
${row('Lista com busca (prefixo e mint)', scanner.listSearch)}
${row(`Busca pelo prefixo de controle ${SEARCH_CONTROL_PREFIX}`, scanner.listCh)}
${row(`Busca pelo prefixo largo ${SEARCH_BROAD_PREFIX} (pior caso da busca)`, scanner.listBroad)}
${row('Lista do painel, limit=4 (a cada 60 s)', scanner.dashboard)}
${row(`Tendência de ${CHARTS_TREND_TOKENS} tokens (a cada 60 s)`, scanner.trend)}

- Universo da lista no run (sonda): ${scanner.probe?.universe ?? 'sem dado'}; ${SEARCH_CONTROL_PREFIX} casou ${scanner.probe?.ch ?? 'sem dado'}; ${SEARCH_BROAD_PREFIX} casou ${scanner.probe?.broad ?? 'sem dado'}
- Menor total casado medido: ${SEARCH_CONTROL_PREFIX} ${scanner.matchedMin?.ch ?? 'sem dado'}; ${SEARCH_BROAD_PREFIX} ${scanner.matchedMin?.broad ?? 'sem dado'}
- Cruzamentos medidos: prefixo sem minLiquidity ${scanner.crossings?.prefixWithout ?? 0}, prefixo com ${scanner.crossings?.prefixWith ?? 0}, mint sem ${scanner.crossings?.mintWithout ?? 0}, mint com ${scanner.crossings?.mintWith ?? 0}
- Termos tirados da primeira página: prefixo ${scanner.terms?.prefix ?? 'sem dado'}, mint ${scanner.terms?.mint ?? 'sem dado'}; total casado por termo: ${JSON.stringify(scanner.termsMatched ?? {})}
- Respostas diferentes de 200: ${scanner.non200} (das quais 429: ${scanner.rateLimited})
- Endereço da tendência: ${scanner.trendUrlLength} caracteres; respostas sem os ${CHARTS_TREND_TOKENS} itens: ${scanner.trendIncomplete}
- Amostras semeadas: 24 h de 5 min de ${CHARTS_TREND_TOKENS} tokens sintéticos nas duas fontes simuladas
`;
}

/** The report of docs/perf/u1-pnl-chart-<date>.md (pt-BR). */
export function chartsMarkdown(report) {
  const seconds = (value) => (value === null || value === undefined ? 'sem dado' : `${value.toFixed(3)} s`);
  const rows = CHART_PERIODS.map((period) => {
    const read = report.reads?.[period] ?? { count: 0, p50: null, p95: null, p99: null };
    return `| ${period} | ${read.count} | ${seconds(read.p50)} | ${seconds(read.p95)} | ${seconds(read.p99)} | 1 s |`;
  }).join('\n');
  const advice = passAdvice(report.pass, report.accounts);
  return `# Carga — U1 Gráfico do P&L PAPER, cenário charts (${report.date})

Gerado por \`scripts/load-test.sh\` com \`LOAD_SCENARIO=charts\` (261211-canvas-charts U1, NFR1.1 a NFR1.3, NFR7.5).

- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**${report.failures.length ? ` (${report.failures.join('; ')})` : ''}
- Pessoas simultâneas: ${report.users}; duração medida: ${report.durationSeconds} s, depois de ${report.warmupSeconds} s de aquecimento
- Respostas diferentes de 200: ${report.non200} (das quais 429: ${report.rateLimited})

| Período | Leituras | p50 | p95 | p99 | Meta do p95 |
|---|---|---|---|---|---|
${rows}

## Passada de retratos (worker)

- Contas com bot PAPER percorridas: ${report.accounts ?? 'sem dado'} (${CHARTS_ACCOUNTS} sintéticas mais as pessoas da carga), com ${CHARTS_SNAPSHOT_DAYS} dias de retratos cada
- Passadas concluídas na medida: ${report.pass?.runs ?? 'sem dado'}; pontos gravados: ${report.pass?.pointsWritten ?? 'sem dado'}; falhas de conta: ${report.pass?.accountFailures ?? 'sem dado'}
- Maior duração da passada: ${report.pass ? `${report.pass.maxDurationSeconds.toFixed(1)} s` : 'sem dado'} (meta abaixo de 300 s; revisão acima de 240 s ou de 200 ms por conta)
${advice ? `- **Ação antes da publicação:** ${advice}\n` : ''}${scannerMarkdown(report.scanner)}${priceMarkdown(report.price)}
## Memória, GC e heap (sem portão)

- Memória máxima por contêiner (MB): ${JSON.stringify(report.maxMemoryMb ?? {})} (meta abaixo de 900 MB na api e no worker)
- GC da api: ${report.gc?.pauses ?? 'sem dado'} pausas somando ${report.gc?.pauseSeconds ?? 'sem dado'} s; maior pausa ${report.gc?.maxPauseSeconds ?? 'sem dado'} s; maior heap em uso ${report.gc ? Math.round(report.gc.maxHeapMb) : 'sem dado'} MB
`;
}
