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
