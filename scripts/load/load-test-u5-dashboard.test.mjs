// 261216-web-canvas-fidelity U2 (Step 19): the part of the dashboard in the scenario u5. Run with:
//   node --test scripts/load/load-test-u5-dashboard.test.mjs
// Fixed instants only; no database, no network.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import {
  U5_BOT_NAME_PATTERN,
  U5_DASHBOARD_ROUTES,
  U5_DASHBOARD_SEED_COUNT_SQL,
  U5_PAPER_FILLS_PER_BOT,
  U5_PNL_SAMPLE_SQL,
  U5_PNL_SEED_COUNT_SQL,
  U5_REAL_ORDERS_PER_BOT,
  U5_SNAPSHOT_HOURS,
  u5DashboardCalls,
  u5DashboardRange,
  u5DashboardSeedOf,
  u5GcOf,
  u5MarkedAccountsSql,
  u5PaperCountPlanSql,
  u5PaperFillsSql,
  u5PnlCalls,
  u5PnlSampleOf,
  u5PnlSeedOf,
  u5RealOrdersSql,
  u5SnapshotsSql,
} from './u5-dashboard.mjs';

const NOW = Date.parse('2026-12-17T12:00:00.000Z');

test('the routes of the dashboard and of the screen P&L, as the server histogram names them', () => {
  // 261216-web-canvas-fidelity U3 (Step 22): the P&L with the previous window and the PAPER ledger with the symbols.
  assert.deepEqual(U5_DASHBOARD_ROUTES, [
    '/api/v1/pnl/paper/equity',
    '/api/v1/pnl/by-mode',
    '/api/v1/pnl',
    '/api/v1/ledger',
  ]);
});

test('one opening of the screen P&L reads the PAPER block, the P&L of 7 days with the previous 7 and the ledger', () => {
  const calls = u5PnlCalls(NOW);

  assert.equal(calls.length, 3);
  const block = new URL(calls[0], 'http://localhost');
  assert.equal(block.pathname, '/api/v1/pnl/by-mode');
  assert.equal(block.searchParams.get('market'), 'PAPER');
  assert.equal(block.searchParams.get('period'), 'RANGE');
  const comparison = new URL(calls[1], 'http://localhost');
  assert.equal(comparison.pathname, '/api/v1/pnl');
  assert.equal(comparison.searchParams.get('from'), '2026-12-10T12:00:00.000Z');
  assert.equal(comparison.searchParams.get('to'), '2026-12-17T12:00:00.000Z');
  assert.equal(comparison.searchParams.get('previousFrom'), '2026-12-03T12:00:00.000Z');
  assert.equal(comparison.searchParams.get('previousTo'), '2026-12-10T12:00:00.000Z');
  assert.equal(calls[2], '/api/v1/ledger?limit=20');
  assert.throws(() => u5PnlCalls(Number.NaN), /now must be a number/);
});

