import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { DefaultFilter } from '@/lib/api/guest-api';
import { BotFilterPanel } from '@/features/bots/BotFilterPanel';
import { detail, MINT } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;

const FILTER: DefaultFilter = {
  version: 3,
  riskWeightSetVersion: 1,
  rules: [
    { field: 'LIQUIDITY', operator: 'GTE', value: '50000' },
    { field: 'VOLUME_24H', operator: 'GTE', value: '100000' },
    { field: 'HOLDERS', operator: 'GTE', value: '200' },
    { field: 'AGE_MINUTES', operator: 'GTE', value: '60' },
    { field: 'RISK_SCORE', operator: 'LTE', value: '69' },
  ],
};

describe('BotFilterPanel (261201-bot-delete-discovery U1, BR1.5)', () => {
  it('shows "Filtro padrão (versão N)" and its five rules for a bot in the discovery', () => {
    render(
      <BotFilterPanel
        bot={detail()}
        filter={{ kind: 'ready', filter: FILTER }}
        onRetry={jest.fn()}
      />,
    );

    expect(screen.getByRole('heading', { name: text.kinds.DISCOVERY })).toBeInTheDocument();
    expect(screen.getByTestId('bot-filter-default-version')).toHaveTextContent(
      'Filtro padrão (versão 3)',
    );
    expect(
      within(screen.getByTestId('bot-filter-default-rules')).getAllByRole('listitem'),
    ).toHaveLength(5);
  });

  it('loading and error with "Tentar de novo" are distinct states', async () => {
    const user = userEvent.setup();
    const retry = jest.fn();
    const { rerender } = render(
      <BotFilterPanel bot={detail()} filter={{ kind: 'loading' }} onRetry={retry} />,
    );
    expect(screen.getByRole('status')).toHaveTextContent(text.filterLoading);

    rerender(<BotFilterPanel bot={detail()} filter={{ kind: 'error' }} onRetry={retry} />);
    expect(screen.getByRole('alert')).toHaveTextContent(text.filterError);
    await user.click(screen.getByRole('button', { name: botMessages.retry }));
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it('shows the own rules of the bot in the fixed order, without the default filter', () => {
    render(
      <BotFilterPanel
        bot={detail({
          tokenSelection: {
            kind: 'CUSTOM_RULES',
            tokens: [],
            rules: [
              { field: 'RISK_SCORE', operator: 'LTE', value: '50' },
              { field: 'LIQUIDITY', operator: 'GTE', value: '75000' },
            ],
          },
        })}
        filter={{ kind: 'loading' }}
        onRetry={jest.fn()}
      />,
    );

    expect(screen.getByTestId('bot-filter-own')).toHaveTextContent(text.ownFilters);
    const items = within(screen.getByTestId('bot-filter-rules')).getAllByRole('listitem');
    expect(items[0]).toHaveTextContent('Liquidez maior ou igual a 75.000 US$');
    expect(items[1]).toHaveTextContent('Risco menor ou igual a 50 de 0 a 100');
    expect(screen.queryByRole('status')).toBeNull();
  });

  it('shows the chosen tokens of a bot of before the U1 without a kind (BR4.4)', () => {
    render(
      <BotFilterPanel
        bot={detail({
          tokenSelection: {
            tokens: [{ chain: 'solana', mint: MINT }],
            rules: [{ field: 'HOLDERS', operator: 'GTE', value: '10' }],
          },
        })}
        filter={{ kind: 'loading' }}
        onRetry={jest.fn()}
      />,
    );

    expect(screen.getByRole('heading', { name: text.kinds.TOKENS })).toBeInTheDocument();
    expect(screen.getByTestId('bot-filter-tokens')).toHaveTextContent('Test…1111');
    expect(screen.getByTestId('bot-filter-rules')).toHaveTextContent('Holders maior ou igual a 10');
  });
});
