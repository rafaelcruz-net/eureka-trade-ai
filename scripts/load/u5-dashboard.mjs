// 261216-web-canvas-fidelity U2 (Step 19; NFR of the Unit: the list of the bots with the last order, the PAPER equity
// and the P&L of the period stay heavy reads of the server): the part of the scenario u5 of scripts/load/load-test.mjs
// that the new dashboard adds. Pure functions only (no database, no network), so node:test checks them:
//   - the routes of the dashboard that the report measures, beside the routes of U5;
//   - the calls of one opening of the dashboard (the list of the bots, the PAPER equity and the P&L of the last 7 days);
//   - the seed: every open PAPER account of the run marked (a known equity, as the marking job writes it, never
//     replacing a mark of the job), and one STOPPED REAL bot per person of the run with CONFIRMED orders, so the list
//     reads the last order of both modes. No real wallet, no transaction, no network: rows of the local database only.

/**
 * The routes of the dashboard, with the template the server histogram uses. 261216-web-canvas-fidelity U3 (Step 22;
 * NFR8.25, NFR8.26): the screen P&L of the canvas adds the P&L with the previous window (`GET /api/v1/pnl`, with the
 * count of the PAPER orders in the PAPER block of `by-mode`) and the PAPER ledger with the symbols (`GET /api/v1/ledger`).
 */
export const U5_DASHBOARD_ROUTES = [
  '/api/v1/pnl/paper/equity',
  '/api/v1/pnl/by-mode',
  '/api/v1/pnl',
  '/api/v1/ledger',
];

/** How many CONFIRMED orders the seed writes for the REAL bot of each person. */
export const U5_REAL_ORDERS_PER_BOT = 50;

/** The name of the bots of the run (u5Bots in load-test.mjs): the seed only reaches the people of the run. */
export const U5_BOT_NAME_PATTERN = 'Carga %';

const DAY_MS = 86_400_000;

/** The window of "P&L do período" at the opening of the dashboard: the last 7 days, up to now (ISO instants). */
export function u5DashboardRange(now) {
  if (!Number.isFinite(now)) throw new Error('now must be a number of milliseconds');
  return { from: new Date(now - 7 * DAY_MS).toISOString(), to: new Date(now).toISOString() };
}

/** The three calls of one opening of the dashboard, in the order the screen sends them (all in parallel). */
export function u5DashboardCalls(now) {
  const { from, to } = u5DashboardRange(now);
  const query = new URLSearchParams({ period: 'RANGE', from, to }).toString();
  return ['/api/v1/bots', '/api/v1/pnl/paper/equity', `/api/v1/pnl/by-mode?${query}`];
}

/**
 * Marks every open PAPER account of the people of the run with a known equity, as the marking job writes it (a row of
 * equity_peak per account). `on conflict do nothing`: a mark the job already wrote is never replaced.
 */
export function u5MarkedAccountsSql() {
  return `insert into equity_peak (bot_id, tenant_id, owner_user_id, mode, peak_equity, peak_at, last_equity, last_equity_at)
select a.bot_id, a.tenant_id, a.owner_user_id, 'PAPER', 1000.000000, now(), 1000.000000, now()
from paper_account a
where a.status in ('OPEN', 'CLOSING')
  and exists (select 1 from bot b where b.bot_id = a.bot_id and b.name like '${U5_BOT_NAME_PATTERN}')
on conflict (bot_id) do nothing;`;
}

/**
 * One STOPPED REAL bot per person of the run (fixed ids, so a second run writes nothing new) and `perBot` CONFIRMED BUY
 * orders of it, one per minute back from now. The orders are rows of the local database only: never signed, never sent.
 */
export function u5RealOrdersSql(perBot = U5_REAL_ORDERS_PER_BOT) {
  if (!Number.isInteger(perBot) || perBot < 1 || perBot > 1_000) throw new Error('perBot must be 1 to 1000 orders');
  const people = `select distinct tenant_id, owner_user_id from bot where name like '${U5_BOT_NAME_PATTERN}' and market = 'PAPER'`;
  const botId = `md5('u5-real-bot-' || p.owner_user_id)::uuid`;
  return [
    `insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state, created_at, updated_at, stopped_at, market) select ${botId}, p.tenant_id, p.owner_user_id, 'Carga REAL', 'MOMENTUM_VOLUME', 'v1', 'STOPPED', now(), now(), now(), 'REAL' from (${people}) p on conflict do nothing;`,
    `insert into real_order (real_order_id, tenant_id, user_id, bot_id, origin, idempotency_key, side, mint, input_lamports, operation_mode, signing_mode, max_slippage_bps, reason, state, tx_signature, created_at, updated_at) select md5('u5-real-order-' || p.owner_user_id || '-' || g)::uuid, p.tenant_id, p.owner_user_id, ${botId}, 'BOT', 'load-u5-last:' || p.owner_user_id || ':' || g, 'BUY', 'So11111111111111111111111111111111111111112', 1000, 'AUTO_FULL', 'AUTO_FULL', 100, 'carga', 'CONFIRMED', 'load-u5-' || md5(p.owner_user_id || '-' || g), now() - g * interval '1 minute', now() - g * interval '1 minute' from (${people}) p cross join generate_series(1, ${perBot}) g on conflict do nothing;`,
  ].join('\n');
}

