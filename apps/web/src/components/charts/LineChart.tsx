import type { ReactNode } from 'react';
import {
  chartGeometry,
  tickIndexes,
  VIEW_HEIGHT,
  VIEW_WIDTH,
  type ChartPoint,
} from '@/components/charts/chart-geometry';
import { cn } from '@/lib/utils';

export type LineChartState = 'ready' | 'partial' | 'gap' | 'empty' | 'loading' | 'error';
export type TickFormat = 'hour' | 'weekday' | 'date';

/** Contract C7: the props of the line chart (the decimals arrive as text). */
export type LineChartProps = {
  state: LineChartState;
  points: readonly ChartPoint[];
  historySince?: string;
  /** The accessible name, ready: the period (or token and window) and the direction. */
  label: string;
  zeroLine: boolean;
  tickFormat: TickFormat;
  /** The text of the empty and of the loading states, from the catalog of the caller. */
  emptyText: string;
  errorSlot?: ReactNode;
  /** Additive and optional (C7 rules): the time zone of the labels; the person's own by default. */
  timeZone?: string;
  /**
   * 261211-canvas-charts U3 (C7, BR5.6), additive and optional: the step of the labels in points, counted back from the
   * last point; by default the step of `tickFormat` (4 in `hour`).
   */
  tickStep?: number;
  /** 261211-canvas-charts U3 (C7, BR5.6), additive and optional: how many labels below 640 px; 4 by default. */
  narrowTicks?: number;
  /**
   * 261211-canvas-charts U3 (C7, BR5.6), additive and optional: `card` (default) is 160 px tall below 640 px and
   * 224 px from it; `detail` is `h-36` at every width, in every state.
   */
  /**
   * 261216-web-canvas-fidelity U2 (boards Main and Scanner): `main` is the chart of the dashboard, 220 px from 768 px
   * and 160 px below; `token` is the chart of the detail of a token, 150 px.
   */
  size?: 'card' | 'detail' | 'main' | 'token';
};

const HEIGHT: Record<NonNullable<LineChartProps['size']>, string> = {
  card: 'h-40 sm:h-56',
  detail: 'h-36',
  main: 'h-40 md:h-[220px]',
  token: 'h-[150px]',
};

/** BR5.9: a label every 4 h in the 1D, one per day in the 7D, one every 5 days in the 30D (blocks of 4 h). */
const TICK_STEP: Record<TickFormat, number> = { hour: 4, weekday: 24, date: 30 };
/** BR5.8: 4 labels below 640 px. */
const NARROW_TICKS = 4;

/**
 * The label of a point. 261216-web-canvas-fidelity (board Main, manual validation of the founder): the 7D says only the
 * day of the week, without the dot of the abbreviation ("seg", "ter"), as the board.
 */
function tickLabel(at: string, format: TickFormat, timeZone: string | undefined): string {
  const options: Intl.DateTimeFormatOptions =
    format === 'hour'
      ? { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }
      : format === 'weekday'
        ? { weekday: 'short' }
        : { day: '2-digit', month: '2-digit' };
  const label = new Intl.DateTimeFormat('pt-BR', { ...options, timeZone }).format(new Date(at));
  return format === 'weekday' ? label.replace(/\.$/, '') : label;
}

/**
 * 261216-web-canvas-fidelity (boards Main and Scanner, manual validation of the founder): the line keeps 20% of the
 * height free above the highest and below the lowest value, so a small change never fills the whole chart.
 */
const CHART_PADDING = Math.round(VIEW_HEIGHT * 0.2);

/** The ticks kept below 640 px: `wanted` (4 by default) spread over the list, always the first and the last one. */
function narrowSet(count: number, wanted: number = NARROW_TICKS): Set<number> {
  if (count <= wanted) {
    return new Set(Array.from({ length: count }, (_, index) => index));
  }
  const kept = new Set<number>();
  for (let slot = 0; slot < wanted; slot++) {
    kept.add(Math.round(((count - 1) * slot) / Math.max(1, wanted - 1)));
  }
  return kept;
}

/**
 * 261211-canvas-charts U1, ChartKit (contract C7; BR5.2, BR5.5, BR5.7 to BR5.9; NFR9.1, NFR9.4, NFR10.1, NFR11.1):
 * the line chart drawn in SVG by the app. No text of its own, no `style` attribute and no new package: the computed
 * values become attributes of the SVG (`viewBox`, `d`, `x1`, `y1`) and the colors come from the classes of the theme
 * in both themes (line --primary, dashed zero line --muted-foreground, dotted gap --unknown, decorative grid
 * --divider). The SVG has `role="img"` with the accessible name and nothing inside it is focusable. It fills the width
 * of its card, 160 px tall below 640 px and 224 px from it.
 *
 * 261216-web-canvas-fidelity (boards Main and Scanner, manual validation of the founder): under each line, the area of
 * the boards in --primary at 10% (`fill-opacity`, an attribute of the SVG, never `style`) down to the bottom, and the
 * line 2.5 px wide. A gap has no band and no solid line: decision of the founder (2026-12-20, replacing "never a line
 * joining the neighbours" of R-04), a dashed bridge in the same color joins its neighbours and the area runs on under
 * it, so the chart reads as one series; the legend of the card says that there are hours without data, and the gap
 * element stays as a transparent marker of where it is. An isolated known point is a small mark, 4 px.
 */
