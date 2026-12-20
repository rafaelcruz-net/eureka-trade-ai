import type { TrendDirection } from '@/lib/api/guest-api';
import { cn } from '@/lib/utils';
import {
  SPARK_HEIGHT,
  SPARK_WIDTH,
  sparklineGeometry,
  type TrendChartPoint,
} from '@/components/charts/chart-geometry';

/**
 * 261211-canvas-charts U2, contract C7 (BR4.4, BR4.5; NFR9.1, NFR11.1): the small line of the trend of the last 24 hours
 * in the scanner, an SVG of 96 by 28 drawn by the app.
 *
 * - The geometry (scale, path, the hours without a point, the isolated point) comes from the pure `sparklineGeometry`.
 *   261216-web-canvas-fidelity, decision of the founder (2026-12-20; board Scanner): one continuous line, 1.8 px,
 *   through every known hour in its own hour, as the board draws it; a single known hour is a small `circle`.
 * - The color is a class of the theme by direction (--gain up, --loss down, --muted-foreground flat or insufficient);
 *   never a `style` attribute.
 * - The drawing is `aria-hidden`; the only text is `directionText`, received ready from the catalog, in an `sr-only`
 *   span. The component writes no text of its own.
 */
export type SparklineProps = {
  state: 'ready' | 'none' | 'loading' | 'error';
  points: ReadonlyArray<TrendChartPoint>;
  direction: TrendDirection;
  directionText: string;
  /** Optional (C7 additive): the `asOf` of the read, the right edge of the 24 hours. */
  endAt?: string;
};

const COLOR: Record<TrendDirection, { stroke: string; fill: string }> = {
  UP: { stroke: 'stroke-gain', fill: 'fill-gain' },
  DOWN: { stroke: 'stroke-loss', fill: 'fill-loss' },
  FLAT: { stroke: 'stroke-muted-foreground', fill: 'fill-muted-foreground' },
  INSUFFICIENT: { stroke: 'stroke-muted-foreground', fill: 'fill-muted-foreground' },
};

export function Sparkline({ state, points, direction, directionText, endAt }: SparklineProps) {
  const geometry = sparklineGeometry(points, endAt);
  const color = COLOR[direction] ?? COLOR.INSUFFICIENT;
  return (
    <span
      className="inline-flex items-center"
      data-testid="sparkline"
      data-state={state}
      data-direction={direction}
    >
      <svg
        viewBox={`0 0 ${SPARK_WIDTH} ${SPARK_HEIGHT}`}
        width={SPARK_WIDTH}
        height={SPARK_HEIGHT}
        aria-hidden="true"
        focusable="false"
        className="block shrink-0"
      >
        {geometry.line ? (
          <path
            d={geometry.line}
            className={cn('fill-none', color.stroke)}
            strokeWidth={1.8}
            strokeLinejoin="round"
            strokeLinecap="round"
          />
        ) : (
          geometry.dots.map((dot) => (
            <circle
              key={`${dot.x}-${dot.y}`}
              cx={dot.x}
              cy={dot.y}
              r={1.75}
              className={color.fill}
            />
          ))
        )}
      </svg>
      <span className="sr-only">{directionText}</span>
    </span>
  );
}
