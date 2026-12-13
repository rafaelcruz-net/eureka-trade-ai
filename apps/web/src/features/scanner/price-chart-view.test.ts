import { chartGeometry } from '@/components/charts/chart-geometry';
import type { PriceHistoryWindow, TokenPriceHistory, TrendDirection } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import {
  notFoundView,
  PRICE_TICK_STEP,
  priceChartLabel,
  priceChartView,
} from '@/features/scanner/price-chart-view';

const text = messages.scanner.priceChart;

/**
 * 261211-canvas-charts U3, Step 14 (BR5.3, BR5.5 to BR5.7; functional-spec.md "Estados do gráfico do detalhe"): the
 * table of examples of the specification. `K` = KNOWN, `B` = UNKNOWN(BEFORE_HISTORY), `N` = UNKNOWN(NO_SAMPLE),
 * `R` = UNKNOWN(NOT_RECORDED), `X` = UNKNOWN with a reason the screen does not know.
 */
type Code = 'K' | 'B' | 'N' | 'R' | 'X';

const START = Date.parse('2026-12-13T10:05:00Z');

function series(
  codes: string,
  window: PriceHistoryWindow = '1h',
  direction: TrendDirection = 'UP',
): TokenPriceHistory {
  const step = window === '1D' ? 3_600_000 : 300_000;
  const letters = codes.split('') as Code[];
  const points = letters.map((code, index) => {
    const at = new Date(START + index * step).toISOString();
    if (code === 'K') {
      return { at, value: { status: 'KNOWN' as const, price: `1.${index}` } };
    }
    const reason = { B: 'BEFORE_HISTORY', N: 'NO_SAMPLE', R: 'NOT_RECORDED', X: 'SOMETHING_NEW' }[
      code
    ];
    return {
      at,
      value: {
        status: 'UNKNOWN',
        reason,
      } as unknown as TokenPriceHistory['points'][number]['value'],
    };
  });
  const first = letters.indexOf('K');
  return {
    window,
    bucket: window === '1D' ? 'PT1H' : 'PT5M',
    direction,
    ...(first >= 0 ? { firstPointAt: points[first]!.at } : {}),
    points,
  };
}

const repeat = (code: Code, count: number) => code.repeat(count);
const at = (index: number, window: PriceHistoryWindow = '1h') =>
  new Date(START + index * (window === '1D' ? 3_600_000 : 300_000)).toISOString();
const clock = (iso: string) =>
  new Intl.DateTimeFormat('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
    timeZone: 'UTC',
  }).format(new Date(iso));

