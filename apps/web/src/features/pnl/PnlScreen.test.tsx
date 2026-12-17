import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { PnlScreen } from '@/features/pnl/PnlScreen';
import { PAPER_BLOCK, PAPER_BOT_ID } from '@/features/pnl/fixtures';
import PnlPage from '@/app/pnl/page';

const replace = jest.fn();
let search = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => search,
}));

/** 2026-10-28 12:00 in São Paulo (UTC-3, no daylight saving). */
const NOW = new Date('2026-10-28T15:00:00Z');

const BLOCK = {
  ...PAPER_BLOCK,
  realized: '401.120000',
  unrealized: { status: 'KNOWN' as const, value: '81.040000' },
  total: { status: 'KNOWN' as const, value: '482.160000' },
  paperOrders: { kind: 'KNOWN' as const, count: 38 },
};

function byMode(paper: unknown = BLOCK) {
  return jest.fn(async () => ({
    period: { kind: 'ALL' as const },
    paper,
  })) as unknown as GuestApi['getPnlByMode'];
}

function renderPnl(api = fakeApi({ getPnlByMode: byMode() }), timeZone = 'America/Sao_Paulo') {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <PnlScreen timeZone={timeZone} now={NOW} />
    </Providers>,
  );
  return api;
}

function report(comparison?: unknown) {
  return jest.fn(async () => ({
    from: 'a',
    to: 'b',
    realized: '0.000000',
    unrealized: { status: 'KNOWN' as const, value: '0.000000' },
    fees: '0.000000',
    partial: false,
    empty: true,
    unrealizedAsOf: '2026-10-28T12:00:00Z',
    byToken: [],
    comparison,
  })) as unknown as GuestApi['getPnl'];
}

/**
 * 261216-web-canvas-fidelity U3, Step 20 (test after the layer; F1, F8; BR3.4, BR3.5, BR3.14, BR3.15, BR3.20, BR3.23;
 * Q5 to Q8; board WebPnl): the screen /pnl rebuilt from its board, PAPER only.
 */
