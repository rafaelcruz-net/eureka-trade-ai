import { render, screen } from '@testing-library/react';
import { messages } from '@/lib/i18n/messages';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { TrendCell } from '@/features/scanner/TrendCell';
import { MINT_A } from '@/features/scanner/fixtures';

/** 261211-canvas-charts U2, Step 14 (C2, C3; BR1.6, BR2.4, BR4.1, BR4.3, BR4.4; NFR9.1, NFR9.2, NFR2.3). */
const text = messages.scanner;
const at = (hour: number) => new Date(Date.UTC(2026, 11, 13, hour, 10)).toISOString();

describe('Change24hCell', () => {
  it('shows a rise with the arrow and the plus sign in the gain color', () => {
    render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.10000000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );

    const cell = screen.getByTestId('c');
    expect(cell).toHaveTextContent('▲ +10,00%');
    expect(cell).toHaveAttribute('data-status', 'KNOWN');
    expect(cell).toHaveClass('text-gain');
  });

  it('shows a fall with the arrow and the minus sign in the loss color', () => {
    render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '-0.05250000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );

    expect(screen.getByTestId('c')).toHaveTextContent('▼ −5,25%');
    expect(screen.getByTestId('c')).toHaveClass('text-loss');
  });

  it('keeps the arrow of a tiny rise that shows 0,00% and shows an exact zero without an arrow', () => {
    const { rerender } = render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.00000001', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );
    expect(screen.getByTestId('c')).toHaveTextContent('▲ +0,00%');
    expect(screen.getByTestId('c')).toHaveClass('text-gain');

    rerender(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.00000000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );
    expect(screen.getByTestId('c').textContent).toBe('0,00%');
    expect(screen.getByTestId('c')).toHaveClass('text-text-secondary');
  });

  it('shows unknown in the neutral badge, never 0,00%, and nothing takes the focus', () => {
    const { container } = render(
      <Change24hCell change={{ status: 'UNKNOWN', reason: 'NO_REFERENCE' }} testId="c" />,
    );

    expect(screen.getByTestId('c')).toHaveAttribute('data-status', 'UNKNOWN');
    expect(screen.getByTestId('c')).toHaveTextContent(text.unknown);
    expect(screen.getByTestId('c')).not.toHaveTextContent('%');
    expect(container.querySelector('[tabindex], button, a')).toBeNull();
  });
});

describe('TrendCell', () => {
  it('shows the loading phrase while the trend is read', () => {
    render(<TrendCell state="loading" testId={`scanner-trend-${MINT_A}`} />);

    const cell = screen.getByTestId(`scanner-trend-${MINT_A}`);
    expect(cell).toHaveAttribute('data-state', 'loading');
    expect(cell).toHaveTextContent(text.trendLoading);
  });

  it('shows a dash on a failure, never the unknown', () => {
    render(<TrendCell state="error" testId="t" />);

    expect(screen.getByTestId('t')).toHaveAttribute('data-state', 'error');
    expect(screen.getByTestId('t').textContent).toBe(text.trendFailed);
    expect(screen.getByTestId('t')).not.toHaveTextContent(text.unknown);
  });

  it('shows the neutral badge for a token without any point, never a flat line', () => {
    const { container } = render(
      <TrendCell
        state="ready"
        trend={{ chain: 'solana', mint: MINT_A, direction: 'INSUFFICIENT', points: [] }}
        testId="t"
      />,
    );

    expect(screen.getByTestId('t')).toHaveAttribute('data-state', 'none');
    expect(screen.getByTestId('t')).toHaveTextContent(text.unknown);
    expect(container.querySelector('svg')).toBeNull();
  });

  it('draws the sparkline with the direction only for screen readers', () => {
    const { container } = render(
      <TrendCell
        state="ready"
        asOf="2026-12-13T12:30:00Z"
        trend={{
          chain: 'solana',
          mint: MINT_A,
          direction: 'DOWN',
          points: [
            { at: at(10), price: '1.10' },
            { at: at(11), price: '1.05' },
            { at: at(12), price: '1.00' },
          ],
        }}
        testId="t"
      />,
    );

    expect(screen.getByTestId('t')).toHaveAttribute('data-state', 'ready');
    expect(container.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(screen.getByText(text.trendDirection.DOWN as string)).toHaveClass('sr-only');
    expect(container.querySelector('[tabindex], button, a, [style]')).toBeNull();
  });
});
