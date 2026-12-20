/**
 * 261211-canvas-charts U1, contract C7 (BR5.7; NFR1.6, NFR2.1; team.md "Gráficos em SVG nos testes"): the pure
 * geometry of the line chart, separate from the component. The decimals arrive as text; ONLY the position in the
 * drawing becomes a number here, and no value shown to the person ever comes out of this conversion. One linear pass
 * over the points (O(n)):
 *
 * - one path per continuous run of two or more KNOWN points;
 * - an isolated KNOWN point (UNKNOWN on both sides, or alone) becomes a dot;
 * - each run of UNKNOWN points between two KNOWN points becomes a gap, never crossed by the solid line; since the
 *   decision of the founder of 2026-12-20 a dashed bridge joins its neighbours (see `bridges`); a leading or trailing
 *   UNKNOWN run (before the history, or not read yet) is no gap;
 * - the zero line exists only when the KNOWN values cross or touch zero.
 *
 * Every coordinate lives in a fixed viewBox and is rounded to 2 decimals so the paths are stable.
 */

export type ChartValue = { status: 'KNOWN'; amount: string } | { status: 'UNKNOWN' };

export type ChartPoint = { at: string; value: ChartValue };

export const VIEW_WIDTH = 600;
export const VIEW_HEIGHT = 200;
/** Space above the highest and below the lowest value, so the line never touches the edge. */
export const PADDING = 12;

export type ChartDot = { x: number; y: number };
export type ChartGap = { x1: number; x2: number; y: number };

export type ChartGeometry = {
  /** One `d` per continuous run of KNOWN points. */
  segments: string[];
  /**
   * 261216-web-canvas-fidelity (boards Main and Scanner, manual validation of the founder): the area under the line,
   * one closed `d` through every KNOWN point from the first to the last, down to the bottom of the viewBox; empty with
   * fewer than two KNOWN points.
   */
  areas: string[];
  /**
   * 261216-web-canvas-fidelity, decision of the founder in the manual validation (2026-12-20), replacing "never a line
   * joining the neighbours" of R-04: one `d` per interior unknown run, from the last KNOWN point before it to the first
   * one after it, drawn dashed so the chart reads as one series and the hours without data stay apart from the solid
   * line. An unknown point is never zero and never gets a value of its own.
   */
  bridges: string[];
  /**
   * 261216-web-canvas-fidelity, decision of the founder (2026-12-20; board Scanner): one `d` through every KNOWN point,
   * each in its own place, for the sparkline of the scanner, drawn as one continuous line; null with fewer than two
   * KNOWN points. The UNKNOWN points get no value of their own.
   */
  line: string | null;
  dots: ChartDot[];
  gaps: ChartGap[];
  /** The y of the zero line when the period crosses or touches zero; null otherwise. */
  zeroY: number | null;
  /** How many KNOWN points the series has. */
  known: number;
};

const round = (value: number) => Math.round(value * 100) / 100;

/** The x of point `index` of `count`, spread over the width; a single point sits in the middle. */
export function xOf(index: number, count: number, width = VIEW_WIDTH): number {
  return count <= 1 ? round(width / 2) : round((index / (count - 1)) * width);
}

/**
 * The geometry of `points` in a viewBox of `width` by `height`; `padding` is the space above the highest and below the
 * lowest value (261211-canvas-charts U2: optional, so the small sparkline keeps room for its line).
 */
