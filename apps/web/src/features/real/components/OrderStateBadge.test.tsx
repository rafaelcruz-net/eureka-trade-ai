import { render, screen } from '@testing-library/react';
import {
  ORDER_STATE_VARIANTS,
  OrderStateBadge,
  orderStateVariant,
} from '@/features/real/components/OrderStateBadge';
import { realMessages as text } from '@/features/real/messages';

/**
 * 261210-restyle-v2 U3, written after the code (Step 3; BR1.1, BR1.2; AC3.1.1; NFR6.1, NFR7.2): the state of a REAL
 * order in a badge of a fixed variant, with the hidden glyph and the text of today (Jest and the specs read them), the
 * reserved amount only of an ambiguous order, and the test id it is given.
 *
 * 261213-canvas-fidelity U4 (BR6.2; founder Q1; table "Casos afetados (BR8.1)"): the glyph left the badge, as in
 * WebRealOrdens; each case now checks only the text and the variant, and that no hidden child is left.
 */
describe('OrderStateBadge', () => {
  it.each([
    ['PROPOSED', 'warning', 'Proposta'],
    ['QUOTED', 'warning', 'Cotada'],
    ['SIGNED', 'warning', 'Assinada'],
    ['SENT', 'warning', 'Enviada'],
    ['CONFIRMED', 'success', 'Confirmada'],
    ['FAILED', 'error', 'Falhou'],
    ['AMBIGUOUS', 'warning', 'Em conferência'],
    ['CANCELLED', 'neutral', 'Cancelada'],
  ] as const)('%s is the %s badge with "%s", without a glyph', (state, variant, label) => {
    render(<OrderStateBadge state={state} testId="s" />);

    const badge = screen.getByTestId('s');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).toHaveClass(`bg-badge-${variant}-bg`, `text-badge-${variant}-fg`);
    expect(
      badge.className.split(' ').filter((name) => /^(bg|text)-badge-/.test(name)),
    ).toHaveLength(2);
    expect(badge).toHaveTextContent(new RegExp(`^${label}$`));
    expect(badge.querySelector('[aria-hidden="true"]')).toBeNull();
    expect(badge).not.toHaveAttribute('role');
  });

  it('a state outside the map is the neutral badge with the raw code, without an error', () => {
    render(<OrderStateBadge state="ARCHIVED" testId="s" />);

    const badge = screen.getByTestId('s');
    expect(badge).toHaveClass('bg-badge-neutral-bg', 'text-badge-neutral-fg');
    expect(badge).toHaveTextContent(/^ARCHIVED$/);
    expect(badge.querySelector('[aria-hidden="true"]')).toBeNull();
    expect(orderStateVariant('ARCHIVED')).toBe('neutral');
    // A name of the prototype of an object is not a state either.
    expect(orderStateVariant('toString')).toBe('neutral');
  });

  it('shows the reserved amount only on an ambiguous order, and wraps it inside the cell (NFR7.2)', () => {
    const { rerender } = render(
      <OrderStateBadge state="AMBIGUOUS" reservedLamports={200_000_000n} testId="s" />,
    );
    expect(screen.getByTestId('s')).toHaveTextContent(
      /^Em conferência · Valor reservado: 0,200000000 SOL$/,
    );
    expect(screen.getByTestId('s')).toHaveClass('whitespace-normal');

    rerender(<OrderStateBadge state="SENT" reservedLamports={200_000_000n} testId="s" />);
    expect(screen.getByTestId('s')).not.toHaveTextContent('Valor reservado');

    rerender(<OrderStateBadge state="AMBIGUOUS" testId="s" />);
    expect(screen.getByTestId('s')).toHaveTextContent(/^Em conferência$/);
  });

  it('passes the test id of the row and of the card through', () => {
    render(
      <>
        <OrderStateBadge state="CONFIRMED" testId="real-order-row-state-o1" />
        <OrderStateBadge state="CONFIRMED" testId="real-order-card-state-o1" />
      </>,
    );

    expect(screen.getByTestId('real-order-row-state-o1')).toHaveTextContent(/^Confirmada$/);
    expect(screen.getByTestId('real-order-card-state-o1')).toHaveTextContent(/^Confirmada$/);
  });

  it('maps exactly the states of the catalog, and only to the six variants of the badge', () => {
    expect(Object.keys(ORDER_STATE_VARIANTS).sort()).toEqual(Object.keys(text.orderStates).sort());
    for (const variant of Object.values(ORDER_STATE_VARIANTS)) {
      expect(['paper', 'real', 'success', 'warning', 'error', 'neutral']).toContain(variant);
    }
    // The modes have their own colors: no state of an order takes the color of a mode.
    expect(Object.values(ORDER_STATE_VARIANTS)).not.toContain('real');
    expect(Object.values(ORDER_STATE_VARIANTS)).not.toContain('paper');
  });
});
