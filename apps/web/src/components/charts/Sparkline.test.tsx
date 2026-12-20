import { render, screen } from '@testing-library/react';
import { Sparkline, type SparklineProps } from '@/components/charts/Sparkline';

/** 261211-canvas-charts U2, Step 13 (C7; BR4.4, BR4.5; NFR9.1, NFR11.1): the sparkline of the scanner. */
const END = '2026-12-13T12:30:00Z';
const point = (hoursBack: number, price: string) => ({
  at: new Date(Date.UTC(2026, 11, 13, 12 - hoursBack, 10)).toISOString(),
  price,
});

function props(overrides: Partial<SparklineProps> = {}): SparklineProps {
  return {
    state: 'ready',
    points: [point(3, '1.00'), point(2, '1.05'), point(1, '1.08'), point(0, '1.10')],
    direction: 'UP',
    directionText: 'em alta',
    endAt: END,
    ...overrides,
  };
}

describe('Sparkline', () => {
  it('is a hidden drawing of 96 by 28 with the direction only for screen readers', () => {
    const { container } = render(<Sparkline {...props()} />);

    const svg = container.querySelector('svg');
    expect(svg).toHaveAttribute('aria-hidden', 'true');
    expect(svg).toHaveAttribute('viewBox', '0 0 96 28');
    expect(svg).toHaveAttribute('width', '96');
    expect(svg).toHaveAttribute('height', '28');
    expect(screen.getByText('em alta')).toHaveClass('sr-only');
    expect(container.textContent).toBe('em alta');
  });

  it('colors the line by direction with classes of the theme', () => {
    const { container, rerender } = render(<Sparkline {...props()} />);
    expect(container.querySelector('path')).toHaveClass('stroke-gain');

    rerender(<Sparkline {...props({ direction: 'DOWN', directionText: 'em baixa' })} />);
    expect(container.querySelector('path')).toHaveClass('stroke-loss');

    rerender(<Sparkline {...props({ direction: 'FLAT', directionText: 'estável' })} />);
    expect(container.querySelector('path')).toHaveClass('stroke-muted-foreground');
  });

  // 261216-web-canvas-fidelity, decision of the founder (2026-12-20; board Scanner; adjusted): was "interrupts the line
  // at an hour without a point"; the line is continuous through the known hours, as in the board.
  it('draws one continuous line through the known hours, without holes nor dots', () => {
    const { container } = render(
      <Sparkline
        {...props({
          points: [point(5, '1.00'), point(4, '1.02'), point(1, '1.05'), point(0, '1.06')],
        })}
      />,
    );

    expect(container.querySelectorAll('path')).toHaveLength(1);
    expect(container.querySelectorAll('circle')).toHaveLength(0);
    expect(container.querySelector('path')).toHaveAttribute('stroke-width', '1.8');
  });

  it('draws a single point as a small circle with attributes, in the muted color, and stays ready', () => {
    const { container } = render(
      <Sparkline
        {...props({
          points: [point(0, '1.00')],
          direction: 'INSUFFICIENT',
          directionText: 'sem dados suficientes',
        })}
      />,
    );

    const circle = container.querySelector('circle');
    expect(circle).not.toBeNull();
    expect(circle).toHaveAttribute('cx', '96');
    expect(circle).toHaveAttribute('cy', '14');
    expect(circle).toHaveAttribute('r');
    expect(circle).toHaveClass('fill-muted-foreground');
    expect(container.querySelector('path')).toBeNull();
    expect(screen.getByTestId('sparkline')).toHaveAttribute('data-state', 'ready');
  });

  it('never writes a style attribute nor a text of its own', () => {
    const { container } = render(<Sparkline {...props({ directionText: 'X' })} />);

    expect(container.querySelector('[style]')).toBeNull();
    expect(container.innerHTML).not.toMatch(/style=/);
    expect(container.textContent).toBe('X');
  });
});