/** Counts the seed for the report: the marked PAPER accounts and the CONFIRMED orders of the REAL bots of the run. */
export const U5_DASHBOARD_SEED_COUNT_SQL = `select (select count(*) from equity_peak e join bot b on b.bot_id = e.bot_id where b.name like '${U5_BOT_NAME_PATTERN}') || ',' || (select count(*) from real_order where idempotency_key like 'load-u5-last:%');`;

/** Reads the answer of the count above ("marked,orders") and refuses a seed that wrote nothing. */
export function u5DashboardSeedOf(text) {
  const [marked, orders] = String(text).trim().split(',').map(Number);
  if (!Number.isInteger(marked) || !Number.isInteger(orders)) throw new Error(`unreadable seed count: ${text}`);
  if (marked < 1) throw new Error('no PAPER account of the run is marked');
  if (orders < 1) throw new Error('no CONFIRMED REAL order of the run');
  return { markedAccounts: marked, confirmedOrders: orders };
}

// ----- 261216-web-canvas-fidelity U3 (Step 22; NFR8.25, NFR8.26): the screen P&L of the canvas -----

/** How many filled PAPER orders the seed writes per PAPER bot of the run (the count of "Ordens PAPER" reads them). */
export const U5_PAPER_FILLS_PER_BOT = 50;

/** How many whole hours of snapshots the seed writes per person: 14 days, the 7 days and the previous 7 days. */
export const U5_SNAPSHOT_HOURS = 14 * 24;

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;

/**
 * The calls of one opening of the screen P&L with "7 dias" and "Comparar com o período anterior", in the order the
 * screen sends them: the PAPER block of `by-mode` (with the count of the PAPER orders), the P&L with the previous
 * window (the current one [now − 7 d, now], the previous one [now − 14 d, now − 7 d], 7 days at most) and the first page
 * of the PAPER ledger with the symbols.
 */
export function u5PnlCalls(now) {
  const { from, to } = u5DashboardRange(now);
  const previousFrom = new Date(now - 14 * DAY_MS).toISOString();
  const block = new URLSearchParams({ period: 'RANGE', from, to, market: 'PAPER' }).toString();
  const comparison = new URLSearchParams({ from, to, previousFrom, previousTo: from }).toString();
  return [`/api/v1/pnl/by-mode?${block}`, `/api/v1/pnl?${comparison}`, '/api/v1/ledger?limit=20'];
}

/**
 * `perBot` filled PAPER buys of each PAPER bot of the run (an order and its fill, one per minute back from now, fixed
 * ids so a second run writes nothing new), as the simulator writes them. Rows of the local database only.
 */
export function u5PaperFillsSql(perBot = U5_PAPER_FILLS_PER_BOT) {
  if (!Number.isInteger(perBot) || perBot < 1 || perBot > 1_000) throw new Error('perBot must be 1 to 1000 fills');
  const bots = `select a.bot_id, a.tenant_id, a.owner_user_id from paper_account a join bot b on b.bot_id = a.bot_id where b.name like '${U5_BOT_NAME_PATTERN}' and b.market = 'PAPER'`;
  const orderId = `md5('u5-paper-order-' || p.bot_id || '-' || g)::uuid`;
  const at = `now() - g * interval '1 minute'`;
  return [
    `insert into paper_order (order_id, tenant_id, owner_user_id, bot_id, mode, decision_id, idempotency_key, content_digest, kind, side, chain, token_mint, requested_quantity, limits_version, status, not_filled_reason, created_at) select ${orderId}, p.tenant_id, p.owner_user_id, p.bot_id, 'PAPER', md5('u5-paper-decision-' || p.bot_id || '-' || g)::uuid, 'load-u5-paper:' || p.bot_id || ':' || g, repeat('0', 64), 'TRADE', 'BUY', 'solana', 'So11111111111111111111111111111111111111112', 1, 1, 'FILLED', null, ${at} from (${bots}) p cross join generate_series(1, ${perBot}) g on conflict do nothing;`,
    `insert into fill (fill_id, order_id, tenant_id, owner_user_id, bot_id, mode, chain, token_mint, filled_quantity, reference_price, quoted_price, fill_price, spread_pct, impact_pct, slippage_pct, liquidity_consumed_pct, liquidity_used, gross_amount, fees, realized, market_source, market_observed_at, simulation_policy_version, filled_at) select md5('u5-paper-fill-' || p.bot_id || '-' || g)::uuid, ${orderId}, p.tenant_id, p.owner_user_id, p.bot_id, 'PAPER', 'solana', 'So11111111111111111111111111111111111111112', 1, 1, 1, 1, 0, 0, 0, 0, 1000, 1, 0.010000, null, 'load-u5', ${at}, 'v1', ${at} from (${bots}) p cross join generate_series(1, ${perBot}) g on conflict do nothing;`,
  ].join('\n');
}

