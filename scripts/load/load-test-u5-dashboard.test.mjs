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
  U5_REAL_ORDERS_PER_BOT,
  u5DashboardCalls,
  u5DashboardRange,
  u5DashboardSeedOf,
  u5MarkedAccountsSql,
  u5RealOrdersSql,
} from './u5-dashboard.mjs';

const NOW = Date.parse('2026-12-17T12:00:00.000Z');

test('the routes of the dashboard are the PAPER equity and the P&L by mode, as the server histogram names them', () => {
  assert.deepEqual(U5_DASHBOARD_ROUTES, ['/api/v1/pnl/paper/equity', '/api/v1/pnl/by-mode']);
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
