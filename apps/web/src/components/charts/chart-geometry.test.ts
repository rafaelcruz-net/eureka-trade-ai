/**
 * @jest-environment node
 */
import {
  chartGeometry,
  hourSlots,
  PADDING,
  SPARK_HEIGHT,
  SPARK_WIDTH,
  sparklineGeometry,
  TREND_HOURS,
  tickIndexes,
  VIEW_HEIGHT,
  VIEW_WIDTH,
  xOf,
  type ChartPoint,
} from '@/components/charts/chart-geometry';

/** 261211-canvas-charts U1, Step 20 (C7; BR5.7; NFR1.6, NFR2.1): the pure geometry of the line chart. */
const at = (index: number) => new Date(Date.UTC(2026, 11, 12, index)).toISOString();
const known = (index: number, amount: string): ChartPoint => ({
  at: at(index),
  value: { status: 'KNOWN', amount },
});
const unknown = (index: number): ChartPoint => ({ at: at(index), value: { status: 'UNKNOWN' } });

describe('chartGeometry', () => {
  it('draws one path for a continuous run of known points across the whole width', () => {
    const geometry = chartGeometry([known(0, '1'), known(1, '2'), known(2, '3')]);

    expect(geometry.segments).toEqual([`M0 ${VIEW_HEIGHT - PADDING} L300 100 L600 ${PADDING}`]);
    expect(geometry.areas).toEqual([
      `M0 ${VIEW_HEIGHT - PADDING} L300 100 L600 ${PADDING} L600 ${VIEW_HEIGHT} L0 ${VIEW_HEIGHT} Z`,
    ]);
    expect(geometry.dots).toEqual([]);
    expect(geometry.gaps).toEqual([]);
    expect(geometry.known).toBe(3);
  });

  // 261216-web-canvas-fidelity, decision of the founder in the manual validation (2026-12-20), replacing "never a line
  // joining the neighbours" of R-04: the solid line still never crosses an unknown run; a dashed bridge joins its
  // neighbours and the area is continuous, so the chart reads as one series; the unknown point is never zero.
  it('never draws the solid line over an unknown run: two paths, one gap and one dashed bridge between them', () => {
    const geometry = chartGeometry([
      known(0, '1'),
      known(1, '2'),
      unknown(2),
      unknown(3),
      known(4, '3'),
      known(5, '4'),
    ]);

    expect(geometry.segments).toHaveLength(2);
    expect(geometry.gaps).toEqual([{ x1: 120, x2: 480, y: VIEW_HEIGHT - PADDING / 2 }]);
    expect(geometry.segments.join(' ')).not.toContain('L480');
    // The bridge goes from the last known point before the run (x 120) to the first one after it (x 480).
    expect(geometry.bridges).toHaveLength(1);
    expect(geometry.bridges[0]).toMatch(/^M120 \d+(\.\d+)? L480 \d+(\.\d+)?$/);
    // One continuous area from the first to the last known point, down to the bottom.
    expect(geometry.areas).toHaveLength(1);
    expect(geometry.areas[0]).toMatch(
      new RegExp(`^M0 .* L600 ${VIEW_HEIGHT} L0 ${VIEW_HEIGHT} Z$`),
    );
    expect(geometry.areas[0]).toContain('L120 ');
    expect(geometry.areas[0]).toContain('L480 ');
  });

  it('makes an isolated known point a dot, never a line', () => {
    const geometry = chartGeometry([
      unknown(0),
      known(1, '5'),
      unknown(2),
      known(3, '6'),
      known(4, '7'),
    ]);

    expect(geometry.dots).toEqual([{ x: 150, y: VIEW_HEIGHT - PADDING }]);
    expect(geometry.segments).toHaveLength(1);
    expect(geometry.areas).toHaveLength(1);
    expect(geometry.bridges).toEqual([`M150 ${VIEW_HEIGHT - PADDING} L450 100`]);
    expect(geometry.gaps).toEqual([{ x1: 150, x2: 450, y: VIEW_HEIGHT - PADDING / 2 }]);
  });

  it('a leading or trailing unknown run (before the history) is no gap', () => {
    const geometry = chartGeometry([
      unknown(0),
      unknown(1),
      known(2, '1'),
      known(3, '2'),
      unknown(4),
    ]);

    expect(geometry.gaps).toEqual([]);
    expect(geometry.segments).toHaveLength(1);
    expect(geometry.bridges).toEqual([]);
  });

  it('places the zero line only when the known values cross or touch zero', () => {
    expect(chartGeometry([known(0, '-1'), known(1, '1')]).zeroY).toBe(VIEW_HEIGHT / 2);
    expect(chartGeometry([known(0, '0'), known(1, '4')]).zeroY).toBe(VIEW_HEIGHT - PADDING);
    expect(chartGeometry([known(0, '2'), known(1, '4')]).zeroY).toBeNull();
    expect(chartGeometry([known(0, '-4'), known(1, '-2')]).zeroY).toBeNull();
  });

  it('centres a flat series instead of dividing by zero', () => {
    const geometry = chartGeometry([known(0, '7.5'), known(1, '7.5')]);

    expect(geometry.segments).toEqual(['M0 100 L600 100']);
  });

  it('draws nothing without a known point and treats a malformed amount as unknown', () => {
    expect(chartGeometry([unknown(0), unknown(1)])).toEqual({
      segments: [],
      areas: [],
      bridges: [],
      line: null,
      dots: [],
      gaps: [],
      zeroY: null,
      known: 0,
    });
    expect(chartGeometry([]).known).toBe(0);
    expect(chartGeometry([known(0, 'abc'), known(1, '1')]).dots).toHaveLength(1);
  });

  it('keeps the exact decimal text untouched: only the coordinate is a number', () => {
    const points = [known(0, '0.000001'), known(1, '12345678901234567890.123456')];

    const geometry = chartGeometry(points);

    expect(points[1]?.value).toEqual({ status: 'KNOWN', amount: '12345678901234567890.123456' });
    expect(geometry.segments[0]).toMatch(/^M0 \d+(\.\d+)? L600 \d+(\.\d+)?$/);
  });

  it('spreads x over the width and puts a single point in the middle', () => {
    expect(xOf(0, 1)).toBe(VIEW_WIDTH / 2);
    expect(xOf(0, 24)).toBe(0);
    expect(xOf(23, 24)).toBe(VIEW_WIDTH);
    expect(chartGeometry([known(0, '1')]).dots).toEqual([{ x: VIEW_WIDTH / 2, y: 100 }]);
  });

  it('counts the ticks back from the last point', () => {
    expect(tickIndexes(24, 4)).toEqual([3, 7, 11, 15, 19, 23]);
    expect(tickIndexes(180, 30)).toEqual([29, 59, 89, 119, 149, 179]);
    expect(tickIndexes(0, 4)).toEqual([]);
  });

  it('computes 180 points with gaps in less than 16 ms (NFR1.6)', () => {
    const points = Array.from({ length: 180 }, (_, index) =>
      index % 17 === 5 ? unknown(index) : known(index, `${(index * 1.37 - 90).toFixed(6)}`),
    );
    const geometry = chartGeometry(points);

    // The best of twenty rounds, like the sparklines below, so a pause of the garbage collector or the other Jest
    // workers of a full run with coverage (CI) do not decide the result; the budget is still the one of a frame.
    let best = Number.POSITIVE_INFINITY;
    for (let round = 0; round < 20; round++) {
      const started = performance.now();
      chartGeometry(points);
      best = Math.min(best, performance.now() - started);
    }

    expect(best).toBeLessThan(16);
    expect(geometry.gaps.length).toBeGreaterThan(5);
  });
});

