import { render, screen } from '@testing-library/react';
import { StatCard, statGridClasses } from '@/components/ui/canvas/stat-card';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.12, BR3.14, BR3.23; boards WebBot and WebPnl): the card of a number. */
describe('StatCard', () => {
  it('shows the label and the value', () => {
    render(<StatCard label="Ordens PAPER" value="14" testId="orders" valueTestId="orders-value" />);

    expect(screen.getByTestId('orders')).toHaveTextContent('Ordens PAPER14');
    expect(screen.getByTestId('orders-value')).toHaveTextContent('14');
  });

  it('draws the value in the color the screen passes, with tabular numbers', () => {
    render(
      <StatCard label="P&L" value="▲ +US$ 169,76" valueClassName="text-gain" valueTestId="pnl" />,
    );

    expect(screen.getByTestId('pnl')).toHaveClass(
      'text-gain',
      'tabular-nums',
      'font-bold',
      'text-[1.625rem]',
    );
  });

  it('shows the optional line below the value', () => {
    render(
      <StatCard
        label="Total do período"
        value="+US$ 482,16"
        extra="Período anterior (até a última hora cheia): +US$ 12,00"
        extraTestId="previous"
      />,
    );

    expect(screen.getByTestId('previous')).toHaveTextContent(
      'Período anterior (até a última hora cheia): +US$ 12,00',
    );
    expect(screen.getByTestId('previous')).toHaveClass('text-support', 'text-muted-foreground');
  });

  it('has no extra line when none is given', () => {
    const { container } = render(<StatCard label="Realizado" value="+US$ 1,00" />);

    expect(container.querySelectorAll('span')).toHaveLength(2);
  });

  it('is the card of the board: border, radius 20 and 20 px', () => {
    render(<StatCard label="Realizado" value="+US$ 1,00" testId="card" />);

    expect(screen.getByTestId('card')).toHaveClass(
      'rounded-lg',
      'border',
      'border-border',
      'bg-card',
      'p-5',
    );
    expect(statGridClasses).toContain('minmax(220px,1fr)');
  });

  it('renders no style attribute', () => {
    const { container } = render(<StatCard label="Realizado" value="1" extra="x" />);

    expect(container.querySelector('[style]')).toBeNull();
  });
});