export function chartGeometry(
  points: readonly ChartPoint[],
  {
    width = VIEW_WIDTH,
    height = VIEW_HEIGHT,
    padding = PADDING,
  }: { width?: number; height?: number; padding?: number } = {},
): ChartGeometry {
  const count = points.length;
  const values: Array<number | null> = new Array(count);
  let min = Number.POSITIVE_INFINITY;
  let max = Number.NEGATIVE_INFINITY;
  let known = 0;
  for (let index = 0; index < count; index++) {
    const value = points[index]?.value;
    if (value?.status === 'KNOWN') {
      const position = Number(value.amount);
      if (Number.isFinite(position)) {
        values[index] = position;
        min = Math.min(min, position);
        max = Math.max(max, position);
        known++;
        continue;
      }
    }
    values[index] = null;
  }
  if (known === 0) {
    return {
      segments: [],
      areas: [],
      bridges: [],
      line: null,
      dots: [],
      gaps: [],
      zeroY: null,
      known: 0,
    };
  }
  const touchesZero = min <= 0 && max >= 0;
  const low = min === max ? min - 1 : min;
  const high = min === max ? max + 1 : max;
  const usable = height - 2 * padding;
  const yOf = (value: number) => round(padding + ((high - value) / (high - low)) * usable);
  const baseline = round(height - padding / 2);

  const segments: string[] = [];
  const bridges: string[] = [];
  const knownPath: string[] = [];
  const dots: ChartDot[] = [];
  const gaps: ChartGap[] = [];
  let run: string[] = [];
  let runStart = -1;
  let lastKnown = -1;
  let firstKnown = -1;
  const closeRun = (end: number) => {
    if (run.length >= 2) {
      segments.push(run.join(' '));
    } else if (run.length === 1) {
      const value = values[end] as number;
      dots.push({ x: xOf(end, count, width), y: yOf(value) });
    }
    run = [];
    runStart = -1;
  };
  for (let index = 0; index < count; index++) {
    const value = values[index];
    if (value === null || value === undefined) {
      if (runStart >= 0) {
        closeRun(index - 1);
      }
      continue;
    }
    if (lastKnown >= 0 && lastKnown < index - 1) {
      gaps.push({ x1: xOf(lastKnown, count, width), x2: xOf(index, count, width), y: baseline });
      bridges.push(
        `M${xOf(lastKnown, count, width)} ${yOf(values[lastKnown] as number)} L${xOf(index, count, width)} ${yOf(value)}`,
      );
    }
    knownPath.push(
      `${knownPath.length === 0 ? 'M' : 'L'}${xOf(index, count, width)} ${yOf(value)}`,
    );
    if (runStart < 0) {
      runStart = index;
    }
    if (firstKnown < 0) {
      firstKnown = index;
    }
    run.push(`${run.length === 0 ? 'M' : 'L'}${xOf(index, count, width)} ${yOf(value)}`);
    lastKnown = index;
  }
  if (runStart >= 0) {
    closeRun(count - 1);
  }
  const areas =
    knownPath.length >= 2 && firstKnown >= 0
      ? [
          `${knownPath.join(' ')} L${xOf(lastKnown, count, width)} ${height} L${xOf(firstKnown, count, width)} ${height} Z`,
        ]
      : [];
  return {
    segments,
    areas,
    bridges,
    line: knownPath.length >= 2 ? knownPath.join(' ') : null,
    dots,
    gaps,
    zeroY: touchesZero ? yOf(0) : null,
    known,
  };
}

/** 261211-canvas-charts U2 (C7): a point of a trend, the last valid sample of one UTC hour. */
export type TrendChartPoint = { at: string; price: string };

/** The viewBox of the sparkline of the scanner (BR4.5): 96 by 28. */
export const SPARK_WIDTH = 96;
export const SPARK_HEIGHT = 28;
export const SPARK_PADDING = 3;
/** The 23 closed UTC hours and the current one (BR2.1). */
export const TREND_HOURS = 24;

const HOUR_MS = 3_600_000;

/**
 * 261211-canvas-charts U2 (C7; BR2.1, BR4.5): the points of a trend placed in the 24 UTC hour slots that end at the hour
 * of `endAt` (the `asOf` of the read; the last point when absent). An hour without a point is an UNKNOWN slot, so the
 * line is interrupted there and an isolated point becomes a dot; a point out of the 24 hours is left out. Only the
 * slot index comes from the instant; the price stays text until `chartGeometry` places it.
 */
export function hourSlots(points: readonly TrendChartPoint[], endAt?: string): ChartPoint[] {
  const slots: ChartPoint[] = new Array<ChartPoint>(TREND_HOURS);
  for (let index = 0; index < TREND_HOURS; index++) {
    slots[index] = EMPTY_SLOT;
  }
  const end = endAt ?? points[points.length - 1]?.at;
  if (end === undefined) {
    return slots;
  }
  const endHour = Math.floor(Date.parse(end) / HOUR_MS);
  if (!Number.isFinite(endHour)) {
    return slots;
  }
  for (let position = 0; position < points.length; position++) {
    const point = points[position] as TrendChartPoint;
    const index = TREND_HOURS - 1 - (endHour - Math.floor(Date.parse(point.at) / HOUR_MS));
    if (index >= 0 && index < TREND_HOURS) {
      slots[index] = { at: point.at, value: { status: 'KNOWN', amount: point.price } };
    }
  }
  return slots;
}

/** The shared value of an hour without a point (never changed). */
const EMPTY_SLOT: ChartPoint = Object.freeze({
  at: '',
  value: Object.freeze({ status: 'UNKNOWN' as const }),
});

/** 261211-canvas-charts U2 (C7; BR4.5; NFR1.10): the geometry of a sparkline of 96 by 28, one linear pass. */
export function sparklineGeometry(
  points: readonly TrendChartPoint[],
  endAt?: string,
): ChartGeometry {
  return chartGeometry(hourSlots(points, endAt), {
    width: SPARK_WIDTH,
    height: SPARK_HEIGHT,
    padding: SPARK_PADDING,
  });
}

/** The indexes of the tick labels, counted back from the last point every `step` points, oldest first. */
export function tickIndexes(count: number, step: number): number[] {
  if (count === 0 || step < 1) {
    return [];
  }
  const indexes: number[] = [];
  for (let index = count - 1; index >= 0; index -= step) {
    indexes.unshift(index);
  }
  return indexes;
}