export function LineChart({
  state,
  points,
  historySince,
  label,
  zeroLine,
  tickFormat,
  emptyText,
  errorSlot,
  timeZone,
  tickStep,
  narrowTicks,
  size = 'card',
}: LineChartProps) {
  const height = HEIGHT[size];
  if (state === 'error') {
    return (
      <div data-testid="line-chart" data-state="error">
        {errorSlot}
      </div>
    );
  }
  if (state === 'loading' || state === 'empty') {
    return (
      <div
        data-testid="line-chart"
        data-state={state}
        className={cn(
          'flex w-full items-center justify-center rounded-md border border-dashed border-border',
          height,
        )}
      >
        <p className="m-0 px-4 text-center text-sm text-muted-foreground">{emptyText}</p>
      </div>
    );
  }
  const geometry = chartGeometry(points, { padding: CHART_PADDING });
  const ticks = tickIndexes(points.length, tickStep ?? TICK_STEP[tickFormat]);
  const narrow = narrowSet(ticks.length, narrowTicks);
  const grid = [0.25, 0.5, 0.75].map((share) => Math.round(VIEW_HEIGHT * share));
  return (
    <figure data-testid="line-chart" data-state={state} className="m-0 grid min-w-0 gap-2">
      <svg
        role="img"
        aria-label={label}
        viewBox={`0 0 ${VIEW_WIDTH} ${VIEW_HEIGHT}`}
        preserveAspectRatio="none"
        focusable="false"
        className={cn('block w-full', height)}
      >
        {grid.map((y) => (
          <line
            key={`grid-${y}`}
            data-testid="line-chart-grid"
            x1={0}
            x2={VIEW_WIDTH}
            y1={y}
            y2={y}
            className="stroke-divider"
            strokeWidth={1}
            vectorEffect="non-scaling-stroke"
          />
        ))}
        {zeroLine && geometry.zeroY !== null ? (
          <line
            data-testid="line-chart-zero"
            x1={0}
            x2={VIEW_WIDTH}
            y1={geometry.zeroY}
            y2={geometry.zeroY}
            className="stroke-muted-foreground [stroke-dasharray:6_4]"
            strokeWidth={1}
            vectorEffect="non-scaling-stroke"
          />
        ) : null}
        {geometry.areas.map((d) => (
          <path
            key={`area-${d}`}
            data-testid="line-chart-area"
            d={d}
            className="fill-primary stroke-none"
            fillOpacity={0.1}
          />
        ))}
        {geometry.gaps.map((gap) => (
          <rect
            key={`gap-${gap.x1}`}
            data-testid="line-chart-gap"
            x={gap.x1}
            y={0}
            width={gap.x2 - gap.x1}
            height={VIEW_HEIGHT}
            className="fill-none stroke-none"
          />
        ))}
        {geometry.bridges.map((d) => (
          <path
            key={`bridge-${d}`}
            data-testid="line-chart-bridge"
            d={d}
            className="fill-none stroke-primary [stroke-dasharray:6_6]"
            strokeWidth={2}
            strokeLinecap="round"
            vectorEffect="non-scaling-stroke"
          />
        ))}
        {geometry.segments.map((d) => (
          <path
            key={d}
            data-testid="line-chart-line"
            d={d}
            className="fill-none stroke-primary"
            strokeWidth={2.5}
            strokeLinejoin="round"
            strokeLinecap="round"
            vectorEffect="non-scaling-stroke"
          />
        ))}
        {geometry.dots.map((dot) => (
          <path
            key={`dot-${dot.x}`}
            data-testid="line-chart-dot"
            d={`M${dot.x} ${dot.y}h0`}
            className="fill-none stroke-primary"
            strokeWidth={4}
            strokeLinecap="round"
            vectorEffect="non-scaling-stroke"
          />
        ))}
      </svg>
      {ticks.length > 0 ? (
        <div
          aria-hidden="true"
          className="flex justify-between gap-2 text-xs text-muted-foreground"
        >
          {ticks.map((index, position) => {
            const point = points[index];
            return point ? (
              <span key={point.at} className={cn(!narrow.has(position) && 'hidden sm:inline')}>
                {tickLabel(point.at, tickFormat, timeZone)}
              </span>
            ) : null;
          })}
        </div>
      ) : null}
      {historySince ? (
        <figcaption className="text-xs text-muted-foreground">{historySince}</figcaption>
      ) : null}
    </figure>
  );
}
