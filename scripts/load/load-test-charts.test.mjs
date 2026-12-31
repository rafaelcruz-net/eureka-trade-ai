// Test of the load scenario "charts" of 261211-canvas-charts U1 (Step 18). Run with:
//   node --test scripts/load/load-test-charts.test.mjs
// No network and no database: the clock, the sleep and the reads are doubles; synthetic values only.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  CHART_PERIODS,
  CHARTS_LIMITS,
  CHARTS_PACE_MS,
  chartsAccountsSql,
  chartsFailures,
  chartsMarkdown,
  chartsReadStats,
  chartsRoute,
  chartsSnapshotsSql,
  chartsTraffic,
  passAdvice,
  passBetween,
  CHARTS_TREND_PACE_MS,
  CHARTS_TREND_TOKENS,
  SCANNER_LIST_PACE_MS,
  SCANNER_LIST_ROUTE,
  chartsMint,
  chartsMints,
  chartsSamplesSql,
  chartsTrendRoute,
  scannerFailures,
  scannerMarkdown,
  scannerReadStats,
  scannerTraffic,
  CHARTS_MIN_DURATION_S,
  SCANNER_DASHBOARD_PACE_MS,
  SCANNER_DASHBOARD_ROUTE,
  chartsDurationProblem,
  chartsSearchSeedProblems,
  chartsSearchSeedSql,
  matchedOf,
  scannerListRead,
  scannerSearchTerms,
  searchPrefixOf,
  CHARTS_PRICE_PACE_MS,
  CHARTS_PRICE_RESET_SQL,
  CHARTS_PRICE_TOKENS,
  PRICE_WINDOWS,
  chartsPriceMint,
  chartsPriceMints,
  chartsPriceRoute,
  chartsPriceSeedSql,
  priceCatchup,
  priceFailures,
  priceMarkdown,
  pricePassBetween,
  pricePassValid,
  priceReadStats,
  priceTraffic,
} from './charts.mjs';

/** A virtual clock with a timer queue, so concurrent users never inflate each other's measured times. */
function virtualIo({ latency = () => 100, status = () => 200 } = {}) {
  let now = Date.parse('2026-12-12T10:00:00Z');
  const timers = [];
  let scheduled = false;
  function advance() {
    if (scheduled) return;
    scheduled = true;
    setImmediate(() => {
      scheduled = false;
      if (timers.length === 0) return;
      timers.sort((a, b) => a.at - b.at);
      const next = timers.shift();
      now = Math.max(now, next.at);
      next.resolve();
      advance();
    });
  }
  function sleep(ms) {
    return new Promise((resolve) => {
      timers.push({ at: now + ms, resolve });
      advance();
    });
  }
  const routes = [];
  return {
    routes,
    io: {
      now: () => now,
      sleep,
      get: async (route) => {
        routes.push(route);
        await sleep(latency(route));
        return { status: status(route) };
      },
    },
  };
}

function report(overrides = {}) {
  const reads = Object.fromEntries(CHART_PERIODS.map((p) => [p, { count: 10, p50: 0.1, p95: 0.2, p99: 0.3 }]));
  return {
    date: '2026-12-12',
    users: 20,
    warmupSeconds: 60,
    durationSeconds: 600,
    reads,
    non200: 0,
    rateLimited: 0,
    maxMemoryMb: { api: 700, worker: 650, postgres: 400 },
    accounts: 1_020,
    pass: { runs: 2, pointsWritten: 1_020, accountFailures: 0, maxDurationSeconds: 60 },
    gc: { pauses: 12, pauseSeconds: 0.4, maxPauseSeconds: 0.05, maxHeapMb: 310 },
    ...overrides,
  };
}

test('every person reads the three periods in turn, under the limit of 30 per minute, timed after the warm-up', async () => {
  const { io, routes } = virtualIo({ latency: (route) => (route.endsWith('30D') ? 400 : 100) });
  const people = Array.from({ length: 20 }, (_, i) => ({ id: i }));

  const counts = await chartsTraffic({ people, warmupS: 10, durationS: 60, io });

  assert.ok(60_000 / CHARTS_PACE_MS < 30, 'at most 24 reads per person and minute');
  assert.deepEqual(new Set(routes), new Set(CHART_PERIODS.map((_, step) => chartsRoute(step))));
  const stats = chartsReadStats(counts.times);
  assert.equal(stats['1D'].p95, 0.1);
  assert.equal(stats['30D'].p95, 0.4);
  assert.ok(stats['7D'].count > 0);
  assert.equal(counts.non200, 0);
  const total = CHART_PERIODS.reduce((sum, period) => sum + counts.times[period].length, 0);
  assert.ok(total <= 20 * Math.ceil(60_000 / CHARTS_PACE_MS) + 20, 'the warm-up is not counted');
});

