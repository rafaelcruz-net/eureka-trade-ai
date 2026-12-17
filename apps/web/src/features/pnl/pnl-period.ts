import { addDays, startOfLocalDay, todayIn } from '@/features/pnl/period';

/**
 * 261216-web-canvas-fidelity U3 (F8; BR3.4, BR3.14; C2; board WebPnl): the periods of the P&L PAPER and their windows.
 * The screen has four periods: Hoje, 7 dias, 30 dias and Tudo (the period "Intervalo" is gone; an old address with
 * `periodo=intervalo` opens on Tudo). The windows are computed in the time zone of the person and travel in UTC:
 *
 * - Hoje: current = [midnight of today, now]; previous = [midnight of yesterday, now - 24 h] (on a day of a change of
 *   the clock the previous window has 23 or 25 hours; it is sent as it is);
 * - 7 dias: current = [now - 168 h, now]; previous = [now - 336 h, now - 168 h];
 * - 30 dias: current = [now - 720 h, now]; no comparison;
 * - Tudo: no window (the period ALL of the API); no comparison.
 *
 * Pure: the clock and the zone are parameters.
 */
export type PnlPeriod = 'TODAY' | 'LAST_7' | 'LAST_30' | 'ALL';

export const PNL_PERIODS: readonly PnlPeriod[] = ['TODAY', 'LAST_7', 'LAST_30', 'ALL'];

export interface UtcWindow {
  from: string;
  to: string;
}

const HOUR_MS = 3_600_000;

const ADDRESS: Record<Exclude<PnlPeriod, 'ALL'>, string> = {
  TODAY: 'hoje',
  LAST_7: '7d',
  LAST_30: '30d',
};

/** The period of the address `?periodo=`; absent, unknown or the old `intervalo` is Tudo. */
export function periodFromAddress(value: string | null | undefined): PnlPeriod {
  const found = (Object.keys(ADDRESS) as Exclude<PnlPeriod, 'ALL'>[]).find(
    (period) => ADDRESS[period] === value,
  );
  return found ?? 'ALL';
}

/** The value of `periodo` in the address; Tudo has none. */
export function periodAddress(period: PnlPeriod): string | null {
  return period === 'ALL' ? null : ADDRESS[period];
}

/** BR3.4: only Hoje and 7 dias can be compared with the previous period. */
export function comparable(period: PnlPeriod): boolean {
  return period === 'TODAY' || period === 'LAST_7';
}

function iso(ms: number): string {
  return new Date(ms).toISOString();
}

/** The current window of the period at `now`, or null for Tudo. */
export function currentWindow(period: PnlPeriod, timeZone: string, now: Date): UtcWindow | null {
  const nowMs = now.getTime();
  switch (period) {
    case 'TODAY': {
      const from = Date.parse(startOfLocalDay(todayIn(timeZone, now), timeZone));
      // At the very instant of midnight the window would be empty; it is never sent empty.
      return { from: iso(from), to: iso(Math.max(nowMs, from + 1000)) };
    }
    case 'LAST_7':
      return { from: iso(nowMs - 168 * HOUR_MS), to: iso(nowMs) };
    case 'LAST_30':
      return { from: iso(nowMs - 720 * HOUR_MS), to: iso(nowMs) };
    case 'ALL':
      return null;
  }
}

/** The previous window of the period at `now` (BR3.4), or null when the period cannot be compared. */
export function previousWindow(period: PnlPeriod, timeZone: string, now: Date): UtcWindow | null {
  const nowMs = now.getTime();
  if (period === 'TODAY') {
    const yesterday = addDays(todayIn(timeZone, now), -1);
    const from = startOfLocalDay(yesterday, timeZone);
    return { from, to: iso(Math.max(nowMs - 24 * HOUR_MS, Date.parse(from) + 1000)) };
  }
  if (period === 'LAST_7') {
    return { from: iso(nowMs - 336 * HOUR_MS), to: iso(nowMs - 168 * HOUR_MS) };
  }
  return null;
}
