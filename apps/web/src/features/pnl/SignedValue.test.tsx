import { render, screen } from '@testing-library/react';
import { messages } from '@/lib/i18n/messages';
import { PnlAmountView, SignedValue } from '@/features/pnl/SignedValue';
import { signColorClasses } from '@/components/screen-classes';

/**
 * 261206-frontend-redesign U2 (W8; BR2.8; AC2.2.2): every gain or loss shows the sign and the word in text, besides the
 * color of the theme; an unknown amount is the word "unknown" with its reason, never a zero.
 */
const text = messages.pnl;

describe('SignedValue and PnlAmountView', () => {
  it('a gain shows "+", the word and the gain color', () => {
    render(<SignedValue value="12.500000" testId="v" />);

    const value = screen.getByTestId('v');
    expect(value).toHaveAttribute('data-sign', 'gain');
    expect(value.textContent).toMatch(/^\+/);
    expect(value).toHaveTextContent(`(${text.gain})`);
    expect(value).toHaveClass('text-gain');
  });

  it('a loss shows "−" or "-", the word and the loss color', () => {
    render(<SignedValue value="-3.000000" testId="v" />);

    const value = screen.getByTestId('v');
    expect(value).toHaveAttribute('data-sign', 'loss');
    expect(value.textContent).toMatch(/^[-−]/);
    expect(value).toHaveTextContent(`(${text.loss})`);
    expect(value).toHaveClass('text-loss');
  });

  it('a zero has its own word and no color of gain or loss', () => {
    render(<SignedValue value="0.000000" testId="v" />);

    const value = screen.getByTestId('v');
    expect(value).toHaveTextContent(`(${text.zero})`);
    expect(value).not.toHaveClass('text-gain');
    expect(value).not.toHaveClass('text-loss');
  });

  // 261210-restyle-v2 U2 (BR4.1): adjusted: the unknown is now the neutral badge (was the `text-unknown` italic class);
  // the same element keeps the test id, data-status and the word with its reason.
  it('an unknown amount is the word with its reason in the neutral badge, never zero', () => {
    render(
      <PnlAmountView amount={{ status: 'UNKNOWN', reason: 'NO_PRICE' } as never} testId="v" />,
    );

    const value = screen.getByTestId('v');
    expect(value).toHaveAttribute('data-status', 'UNKNOWN');
    expect(value).toHaveTextContent(text.unknown);
    expect(value.textContent).not.toMatch(/\b0[,.]00\b/);
    expect(value).toHaveAttribute('data-slot', 'badge');
    expect(value).toHaveClass(
      'bg-badge-neutral-bg',
      'whitespace-normal',
      '[overflow-wrap:anywhere]',
    );
  });

  it('an unknown amount keeps its reason in the text of the badge, without italic', () => {
    render(
      <PnlAmountView amount={{ status: 'UNKNOWN', reason: 'NO_PRICE' } as never} testId="v" />,
    );

    const value = screen.getByTestId('v');
    const reason = text.unknownReason.NO_PRICE ?? 'NO_PRICE';
    expect(value.textContent).toBe(`${text.unknown} (${reason})`);
    expect(value).not.toHaveClass('italic');
  });

  it('an unknown reason outside the catalog shows the code received', () => {
    render(
      <PnlAmountView amount={{ status: 'UNKNOWN', reason: 'NEW_REASON' } as never} testId="v" />,
    );

    expect(screen.getByTestId('v')).toHaveTextContent('(NEW_REASON)');
  });

  it('the digits of a known amount are in the monospaced font', () => {
    render(<PnlAmountView amount={{ status: 'KNOWN', value: '1.000000' } as never} testId="v" />);

    expect(screen.getByTestId('v')).toHaveClass('font-mono', 'tabular-nums');
  });

  it('the colors come from the theme only', () => {
    expect(signColorClasses('gain')).toBe('text-gain');
    expect(signColorClasses('loss')).toBe('text-loss');
    expect(signColorClasses('zero')).toBe('text-foreground');
  });
});