describe('S6 P&L PAPER /pnl', () => {
  beforeEach(() => {
    replace.mockReset();
    tokenStore.clear();
    search = new URLSearchParams();
  });

  it('has one h1 "P&L PAPER" in the top bar and the four periods as native radios, Tudo by default', async () => {
    renderPnl();

    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByTestId('pnl-title')).toHaveTextContent('P&L PAPER');
    expect(screen.getByRole('group', { name: 'Período' })).toBeInTheDocument();
    expect(
      screen.getAllByRole('radio').map((radio) => radio.closest('label')?.textContent),
    ).toEqual(['Hoje', '7 dias', '30 dias', 'Tudo']);
    expect(screen.getByTestId('pnl-period-ALL')).toBeChecked();
    await screen.findByTestId('pnl-block-PAPER-cards');
  });

  it('shows the four numbers of the board from the PAPER block, Ordens PAPER instead of the fees', async () => {
    renderPnl();

    expect(await screen.findByTestId('pnl-block-PAPER-realized')).toHaveTextContent('+US$ 401,12');
    expect(screen.getByTestId('pnl-block-PAPER-realized')).toHaveClass('text-gain');
    expect(screen.getByTestId('pnl-block-PAPER-unrealized')).toHaveTextContent('+US$ 81,04');
    expect(screen.getByTestId('pnl-block-PAPER-total')).toHaveTextContent('+US$ 482,16');
    expect(screen.getByTestId('pnl-block-PAPER-orders')).toHaveTextContent('38');
    expect(screen.getByTestId('pnl-block-PAPER-cards')).toHaveTextContent('Ordens PAPER');
    expect(screen.getByTestId('pnl-block-PAPER-cards')).not.toHaveTextContent('Taxas');
  });

  it('reads only the PAPER block and nothing REAL: no REAL block, no general total, no comparison of bots', async () => {
    const api = renderPnl();

    await screen.findByTestId('pnl-block-PAPER-cards');
    expect(api.getPnlByMode).toHaveBeenCalledWith(
      { market: 'PAPER', period: { kind: 'ALL' } },
      expect.objectContaining({ signal: expect.anything() }),
    );
    expect(screen.queryByTestId('pnl-block-REAL')).toBeNull();
    expect(screen.queryByText(/SOL/)).toBeNull();
    expect(document.body).not.toHaveTextContent(/total geral/i);
    expect(api.comparePnl).not.toHaveBeenCalled();
    expect(screen.queryByText('Intervalo')).toBeNull();
    expect(screen.queryByText('Ver por token')).toBeNull();
  });

  it('shows an unknown count of the orders and an unknown unrealized as "desconhecido", never zero', async () => {
    renderPnl(
      fakeApi({
        getPnlByMode: byMode({
          ...BLOCK,
          unrealized: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
          total: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
          paperOrders: { kind: 'UNKNOWN' },
        }),
      }),
    );

    expect(await screen.findByTestId('pnl-block-PAPER-orders')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('pnl-block-PAPER-unrealized')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('pnl-block-PAPER-total')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('pnl-block-PAPER-total')).not.toHaveTextContent('0,00');
  });

  it('lists "P&L por bot" with the note of the board and the deleted bot marked', async () => {
    renderPnl(
      fakeApi({
        getPnlByMode: byMode({
          ...BLOCK,
          bots: [
            ...BLOCK.bots,
            {
              ...BLOCK.bots[0],
              botId: 'b0700000-0000-4000-8000-0000000000d9',
              name: 'Primeiro bot',
              deletedAt: '2026-10-20T10:00:00Z',
              linkable: false,
            },
          ],
        }),
      }),
    );

    const section = await screen.findByTestId('pnl-block-PAPER-by-bot');
    expect(within(section).getByRole('heading', { level: 2 })).toHaveTextContent('P&L por bot');
    expect(section).toHaveTextContent('Simulado: não é dinheiro real.');
    expect(
      within(section)
        .getAllByRole('columnheader')
        .map((cell) => cell.textContent),
    ).toEqual(['Bot', 'Realizado', 'Não realizado', 'Total']);
    expect(screen.getByTestId(`pnl-block-PAPER-bot-total-${PAPER_BOT_ID}`)).toHaveTextContent(
      '+US$ 12,00',
    );
    expect(
      screen.getByTestId('pnl-block-PAPER-bot-name-b0700000-0000-4000-8000-0000000000d9'),
    ).toHaveAttribute('data-deleted', 'true');
  });

  it('keeps the box of the comparison disabled with its explanation in Tudo and 30 dias, and reads no comparison', async () => {
    const api = renderPnl();

    await screen.findByTestId('pnl-block-PAPER-cards');
    expect(
      screen.getByRole('checkbox', { name: 'Comparar com o período anterior' }),
    ).toBeDisabled();
    expect(screen.getByTestId('pnl-compare-note')).toHaveTextContent(
      'A comparação vale para Hoje e 7 dias.',
    );
    await userEvent.click(screen.getByRole('radio', { name: '30 dias' }));
    expect(
      screen.getByRole('checkbox', { name: 'Comparar com o período anterior' }),
    ).toBeDisabled();
    expect(api.getPnl).not.toHaveBeenCalled();
    expect(replace).toHaveBeenLastCalledWith('/pnl?periodo=30d');
  });

  it('asks the comparison of 7 dias with the 168 hours before, and shows it only on the card of the total', async () => {
    search = new URLSearchParams('periodo=7d&comparar=1');
    const api = renderPnl(
      fakeApi({
        getPnlByMode: byMode(),
        getPnl: report({
          current: { kind: 'KNOWN', amount: '10.000000' },
          previous: { kind: 'KNOWN', amount: '-12.500000' },
        }),
      }),
    );

    expect(await screen.findByTestId('pnl-previous')).toHaveTextContent(
      'Período anterior (até a última hora cheia): −US$ 12,50',
    );
    expect(api.getPnl).toHaveBeenCalledWith(
      {
        from: '2026-10-21T15:00:00.000Z',
        to: '2026-10-28T15:00:00.000Z',
        previous: { from: '2026-10-14T15:00:00.000Z', to: '2026-10-21T15:00:00.000Z' },
      },
      expect.objectContaining({ retry: false }),
    );
    expect(screen.getAllByText(/Período anterior/)).toHaveLength(1);
    expect(screen.getByTestId('pnl-compare')).toBeChecked();
  });

  it('asks the comparison of Hoje from the midnight of the zone of the person, the same stretch of yesterday', async () => {
    search = new URLSearchParams('periodo=hoje&comparar=1');
    const api = renderPnl(
      fakeApi({
        getPnlByMode: byMode(),
        getPnl: report({
          current: { kind: 'UNKNOWN', reason: 'BEFORE_HISTORY' },
          previous: { kind: 'UNKNOWN', reason: 'MISSING_SNAPSHOT' },
        }),
      }),
    );

    expect(await screen.findByTestId('pnl-previous')).toHaveTextContent(
      'Período anterior (até a última hora cheia): desconhecido',
    );
    expect(api.getPnl).toHaveBeenCalledWith(
      {
        from: '2026-10-28T03:00:00.000Z',
        to: '2026-10-28T15:00:00.000Z',
        previous: { from: '2026-10-27T03:00:00Z', to: '2026-10-27T15:00:00.000Z' },
      },
      expect.anything(),
    );
  });

  it('on a day of a change of the clock sends the previous window of Hoje with its 23 hours, as it is', async () => {
    search = new URLSearchParams('periodo=hoje&comparar=1');
    tokenStore.set('access-token-value');
    const api = fakeApi({
      getPnlByMode: byMode(),
      getPnl: report({
        current: { kind: 'KNOWN', amount: '1' },
        previous: { kind: 'KNOWN', amount: '2' },
      }),
    });
    // 2026-03-09 10:00 in New York (EDT); yesterday, 2026-03-08, had 23 hours.
    render(
      <Providers api={api}>
        <PnlScreen timeZone="America/New_York" now={new Date('2026-03-09T14:00:00Z')} />
      </Providers>,
    );

    await waitFor(() => expect(api.getPnl).toHaveBeenCalled());
    const call = (api.getPnl as jest.Mock).mock.calls[0][0];
    expect(call.previous).toEqual({ from: '2026-03-08T05:00:00Z', to: '2026-03-08T14:00:00.000Z' });
    expect(call.from).toBe('2026-03-09T04:00:00.000Z');
  });

  it('cancels the reads in progress when the period or the box changes', async () => {
    const signals: AbortSignal[] = [];
    search = new URLSearchParams('periodo=7d&comparar=1');
    const pending = jest.fn(
      (_request: unknown, options: { signal?: AbortSignal } = {}) =>
        new Promise((_resolve, reject) => {
          if (options.signal) {
            signals.push(options.signal);
            options.signal.addEventListener('abort', () =>
              reject(new DOMException('aborted', 'AbortError')),
            );
          }
        }),
    );
    renderPnl(fakeApi({ getPnlByMode: pending as never, getPnl: pending as never }));

    await waitFor(() => expect(signals.length).toBeGreaterThanOrEqual(2));
    const first = [...signals];
    await userEvent.click(screen.getByRole('radio', { name: 'Hoje' }));

    first.forEach((signal) => expect(signal.aborted).toBe(true));
    await userEvent.click(
      screen.getByRole('checkbox', { name: 'Comparar com o período anterior' }),
    );
    expect(signals.slice(first.length).some((signal) => signal.aborted)).toBe(true);
  });

  it('opens an old address with periodo=intervalo on Tudo', async () => {
    search = new URLSearchParams('periodo=intervalo&de=2026-10-01&ate=2026-10-10');
    renderPnl();

    expect(screen.getByTestId('pnl-period-ALL')).toBeChecked();
    await screen.findByTestId('pnl-block-PAPER-cards');
  });

  it('shows the loading card, then the empty card with "Criar bot"', async () => {
    renderPnl(fakeApi());

    expect(screen.getByTestId('pnl-block-PAPER-loading')).toHaveTextContent(
      'Carregando o resultado simulado…',
    );
    const empty = await screen.findByTestId('pnl-block-PAPER-empty');
    expect(empty).toHaveTextContent('Nenhuma operação simulada neste período.');
    expect(within(empty).getByRole('link', { name: 'Criar bot' })).toHaveAttribute(
      'href',
      '/bots/new',
    );
  });

  it('shows the error notice with the code and "Tentar de novo", which reads the block again', async () => {
    const getPnlByMode = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE', undefined, 'corr-1'))
      .mockResolvedValue({ period: { kind: 'ALL' }, paper: BLOCK });
    renderPnl(fakeApi({ getPnlByMode }));

    expect(await screen.findByTestId('pnl-block-PAPER-error')).toHaveTextContent('corr-1');
    await userEvent.click(screen.getByTestId('pnl-block-PAPER-retry'));
    expect(await screen.findByTestId('pnl-block-PAPER-orders')).toHaveTextContent('38');
    expect(getPnlByMode).toHaveBeenCalledTimes(2);
  });

  it('lists the ledger as "quando · o que · valor" with the symbol, the bot and "desconhecido", and "Ver mais"', async () => {
    const listLedger = jest
      .fn()
      .mockResolvedValueOnce({
        items: [
          {
            entryId: 'e1',
            mode: 'PAPER',
            botId: PAPER_BOT_ID,
            type: 'TRADE_COST',
            amount: '-120.000000',
            asset: 'USDC',
            referenceId: 'o1',
            createdAt: '2026-10-28T14:10:00Z',
            tokenSymbol: { kind: 'KNOWN', symbol: 'TOKEN A' },
          },
          {
            entryId: 'e2',
            mode: 'PAPER',
            botId: 'gone',
            type: 'TRADE_PROCEEDS',
            amount: '186.300000',
            asset: 'USDC',
            referenceId: 'o2',
            createdAt: '2026-10-27T22:15:00Z',
            tokenSymbol: { kind: 'UNKNOWN' },
          },
        ],
        nextCursor: 'next',
        total: 3,
      })
      .mockResolvedValueOnce({
        items: [
          {
            entryId: 'e3',
            mode: 'PAPER',
            botId: PAPER_BOT_ID,
            type: 'FUNDING',
            amount: '1000.000000',
            asset: 'USDC',
            referenceId: 'f',
            createdAt: '2026-10-01T10:00:00Z',
          },
        ],
        nextCursor: null,
        total: 3,
      });
    renderPnl(fakeApi({ getPnlByMode: byMode(), listLedger }));

    expect(await screen.findByTestId('ledger-what-e1')).toHaveTextContent(
      'Compra PAPER · TOKEN A · Simulado A',
    );
    expect(screen.getByTestId('ledger-entry-e1')).toHaveTextContent('hoje 11:10');
    expect(screen.getByTestId('ledger-amount-e1')).toHaveTextContent('−US$ 120,00');
    expect(screen.getByTestId('ledger-what-e2')).toHaveTextContent(
      'Venda PAPER · desconhecido · Bot excluído',
    );
    expect(screen.getByTestId('ledger-entry-e2')).toHaveTextContent('ontem 19:15');
    expect(screen.getByTestId('ledger-amount-e2')).toHaveClass('text-gain');
    await userEvent.click(screen.getByTestId('ledger-more'));
    expect(await screen.findByTestId('ledger-what-e3')).toHaveTextContent(
      'Saldo virtual inicial · Simulado A',
    );
    expect(screen.queryByTestId('ledger-more')).toBeNull();
    expect(screen.queryByText('Verificar agora')).toBeNull();
  });

  it('shows the state of the reconciliation in text, and "desconhecido" when it could not be read', async () => {
    renderPnl(
      fakeApi({
        getPnlByMode: byMode(),
        getReconciliation: jest.fn(async () => {
          throw new Error('down');
        }),
      }),
    );

    expect(await screen.findByTestId('reconciliation-unknown')).toHaveTextContent(
      'Conciliação: desconhecido',
    );
    expect(screen.queryByTestId('reconciliation-ok')).toBeNull();
  });

  it('shows "Conciliado" and "Divergente" from the last reconciliation', async () => {
    renderPnl();
    expect(await screen.findByTestId('reconciliation-ok')).toHaveTextContent('Conciliado');
  });

  it('shows "Divergente" when the last reconciliation found a divergence', async () => {
    renderPnl(
      fakeApi({
        getPnlByMode: byMode(),
        getReconciliation: jest.fn(async () => ({
          status: 'DIVERGENT' as const,
          divergenceCount: 1,
          divergences: [],
        })),
      }),
    );
    expect(await screen.findByTestId('reconciliation-divergent')).toHaveTextContent('Divergente');
  });

  it('renders no style attribute', async () => {
    renderPnl();

    await screen.findByTestId('pnl-block-PAPER-cards');
    expect(document.querySelector('[style]')).toBeNull();
  });

  it('is the page /pnl', async () => {
    tokenStore.set('access-token-value');
    await act(async () => {
      render(
        <Providers api={fakeApi({ getPnlByMode: byMode() })}>
          <PnlPage />
        </Providers>,
      );
    });
    expect(screen.getByTestId('pnl-title')).toHaveTextContent('P&L PAPER');
  });
});
