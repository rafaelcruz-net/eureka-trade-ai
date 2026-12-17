/**
 * @jest-environment node
 */
import type { PaperPnlHistory } from '@/lib/api/guest-api';
import {
  chartDirection,
  chartPoints,
  compareDecimals,
  hasInteriorGap,
  historySince,
  nextRefreshDelay,
  pnlChartView,
} from '@/features/dashboard/pnl-chart-view';
import { dashboardMessages } from '@/features/dashboard/messages';
import { findProhibited, prohibitedTerms } from '@/content/prohibited-terms';

/** 261211-canvas-charts U1, Step 21 (BR5.2, BR5.4, BR5.5, BR5.9; NFR1.5, NFR9.1, NFR9.4). */
const text = dashboardMessages.chart;

type Cell = string | 'NR' | 'BH' | 'PU';

function answer(cells: Cell[], overrides: Partial<PaperPnlHistory> = {}): PaperPnlHistory {
  const last = Date.parse('2026-12-12T11:00:00Z');
  return {
    period: '1D',
    bucket: 'PT1H',
    currency: 'USD',
    hasPaperBot: true,
    firstSnapshotAt: '2026-12-11T12:00:00Z',
    points: cells.map((cell, index) => ({
      at: new Date(last - (cells.length - 1 - index) * 3_600_000).toISOString(),
      value:
        cell === 'NR'
          ? { status: 'UNKNOWN', reason: 'NOT_RECORDED' }
          : cell === 'BH'
            ? { status: 'UNKNOWN', reason: 'BEFORE_HISTORY' }
            : cell === 'PU'
              ? { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' }
              : { status: 'KNOWN', value: cell },
    })),
    ...overrides,
  };
}

describe('pnlChartView', () => {
  it('compares exact decimals as text, never as floats', () => {
    expect(compareDecimals('0.30', '0.3')).toBe(0);
    expect(compareDecimals('10.000001', '10.000002')).toBe(-1);
    expect(compareDecimals('-1.5', '-1.25')).toBe(-1);
    expect(compareDecimals('-0.000000', '0')).toBe(0);
    expect(compareDecimals('12345678901234567890.1', '12345678901234567890.09')).toBe(1);
    expect(compareDecimals('2', '-3')).toBe(1);
    expect(compareDecimals('0.1', '0.2')).toBe(-1);
  });

  it('is ready with two or more known points and names the period and the direction', () => {
    const view = pnlChartView(answer(['1.000000', '2.000000', '3.500000']));

    expect(view.state).toBe('ready');
    expect(view.direction).toBe('UP');
    expect(view.hasGap).toBe(false);
    expect(view.label).toBe('Gráfico do P&L PAPER simulado, 1 dia, em alta');
    expect(view.tickFormat).toBe('hour');
  });

  it('compares the first and the last known point without any threshold: down, flat or not enough', () => {
    expect(chartDirection(chartPoints(answer(['5', 'NR', '4.999999'])))).toBe('DOWN');
    expect(chartDirection(chartPoints(answer(['5.00', '9', '5'])))).toBe('FLAT');
    expect(chartDirection(chartPoints(answer(['BH', 'BH', '5'])))).toBe('INSUFFICIENT');
    expect(pnlChartView(answer(['BH', 'BH', '5'])).label).toBe(
      'Gráfico do P&L PAPER simulado, 1 dia, sem dados suficientes',
    );
  });

  it('is gap with UNKNOWN in the middle, the legend and ", com horas sem dado" in the name', () => {
    const view = pnlChartView(answer(['1', 'PU', 'NR', '2']));

    expect(view.state).toBe('gap');
    expect(view.hasGap).toBe(true);
    expect(view.label).toBe('Gráfico do P&L PAPER simulado, 1 dia, em alta, com horas sem dado');
    expect(view.points[1]?.value).toEqual({ status: 'UNKNOWN' });
  });

  it('is partial with a leading stretch before the history and says since when, in the time zone', () => {
    const view = pnlChartView(
      answer(['BH', 'BH', '1', 'NR', '2'], { firstSnapshotAt: '2026-12-12T09:00:00Z' }),
      'America/Sao_Paulo',
    );

    expect(view.state).toBe('partial');
    expect(view.hasGap).toBe(true);
    expect(view.historySince).toBe('histórico desde 06:00');
    expect(hasInteriorGap(chartPoints(answer(['BH', '1', '2', 'BH'])))).toBe(false);
  });

  it('writes "histórico desde dd/mm" in the 7D and in the 30D', () => {
    expect(historySince('2026-12-03T15:00:00Z', '7D', 'UTC')).toBe('histórico desde 03/12');
    expect(historySince('2026-12-03T15:00:00Z', '30D', 'UTC')).toBe('histórico desde 03/12');
    expect(pnlChartView(answer(['1', '2'], { period: '30D', bucket: 'PT4H' })).tickFormat).toBe(
      'date',
    );
    expect(pnlChartView(answer(['1', '2'], { period: '7D' })).tickFormat).toBe('weekday');
  });

  it('without any PAPER bot ever invites to create one, and with a bot but no snapshot waits for the first hour', () => {
    const noBot = pnlChartView(
      answer(['BH', 'BH'], { hasPaperBot: false, firstSnapshotAt: undefined }),
    );
    const withBot = pnlChartView(answer(['BH', 'BH'], { firstSnapshotAt: undefined }));

    expect(noBot.state).toBe('empty');
    expect(noBot.emptyText).toBe('Crie um bot PAPER para ver a evolução do seu resultado.');
    expect(withBot.state).toBe('empty');
    expect(withBot.emptyText).toBe(
      'Ainda não há histórico. O primeiro ponto aparece em até 1 hora.',
    );
  });

  it('reads an unknown reason it does not know as a generic UNKNOWN, never breaking (C1 ownership rules)', () => {
    const future = answer(['1', 'NR', '2']);
    (future.points[1] as { value: { status: string; reason: string } }).value = {
      status: 'UNKNOWN',
      reason: 'SOME_FUTURE_REASON',
    };

    const view = pnlChartView(future);

    expect(view.points[1]?.value).toEqual({ status: 'UNKNOWN' });
    expect(view.state).toBe('gap');
  });

  it('waits until the first instant after the next hh:20 UTC plus 0 to 60 s', () => {
    const at = (time: string) => Date.parse(`2026-12-12T${time}Z`);

    expect(nextRefreshDelay(at('12:00:00'), () => 0)).toBe(20 * 60_000);
    expect(nextRefreshDelay(at('12:19:59'), () => 0)).toBe(1_000);
    expect(nextRefreshDelay(at('12:20:00'), () => 0)).toBe(60 * 60_000);
    expect(nextRefreshDelay(at('12:30:00'), () => 0.5)).toBe(50 * 60_000 + 30_000);
    expect(nextRefreshDelay(at('12:30:00'), () => 0.999)).toBeLessThan(51 * 60_000);
  });

  it('every new text of the card passes the scan of prohibited terms and never promises profit', () => {
    const texts = [
      // 261216-web-canvas-fidelity U2 (board Main): the h2 of the chart has no description any more.
      text.title,
      text.period,
      text.loading,
      text.emptyWithBot,
      text.emptyNoBot,
      text.error,
      text.gapLegend,
      text.historySince('09:00'),
      text.label('1 dia', text.directions.UP, true),
      ...Object.values(text.periods),
      ...Object.values(text.directions),
    ].join(' ');

    expect(findProhibited([{ path: 'dashboard.chart', text: texts }], prohibitedTerms())).toEqual(
      [],
    );
    expect(texts).not.toMatch(/lucro garantido|garant/i);
  });
});
