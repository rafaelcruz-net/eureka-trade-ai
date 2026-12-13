import type { ChartPoint } from '@/components/charts/chart-geometry';
import type { LineChartState } from '@/components/charts/LineChart';
import type { PriceHistoryWindow, TokenPriceHistory, TrendDirection } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';

const text = messages.scanner.priceChart;

/** The windows of the detail, in the order of the buttons of "Intervalo" (BR5.1). */
export const PRICE_WINDOWS: readonly PriceHistoryWindow[] = ['1h', '4h', '1D'];

/** BR5.6: a label every 15 min in the 1h (3 buckets), every hour in the 4h (12) and every 4 h in the 1D (4). */
export const PRICE_TICK_STEP: Record<PriceHistoryWindow, number> = { '1h': 3, '4h': 12, '1D': 4 };

/** BR5.6: only the first, the middle and the last label below 640 px. */
export const PRICE_NARROW_TICKS = 3;

/** What the chart of the detail shows for one answer of C4 (BR5.3, BR5.5, BR5.7). */
export type PriceChartView = {
  state: Exclude<LineChartState, 'loading' | 'error'>;
  points: ChartPoint[];
  direction: TrendDirection;
  label: string;
  /** "histórico desde HH:mm", when the series starts before the history and has a KNOWN point (partial and gap). */
  historySince?: string;
  /** The legend of the gap, only in the gap state. */
  gapLegend?: string;
  /** The text of the empty state of the window. */
  emptyText: string;
};

/** The points of the chart: only the status decides KNOWN or UNKNOWN; the reason is text (BR5.7). */
export function priceChartPoints(answer: TokenPriceHistory): ChartPoint[] {
  return answer.points.map((point) =>
    point.value.status === 'KNOWN' && 'price' in point.value
      ? { at: point.at, value: { status: 'KNOWN', amount: point.value.price } }
      : { at: point.at, value: { status: 'UNKNOWN' } },
  );
}

/** The reason of an UNKNOWN point as text; a KNOWN point has none. */
function reasonOf(point: TokenPriceHistory['points'][number]): string | undefined {
  return point.value.status === 'KNOWN'
    ? undefined
    : String((point.value as { reason?: unknown }).reason);
}

/** "HH:mm" in the person's time zone. */
function clock(at: string, timeZone?: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
    timeZone,
  }).format(new Date(at));
}

/** BR5.5: the accessible name with the token, the window, the direction of the answer and, in the gap, the suffix. */
export function priceChartLabel(
  symbol: string,
  window: PriceHistoryWindow,
  direction: TrendDirection,
  withGap: boolean,
): string {
  return text.label(
    symbol,
    text.windowNames[window],
    text.directions[direction],
    withGap ? text.gapSuffix[window] : '',
  );
}

/** BR5.3 (3): the empty state of a TOKEN_NOT_FOUND, with the sentence of the window chosen. */
export function notFoundView(window: PriceHistoryWindow, symbol: string): PriceChartView {
  return {
    state: 'empty',
    points: [],
    direction: 'INSUFFICIENT',
    label: priceChartLabel(symbol, window, 'INSUFFICIENT', false),
    emptyText: text.empty[window],
  };
}

/**
 * 261211-canvas-charts U3 (BR5.3, BR5.5 to BR5.7): the one state of the chart of the detail for an answer, by the total
 * order of BR5.3 with `f` the position of the first KNOWN point (loading, error and the TOKEN_NOT_FOUND come before,
 * from the hook):
 *
 * 4. no KNOWN point: empty, with the sentence of the window;
 * 5. an UNKNOWN after `f`, of any reason, or an UNKNOWN before `f` whose reason is not BEFORE_HISTORY: gap;
 * 6. points before `f`, all BEFORE_HISTORY, and only KNOWN after it: partial;
 * 7. every point KNOWN: ready.
 *
 * `historySince` comes whenever the first point is UNKNOWN(BEFORE_HISTORY) and there is a KNOWN point, in the partial
 * and in the gap. The direction is the one of the answer, never computed here.
 */
export function priceChartView(
  answer: TokenPriceHistory,
  symbol: string,
  timeZone?: string,
): PriceChartView {
  const window = answer.window;
  const points = priceChartPoints(answer);
  const direction = answer.direction;
  const first = points.findIndex((point) => point.value.status === 'KNOWN');
  const emptyText = text.empty[window];
  if (first < 0) {
    return {
      state: 'empty',
      points,
      direction,
      label: priceChartLabel(symbol, window, direction, false),
      emptyText,
    };
  }
  const before = answer.points.slice(0, first);
  const after = points.slice(first);
  const gap =
    after.some((point) => point.value.status === 'UNKNOWN') ||
    before.some((point) => reasonOf(point) !== 'BEFORE_HISTORY');
  const leadingHistory = first > 0 && reasonOf(answer.points[0]!) === 'BEFORE_HISTORY';
  const state = gap ? 'gap' : first > 0 ? 'partial' : 'ready';
  const since = answer.firstPointAt ?? answer.points[first]!.at;
  return {
    state,
    points,
    direction,
    label: priceChartLabel(symbol, window, direction, gap),
    historySince: leadingHistory ? text.historySince(clock(since, timeZone)) : undefined,
    gapLegend: gap ? text.gapLegend[window] : undefined,
    emptyText,
  };
}