describe('priceChartView: the table of examples', () => {
  it('12 K is ready, without history since, with the direction of the answer', () => {
    const view = priceChartView(series(repeat('K', 12), '1h', 'FLAT'), 'PEPE', 'UTC');

    expect(view.state).toBe('ready');
    expect(view.historySince).toBeUndefined();
    expect(view.gapLegend).toBeUndefined();
    expect(view.direction).toBe('FLAT');
    expect(view.label).toBe('Gráfico de preço de PEPE, 1 hora, estável');
  });

  it('4 B and 8 K is partial with history since the 5th point', () => {
    const view = priceChartView(series(repeat('B', 4) + repeat('K', 8)), 'PEPE', 'UTC');

    expect(view.state).toBe('partial');
    expect(view.historySince).toBe(text.historySince(clock(at(4))));
  });

  it('11 B and 1 K at the end is partial, an isolated dot, INSUFFICIENT', () => {
    const view = priceChartView(series(repeat('B', 11) + 'K', '1h', 'INSUFFICIENT'), 'PEPE', 'UTC');

    expect(view.state).toBe('partial');
    expect(view.historySince).toBe(text.historySince(clock(at(11))));
    expect(view.label).toContain('sem dados suficientes');
    const geometry = chartGeometry(view.points);
    expect(geometry.dots).toHaveLength(1);
    expect(geometry.segments).toHaveLength(0);
  });

  it('5 K, 2 N and 5 K is a gap with a dotted line between the 5th and the 8th point', () => {
    const view = priceChartView(series(repeat('K', 5) + 'NN' + repeat('K', 5)), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.gapLegend).toBe(text.gapLegend['1h']);
    expect(view.label).toBe('Gráfico de preço de PEPE, 1 hora, em alta, com intervalos sem dado');
    expect(chartGeometry(view.points).gaps).toHaveLength(1);
    expect(view.historySince).toBeUndefined();
  });

  it('3 B, 4 K, 1 N and 4 K is a gap with history since and the legend of the gap', () => {
    const view = priceChartView(series('BBB' + 'KKKK' + 'N' + 'KKKK'), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.historySince).toBe(text.historySince(clock(at(3))));
    expect(view.gapLegend).toBe(text.gapLegend['1h']);
    expect(chartGeometry(view.points).gaps).toHaveLength(1);
  });

  it('10 K and 2 N at the end is a gap without a dotted line and with the suffix of the gap', () => {
    const view = priceChartView(series(repeat('K', 10) + 'NN'), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(chartGeometry(view.points).gaps).toHaveLength(0);
    expect(view.label).toContain(text.gapSuffix['1h']);
  });

  it('10 B, 1 K and 1 N is a gap with an isolated dot, INSUFFICIENT and history since the 11th point', () => {
    const view = priceChartView(
      series(repeat('B', 10) + 'KN', '1h', 'INSUFFICIENT'),
      'PEPE',
      'UTC',
    );

    expect(view.state).toBe('gap');
    expect(view.historySince).toBe(text.historySince(clock(at(10))));
    expect(chartGeometry(view.points).dots).toHaveLength(1);
  });

  it('1 K and 11 N is a gap with an isolated dot at the 1st point and without history since', () => {
    const view = priceChartView(series('K' + repeat('N', 11), '1h', 'INSUFFICIENT'), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.historySince).toBeUndefined();
    expect(chartGeometry(view.points).dots).toHaveLength(1);
  });

  it('2 N and 10 K is a gap: a leading stretch without BEFORE_HISTORY, no dotted line, no history since', () => {
    const view = priceChartView(series('NN' + repeat('K', 10)), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.historySince).toBeUndefined();
    expect(chartGeometry(view.points).gaps).toHaveLength(0);
  });

  it('1 X and 11 K is a gap: an unknown reason is a gap and never breaks the read', () => {
    const view = priceChartView(series('X' + repeat('K', 11)), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.points[0]!.value).toEqual({ status: 'UNKNOWN' });
  });

  it('12 B is empty with the sentence of the 1h and the 4h', () => {
    const view = priceChartView(series(repeat('B', 12), '1h', 'INSUFFICIENT'), 'PEPE', 'UTC');

    expect(view.state).toBe('empty');
    expect(view.emptyText).toBe(text.empty['1h']);
    expect(view.emptyText).toContain('até 10 minutos');
  });

  it('1D: 21 B and 3 K is partial with history since the 22nd point', () => {
    const view = priceChartView(series(repeat('B', 21) + 'KKK', '1D'), 'PEPE', 'UTC');

    expect(view.state).toBe('partial');
    expect(view.historySince).toBe(text.historySince(clock(at(21, '1D'))));
    expect(view.label).toBe('Gráfico de preço de PEPE, 1 dia, em alta');
  });

  it('1D: 18 B, 2 K, 1 R and 3 K is a gap with the dotted line on the hour not recorded and history since', () => {
    const view = priceChartView(series(repeat('B', 18) + 'KK' + 'R' + 'KKK', '1D'), 'PEPE', 'UTC');

    expect(view.state).toBe('gap');
    expect(view.historySince).toBe(text.historySince(clock(at(18, '1D'))));
    expect(view.gapLegend).toBe(text.gapLegend['1D']);
    expect(view.label).toContain(text.gapSuffix['1D']);
    expect(chartGeometry(view.points).gaps).toHaveLength(1);
  });

  it('1D: 20 B and 4 N is empty with the sentence of the 1D, never promising 10 minutes', () => {
    const view = priceChartView(
      series(repeat('B', 20) + 'NNNN', '1D', 'INSUFFICIENT'),
      'PEPE',
      'UTC',
    );

    expect(view.state).toBe('empty');
    expect(view.emptyText).toBe(text.empty['1D']);
    expect(view.emptyText).toContain('1 h 10 min');
    expect(view.emptyText).not.toContain('10 minutos');
  });

  it('a TOKEN_NOT_FOUND in the 1D is empty with the sentence of the 1D', () => {
    const view = notFoundView('1D', 'PEPE');

    expect(view.state).toBe('empty');
    expect(view.emptyText).toBe(text.empty['1D']);
    expect(view.points).toEqual([]);
  });
});

describe('priceChartView: the name, the text and the points', () => {
  it('names the token, the window and each of the four directions of the answer', () => {
    expect(priceChartLabel('BONK', '4h', 'UP', false)).toBe(
      'Gráfico de preço de BONK, 4 horas, em alta',
    );
    expect(priceChartLabel('BONK', '4h', 'DOWN', false)).toContain('em baixa');
    expect(priceChartLabel('BONK', '1D', 'FLAT', true)).toBe(
      'Gráfico de preço de BONK, 1 dia, estável, com horas sem dado',
    );
    expect(priceChartLabel('BONK', '1h', 'INSUFFICIENT', false)).toContain('sem dados suficientes');
  });

  it('writes "histórico desde" in the time zone of the person', () => {
    const view = priceChartView(series('BB' + repeat('K', 10)), 'PEPE', 'America/Sao_Paulo');

    expect(view.historySince).toBe('histórico desde 07:15');
  });

  it('keeps the decimals as text and decides KNOWN only by the status', () => {
    const view = priceChartView(series('KN' + repeat('K', 10)), 'PEPE', 'UTC');

    expect(view.points[0]!.value).toEqual({ status: 'KNOWN', amount: '1.0' });
    expect(view.points[1]!.value).toEqual({ status: 'UNKNOWN' });
  });

  it('labels every 15 min in the 1h, every hour in the 4h and every 4 h in the 1D', () => {
    expect(PRICE_TICK_STEP).toEqual({ '1h': 3, '4h': 12, '1D': 4 });
  });

  it('computes the 48 points of the 4h in less than 16 ms', () => {
    const view = priceChartView(series(repeat('K', 48), '4h'), 'PEPE', 'UTC');
    let best = Number.POSITIVE_INFINITY;
    for (let round = 0; round < 20; round++) {
      const started = performance.now();
      chartGeometry(view.points);
      best = Math.min(best, performance.now() - started);
    }

    expect(best).toBeLessThan(16);
  });
});
