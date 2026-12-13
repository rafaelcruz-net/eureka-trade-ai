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

  assert.equal((accounts.match(/on conflict do nothing/g) ?? []).length, 4);
  assert.match(accounts, /generate_series\(1, 1000\)/);
  assert.match(accounts, /'STOPPED'/);
  assert.doesNotMatch(accounts, /wallet/);
  assert.match(snapshots, /on conflict \(tenant_id, user_id, hour_start\) do nothing/);
  assert.match(snapshots, /interval '30 days'/);
  assert.throws(() => chartsSnapshotsSql(32));
  assert.throws(() => chartsAccountsSql(0));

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
    return route === trendRoute ? { ...answer, items: items.get(person.id) ?? 100 } : answer;
  };
  const people = Array.from({ length: 20 }, (_, i) => ({ id: i }));

  const counts = await scannerTraffic({ people, warmupS: 10, durationS: 120, io, mints });
  const stats = scannerReadStats(counts, mints);

  assert.ok(60_000 / SCANNER_LIST_PACE_MS + 60_000 / CHARTS_TREND_PACE_MS <= 60, 'within 60 reads per minute');
  assert.deepEqual(new Set(routes), new Set([SCANNER_LIST_ROUTE, trendRoute]));
  assert.equal(stats.list.p95, 0.12);
  assert.equal(stats.trend.p95, 0.45);
  assert.ok(stats.trend.count >= 20, 'every person reads the trend');
  assert.equal(stats.trendIncomplete, 0);
  assert.equal(stats.trendUrlLength, trendRoute.length);
  assert.deepEqual(scannerFailures(stats), []);
});

test('the scanner gates fail on a p95 above 1 s, an answer other than 200 or a trend without its 100 items', () => {
  const scanner = {
    list: { count: 10, p50: 0.1, p95: 0.2, p99: 0.3 },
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
