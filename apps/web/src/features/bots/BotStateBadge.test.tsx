import { render, screen } from '@testing-library/react';
import type { BotState } from '@/lib/api/guest-api';
import { BOT_STATE_VARIANTS, BotStateBadge, botStateVariant } from '@/features/bots/BotStateBadge';

/**
 * 261210-restyle-v2 U2 (BR1.1, BR1.2; AC2.1.3): the state of the bot in a badge of a fixed variant, with only the text
 * of the catalog and the test id it is given.
 */
describe('BotStateBadge', () => {
  it.each([
    ['DRAFT', 'neutral', 'Rascunho'],
    ['VALIDATED', 'neutral', 'Pronto para iniciar'],
    ['ACTIVE', 'success', 'Ativo'],
    ['PAUSED', 'warning', 'Pausado'],
    ['CLOSING_PENDING', 'warning', 'Encerramento pendente'],
    ['STOPPED', 'neutral', 'Encerrado'],
  ] as const)('%s is the %s badge with the text "%s" only', (state, variant, label) => {
    render(<BotStateBadge state={state} testId="bot-state" />);

    const badge = screen.getByTestId('bot-state');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).toHaveClass(`bg-badge-${variant}-bg`, `text-badge-${variant}-fg`);
    expect(badge.textContent).toBe(label);
    expect(badge.children).toHaveLength(0);
  });

  it('maps every state of the contract, and only to the six variants', () => {
    expect(Object.keys(BOT_STATE_VARIANTS).sort()).toEqual(
      ['ACTIVE', 'CLOSING_PENDING', 'DRAFT', 'PAUSED', 'STOPPED', 'VALIDATED'].sort(),
    );
    for (const variant of Object.values(BOT_STATE_VARIANTS)) {
      expect(['paper', 'real', 'success', 'warning', 'error', 'neutral']).toContain(variant);
    }
  });

  it('shows a deleted bot in the neutral badge, whatever its state', () => {
    render(<BotStateBadge state="ACTIVE" deleted testId="bots-state-b1" />);

    expect(screen.getByTestId('bots-state-b1')).toHaveClass('bg-badge-neutral-bg');
    expect(botStateVariant('PAUSED', true)).toBe('neutral');
  });

  it('shows a value outside the map in the neutral badge with the text received, without an error', () => {
    render(<BotStateBadge state={'ARCHIVED' as BotState} testId="bots-state-x" />);

    const badge = screen.getByTestId('bots-state-x');
    expect(badge).toHaveClass('bg-badge-neutral-bg');
    expect(badge).toHaveTextContent('ARCHIVED');
    expect(botStateVariant('ARCHIVED')).toBe('neutral');
  });

  it('passes the test id of the list and of the detail through, and renders none without one', () => {
    const { rerender, container } = render(<BotStateBadge state="ACTIVE" testId="bots-state-42" />);
    expect(screen.getByTestId('bots-state-42')).toHaveTextContent('Ativo');

    rerender(<BotStateBadge state="ACTIVE" />);
    expect(container.querySelector('[data-testid]')).toBeNull();
  });
});