/** 261211-canvas-charts U2, Step 13 (C7; BR2.1, BR4.5; NFR1.10): the 24 hour slots of the sparkline. */
describe('hourSlots and sparklineGeometry', () => {
  const END = '2026-12-13T12:30:00Z';
  const point = (hoursBack: number, price: string, minute = 10) => ({
    at: new Date(Date.UTC(2026, 11, 13, 12 - hoursBack, minute)).toISOString(),
    price,
  });

  it('places each point in its UTC hour, the current hour last, and leaves the empty hours unknown', () => {
    const slots = hourSlots([point(23, '1.00'), point(2, '1.10'), point(0, '1.20')], END);

    expect(slots).toHaveLength(TREND_HOURS);
    expect(slots[0]?.value).toEqual({ status: 'KNOWN', amount: '1.00' });
    expect(slots[21]?.value).toEqual({ status: 'KNOWN', amount: '1.10' });
    expect(slots[23]?.value).toEqual({ status: 'KNOWN', amount: '1.20' });
    expect(slots.filter((slot) => slot.value.status === 'UNKNOWN')).toHaveLength(21);
  });

  it('leaves out a point older than the 24 hours and ends at the last point without endAt', () => {
    expect(
      hourSlots([point(24, '9'), point(0, '1')], END).filter((s) => s.value.status === 'KNOWN'),
    ).toHaveLength(1);
    expect(hourSlots([point(3, '1')])[23]?.value).toEqual({ status: 'KNOWN', amount: '1' });
    expect(hourSlots([]).every((slot) => slot.value.status === 'UNKNOWN')).toBe(true);
  });

  it('interrupts the line at an hour without a point and draws an isolated point as a dot', () => {
    const geometry = sparklineGeometry(
      [point(5, '1.00'), point(4, '1.05'), point(2, '1.10'), point(0, '1.20'), point(1, '1.15')],
      END,
    );

    expect(geometry.segments).toHaveLength(2);
    expect(geometry.dots).toEqual([]);
    const lonely = sparklineGeometry([point(6, '1.00'), point(3, '1.30'), point(2, '1.40')], END);
    expect(lonely.segments).toHaveLength(1);
    expect(lonely.dots).toHaveLength(1);
  });

  // 261216-web-canvas-fidelity, decision of the founder in the manual validation (2026-12-20; board Scanner): the
  // sparkline is one continuous line through every known hour, in its own hour, as the board draws it; the hours
  // without a point get no value of their own and are never zero.
  it('gives one continuous line through every known hour, in its own hour, and none with fewer than two', () => {
    const geometry = sparklineGeometry([point(6, '1.00'), point(3, '1.30'), point(2, '1.40')], END);

    expect(geometry.line).toMatch(
      /^M\d+(\.\d+)? \d+(\.\d+)? L\d+(\.\d+)? \d+(\.\d+)? L\d+(\.\d+)? \d+(\.\d+)?$/,
    );
    const xs = (geometry.line ?? '')
      .split(/[ML]/)
      .filter(Boolean)
      .map((pair) => Number(pair.split(' ')[0]));
    expect(xs).toEqual([17, 20, 21].map((slot) => xOf(slot, TREND_HOURS, SPARK_WIDTH)));
    expect(sparklineGeometry([point(0, '1')], END).line).toBeNull();
    expect(sparklineGeometry([], END).line).toBeNull();
  });

  it('keeps every coordinate inside the 96 by 28 box, a single point in the middle height', () => {
    const geometry = sparklineGeometry([point(0, '0.00001234')], END);

    expect(geometry.dots).toEqual([{ x: SPARK_WIDTH, y: SPARK_HEIGHT / 2 }]);
    expect(geometry.segments).toEqual([]);
    const full = sparklineGeometry(
      Array.from({ length: 24 }, (_, index) => point(23 - index, `${1 + index / 100}`)),
      END,
    );
    const numbers =
      full.segments
        .join(' ')
        .match(/-?\d+(\.\d+)?/g)
        ?.map(Number) ?? [];
    expect(numbers.every((value) => value >= 0 && value <= SPARK_WIDTH)).toBe(true);
  });

  it('computes the 100 sparklines of a page (2 400 points) in less than 16 ms (NFR1.10)', () => {
    const page = Array.from({ length: 100 }, (_, token) =>
      Array.from({ length: 24 }, (_, index) =>
        point(23 - index, `${(1 + ((index * 7 + token) % 13) / 100).toFixed(8)}`),
      ),
    );
    page.forEach((points) => sparklineGeometry(points, END));

    // The best of twenty rounds, so a pause of the garbage collector or the other Jest workers of a full run with
    // coverage (CI) do not decide the result; the budget is the one of a frame.
    let best = Number.POSITIVE_INFINITY;
    for (let round = 0; round < 20; round++) {
      const started = performance.now();
      page.forEach((points) => sparklineGeometry(points, END));
      best = Math.min(best, performance.now() - started);
    }

    expect(best).toBeLessThan(16);
  });
});