/**
 * `hours` whole-hour KNOWN snapshots of the P&L PAPER of each person of the run, back from the last whole hour, as the
 * hourly pass writes them (never replacing a snapshot of the pass): the comparison reads two of them per request.
 */
export function u5SnapshotsSql(hours = U5_SNAPSHOT_HOURS) {
  if (!Number.isInteger(hours) || hours < 1 || hours > 31 * 24) throw new Error('hours must be 1 to 744');
  const people = `select distinct tenant_id, owner_user_id from bot where name like '${U5_BOT_NAME_PATTERN}' and market = 'PAPER'`;
  return `insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason, recorded_at) select p.tenant_id, p.owner_user_id, date_trunc('hour', now()) - g * interval '1 hour', 'PAPER', 'KNOWN', 1000.000000 + g, null, now() from (${people}) p cross join generate_series(0, ${hours - 1}) g on conflict do nothing;`;
}

/** Counts the seed of the screen P&L for the report: the PAPER fills and the snapshots of the people of the run. */
export const U5_PNL_SEED_COUNT_SQL = `select (select count(*) from fill where market_source = 'load-u5') || ',' || (select count(*) from pnl_snapshot s where exists (select 1 from bot b where b.owner_user_id = s.user_id and b.tenant_id = s.tenant_id and b.name like '${U5_BOT_NAME_PATTERN}'));`;

/** Reads the answer of the count above ("fills,snapshots") and refuses a seed that wrote nothing. */
export function u5PnlSeedOf(text) {
  const [fills, snapshots] = String(text).trim().split(',').map(Number);
  if (!Number.isInteger(fills) || !Number.isInteger(snapshots)) throw new Error(`unreadable seed count: ${text}`);
  if (fills < 1) throw new Error('no PAPER fill of the run');
  if (snapshots < 1) throw new Error('no snapshot of the run');
  return { paperFills: fills, snapshots };
}

/** One person of the run, read first so the EXPLAIN of the count carries literals (as the plans of pnl-plans.mjs). */
export const U5_PNL_SAMPLE_SQL = `select tenant_id || ',' || owner_user_id from bot where name like '${U5_BOT_NAME_PATTERN}' and market = 'PAPER' order by created_at limit 1;`;

/** Reads the sample above; only two UUIDs ever reach the SQL of the plan. */
export function u5PnlSampleOf(text) {
  const [tenantId, userId] = String(text).trim().split(',');
  if (!UUID.test(tenantId ?? '') || !UUID.test(userId ?? '')) throw new Error(`unreadable sample: ${text}`);
  return { tenantId, userId };
}

/**
 * The EXPLAIN of the count of the PAPER orders of one person in the 7 days (the query of PAPER_EXECUTION_COUNT_SQL of
 * LedgerReadModelImpl with the window), with the literals of the sample. Only recorded in the report, no gate.
 */
export function u5PaperCountPlanSql(sample, now) {
  const { tenantId, userId } = u5PnlSampleOf(`${sample?.tenantId},${sample?.userId}`);
  const { from, to } = u5DashboardRange(now);
  return `EXPLAIN select count(*) from fill f where f.owner_user_id = '${userId}' and f.tenant_id = '${tenantId}' and f.mode = 'PAPER' and f.filled_at >= '${from}' and f.filled_at < '${to}'`;
}

/** The pauses of the collector of the api (count and seconds, all collectors summed) from its Prometheus text. */
export function u5GcOf(metrics) {
  let pauses = 0;
  let seconds = 0;
  for (const line of String(metrics ?? '').split('\n')) {
    const value = Number(line.slice(line.lastIndexOf(' ') + 1));
    if (!Number.isFinite(value)) continue;
    if (line.startsWith('jvm_gc_pause_seconds_count')) pauses += value;
    else if (line.startsWith('jvm_gc_pause_seconds_sum')) seconds += value;
  }
  return { pauses, seconds };
}
