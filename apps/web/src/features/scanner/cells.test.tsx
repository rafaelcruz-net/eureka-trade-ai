import { fireEvent, render, screen } from '@testing-library/react';
import { Address } from '@/components/Address';
import { CardError } from '@/features/dashboard/CardError';
import { MarketValueCell } from '@/features/scanner/MarketValueCell';
import { RiskCell } from '@/features/scanner/RiskCell';
import { MINT_A, known, unknown } from '@/features/scanner/fixtures';

/**
 * 261206-frontend-redesign U1 (BR1.4, BR1.9, BR1.17, BR1.18; AC1.4.3, AC1.4.4): the visual states of the migrated
 * screens keep their data and roles: unknown is a Badge with mark and word (never zero), the own tooltip stays in the
 * cell, an address is mono and shortened in the middle, and a card error is a destructive Alert with the same role.
 */
describe('the cells of the scanner with the new look', () => {
  // 261216-web-canvas-fidelity U2 (BR2.12; board Scanner; adjusted test): the board writes the unknown as the quiet
  // word "desconhecido" in the muted color; data-status stays UNKNOWN and it is never zero.
  it('shows unknown as the word "desconhecido" in the muted color, never zero', () => {
    render(<MarketValueCell value={unknown} testId="v" />);

    const cell = screen.getByTestId('v');
    expect(cell).toHaveAttribute('data-status', 'UNKNOWN');
    expect(screen.getByText('desconhecido')).toHaveClass('text-muted-foreground');
    expect(cell).not.toHaveTextContent(/(^|\s)0(\s|$)/);
    expect(cell.querySelector('[data-slot="badge"]')).toBeNull();
  });

  it('writes a known value with the format the screen gives ("US$" and the abbreviation)', () => {
    render(
      <MarketValueCell value={known('1210000')} testId="v" format={(value) => `US$ ${value}`} />,
    );

    expect(screen.getByTestId('v')).toHaveTextContent('US$ 1210000');
  });

  it('keeps its own tooltip inside the cell, hidden until hover or focus (BR1.9)', () => {
    render(<MarketValueCell value={known('1.5')} testId="v" />);

    const cell = screen.getByTestId('v');
    const tip = screen.getByTestId('v-detail');
    expect(cell).toContainElement(tip);
    expect(tip).toHaveAttribute('role', 'tooltip');
    expect(tip).not.toBeVisible();
    fireEvent.focus(cell);
    expect(tip).toBeVisible();
    // The global :focus-visible outline (AX-3) stays: the keyboard spec reads outlineStyle on this cell.
    expect(cell).not.toHaveClass('outline-none');
  });

  it('marks a stale value in text, next to the value', () => {
    render(<MarketValueCell value={known('2', true)} testId="v" />);

    expect(screen.getByTestId('v-stale')).toHaveClass('text-warning');
    expect(screen.getByTestId('v-stale')).toHaveTextContent('⚠');
  });

  it('an unavailable risk keeps its reason in the own tooltip', () => {
    render(
      <RiskCell risk={{ status: 'UNAVAILABLE', reason: 'INSUFFICIENT_COVERAGE' }} testId="r" />,
    );

    const cell = screen.getByTestId('r');
    fireEvent.mouseEnter(cell);
    expect(screen.getByTestId('r-reason')).toBeVisible();
    expect(cell).toContainElement(screen.getByTestId('r-reason'));
  });
});

describe('Address', () => {
  it('is mono, shortened in the middle, with the full value in the title', () => {
    render(<Address value={MINT_A} testId="a" />);

    expect(screen.getByTestId('a')).toHaveTextContent('AAAA…AAAA');
    expect(screen.getByTestId('a')).toHaveAttribute('title', MINT_A);
    expect(screen.getByTestId('a')).toHaveClass('font-mono');
  });
});

describe('CardError', () => {
  it('is a destructive Alert with the role, text and retry of today, and no correlationId', () => {
    const retry = jest.fn();
    render(<CardError card="bots" message="Não foi possível carregar." onRetry={retry} />);

    const alert = screen.getByRole('alert');
    expect(alert).toHaveAttribute('data-testid', 'dashboard-card-error-bots');
    expect(alert).toHaveClass('border-l-destructive');
    expect(alert).toHaveTextContent('Não foi possível carregar.');
    expect(alert).not.toHaveTextContent(/correla/i);
    fireEvent.click(screen.getByTestId('dashboard-card-retry-bots'));
    expect(retry).toHaveBeenCalledTimes(1);
  });
});