test('the gates fail on a p95 above 1 s, an answer other than 200, 900 MB or no writing pass of less than 5 minutes', () => {
  assert.deepEqual(chartsFailures(report()), []);
  const slow = report();
  slow.reads['7D'].p95 = 1.2;
  assert.deepEqual(chartsFailures(slow), ['p95 7D above 1 s']);
  assert.deepEqual(chartsFailures(report({ non200: 3 })), ['answers other than 200']);
  assert.deepEqual(chartsFailures(report({ maxMemoryMb: { api: 950, worker: 100 } })), ['memory of api at or above 900 MB']);
  assert.deepEqual(chartsFailures(report({ maxMemoryMb: { postgres: 1200 } })), [], 'postgres is not gated here');
  assert.deepEqual(chartsFailures(report({ pass: { runs: 1, pointsWritten: 0, maxDurationSeconds: 2 } })), [
    'no writing pass measured',
  ]);
  assert.deepEqual(chartsFailures(report({ pass: { runs: 1, pointsWritten: 5, maxDurationSeconds: 300 } })), [
    'pass of 5 minutes or more',
  ]);
  assert.equal(CHARTS_LIMITS.seriesP95Seconds, 1.0);
});

test('the pass is read from the worker metrics and above 200 ms per account or 4 minutes the report says what to do', () => {
  const before = 'charts_pass_runs_total{pass="pnl",result="ok"} 3.0\ncharts_pass_points_written_total{pass="pnl",status="KNOWN"} 100.0\n';
  const after = [
    'charts_pass_runs_total{pass="pnl",result="ok"} 5.0',
    'charts_pass_runs_total{pass="pnl",result="skipped_locked"} 9.0',
    'charts_pass_points_written_total{pass="pnl",status="KNOWN"} 1100.0',
    'charts_pass_points_written_total{pass="pnl",status="UNKNOWN"} 20.0',
    'charts_pass_account_failures_total{pass="pnl"} 0.0',
    'charts_pass_duration_seconds_max{pass="pnl"} 75.5',
  ].join('\n');

  const pass = passBetween(before, after);

  assert.deepEqual(pass, { runs: 2, pointsWritten: 1_020, accountFailures: 0, maxDurationSeconds: 75.5 });
  assert.equal(passAdvice(pass, 1_020), null, '74 ms per account');
  assert.match(passAdvice({ ...pass, maxDurationSeconds: 250 }, 1_020), /paralelizar as contas dentro da passada/);
  assert.match(passAdvice({ ...pass, maxDurationSeconds: 210 }, 1_000), /210 ms por conta/);
});

test('the seeds are synthetic and idempotent and the report records the GC and the heap without a gate', () => {
  const accounts = chartsAccountsSql(1_000);
  const snapshots = chartsSnapshotsSql(30);

  assert.equal((accounts.match(/on conflict do nothing/g) ?? []).length, 5);
  assert.match(accounts, /generate_series\(1, 1000\)/);
  assert.match(accounts, /'STOPPED'/);
  assert.doesNotMatch(accounts, /wallet/);
  assert.match(snapshots, /on conflict \(tenant_id, user_id, hour_start\) do nothing/);
  assert.match(snapshots, /interval '30 days'/);
  assert.throws(() => chartsSnapshotsSql(32));
  assert.throws(() => chartsAccountsSql(0));

  // 261229-cadastro-usuario U4 (BR8.1): the registration comes right after the account, for the same identifiers.
  const statements = accounts.split('\n');
  assert.match(statements[1], /^insert into app_user /);
  assert.match(statements[2], /^insert into user_registration /);
  assert.match(statements[2], /md5\('charts-user-' \|\| g\)::uuid, md5\('charts-tenant-' \|\| g\)::uuid/);
  assert.match(statements[2], /'Pessoa de Teste', 'carga@example\.test', 'PT'/);
  assert.match(statements[2], /generate_series\(1, 1000\)/);
  assert.doesNotMatch(accounts, /cpf/);

  const markdown = chartsMarkdown({ ...report({ pass: { runs: 1, pointsWritten: 9, accountFailures: 0, maxDurationSeconds: 250 } }), failures: [], passed: true });
  assert.match(markdown, /GC da api: 12 pausas/);
  assert.match(markdown, /maior heap em uso 310 MB/);
  assert.match(markdown, /Ação antes da publicação/);
  assert.match(markdown, /\| 30D \| 10 \|/);
});

