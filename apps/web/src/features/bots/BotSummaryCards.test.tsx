import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { BotSummaryCards } from '@/features/bots/BotSummaryCards';

/**
 * 261213-canvas-fidelity U3 (BR4.4; Q7, Q18; deviation 32; NFR15.6 to NFR15.8): the summary cards of the bot screen.
 * Four for a PAPER bot, only "P&L" for a REAL one; each card has its own loading and error, and nothing missing is 0.
 */
function paper(overrides: Partial<Parameters<typeof BotSummaryCards>[0]> = {}) {
  const retries = { pnl: jest.fn(), positions: jest.fn(), orders: jest.fn() };
  const { container } = render(
    <BotSummaryCards
      market="PAPER"
      virtualBalance="1000.000000"
      pnl={{
        kind: 'ready',
        value: { market: 'PAPER', amount: { status: 'KNOWN', value: '12.400000' } },
      }}
      positions={{ kind: 'ready', value: 2 }}
      orders={{ kind: 'ready', value: 120 }}
      onRetryPnl={retries.pnl}
      onRetryPositions={retries.positions}
      onRetryOrders={retries.orders}
      {...(overrides as object)}
    />,
  );
  return { retries, container };
}

describe('BotSummaryCards', () => {
  it('shows the four cards of a PAPER bot, in US$, never SOL', () => {
    paper();

    const region = screen.getByRole('region', { name: 'Resumo do bot' });
    expect(within(region).getByTestId('bot-card-balance')).toHaveTextContent(
      'Saldo virtualUS$ 1.000,00',
    );
    expect(screen.getByTestId('bot-card-pnl')).toHaveTextContent('+US$ 12,40');
    expect(screen.getByTestId('bot-card-positions')).toHaveTextContent('Posições abertas2');
    expect(screen.getByTestId('bot-card-orders')).toHaveTextContent('Ordens PAPER120');
    expect(region).not.toHaveTextContent('SOL');
  });

  it('shows only "P&L" for a REAL bot, in SOL, without "Posições abertas"', () => {
    render(
      <BotSummaryCards
        market="REAL"
        pnl={{
          kind: 'ready',
          value: { market: 'REAL', amount: { status: 'KNOWN', value: '31200000' } },
        }}
        onRetryPnl={jest.fn()}
      />,
    );

    expect(screen.getByTestId('bot-card-pnl')).toHaveTextContent('+0,0312 SOL');
    expect(screen.queryByText('Posições abertas')).toBeNull();
    expect(screen.queryByTestId('bot-card-balance')).toBeNull();
    expect(screen.queryByTestId('bot-card-orders')).toBeNull();
    expect(screen.getByRole('region', { name: 'Resumo do bot' })).not.toHaveTextContent('US$');
  });

  it('shows the loading of each read on its own card', () => {
    paper({ positions: { kind: 'loading' }, orders: { kind: 'loading' } } as never);

    expect(screen.getByTestId('bot-card-positions-loading')).toHaveAttribute('role', 'status');
    expect(screen.getByTestId('bot-card-orders-loading')).toBeInTheDocument();
    expect(screen.getByTestId('bot-card-pnl')).toHaveTextContent('+US$ 12,40');
  });

  it('an error says so with "Tentar de novo: <card>", which repeats only that read, and never shows 0', async () => {
    const { retries } = paper({ positions: { kind: 'error' } } as never);

    const card = screen.getByTestId('bot-card-positions');
    expect(card).not.toHaveTextContent('0');
    await userEvent.click(
      within(card).getByRole('button', { name: 'Tentar de novo: Posições abertas' }),
    );
    expect(retries.positions).toHaveBeenCalledTimes(1);
    expect(retries.pnl).not.toHaveBeenCalled();
    expect(retries.orders).not.toHaveBeenCalled();
  });

  it('"Ordens PAPER" is the total of the orders, never the size of the page', () => {
    paper({ orders: { kind: 'ready', value: 120 } } as never);

    expect(screen.getByTestId('bot-card-orders')).toHaveTextContent('120');
  });

  it('an unknown P&L is "desconhecido" with the reason, never 0', () => {
    paper({
      pnl: {
        kind: 'ready',
        value: { market: 'PAPER', amount: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' } },
      },
    } as never);

    const card = screen.getByTestId('bot-card-pnl');
    expect(card).toHaveTextContent('desconhecido');
    expect(card).not.toHaveTextContent('US$ 0');
  });

  it('a draft without a stored balance and without a P&L line shows "—"', () => {
    paper({
      virtualBalance: undefined,
      pnl: { kind: 'ready', value: { market: 'PAPER', amount: null } },
    } as never);

    expect(screen.getByTestId('bot-card-balance')).toHaveTextContent('—');
    expect(screen.getByTestId('bot-card-pnl')).toHaveTextContent('—');
  });

  it('carries no style attribute', () => {
    const { container } = paper();

    expect(container.querySelector('[style]')).toBeNull();
  });
});
