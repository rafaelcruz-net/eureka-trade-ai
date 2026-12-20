import { render, screen } from '@testing-library/react';
import { LineChart, type LineChartProps } from '@/components/charts/LineChart';
import { VIEW_HEIGHT, type ChartPoint } from '@/components/charts/chart-geometry';

/** 261211-canvas-charts U1, Step 20 (C7; BR5.2, BR5.5, BR5.7 to BR5.9; NFR9.1, NFR9.4, NFR10.1, NFR11.1). */
const hour = (index: number) => new Date(Date.UTC(2026, 11, 11, 12 + index)).toISOString();
const series = (amounts: Array<string | null>): ChartPoint[] =>
  amounts.map((amount, index) => ({
    at: hour(index),
    value: amount === null ? { status: 'UNKNOWN' } : { status: 'KNOWN', amount },
  }));

function props(overrides: Partial<LineChartProps> = {}): LineChartProps {
  return {
    state: 'ready',
    points: series(['1', '2', '3', '4']),
    label: 'Gráfico do P&L PAPER, 1 dia, em alta',
    zeroLine: true,
    tickFormat: 'hour',
    emptyText: 'Sem dados',
    timeZone: 'UTC',
    ...overrides,
  };
}

describe('LineChart', () => {
  it('is an image named by its label, with nothing focusable inside', () => {
    const { container } = render(<LineChart {...props()} />);

    const chart = screen.getByRole('img', { name: 'Gráfico do P&L PAPER, 1 dia, em alta' });
    expect(chart.tagName.toLowerCase()).toBe('svg');
    expect(chart).toHaveAttribute('focusable', 'false');
    expect(container.querySelectorAll('svg [tabindex], svg a, svg button')).toHaveLength(0);
    expect(screen.getAllByTestId('line-chart-line')).toHaveLength(1);
  });

  it('never writes a style attribute nor a <style> element, and paints with the classes of the theme', () => {
    const { container } = render(
      <LineChart {...props({ points: series(['-1', '1', null, '2']) })} />,
    );

    expect(container.querySelectorAll('[style]')).toHaveLength(0);
    expect(container.querySelectorAll('style')).toHaveLength(0);
    expect(screen.getByTestId('line-chart-line')).toHaveClass('stroke-primary');
    expect(screen.getByTestId('line-chart-line')).toHaveAttribute('stroke-width', '2.5');
    // 261216-web-canvas-fidelity (boards Main and Scanner): the area of the theme at 10% under the line.
    const area = screen.getAllByTestId('line-chart-area')[0];
    expect(area).toHaveClass('fill-primary', 'stroke-none');
    expect(area).toHaveAttribute('fill-opacity', '0.1');
    expect(screen.getByTestId('line-chart-zero')).toHaveClass('stroke-muted-foreground');
    // 261216-web-canvas-fidelity (manual validation): the gap is empty space, a transparent marker with no band.
    const gap = screen.getByTestId('line-chart-gap');
    expect(gap.tagName.toLowerCase()).toBe('rect');
    expect(gap).toHaveClass('fill-none', 'stroke-none');
    expect(gap).not.toHaveAttribute('fill-opacity');
    expect(gap).toHaveAttribute('height', String(VIEW_HEIGHT));
    expect(screen.getAllByTestId('line-chart-grid')[0]).toHaveClass('stroke-divider');
    expect(container.querySelector('svg')).toHaveClass('h-40', 'sm:h-56', 'w-full');
  });

  it('shows the gap apart and a dot for an isolated point', () => {
    render(
      <LineChart
        {...props({ state: 'gap', points: series(['1', '2', null, '4', null, '6', '7']) })}
      />,
    );

    expect(screen.getAllByTestId('line-chart-gap')).toHaveLength(2);
    expect(screen.getAllByTestId('line-chart-dot')).toHaveLength(1);
    expect(screen.getByTestId('line-chart-dot')).toHaveAttribute('stroke-width', '4');
    expect(screen.getAllByTestId('line-chart-line')).toHaveLength(2);
    // Decision of the founder (2026-12-20): a dashed bridge over each gap and one continuous area.
    expect(screen.getAllByTestId('line-chart-area')).toHaveLength(1);
    const bridges = screen.getAllByTestId('line-chart-bridge');
    expect(bridges).toHaveLength(2);
    expect(bridges[0]).toHaveClass('fill-none', 'stroke-primary', '[stroke-dasharray:6_6]');
    expect(screen.getByTestId('line-chart')).toHaveAttribute('data-state', 'gap');
  });

  it('draws the zero line only when asked and when the period touches zero', () => {
    const { rerender } = render(<LineChart {...props({ points: series(['2', '3']) })} />);
    expect(screen.queryByTestId('line-chart-zero')).toBeNull();

    rerender(<LineChart {...props({ zeroLine: false, points: series(['-2', '3']) })} />);
    expect(screen.queryByTestId('line-chart-zero')).toBeNull();

    rerender(<LineChart {...props({ points: series(['-2', '3']) })} />);
    expect(screen.getByTestId('line-chart-zero')).toBeInTheDocument();
  });

  it('shows the text of the caller in the loading and empty states and the slot in the error state', () => {
    const { rerender } = render(
      <LineChart {...props({ state: 'loading', emptyText: 'Carregando o gráfico…' })} />,
    );
    expect(screen.getByText('Carregando o gráfico…')).toBeInTheDocument();
    expect(screen.queryByRole('img')).toBeNull();

    rerender(<LineChart {...props({ state: 'empty', emptyText: 'Ainda não há histórico.' })} />);
    expect(screen.getByText('Ainda não há histórico.')).toBeInTheDocument();

    rerender(<LineChart {...props({ state: 'error', errorSlot: <p>falhou</p> })} />);
    expect(screen.getByText('falhou')).toBeInTheDocument();
    expect(screen.getByTestId('line-chart')).toHaveAttribute('data-state', 'error');
  });

  it('labels the axis in the time zone, counting back from the last point, and keeps 4 labels on a narrow screen', () => {
    const points = series(Array.from({ length: 24 }, (_, index) => `${index}`));
    const { container } = render(
      <LineChart
        {...props({ points, timeZone: 'America/Sao_Paulo', historySince: 'histórico desde 09:00' })}
      />,
    );

    const labels = Array.from(container.querySelectorAll('[aria-hidden="true"] span'));
    expect(labels).toHaveLength(6);
    expect(labels.at(-1)?.textContent).toBe('08:00');
    expect(labels.filter((label) => !label.classList.contains('hidden'))).toHaveLength(4);
    expect(screen.getByText('histórico desde 09:00')).toBeInTheDocument();
  });

  // 261211-canvas-charts U3, Step 13 (C7; BR5.6): the additive and optional props of the price detail.
  const fiveMinutes = (count: number): ChartPoint[] =>
    Array.from({ length: count }, (_, index) => ({
      at: new Date(Date.UTC(2026, 11, 11, 10, 5 + index * 5)).toISOString(),
      value: { status: 'KNOWN', amount: `${index + 1}` },
    }));

  it('takes the step of the labels, counted back from the last point, when one is given', () => {
    const { container } = render(
      <LineChart {...props({ points: fiveMinutes(12), tickStep: 3, zeroLine: false })} />,
    );

    const labels = Array.from(container.querySelectorAll('[aria-hidden="true"] span')).map(
      (label) => label.textContent,
    );
    expect(labels).toEqual(['10:15', '10:30', '10:45', '11:00']);
  });

  it('keeps only the first, the middle and the last label on a narrow screen when asked for 3', () => {
    const { container } = render(
      <LineChart
        {...props({ points: fiveMinutes(48), tickStep: 12, narrowTicks: 3, zeroLine: false })}
      />,
    );

    const labels = Array.from(container.querySelectorAll('[aria-hidden="true"] span'));
    const visible = labels.filter((label) => !label.classList.contains('hidden'));
    expect(labels).toHaveLength(4);
    expect(visible).toHaveLength(3);
    expect(visible[0]).toBe(labels[0]);
    expect(visible.at(-1)).toBe(labels.at(-1));
  });

  it('is h-36 at every width in every state with the size of the detail, and keeps the card by default', () => {
    const { container, rerender } = render(<LineChart {...props({ size: 'detail' })} />);
    expect(container.querySelector('svg')).toHaveClass('h-36', 'w-full');
    expect(container.querySelector('svg')).not.toHaveClass('h-40');
    expect(container.querySelectorAll('[style]')).toHaveLength(0);

    rerender(<LineChart {...props({ size: 'detail', state: 'loading', points: [] })} />);
    expect(screen.getByTestId('line-chart')).toHaveClass('h-36');
    rerender(<LineChart {...props({ size: 'detail', state: 'empty', points: [] })} />);
    expect(screen.getByTestId('line-chart')).toHaveClass('h-36');
    rerender(<LineChart {...props({ state: 'empty', points: [] })} />);
    expect(screen.getByTestId('line-chart')).toHaveClass('h-40', 'sm:h-56');
  });

  it('labels the 7D with the day of the week only, without the dot, in the text font, as the board Main', () => {
    const days = Array.from({ length: 7 }, (_, index) => ({
      at: new Date(Date.UTC(2026, 11, 14 + index, 12)).toISOString(),
      value: { status: 'KNOWN' as const, amount: String(index) },
    }));
    const { container } = render(
      <LineChart {...props({ points: days, tickFormat: 'weekday', tickStep: 1 })} />,
    );

    const labels = container.querySelector('figure > div[aria-hidden="true"]');
    expect(labels).not.toHaveClass('font-mono');
    expect(labels).toHaveClass('text-xs', 'text-muted-foreground');
    expect(
      Array.from(labels?.querySelectorAll('span') ?? []).map((span) => span.textContent),
    ).toEqual(['seg', 'ter', 'qua', 'qui', 'sex', 'sáb', 'dom']);
  });

  it('keeps 20% of the height free above the highest and below the lowest value', () => {
    render(<LineChart {...props({ points: series(['1', '2']) })} />);

    expect(screen.getByTestId('line-chart-line')).toHaveAttribute('d', 'M0 160 L600 40');
  });
});
