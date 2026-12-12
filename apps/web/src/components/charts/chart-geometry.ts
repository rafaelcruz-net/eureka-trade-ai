/**
 * 261211-canvas-charts U1, contract C7 (BR5.7; NFR1.6, NFR2.1; team.md "Gráficos em SVG nos testes"): the pure
 * geometry of the line chart, separate from the component. The decimals arrive as text; ONLY the position in the
 * drawing becomes a number here, and no value shown to the person ever comes out of this conversion. One linear pass
 * over the points (O(n)):
 *
 * - one path per continuous run of two or more KNOWN points;
 * - an isolated KNOWN point (UNKNOWN on both sides, or alone) becomes a dot;
 * - each run of UNKNOWN points between two KNOWN points becomes a gap, drawn apart on the baseline, never a line that
 *   joins the neighbours; a leading or trailing UNKNOWN run (before the history, or not read yet) is no gap;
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

/** The geometry of `points` in a viewBox of `width` by `height`. */
export function chartGeometry(
  points: readonly ChartPoint[],
  { width = VIEW_WIDTH, height = VIEW_HEIGHT }: { width?: number; height?: number } = {},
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
    return { segments: [], dots: [], gaps: [], zeroY: null, known: 0 };
  }
  const touchesZero = min <= 0 && max >= 0;
  const low = min === max ? min - 1 : min;
  const high = min === max ? max + 1 : max;
  const usable = height - 2 * PADDING;
  const yOf = (value: number) => round(PADDING + ((high - value) / (high - low)) * usable);
  const baseline = round(height - PADDING / 2);

  const segments: string[] = [];
  const dots: ChartDot[] = [];
  const gaps: ChartGap[] = [];
  let run: string[] = [];
  let runStart = -1;
  let lastKnown = -1;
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
    }
    if (runStart < 0) {
      runStart = index;
    }
    run.push(`${run.length === 0 ? 'M' : 'L'}${xOf(index, count, width)} ${yOf(value)}`);
    lastKnown = index;
  }
  if (runStart >= 0) {
    closeRun(count - 1);
  }
  return { segments, dots, gaps, zeroY: touchesZero ? yOf(0) : null, known };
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