test('the PAPER seed writes a filled order and its fill per minute for the PAPER bots of the run, never twice', () => {
  const [orders, fills, ...rest] = u5PaperFillsSql(3).split('\n');

  assert.equal(rest.length, 0);
  assert.match(orders, /^insert into paper_order \(/);
  assert.match(orders, /'TRADE', 'BUY', 'solana', /);
  assert.match(orders, /'FILLED', null, now\(\) - g \* interval '1 minute'/);
  assert.match(fills, /^insert into fill \(/);
  assert.match(fills, /'PAPER', 'solana', /);
  assert.match(fills, /'load-u5', now\(\) - g/);
  for (const statement of [orders, fills]) {
    assert.ok(statement.includes(`b.name like '${U5_BOT_NAME_PATTERN}' and b.market = 'PAPER'`));
    assert.match(statement, /generate_series\(1, 3\)/);
    assert.match(statement, /on conflict do nothing;$/);
    assert.doesNotMatch(statement, /\bupdate\b|\bdelete\b|'REAL'/i);
  }
  assert.ok(u5PaperFillsSql().includes(`generate_series(1, ${U5_PAPER_FILLS_PER_BOT})`));
  assert.throws(() => u5PaperFillsSql(0), /perBot must be 1 to 1000/);
  assert.throws(() => u5PaperFillsSql(1_001), /perBot must be 1 to 1000/);
});

test('the snapshots are whole KNOWN PAPER hours of the people of the run, 14 days back, never replacing the pass', () => {
  const sql = u5SnapshotsSql(48);

  assert.match(sql, /^insert into pnl_snapshot \(tenant_id, user_id, hour_start, mode, status, amount, /);
  assert.match(sql, /date_trunc\('hour', now\(\)\) - g \* interval '1 hour', 'PAPER', 'KNOWN'/);
  assert.match(sql, /generate_series\(0, 47\)/);
  assert.match(sql, /on conflict do nothing;$/);
  assert.ok(sql.includes(`name like '${U5_BOT_NAME_PATTERN}' and market = 'PAPER'`));
  assert.equal(U5_SNAPSHOT_HOURS, 336);
  assert.throws(() => u5SnapshotsSql(0), /hours must be 1 to 744/);
  assert.throws(() => u5SnapshotsSql(745), /hours must be 1 to 744/);
});

test('the count of the seed of the screen P&L is read and an empty seed stops the run', () => {
  assert.match(U5_PNL_SEED_COUNT_SQL, /from fill where market_source = 'load-u5'/);
  assert.match(U5_PNL_SEED_COUNT_SQL, /from pnl_snapshot s/);
  assert.deepEqual(u5PnlSeedOf('1000,6720\n'), { paperFills: 1000, snapshots: 6720 });
  assert.throws(() => u5PnlSeedOf('0,10'), /no PAPER fill of the run/);
  assert.throws(() => u5PnlSeedOf('10,0'), /no snapshot of the run/);
  assert.throws(() => u5PnlSeedOf('x'), /unreadable seed count/);
});

test('the plan of the count of the PAPER orders carries only the two UUIDs of the sample and the window', () => {
  const sample = u5PnlSampleOf(
    '11111111-1111-1111-1111-111111111111,22222222-2222-2222-2222-222222222222\n',
  );
  const sql = u5PaperCountPlanSql(sample, NOW);

  assert.match(U5_PNL_SAMPLE_SQL, /limit 1;$/);
  assert.match(sql, /^EXPLAIN select count\(\*\) from fill f where f\.owner_user_id = '2222/);
  assert.match(sql, /f\.tenant_id = '1111[^']*' and f\.mode = 'PAPER'/);
  assert.match(sql, /f\.filled_at >= '2026-12-10T12:00:00\.000Z' and f\.filled_at < '2026-12-17T12:00:00\.000Z'$/);
  assert.throws(() => u5PnlSampleOf("x'; drop table fill; --,y"), /unreadable sample/);
  assert.throws(() => u5PaperCountPlanSql({ tenantId: 'a', userId: 'b' }, NOW), /unreadable sample/);
});

test('the pauses of the collector are summed over the collectors of the Prometheus text', () => {
  const metrics = [
    '# HELP jvm_gc_pause_seconds Time spent in GC pause',
    'jvm_gc_pause_seconds_count{action="end of minor GC",cause="Allocation Failure",gc="Copy"} 12.0',
    'jvm_gc_pause_seconds_sum{action="end of minor GC",cause="Allocation Failure",gc="Copy"} 0.3',
    'jvm_gc_pause_seconds_count{action="end of major GC",cause="Allocation Failure",gc="MarkSweepCompact"} 2.0',
    'jvm_gc_pause_seconds_sum{action="end of major GC",cause="Allocation Failure",gc="MarkSweepCompact"} 0.5',
    'jvm_gc_pause_seconds_max{gc="Copy"} 0.1',
  ].join('\n');

  assert.deepEqual(u5GcOf(metrics), { pauses: 14, seconds: 0.8 });
  assert.deepEqual(u5GcOf(''), { pauses: 0, seconds: 0 });
});

test('one opening reads the list of the bots, the PAPER equity and the P&L of the last 7 days', () => {
  const calls = u5DashboardCalls(NOW);

  assert.equal(calls.length, 3);
  assert.equal(calls[0], '/api/v1/bots');
  assert.equal(calls[1], '/api/v1/pnl/paper/equity');
  const range = new URL(calls[2], 'http://localhost');
  assert.equal(range.pathname, '/api/v1/pnl/by-mode');
  assert.equal(range.searchParams.get('period'), 'RANGE');
  assert.equal(range.searchParams.get('from'), '2026-12-10T12:00:00.000Z');
  assert.equal(range.searchParams.get('to'), '2026-12-17T12:00:00.000Z');
});

test('the window of the period refuses an instant that is not a number', () => {
  assert.deepEqual(u5DashboardRange(NOW), {
    from: '2026-12-10T12:00:00.000Z',
    to: '2026-12-17T12:00:00.000Z',
  });
  assert.throws(() => u5DashboardRange(Number.NaN), /now must be a number/);
});

test('the mark of the PAPER accounts reaches only the open accounts of the run and never replaces a mark of the job', () => {
  const sql = u5MarkedAccountsSql();

  assert.match(sql, /^insert into equity_peak \(bot_id, tenant_id, owner_user_id, mode, /);
  assert.match(sql, /'PAPER', 1000\.000000, now\(\), 1000\.000000, now\(\)/);
  assert.match(sql, /a\.status in \('OPEN', 'CLOSING'\)/);
  assert.ok(sql.includes(`b.name like '${U5_BOT_NAME_PATTERN}'`));
  assert.match(sql, /on conflict \(bot_id\) do nothing;$/);
  assert.doesNotMatch(sql, /\bupdate\b|\bdelete\b/i);
});

test('the REAL seed writes one STOPPED REAL bot per person and CONFIRMED BUY orders with a signature, never twice', () => {
  const [bots, orders, ...rest] = u5RealOrdersSql(3).split('\n');

  assert.equal(rest.length, 0);
  assert.match(bots, /^insert into bot \(/);
  assert.match(bots, /'STOPPED', now\(\), now\(\), now\(\), 'REAL'/);
  assert.match(bots, /on conflict do nothing;$/);
  assert.match(orders, /^insert into real_order \(/);
  assert.match(orders, /'BOT', 'load-u5-last:'/);
  assert.match(orders, /'BUY', 'So11111111111111111111111111111111111111112', 1000, /);
  assert.match(orders, /'CONFIRMED', 'load-u5-' \|\| md5/);
  assert.match(orders, /generate_series\(1, 3\)/);
  assert.match(orders, /on conflict do nothing;$/);
  // Only the people of the run (their PAPER bots of u5Bots), never another account.
  for (const statement of [bots, orders]) {
    assert.ok(statement.includes(`name like '${U5_BOT_NAME_PATTERN}' and market = 'PAPER'`));
  }
  assert.ok(u5RealOrdersSql().includes(`generate_series(1, ${U5_REAL_ORDERS_PER_BOT})`));
});

test('the REAL seed refuses a size outside 1 to 1000 orders', () => {
  assert.throws(() => u5RealOrdersSql(0), /perBot must be 1 to 1000/);
  assert.throws(() => u5RealOrdersSql(1.5), /perBot must be 1 to 1000/);
  assert.throws(() => u5RealOrdersSql(1_001), /perBot must be 1 to 1000/);
});

test('the count of the seed is read for the report and an empty seed stops the run', () => {
  assert.match(U5_DASHBOARD_SEED_COUNT_SQL, /from equity_peak e join bot b/);
  assert.match(U5_DASHBOARD_SEED_COUNT_SQL, /idempotency_key like 'load-u5-last:%'/);
  assert.deepEqual(u5DashboardSeedOf('20,1000\n'), { markedAccounts: 20, confirmedOrders: 1000 });
  assert.throws(() => u5DashboardSeedOf('0,1000'), /no PAPER account of the run is marked/);
  assert.throws(() => u5DashboardSeedOf('20,0'), /no CONFIRMED REAL order of the run/);
  assert.throws(() => u5DashboardSeedOf('x'), /unreadable seed count/);
});

test('the scenario u5 measures the routes of the dashboard, opens the dashboard and seeds before the measure', () => {
  const whole = readFileSync(new URL('./load-test.mjs', import.meta.url), 'utf8');

  assert.match(whole, /\.\.\.U5_DASHBOARD_ROUTES,/);
  assert.match(whole, /u5DashboardCalls\(Date\.now\(\)\)/);
  const script = whole.slice(whole.indexOf('async function runU5()'));
  const seed = script.indexOf('await psql(u5MarkedAccountsSql())');
  const real = script.indexOf('u5RealOrdersSql(U5_REAL_ORDERS_PER_BOT)');
  const bots = script.indexOf('for (const person of people) await u5Bots(person);');
  const measure = script.indexOf('const startedAt = Date.now();');
  assert.ok(bots > 0 && seed > bots && real > bots, 'the seed runs after the bots of the run exist');
  assert.ok(measure > seed && measure > real, 'the seed runs before the measure');
});

test('the scenario u5 opens the screen P&L in the loop, seeds it before the measure and records the GC and the plan', () => {
  const whole = readFileSync(new URL('./load-test.mjs', import.meta.url), 'utf8');

  assert.match(whole, /u5PnlCalls\(Date\.now\(\)\)/);
  const script = whole.slice(whole.indexOf('async function runU5()'));
  const bots = script.indexOf('for (const person of people) await u5Bots(person);');
  const fills = script.indexOf('u5PaperFillsSql(U5_PAPER_FILLS_PER_BOT)');
  const snapshots = script.indexOf('await psql(u5SnapshotsSql(U5_SNAPSHOT_HOURS))');
  const measure = script.indexOf('const startedAt = Date.now();');
  assert.ok(fills > bots && snapshots > bots, 'the seed runs after the bots of the run exist');
  assert.ok(measure > fills && measure > snapshots, 'the seed runs before the measure');
  assert.match(script, /watchJvm\(deadline, jvm\)/);
  assert.match(script, /pnlSeed,\n\s+gc: \{/);
  assert.match(script, /paperCountPlan: countPlan,/);
});