// 261211-canvas-charts U2, Step 16 (US4.3; BR5.2; NFR1.1, NFR1.2, NFR1.5, NFR5.4): the scanner part of the scenario.

test('the trend asks 100 distinct synthetic Base58 mints in one URL within the 8 000 characters of the contract', () => {
  const mints = chartsMints();
  const route = chartsTrendRoute(mints);
  const value = new URL(`http://api${route}`).searchParams.get('tokens');

  assert.equal(mints.length, CHARTS_TREND_TOKENS);
  assert.equal(new Set(mints).size, 100);
  assert.ok(mints.every((mint) => /^[1-9A-HJ-NP-Za-km-z]{32,44}$/.test(mint)), 'Base58 of 32 to 44 characters');
  assert.equal(chartsMint(0), chartsMints(1)[0], 'deterministic');
  assert.ok(route.startsWith('/api/v1/scanner/trends?tokens='));
  assert.equal(value.split(',').length, 100);
  assert.ok(value.split(',').every((item) => item.startsWith('solana:')));
  assert.ok(value.length <= 8_000, `the value has ${value.length} characters`);
  assert.ok(route.length < 8_000, `the URL has ${route.length} characters`);
  assert.throws(() => chartsMint(-1));
});

test('the seed writes 24 hours of 5-minute samples of the 100 tokens in the two simulated sources, idempotent', () => {
  const sql = chartsSamplesSql();

  assert.equal((sql.match(/on conflict do nothing/g) ?? []).length, 2);
  assert.match(sql, /generate_series\(0, 287\)/);
  assert.match(sql, /'sim-a', 'sim-b'/);
  assert.match(sql, /'PRICE', 'KNOWN'/);
  assert.equal((sql.match(/'solana', 'ChartsLoadTrend/g) ?? []).length, 200, '100 tokens in each statement');
  assert.doesNotMatch(sql, /wallet|tenant/);
  assert.throws(() => chartsSamplesSql([]));
  assert.throws(() => chartsSamplesSql(chartsMints(101)));
});

test('every person reads the list every 15 s and the trend once a minute, within the 60 reads of the group scanner', async () => {
  const mints = chartsMints();
  const trendRoute = chartsTrendRoute(mints);
  const { io, routes } = virtualIo({ latency: (route) => (route === trendRoute ? 450 : 120) });
  const items = new Map();
  const get = io.get;
  io.get = async (route, person) => {
    const answer = await get(route, person);
    // 261213-canvas-fidelity U2: a list answer carries its matched total (CH 100, PR 5 000, the rest 5 200).
    const matched = route.includes('search=CH') ? 100 : route.includes('search=PR') ? 5_000 : 5_200;
    return route === trendRoute ? { ...answer, items: items.get(person.id) ?? 100 } : { ...answer, matched };
  };
  const people = Array.from({ length: 20 }, (_, i) => ({ id: i }));

  // 261213-canvas-fidelity U2 (BR7.1): 270 s, the minimum duration that measures every crossing and CH and PR.
  const counts = await scannerTraffic({ people, warmupS: 10, durationS: 270, io, mints });
  const stats = scannerReadStats(counts, mints);

  // 261213-canvas-fidelity U2 (BR5.8, BR7.1): plus the dashboard list once a minute, 4 + 1 + 1 per person and minute.
  assert.ok(
    60_000 / SCANNER_LIST_PACE_MS + 60_000 / CHARTS_TREND_PACE_MS + 60_000 / SCANNER_DASHBOARD_PACE_MS <= 60,
    'within 60 reads per minute',
  );
  assert.ok(
    routes.every(
      (route) =>
        route === trendRoute || route === SCANNER_DASHBOARD_ROUTE || route.startsWith(SCANNER_LIST_ROUTE),
    ),
  );
  assert.ok(routes.includes(SCANNER_LIST_ROUTE) && routes.includes(trendRoute));
  assert.equal(stats.list.p95, 0.12);
  assert.equal(stats.trend.p95, 0.45);
  assert.ok(stats.trend.count >= 20, 'every person reads the trend');
  assert.equal(stats.trendIncomplete, 0);
  assert.equal(stats.trendUrlLength, trendRoute.length);
  assert.deepEqual(scannerFailures(stats), []);
});

test('the scanner gates fail on a p95 above 1 s, an answer other than 200 or a trend without its 100 items', () => {
  const read = { count: 10, p50: 0.1, p95: 0.2, p99: 0.3 };
  const scanner = {
    list: read,
    // 261213-canvas-fidelity U2 (BR7.1, BR7.2): the reads of the search, the dashboard, the crossings and the floors.
    listPlain: read,
    listSearch: read,
    listCh: read,
    listBroad: read,
    dashboard: read,
    crossings: { prefixWithout: 2, prefixWith: 2, mintWithout: 2, mintWith: 2 },
    matchedMin: { ch: 100, broad: 5_000 },
    trend: { count: 10, p50: 0.3, p95: 0.6, p99: 0.7 },
    non200: 0,
    rateLimited: 0,
    trendIncomplete: 0,
    trendUrlLength: 5_900,
  };

  assert.deepEqual(chartsFailures(report({ scanner })), []);
  assert.deepEqual(chartsFailures(report({ scanner: { ...scanner, trend: { ...scanner.trend, p95: 1.3 } } })), [
    'p95 of the scanner trend above 1 s',
  ]);
  assert.deepEqual(chartsFailures(report({ scanner: { ...scanner, list: { count: 0, p95: null } } })), [
    'no sample of the scanner list',
  ]);
  assert.deepEqual(chartsFailures(report({ scanner: { ...scanner, non200: 2, rateLimited: 2 } })), [
    'scanner answers other than 200',
  ]);
  assert.deepEqual(chartsFailures(report({ scanner: { ...scanner, trendIncomplete: 1 } })), [
    'trend answers without the 100 items (URL cut?)',
  ]);
  const markdown = chartsMarkdown({ ...report({ scanner }), failures: [], passed: true });
  assert.match(markdown, /Scanner: lista com a variação de 24 h e tendência de 100 tokens/);
  assert.match(markdown, /Endereço da tendência: 5900 caracteres; respostas sem os 100 itens: 0/);
  assert.equal(scannerMarkdown(undefined), '');
});

// 261211-canvas-charts U3, Step 16 (US4.3; BR6.3; NFR1.1 to NFR1.4, NFR5.4 to NFR5.6, NFR7.4): the price part.

test('the price seed counts 5 000 synthetic tokens with 24 h of samples in two sources and 20 000 old points', () => {
  const sql = chartsPriceSeedSql();
  const statements = sql.split('\n');
  const mints = chartsPriceMints();

  assert.equal(statements.length, 4);
  assert.equal(CHARTS_PRICE_TOKENS, 5_000);
  assert.equal((sql.match(/generate_series\(1, 5000\) g/g) ?? []).length, 4, 'every statement over the 5 000 tokens');
  assert.match(statements[1], /generate_series\(0, 287\) i/, '288 buckets of 5 minutes');
  assert.match(statements[1], /'sim-a', 'sim-b'/);
  assert.equal(5_000 * 288 * 2, 2_880_000, 'about 2.9 million samples');
  assert.match(statements[2], /on conflict \(chain, mint, source_id, field\) do update/, 'the current observation');
  assert.match(statements[3], /interval '8 days' - interval '3 hours'/, '4 hours older than 7 days');
  assert.match(statements[3], /h \+ interval '65 minutes'/);
  assert.equal((sql.match(/on conflict do nothing/g) ?? []).length, 3);
  assert.doesNotMatch(sql, /wallet|tenant/);
  assert.equal(new Set(mints).size, 5_000);
  assert.ok(mints.every((mint) => /^[1-9A-HJ-NP-Za-km-z]{44}$/.test(mint)), 'Base58 of 44 characters');
  assert.equal(chartsPriceMint(10), 'ChartsLoadPrice111111111111111111111111111ba', 'the SQL translate of 10');
  assert.match(CHARTS_PRICE_RESET_SQL, /hour_start >= now\(\) - interval '7 days'/);
  assert.throws(() => chartsPriceMint(0));
  assert.throws(() => chartsPriceSeedSql(0));
});

test('every person reads the three windows of its token in turn, marked by window, within the 60 reads of the group', async () => {
  const { io, routes } = virtualIo({ latency: (route) => (route.endsWith('window=1D') ? 300 : 150) });
  const people = Array.from({ length: 20 }, (_, i) => ({ id: i }));
  const mints = chartsPriceMints(100);

  const counts = await priceTraffic({ people, warmupS: 10, durationS: 120, io, mints });
  const stats = priceReadStats(counts);

  assert.ok(60_000 / CHARTS_PRICE_PACE_MS + 4 + 1 <= 60, 'with the list and the trend, within 60 per minute');
  assert.deepEqual(new Set(routes.map((route) => new URL(`http://api${route}`).searchParams.get('window'))), new Set(PRICE_WINDOWS));
  assert.ok(routes.every((route) => route.startsWith('/api/v1/tokens/solana/ChartsLoadPrice')));
  assert.equal(stats.reads['1h'].p95, 0.15);
  assert.equal(stats.reads['4h'].p95, 0.15);
  assert.equal(stats.reads['1D'].p95, 0.3);
  assert.ok(stats.reads['1D'].count >= 20, 'every person reads the 1D');
  assert.equal(stats.non200, 0);
  assert.equal(chartsPriceRoute(mints[0], '1D'), `/api/v1/tokens/solana/${mints[0]}/price-history?window=1D`);
});

test('the run is an invalid measure without a price pass that wrote more than one hour, and fails above 1 s', () => {
  const before = 'charts_pass_runs_total{pass="price",result="ok"} 1.0\ncharts_pass_purged_rows_total{pass="price"} 0.0\n';
  const after = [
    'charts_pass_runs_total{pass="price",result="ok"} 3.0',
    'charts_pass_points_written_total{pass="price",status="KNOWN"} 110000.0',
    'charts_pass_points_written_total{pass="price",status="UNKNOWN"} 5000.0',
    'charts_pass_purged_rows_total{pass="price"} 20000.0',
    'charts_pass_duration_seconds_max{pass="price"} 95.0',
    'charts_pass_runs_total{pass="pnl",result="ok"} 9.0',
  ].join('\n');
  const pass = pricePassBetween(before, after);
  const reads = Object.fromEntries(PRICE_WINDOWS.map((w) => [w, { count: 10, p50: 0.1, p95: 0.4, p99: 0.5 }]));
  const price = { reads, non200: 0, rateLimited: 0, tokens: 5_000, pass };

  assert.deepEqual(pass, { runs: 2, pointsWritten: 115_000, accountFailures: 0, maxDurationSeconds: 95, purgedRows: 20_000 });
  assert.equal(pricePassValid(pass, 5_000), true);
  assert.deepEqual(priceFailures(price), []);
  assert.deepEqual(chartsFailures(report({ price })), []);
  assert.equal(pricePassValid({ ...pass, pointsWritten: 5_200 }, 5_000), false, 'one hour only');
  assert.deepEqual(priceFailures({ ...price, pass: { ...pass, runs: 0, pointsWritten: 0 } }), [
    'invalid measure: no price pass that wrote more than one hour ended in the window',
  ]);
  assert.deepEqual(priceFailures({ ...price, reads: { ...reads, '4h': { count: 9, p95: 1.4 } } }), [
    'p95 of the price series 4h above 1 s',
  ]);
  assert.deepEqual(priceFailures({ ...price, non200: 1 }), ['price series answers other than 200']);
});

test('the report reads the slowest hour and purge batch of the catch-up log and records the size of the table', () => {
  const log = [
    'INFO event=charts_pass_completed pass=price durationMillis=95000',
    'INFO event=charts_price_pass_catchup pass=price hoursWritten=23 slowestHourMillis=4100 purgeBatches=2 slowestPurgeBatchMillis=800 correlationId=x',
    'INFO event=charts_price_pass_catchup pass=price hoursWritten=1 slowestHourMillis=300 purgeBatches=3 slowestPurgeBatchMillis=120 correlationId=y',
  ].join('\n');
  const catchup = priceCatchup(log);
  const reads = Object.fromEntries(PRICE_WINDOWS.map((w) => [w, { count: 10, p50: 0.1, p95: 0.4, p99: 0.5 }]));
  const pass = { runs: 2, pointsWritten: 115_000, accountFailures: 0, maxDurationSeconds: 95, purgedRows: 20_000 };

  assert.deepEqual(catchup, {
    lines: 2,
    hoursWritten: 23,
    slowestHourMillis: 4_100,
    purgeBatches: 3,
    slowestPurgeBatchMillis: 800,
  });
  const markdown = chartsMarkdown({
    ...report({ price: { reads, non200: 0, rateLimited: 0, tokens: 5_000, pass, catchup, relationBytes: 4_194_304 } }),
    failures: [],
    passed: true,
  });
  assert.match(markdown, /Série de preço do detalhe \(U3\)/);
  assert.match(markdown, /\| 1D \| 10 \|/);
  assert.match(markdown, /23 horas numa passada; hora mais lenta 4100 ms/);
  assert.match(markdown, /4194304 bytes/);
  assert.match(markdown, /Medida válida \(uma passada com mais de uma hora gravada\): sim/);
  assert.match(markdown, /não se comparam diretamente com os da U2/);
  assert.equal(priceMarkdown(undefined), '');
});

// 261213-canvas-fidelity U2, Step 17 (US2.5; BR7.1 to BR7.3; NFR5.5, NFR5.6): the token search in the scenario charts.

const TERMS = { prefix: 'BO', mint: chartsMint(7) };

test('the mix by n from 0 to 15: half plain, a quarter prefix, a quarter mint, minLiquidity alternating inside each kind', () => {
  const reads = Array.from({ length: 16 }, (_, n) => scannerListRead(n, TERMS, 5));
  const shape = reads.map((read) => `${read.kind}${read.minLiquidity ? '+min' : ''}`);

  assert.deepEqual(shape, [
    'plain', 'prefix', 'plain', 'mint', 'plain', 'prefix+min', 'plain', 'mint+min',
    'plain', 'prefix', 'plain', 'mint', 'plain', 'prefix+min', 'plain', 'mint+min',
  ]);
  assert.equal(reads[0].route, SCANNER_LIST_ROUTE);
  assert.equal(reads[1].route, `${SCANNER_LIST_ROUTE}&search=BO`);
  assert.equal(reads[7].route, `${SCANNER_LIST_ROUTE}&search=${TERMS.mint}&minLiquidity=1000`);
  assert.throws(() => scannerListRead(-1, TERMS));
});

test('each person reads the fixed prefixes CH, CH, PR, PR and then the term taken', () => {
  assert.deepEqual(
    [0, 1, 2, 3, 4, 5].map((k) => searchPrefixOf(k, TERMS)),
    ['CH', 'CH', 'PR', 'PR', 'BO', 'BO'],
  );
  // The prefix reads are at n = 1, 5, 9, 13: CH without and with minLiquidity, then PR without and with it.
  const fixed = [1, 5, 9, 13].map((n, k) => scannerListRead(n, TERMS, k));
  assert.deepEqual(
    fixed.map((read) => [read.term, read.minLiquidity]),
    [['CH', false], ['CH', true], ['PR', false], ['PR', true]],
  );
});

test('the terms: a valid symbol, unknown, one character and no line that serves', () => {
  assert.deepEqual(scannerSearchTerms([{ symbol: 'unknown', mint: 'x' }, { symbol: 'B', mint: 'y' }, { symbol: 'bonk', mint: TERMS.mint }]), {
    prefix: 'bo',
    mint: TERMS.mint,
  });
  assert.deepEqual(scannerSearchTerms([{ symbol: 'UNKNOWN' }, { symbol: 'Z' }, { symbol: '%%ab' }]), {
    prefix: 'CH',
    mint: chartsMint(0),
  });
  assert.deepEqual(scannerSearchTerms(undefined), { prefix: 'CH', mint: chartsMint(0) });
});

test('the search seed gives the 100 CHRT only a recent KNOWN price in market_observation, idempotent', () => {
  const sql = chartsSearchSeedSql(chartsMints());

  assert.equal(sql.match(/insert into market_observation/g)?.length, 1);
  assert.match(sql, /on conflict \(chain, mint, source_id, field\) do update/);
  assert.match(sql, /'PRICE', 'KNOWN'/);
  assert.doesNotMatch(sql, /LIQUIDITY|VOLUME_24H|HOLDERS|CREATED_AT/);
  assert.equal(sql.match(/ChartsLoadTrend/g)?.length, 100);
  assert.throws(() => chartsSearchSeedSql([]));
  assert.throws(() => chartsSearchSeedSql(chartsMints(101)));
});

test('the probe makes an invalid measure below the floors, CH with 0 included', () => {
  assert.deepEqual(chartsSearchSeedProblems({ universe: 5_100, ch: 100, broad: 5_000 }), []);
  assert.equal(chartsSearchSeedProblems({ universe: 5_099, ch: 100, broad: 5_000 }).length, 1);
  assert.match(chartsSearchSeedProblems({ universe: 5_200, ch: 0, broad: 5_000 })[0], /prefix CH below 100/);
  assert.equal(chartsSearchSeedProblems({ universe: 5_200, ch: 100, broad: 4_999 }).length, 1);
  assert.equal(chartsSearchSeedProblems({ universe: 0, ch: 0, broad: 0 }).length, 3);
  assert.equal(matchedOf({ total: 3, excludedByUnknown: 2, pendingNewTokens: 1 }), 6);
  assert.equal(matchedOf(undefined), 0);
});

test('DURATION_S below 270 s is refused with a clear message', () => {
  assert.equal(CHARTS_MIN_DURATION_S, 270);
  for (const ok of [270, 600]) assert.equal(chartsDurationProblem(ok), null);
  for (const bad of [269, 0, -1, Number.NaN, 150.5, '600']) {
    assert.match(chartsDurationProblem(bad) ?? '', /DURATION_S must be at least 270 s/);
  }
});

test('a run of exactly 270 s measures every crossing, CH and PR apart, and the dashboard once a minute', async () => {
  const { io, routes } = virtualIo({ latency: (route) => (route.includes('search=PR') ? 300 : 100) });
  const get = io.get;
  io.get = async (route, person) => ({
    ...(await get(route, person)),
    matched: route.includes('search=CH') ? 100 : route.includes('search=PR') ? 5_000 : 5_200,
    items: 100,
  });
  const people = [{ id: 0 }, { id: 1 }];

  const stats = scannerReadStats(
    await scannerTraffic({ people, warmupS: 0, durationS: 270, io, mints: chartsMints(), terms: TERMS }),
  );

  for (const crossing of Object.values(stats.crossings)) assert.ok(crossing >= 2);
  assert.equal(stats.listCh.count, 4);
  assert.equal(stats.listBroad.count, 4);
  assert.equal(stats.listBroad.p95, 0.3);
  assert.equal(stats.listPlain.p95, 0.1);
  assert.deepEqual(stats.matchedMin, { ch: 100, broad: 5_000 });
  assert.ok(stats.dashboard.count >= 8 && stats.dashboard.count <= 10, 'one dashboard read a minute');
  assert.ok(routes.includes(SCANNER_DASHBOARD_ROUTE));
  assert.ok(routes.some((route) => route.includes(`search=${TERMS.mint}`)));
  assert.deepEqual(scannerFailures(stats), []);
});

test('the gates fail on a crossing without a read, a matched total of CH below its floor and a p95 of PR above 1 s', () => {
  const read = { count: 4, p50: 0.1, p95: 0.2, p99: 0.3 };
  const scanner = {
    list: read,
    listPlain: read,
    listSearch: read,
    listCh: read,
    listBroad: read,
    dashboard: read,
    trend: read,
    crossings: { prefixWithout: 1, prefixWith: 1, mintWithout: 1, mintWith: 1 },
    matchedMin: { ch: 100, broad: 5_000 },
    non200: 0,
    rateLimited: 0,
    trendIncomplete: 0,
    trendUrlLength: 5_900,
  };

  assert.deepEqual(scannerFailures(scanner), []);
  assert.deepEqual(scannerFailures({ ...scanner, crossings: { ...scanner.crossings, mintWith: 0 } }), [
    'no measured read of the crossing mintWith',
  ]);
  assert.deepEqual(scannerFailures({ ...scanner, matchedMin: { ch: 0, broad: 5_000 } }), [
    'invalid measure: a read of CH matched below 100',
  ]);
  assert.deepEqual(scannerFailures({ ...scanner, listBroad: { ...read, p95: 1.2 } }), [
    'p95 of the scanner listBroad above 1 s',
  ]);
  assert.deepEqual(scannerFailures({ ...scanner, dashboard: { count: 0, p95: null } }), [
    'no sample of the scanner dashboard',
  ]);
  const markdown = scannerMarkdown({ ...scanner, probe: { universe: 5_200, ch: 100, broad: 5_000 }, terms: TERMS });
  assert.match(markdown, /Busca pelo prefixo largo PR \(pior caso da busca\)/);
  assert.match(markdown, /Lista do painel, limit=4/);
  assert.match(markdown, /Universo da lista no run \(sonda\): 5200/);
});
