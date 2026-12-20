import type { ChartPoint } from '@/components/charts/chart-geometry';
import type { LineChartState, TickFormat } from '@/components/charts/LineChart';
import type { PaperPnlHistory, PnlHistoryPeriod } from '@/lib/api/guest-api';
import { dashboardMessages } from '@/features/dashboard/messages';

const text = dashboardMessages.chart;

export type ChartDirection = 'UP' | 'DOWN' | 'FLAT' | 'INSUFFICIENT';

/** What the card of the chart shows for one answer of C1 (BR5.2, BR5.5, BR5.9). */
export type PnlChartView = {
  state: Exclude<LineChartState, 'loading' | 'error'>;
  /** Only in the empty state: why there is nothing to draw. */
  emptyText?: string;
  points: ChartPoint[];
  direction: ChartDirection;
  /** An UNKNOWN point between two KNOWN points: the legend "horas sem dado no período" appears. */
  hasGap: boolean;
  label: string;
  historySince?: string;
  tickFormat: TickFormat;
  /** The step of the labels in drawn points, when it is not the one of `tickFormat` (the 7D in blocks of 4 hours). */
  tickStep?: number;
};

/** The hours of one block of the 7D on the screen, and the labels: one a day, every 6 blocks. */
const BLOCK_HOURS = 4;
const WEEK_TICK_STEP = 24 / BLOCK_HOURS;

const TICK_FORMAT: Record<PnlHistoryPeriod, TickFormat> = {
  '1D': 'hour',
  '7D': 'weekday',
  '30D': 'date',
};

/**
 * Compares two exact decimals written as text (C1 `PnlKnown.value`, `^-?\d+(\.\d+)?$`) without turning them into
 * floating point: -1, 0 or 1.
 */
export function compareDecimals(left: string, right: string): number {
  const parse = (value: string) => {
    const negative = value.startsWith('-');
    const [whole = '0', fraction = ''] = (negative ? value.slice(1) : value).split('.');
    const digits = whole.replace(/^0+(?=\d)/, '');
    const zero = /^0*$/.test(digits) && /^0*$/.test(fraction);
    return { negative: negative && !zero, digits, fraction };
  };
  const a = parse(left);
  const b = parse(right);
  if (a.negative !== b.negative) {
    return a.negative ? -1 : 1;
  }
  const sign = a.negative ? -1 : 1;
  if (a.digits.length !== b.digits.length) {
    return (a.digits.length > b.digits.length ? 1 : -1) * sign;
  }
  if (a.digits !== b.digits) {
    return (a.digits > b.digits ? 1 : -1) * sign;
  }
  const width = Math.max(a.fraction.length, b.fraction.length);
  const fa = a.fraction.padEnd(width, '0');
  const fb = b.fraction.padEnd(width, '0');
  if (fa === fb) {
    return 0;
  }
  return (fa > fb ? 1 : -1) * sign;
}

/** The points of the chart: only the status decides KNOWN or UNKNOWN; an unknown reason never breaks the read (C1). */
export function chartPoints(answer: PaperPnlHistory): ChartPoint[] {
  return answer.points.map((point) =>
    point.value.status === 'KNOWN' && 'value' in point.value
      ? { at: point.at, value: { status: 'KNOWN', amount: point.value.value } }
      : { at: point.at, value: { status: 'UNKNOWN' } },
  );
}

/**
 * 261216-web-canvas-fidelity, manual validation of the founder: the 7D on the screen in blocks of 4 hours, counted back
 * from the last hour (the first block may be shorter). Each block is drawn at the hour of its last point with the last
 * KNOWN value of the block (the P&L of that hour, never an average); a block without any KNOWN hour stays UNKNOWN, a
 * gap, never zero. The values stay the exact decimal text of the server.
 */
export function fourHourBlocks(points: readonly ChartPoint[]): ChartPoint[] {
  const blocks: ChartPoint[] = [];
  for (let end = points.length; end > 0; end -= BLOCK_HOURS) {
    const block = points.slice(Math.max(0, end - BLOCK_HOURS), end);
    const last = block[block.length - 1] as ChartPoint;
    const known = [...block].reverse().find((point) => point.value.status === 'KNOWN');
    blocks.push({ at: last.at, value: known ? known.value : { status: 'UNKNOWN' } });
  }
  return blocks.reverse();
}

