// 261216-web-canvas-fidelity U2 (Step 19; NFR of the Unit: the list of the bots with the last order, the PAPER equity
// and the P&L of the period stay heavy reads of the server): the part of the scenario u5 of scripts/load/load-test.mjs
// that the new dashboard adds. Pure functions only (no database, no network), so node:test checks them:
//   - the routes of the dashboard that the report measures, beside the routes of U5;
//   - the calls of one opening of the dashboard (the list of the bots, the PAPER equity and the P&L of the last 7 days);
//   - the seed: every open PAPER account of the run marked (a known equity, as the marking job writes it, never
//     replacing a mark of the job), and one STOPPED REAL bot per person of the run with CONFIRMED orders, so the list
//     reads the last order of both modes. No real wallet, no transaction, no network: rows of the local database only.

/** The routes of the dashboard, with the template the server histogram uses. */
export const U5_DASHBOARD_ROUTES = ['/api/v1/pnl/paper/equity', '/api/v1/pnl/by-mode'];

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
