import { render, screen } from '@testing-library/react';
import { messages } from '@/lib/i18n/messages';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { TrendCell } from '@/features/scanner/TrendCell';
import { MINT_A } from '@/features/scanner/fixtures';

/** 261211-canvas-charts U2, Step 14 (C2, C3; BR1.6, BR2.4, BR4.1, BR4.3, BR4.4; NFR9.1, NFR9.2, NFR2.3). */
const text = messages.scanner;
const at = (hour: number) => new Date(Date.UTC(2026, 11, 13, hour, 10)).toISOString();

// 261216-web-canvas-fidelity U2 (BR2.12; boards Main and Scanner; adjusted tests): the writing of the boards, one decimal
// and the arrow as the sign ("▲ 10,0%", "▼ 5,2%"); the same behaviour (arrow, color, zero without an arrow).
describe('Change24hCell', () => {
  it('shows a rise with the arrow in the gain color', () => {
    render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.10000000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );

    const cell = screen.getByTestId('c');
    expect(cell).toHaveTextContent('▲ 10,0%');
    expect(cell).toHaveAttribute('data-status', 'KNOWN');
    expect(cell).toHaveClass('text-gain', 'font-mono', 'font-medium');
  });

  it('shows a fall with the arrow in the loss color, rounded half to even', () => {
    render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '-0.05250000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );

    expect(screen.getByTestId('c')).toHaveTextContent('▼ 5,2%');
    expect(screen.getByTestId('c')).toHaveClass('text-loss');
  });

  it('keeps the arrow of a tiny rise that shows 0,0% and shows an exact zero without an arrow', () => {
    const { rerender } = render(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.00000001', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );
    expect(screen.getByTestId('c')).toHaveTextContent('▲ 0,0%');
    expect(screen.getByTestId('c')).toHaveClass('text-gain');

    rerender(
      <Change24hCell
        change={{ status: 'KNOWN', ratio: '0.00000000', referenceObservedAt: at(0) }}
        testId="c"
      />,
    );
    expect(screen.getByTestId('c').textContent).toBe('0,0%');
    expect(screen.getByTestId('c')).toHaveClass('text-text-secondary');
  });

  it('writes the text the screen gives for an unknown change ("sem dado" in the card "Do scanner")', () => {
    render(
      <Change24hCell
        change={{ status: 'UNKNOWN', reason: 'NO_REFERENCE' }}
        testId="c"
        unknownText="sem dado"
      />,
    );

    expect(screen.getByTestId('c')).toHaveTextContent('sem dado');
    expect(screen.getByTestId('c')).toHaveClass('text-muted-foreground');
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

  // 261216-web-canvas-fidelity U2 (BR2.12; board Scanner; adjusted test): the board draws the unknown trend as a flat
  // line in the flat color; "desconhecido" stays for screen readers.
  it('shows the flat line of the board for a token without any point, with "desconhecido" for screen readers', () => {
    const { container } = render(
      <TrendCell
        state="ready"
        trend={{ chain: 'solana', mint: MINT_A, direction: 'INSUFFICIENT', points: [] }}
        testId="t"
      />,
    );

    expect(screen.getByTestId('t')).toHaveAttribute('data-state', 'none');
    expect(screen.getByText(text.unknown)).toHaveClass('sr-only');
    expect(container.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(container.querySelector('path')).toHaveAttribute('d', 'M2 14 L94 14');
    expect(container.querySelector('path')).toHaveClass('stroke-trend-flat');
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