/** BR5.5: the first and the last KNOWN point, compared as exact decimals, without any percentage threshold. */
export function chartDirection(points: readonly ChartPoint[]): ChartDirection {
  const known = points.flatMap((point) =>
    point.value.status === 'KNOWN' ? [point.value.amount] : [],
  );
  if (known.length < 2) {
    return 'INSUFFICIENT';
  }
  const comparison = compareDecimals(known[known.length - 1] as string, known[0] as string);
  return comparison > 0 ? 'UP' : comparison < 0 ? 'DOWN' : 'FLAT';
}

/** An UNKNOWN point after the first and before the last KNOWN point. */
export function hasInteriorGap(points: readonly ChartPoint[]): boolean {
  const first = points.findIndex((point) => point.value.status === 'KNOWN');
  if (first < 0) {
    return false;
  }
  let last = first;
  points.forEach((point, index) => {
    if (point.value.status === 'KNOWN') {
      last = index;
    }
  });
  return points.slice(first, last + 1).some((point) => point.value.status === 'UNKNOWN');
}

/** "histórico desde HH:mm" in the 1D, "histórico desde dd/mm" in the 7D and in the 30D, in the person's time zone. */
export function historySince(at: string, period: PnlHistoryPeriod, timeZone?: string): string {
  const options: Intl.DateTimeFormatOptions =
    period === '1D'
      ? { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }
      : { day: '2-digit', month: '2-digit' };
  return text.historySince(
    new Intl.DateTimeFormat('pt-BR', { ...options, timeZone }).format(new Date(at)),
  );
}

/**
 * 261211-canvas-charts U1 (BR5.2, BR5.5, BR5.9; NFR9.1, NFR9.4): the one state of the card for an answer. Without any
 * PAPER bot ever, the empty text that invites to create one; with a bot and no snapshot yet, the empty text of the
 * first hour; with a leading stretch before the history, partial (with "histórico desde"); with UNKNOWN in the middle,
 * gap; ready otherwise. The legend of the gap appears in any state with UNKNOWN in the middle. The accessible name
 * carries the period and the direction.
 */
export function pnlChartView(answer: PaperPnlHistory, timeZone?: string): PnlChartView {
  const period = answer.period;
  const tickFormat = TICK_FORMAT[period];
  const hourly = chartPoints(answer);
  const points = period === '7D' ? fourHourBlocks(hourly) : hourly;
  const tickStep = period === '7D' ? WEEK_TICK_STEP : undefined;
  const direction = chartDirection(points);
  const hasGap = hasInteriorGap(points);
  const label = text.label(text.periods[period], text.directions[direction], hasGap);
  if (!answer.hasPaperBot) {
    return {
      state: 'empty',
      emptyText: text.emptyNoBot,
      points,
      direction,
      hasGap: false,
      label,
      tickFormat,
    };
  }
  if (!answer.firstSnapshotAt) {
    return {
      state: 'empty',
      emptyText: text.emptyWithBot,
      points,
      direction,
      hasGap: false,
      label,
      tickFormat,
    };
  }
  const first = answer.points[0]?.value;
  const partial =
    first?.status === 'UNKNOWN' && 'reason' in first && first.reason === 'BEFORE_HISTORY';
  const state = partial ? 'partial' : hasGap ? 'gap' : 'ready';
  return {
    state,
    points,
    direction,
    hasGap,
    label,
    tickFormat,
    tickStep,
    historySince: partial ? historySince(answer.firstSnapshotAt, period, timeZone) : undefined,
  };
}

/**
 * BR5.4, NFR1.5: the wait until the first instant after the next hh:20 UTC, plus a random delay of 0 to 60 s so the
 * browsers do not read in the same second.
 */
export function nextRefreshDelay(nowMs: number, random: () => number): number {
  const hour = 3_600_000;
  const twenty = 20 * 60_000;
  const startOfHour = Math.floor(nowMs / hour) * hour;
  let next = startOfHour + twenty;
  if (next <= nowMs) {
    next += hour;
  }
  const jitter = Math.floor(Math.min(Math.max(random(), 0), 1) * 60_000);
  return next - nowMs + jitter;
}
