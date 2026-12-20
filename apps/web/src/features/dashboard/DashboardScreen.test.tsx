import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { BotSummary, GuestApi, PnlByModeRequest } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { findProhibited, prohibitedTerms } from '@/content/prohibited-terms';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { resetWalletCache } from '@/components/shell/WalletBadge';
import { DashboardScreen } from '@/features/dashboard/DashboardScreen';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import {
  BOT_A,
  BOT_B,
  BOT_C,
  botPage,
  botSummary,
  fakeChannel,
  fakeFetch,
  sourceStatus,
  sseBlock,
  tradeNotice,
  ZONE,
} from '@/features/dashboard/test-support';
import {
  BY_MODE,
  PAPER_BLOCK,
  PAPER_BOT_ID,
  REAL_BLOCK,
  REAL_BOT_ID,
} from '@/features/pnl/fixtures';
import HomePage from '@/app/page';

/**
 * Passo 8 of U9 (US5.3, US5.4; BR1.1 to BR1.5, BR4.1, BR4.2, BR7.1, BR8.1, BR8.2; NFR3.2, NFR4.1, NFR4.2, NFR5.2): the
 * dashboard S2 rendered with the API double typed by the generated contract and a fake live channel.
 *
 * 261216-web-canvas-fidelity U2 (F2, F2a, F3; US2.1, US2.2; BR2.5 to BR2.9, BR2.12 to BR2.14; board Main): the
 * dashboard of the board. Adjusted cases: the h1 with the time beside it, the loading and the errors of each card,
 * the empty state, the live updates, the notices and the order of the board read the new cards and texts. Deleted by
 * decision of the founder (Q2 of the functional design: "Pausar", the counts and "Última operação" left the dashboard,
 * the pause stays in the screen of the bot; the reconciliation stays in the P&L screen): "with drafts offers
 * 'Continuar rascunho' on the first draft of the route order", "shows the counts, one row per bot in use with state and
 * reasons in text, and the restart time", "'Pausar' exists only on the row of an ACTIVE bot", "a successful pause shows
 * the confirmed state, moves the focus to it and announces it", "a technical failure offers 'Tentar de novo' with the
 * SAME Idempotency-Key", "a new click after a success uses a new key, and a repeated click sends one command", "409
 * says the bot was no longer active and reads the list again", "404 takes the bot off the dashboard and reads the list
 * again", "the last order is the newest among every bot, with status and reason in text", "without any order says
 * 'Nenhuma operação ainda'", "trade.recorded replaces the last order and completes it with the full order", the three
 * cases "summarizes the reconciliation" and "a failed reconciliation shows only on its line and the P&L values stay".
 * The cases of the cards by mode ("Resultado simulado" and "Resultado real", their totals, realized and fees) became
 * the cases of the balance cards and of the table "Seus bots" below.
 */
const replace = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const text = messages.dashboard;
const NOW = new Date('2026-10-28T12:00:00Z');
const REAL_AVAILABLE = { available: true };
/** A REAL block of C4 that could not be read, in the shape of the contract. */
const REAL_UNAVAILABLE = {
  status: 'UNAVAILABLE' as const,
  market: 'REAL' as const,
  currency: 'SOL' as const,
  code: 'PNL_UNAVAILABLE',
  correlationId: 'c-1',
};

function botsApi(bots: BotSummary[], overrides: Partial<GuestApi> = {}) {
  return fakeApi({
    listBots: jest.fn(async (request: { state?: BotSummary['state'] } = {}) =>
      botPage(bots.filter((bot) => bot.state === request.state)),
    ),
    getPnlByMode: jest.fn(async () => BY_MODE),
    ...overrides,
  });
}

function renderDashboard(
  api: jest.Mocked<GuestApi> = botsApi([]),
  options: { net?: ReturnType<typeof fakeFetch>; now?: () => Date } = {},
) {
  const net = options.net ?? fakeFetch();
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      {/* U6: the live channel is the one of the root layout, given the same fake fetch. */}
      <LiveChannelProvider fetchImpl={net.impl}>
        <DashboardScreen now={options.now ?? (() => NOW)} timeZone={ZONE} />
      </LiveChannelProvider>
    </Providers>,
  );
  return { api, net };
}

const ACTIVE = botSummary({
  botId: BOT_A,
  name: 'Alfa',
  state: 'ACTIVE',
  lastOrder: { kind: 'AT', at: '2026-10-28T11:56:00Z' },
});
const PAUSED = botSummary({
  botId: BOT_B,
  name: 'Beta',
  state: 'PAUSED',
  pauseReasons: ['DAILY_LOSS', 'SYSTEM'],
  resumesAt: '2026-10-29T00:00:00Z',
  lastOrder: { kind: 'NONE' },
});
const PAPER_IN_PNL = botSummary({
  botId: PAPER_BOT_ID,
  name: 'Simulado A',
  state: 'ACTIVE',
  lastOrder: { kind: 'UNKNOWN' },
});
const REAL_IN_PNL = botSummary({
  botId: REAL_BOT_ID,
  name: 'Real B',
  state: 'PAUSED',
  market: 'REAL',
  mode: 'REAL',
  lastOrder: { kind: 'AT', at: '2026-10-27T10:00:00Z' },
});

beforeEach(() => {
  replace.mockReset();
  resetWalletCache();
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
  jest.restoreAllMocks();
});

describe('S2 dashboard: loading, errors and empty state', () => {
  it('the route / is the dashboard, with the time of the update beside the h1 in the top bar', () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={botsApi([])}>
        <HomePage />
      </Providers>,
    );

    const heading = screen.getByRole('heading', { level: 1, name: text.title });
    expect(screen.getByRole('banner')).toContainElement(heading);
    expect(heading).toHaveAttribute('data-testid', 'dashboard-title');
    const updated = screen.getByTestId('dashboard-updated-at');
    expect(screen.getByRole('banner')).toContainElement(updated);
    expect(screen.getByRole('main')).not.toContainElement(updated);
    expect(updated).toHaveAttribute('aria-live', 'polite');
    expect(heading).not.toHaveFocus();
    expect(heading).not.toHaveAttribute('tabindex');
    // The badges PAPER and REAL beside the h1, not inside it (board Main).
    expect(heading).not.toContainElement(screen.getByTestId('app-mode-tags'));
  });

  it('shows the loading of every card at the first render, before any answer', () => {
    const never = () => new Promise<never>(() => undefined);
    renderDashboard(
      botsApi([], {
        listBots: jest.fn(never),
        getPaperEquity: jest.fn(never),
        getPnlByMode: jest.fn(never),
        getRealEligibility: jest.fn(never),
        listTokens: jest.fn(never),
        getPaperPnlHistory: jest.fn(never),
      }),
    );

    expect(screen.getByTestId('dashboard-balance-paper-value-loading')).toHaveTextContent(
      text.balances.loading,
    );
    expect(screen.getByTestId('dashboard-balance-real-value-loading')).toBeInTheDocument();
    expect(screen.getByTestId('dashboard-bots-loading')).toHaveTextContent(text.bots.loading);
    expect(screen.getByTestId('dashboard-scanner-loading')).toBeInTheDocument();
    expect(screen.getByTestId('dashboard-bots-card')).toHaveAttribute('aria-busy', 'true');
  });

  it('the bots card fails alone and its retry reads the bots again', async () => {
    const listBots = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(botPage([]));
    const { api } = renderDashboard(botsApi([], { listBots }));

    expect(await screen.findByTestId('dashboard-card-error-bots')).toHaveTextContent(
      text.bots.error,
    );
    expect(screen.getByTestId('dashboard-balance-cards')).toBeInTheDocument();
    expect(screen.getByTestId('dashboard-scanner-card')).toBeInTheDocument();
    const before = api.listBots.mock.calls.length;
    await userEvent.click(screen.getByTestId('dashboard-card-retry-bots'));

    await waitFor(() => expect(api.listBots.mock.calls.length).toBeGreaterThan(before));
    expect(await screen.findByTestId('dashboard-bots-empty')).toBeInTheDocument();
  });

  it('with no bot in use shows the empty state with its shortcuts and still offers "Novo bot"', async () => {
    renderDashboard(botsApi([botSummary({ botId: BOT_C, state: 'STOPPED' })]));

    const empty = await screen.findByTestId('dashboard-bots-empty');
    expect(empty).toHaveTextContent(text.bots.empty);
    expect(screen.getByTestId('dashboard-open-scanner-link')).toHaveAttribute('href', '/scanner');
    expect(screen.getByTestId('dashboard-create-bot-link')).toHaveAttribute('href', '/bots/new');
    expect(screen.getByTestId('dashboard-new-bot-link')).toHaveAttribute('href', '/bots/new');
    expect(screen.queryByTestId('dashboard-bots-drafts')).toBeNull();
    expect(screen.queryByTestId('dashboard-bots-stopped')).toBeNull();
  });
});

describe('S2 dashboard: the two balance cards (US2.1)', () => {
  it('shows the PAPER equity in US$ and the balance of the bot wallet in SOL, side by side and never added', async () => {
    renderDashboard(
      botsApi([], {
        getPaperEquity: jest.fn(async () => ({
          kind: 'AT' as const,
          currency: 'USD' as const,
          amount: '10482.160000',
          asOf: '2026-10-28T11:59:00Z',
        })),
        getRealEligibility: jest.fn(async () => REAL_AVAILABLE),
        getBotWallet: jest.fn(async () => ({ balance: { totalLamports: '2450000000' } })),
      }),
    );

    const paper = screen.getByTestId('dashboard-balance-paper');
    const real = screen.getByTestId('dashboard-balance-real');
    expect(await within(paper).findByTestId('dashboard-balance-paper-value')).toHaveTextContent(
      'US$ 10.482,16',
    );
    expect(await within(real).findByTestId('dashboard-balance-real-value')).toHaveTextContent(
      '2,45 SOL',
    );
    expect(within(paper).getByRole('heading', { level: 2 })).toHaveTextContent('Simulado · PAPER');
    expect(within(real).getByRole('heading', { level: 2 })).toHaveTextContent(
      'Real · carteira do bot',
    );
    expect(paper).toHaveTextContent('US$');
    // Manual validation of the founder: no footer in either card.
    expect(paper).not.toHaveTextContent('Simulado: não é dinheiro real.');
    expect(real).not.toHaveTextContent('Os dois modos nunca são somados.');
    expect(paper).not.toHaveTextContent('SOL');
    expect(real).not.toHaveTextContent(/US\$/);
    expect(screen.getByTestId('dashboard-balance-cards')).not.toHaveTextContent(/total geral/i);
    expect(within(paper).getByTestId('dashboard-balance-paper-value')).toHaveClass('text-title');
  });

  it('an unknown PAPER equity is "desconhecido" with its reason, never zero', async () => {
    renderDashboard(
      botsApi([], {
        getPaperEquity: jest.fn(async () => ({
          kind: 'UNKNOWN' as const,
          currency: 'USD' as const,
          reason: 'STALE' as const,
        })),
      }),
    );

    const value = await screen.findByTestId('dashboard-balance-paper-value');
    expect(value).toHaveTextContent('desconhecido');
    expect(value).toHaveAttribute('data-status', 'UNKNOWN');
    expect(value).not.toHaveTextContent(/\d/);
    expect(screen.getByTestId('dashboard-balance-paper-value-reason')).toHaveTextContent(
      text.balances.paperUnknown.STALE as string,
    );
  });

  it('without the REAL for the person the real card shows 0 SOL, never "desconhecido" nor a wallet it cannot use', async () => {
    const getBotWallet = jest.fn(async () => ({ balance: { totalLamports: '2450000000' } }));
    renderDashboard(botsApi([], { getBotWallet }));

    const value = await screen.findByTestId('dashboard-balance-real-value');
    await waitFor(() => expect(value).toHaveTextContent('0 SOL'));
    expect(value).toHaveAttribute('data-status', 'KNOWN');
    const real = screen.getByTestId('dashboard-balance-real');
    expect(real).not.toHaveTextContent('desconhecido');
    expect(real).not.toHaveTextContent('2,45 SOL');
  });

  it('a read of the eligibility that fails shows the error and "Tentar de novo", never a made-up 0 SOL', async () => {
    renderDashboard(
      botsApi([], {
        getRealEligibility: jest.fn(async () => {
          throw new ApiError(500, 'INTERNAL_ERROR');
        }),
      }),
    );

    expect(await screen.findByTestId('dashboard-card-error-balance-real')).toHaveTextContent(
      text.balances.realError,
    );
    expect(screen.queryByTestId('dashboard-balance-real-value')).toBeNull();
    expect(screen.getByTestId('dashboard-balance-real')).not.toHaveTextContent('desconhecido');
  });

  it('a person without a bot wallet sees 0 SOL; a failed read shows its error and "Tentar de novo"', async () => {
    let failure = new ApiError(500, 'INTERNAL_ERROR');
    const getBotWallet = jest.fn(async () => {
      throw failure;
    });
    renderDashboard(
      botsApi([], { getRealEligibility: jest.fn(async () => REAL_AVAILABLE), getBotWallet }),
    );

    const error = await screen.findByTestId('dashboard-card-error-balance-real');
    expect(error).toHaveTextContent(text.balances.realError);
    failure = new ApiError(404, 'NOT_FOUND');
    const before = getBotWallet.mock.calls.length;
    await userEvent.click(screen.getByTestId('dashboard-card-retry-balance-real'));

    expect(await screen.findByTestId('dashboard-balance-real-value')).toHaveTextContent('0 SOL');
    expect(screen.getByTestId('dashboard-balance-real')).not.toHaveTextContent('desconhecido');
    expect(getBotWallet.mock.calls.length).toBeGreaterThan(before);
  });

  it('"P&L do período" reads C4 with RANGE of the last 7 days at the opening, each mode in its own unit', async () => {
    const { api } = renderDashboard(botsApi([]));

    const paperPeriod = screen.getByTestId('dashboard-balance-paper-period');
    await waitFor(() => expect(paperPeriod).toHaveTextContent('▲ +US$ 12,00'));
    expect(screen.getByTestId('dashboard-balance-real-period')).toHaveTextContent('▲ +0,0312 SOL');
    const ranges = api.getPnlByMode.mock.calls
      .map(([request]) => (request as PnlByModeRequest | undefined)?.period)
      .filter((period) => period?.kind === 'RANGE');
    expect(ranges).toEqual([
      { kind: 'RANGE', from: '2026-10-21T12:00:00.000Z', to: '2026-10-28T12:00:00.000Z' },
    ]);
    expect(paperPeriod.querySelector('strong')).toHaveClass('text-gain');
  });

  it('a change of the period of the chart cancels the read before it and reads the line again', async () => {
    let first = true;
    let aborted: AbortSignal | undefined;
    const getPnlByMode = jest.fn(
      (request: PnlByModeRequest = {}, options: { signal?: AbortSignal } = {}) => {
        if (request.period?.kind === 'RANGE' && first) {
          first = false;
          aborted = options.signal;
          return new Promise<never>(() => undefined);
        }
        return Promise.resolve(BY_MODE);
      },
    );
    renderDashboard(botsApi([], { getPnlByMode: getPnlByMode as GuestApi['getPnlByMode'] }));
    const chart = screen.getByTestId('dashboard-pnl-chart');
    await userEvent.click(within(chart).getByRole('button', { name: '30D' }));

    await waitFor(() =>
      expect(getPnlByMode).toHaveBeenLastCalledWith(
        {
          period: {
            kind: 'RANGE',
            from: '2026-09-28T12:00:00.000Z',
            to: '2026-10-28T12:00:00.000Z',
          },
        },
        expect.anything(),
      ),
    );
    expect(aborted?.aborted).toBe(true);
    await waitFor(() =>
      expect(screen.getByTestId('dashboard-balance-paper-period')).toHaveTextContent('+US$ 12,00'),
    );
  });

  it('a block of the period that is unavailable is "desconhecido", without erasing the balance', async () => {
    renderDashboard(
      botsApi([], {
        getPnlByMode: jest.fn(async () => ({
          ...BY_MODE,
          real: REAL_UNAVAILABLE,
        })),
        getPaperEquity: jest.fn(async () => ({
          kind: 'AT' as const,
          currency: 'USD' as const,
          amount: '5.000000',
          asOf: '2026-10-28T11:59:00Z',
        })),
      }),
    );

    await waitFor(() =>
      expect(screen.getByTestId('dashboard-balance-real-period')).toHaveTextContent('desconhecido'),
    );
    expect(await screen.findByTestId('dashboard-balance-paper-value')).toHaveTextContent(
      'US$ 5,00',
    );
  });

  it('counts the active bots of each mode, never adding them', async () => {
    renderDashboard(botsApi([ACTIVE, PAUSED, PAPER_IN_PNL, REAL_IN_PNL]));

    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);
    expect(screen.getByTestId('dashboard-balance-paper-active')).toHaveTextContent('2 bots ativos');
    expect(screen.getByTestId('dashboard-balance-real-active')).toHaveTextContent('0 bots ativos');
  });
});

describe('S2 dashboard: the table "Seus bots" (US2.2)', () => {
  it('lists the bots in use of the two modes with name, mode, state, P&L in its own unit and the last order', async () => {
    renderDashboard(botsApi([ACTIVE, PAUSED, PAPER_IN_PNL, REAL_IN_PNL]));

    const card = screen.getByTestId('dashboard-bots-card');
    expect(within(card).getByRole('heading', { level: 2, name: text.bots.title })).toBeVisible();
    const region = await within(card).findByRole('region', { name: text.bots.region });
    const table = within(region).getByTestId('dashboard-bots-table');
    expect(
      within(table)
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['Nome', 'Modo', 'Estado', 'P&L', 'Última ordem']);
    expect(table.querySelector('tbody')?.querySelectorAll('tr')).toHaveLength(4);

    const paper = screen.getByTestId(`dashboard-bot-row-${PAPER_BOT_ID}`);
    expect(within(paper).getByRole('link', { name: 'Simulado A' })).toHaveAttribute(
      'href',
      `/bots/${PAPER_BOT_ID}`,
    );
    expect(paper).toHaveTextContent('PAPER');
    expect(screen.getByTestId(`dashboard-bot-pnl-${PAPER_BOT_ID}`)).toHaveTextContent('+US$ 12,00');
    expect(screen.getByTestId(`dashboard-bot-last-order-${PAPER_BOT_ID}`)).toHaveTextContent(
      'desconhecido',
    );

    const real = screen.getByTestId(`dashboard-bot-row-${REAL_BOT_ID}`);
    expect(real).toHaveTextContent('REAL');
    expect(screen.getByTestId(`dashboard-bot-state-${REAL_BOT_ID}`)).toHaveTextContent('Pausado');
    expect(screen.getByTestId(`dashboard-bot-pnl-${REAL_BOT_ID}`)).toHaveTextContent('+0,0312 SOL');
    expect(screen.getByTestId(`dashboard-bot-last-order-${REAL_BOT_ID}`)).toHaveTextContent(
      'ontem',
    );

    expect(screen.getByTestId(`dashboard-bot-state-${BOT_A}`)).toHaveTextContent('Ativo');
    expect(screen.getByTestId(`dashboard-bot-state-${BOT_A}`)).toHaveAttribute(
      'data-tone',
      'active',
    );
    const lastA = within(screen.getByTestId(`dashboard-bot-last-order-${BOT_A}`)).getByText(
      'há 4 min',
    );
    expect(lastA.tagName).toBe('TIME');
    expect(lastA).toHaveAttribute('datetime', '2026-10-28T11:56:00Z');
    expect(lastA).toHaveAttribute('title', expect.stringContaining('08:56'));
    expect(screen.getByTestId(`dashboard-bot-last-order-${BOT_B}`)).toHaveTextContent(
      'Nenhuma ordem',
    );
  });

  it('a bot that is not in the answer of its mode, or a block that failed, is "desconhecido", never zero', async () => {
    renderDashboard(
      botsApi([ACTIVE, REAL_IN_PNL], {
        getPnlByMode: jest.fn(async (request: PnlByModeRequest = {}) =>
          request.period?.kind === 'RANGE'
            ? BY_MODE
            : {
                ...BY_MODE,
                real: REAL_UNAVAILABLE,
              },
        ),
      }),
    );

    await waitFor(() =>
      expect(screen.getByTestId(`dashboard-bot-pnl-${BOT_A}`)).toHaveTextContent('desconhecido'),
    );
    expect(screen.getByTestId(`dashboard-bot-pnl-${REAL_BOT_ID}`)).toHaveTextContent(
      'desconhecido',
    );
  });

  it('has no "Pausar", no counts and no "Última operação", and never reads the orders bot by bot nor the reconciliation', async () => {
    const { api } = renderDashboard(botsApi([ACTIVE, PAUSED]));

    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);
    expect(screen.queryByRole('button', { name: /Pausar/ })).toBeNull();
    expect(screen.queryByTestId('dashboard-bots-counts')).toBeNull();
    expect(screen.queryByTestId('dashboard-last-trade')).toBeNull();
    expect(screen.queryByTestId('dashboard-reconciliation')).toBeNull();
    expect(document.body).not.toHaveTextContent('Ativos:');
    expect(document.body).not.toHaveTextContent('Última operação');
    expect(api.listBotTrades).not.toHaveBeenCalled();
    expect(api.getReconciliation).not.toHaveBeenCalled();
    expect(api.runBotCommand).not.toHaveBeenCalled();
  });

  it('reads C4 since the start once for the P&L of the bots, and never the P&L of the UTC day', async () => {
    const { api } = renderDashboard(botsApi([ACTIVE]));
    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);

    await waitFor(() =>
      expect(api.getPnlByMode).toHaveBeenCalledWith({ period: { kind: 'ALL' } }, expect.anything()),
    );
    const all = api.getPnlByMode.mock.calls.filter(
      ([request]) => (request as PnlByModeRequest | undefined)?.period?.kind === 'ALL',
    );
    expect(all).toHaveLength(1);
    expect(api.getPnl).not.toHaveBeenCalled();
  });
});

describe('S2 dashboard: live updates, notices and accessibility', () => {
  it('the first focus goes to the title of the first balance card, before the table of the bots', async () => {
    renderDashboard();

    const first = screen.getByRole('heading', { level: 2, name: 'Simulado · PAPER' });
    expect(first).toHaveFocus();
    const bots = screen.getByRole('heading', { level: 2, name: text.bots.title });
    expect(first.compareDocumentPosition(bots) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(screen.getByRole('region', { name: 'Simulado · PAPER' })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Real · carteira do bot' })).toBeInTheDocument();
    await screen.findByTestId('dashboard-balance-paper-value');
  });

  it('no text of the dashboard promises profit', async () => {
    renderDashboard(botsApi([ACTIVE, PAUSED]));
    await screen.findByTestId('dashboard-balance-paper-value');

    const shown = [{ path: 'dashboard', text: document.body.textContent ?? '' }];
    expect(findProhibited(shown, prohibitedTerms())).toEqual([]);
    expect(document.body).toHaveTextContent(/simulad/i);
  });

  it('a live event updates the bots at once, "Atualizado às" and reads the full list again, keeping the last order', async () => {
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    let calls = 0;
    const listBots = jest.fn((request: { state?: string } = {}) => {
      calls += 1;
      return calls <= 6
        ? Promise.resolve(botPage(request.state === 'ACTIVE' ? [ACTIVE] : []))
        : new Promise<never>(() => undefined);
    });
    const { api } = renderDashboard(botsApi([], { listBots }), { net });
    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);
    const before = api.listBots.mock.calls.length;

    await act(async () =>
      channel.push(
        sseBlock(
          'bot.state',
          {
            items: [
              {
                ...ACTIVE,
                lastOrder: undefined,
                state: 'PAUSED',
                pauseReasons: ['PERSON'],
                updatedAt: '2026-10-28T11:59:00Z',
              },
            ],
            activeCount: 0,
          },
          'b2.l0.s0',
        ),
      ),
    );

    await waitFor(() =>
      expect(screen.getByTestId(`dashboard-bot-state-${BOT_A}`)).toHaveTextContent('Pausado'),
    );
    expect(screen.getByTestId(`dashboard-bot-last-order-${BOT_A}`)).toHaveTextContent('há 4 min');
    expect(screen.getByTestId('dashboard-updated-at')).toHaveTextContent('Atualizado às 09:00');
    await waitFor(() => expect(api.listBots.mock.calls.length).toBeGreaterThan(before));
    expect(net.requests[0]?.headers.Authorization).toBe('Bearer access-token-value');
  });

  it('trade.recorded reads the list of the bots again, for the new last order', async () => {
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    const { api } = renderDashboard(botsApi([ACTIVE]), { net });
    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);
    const before = api.listBots.mock.calls.length;

    await act(async () =>
      channel.push(sseBlock('trade.recorded', { items: [tradeNotice({ botId: BOT_A })] })),
    );

    await waitFor(() => expect(api.listBots.mock.calls.length).toBeGreaterThan(before));
    expect(api.listBotTrades).not.toHaveBeenCalled();
  });

  it('a late or failed source is named with its last update; all up to date shows no notice', async () => {
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    renderDashboard(botsApi([]), { net });

    await act(async () =>
      channel.push(
        sseBlock('data.status', {
          items: [
            sourceStatus({
              source: { sourceId: 'b', name: 'B', simulated: true },
              lastUpdatedAt: '2026-10-28T11:54:00Z',
            }),
            sourceStatus({
              source: { sourceId: 'c', name: 'C', simulated: true },
              status: 'FAILED',
              lastUpdatedAt: '2026-10-28T11:00:00Z',
            }),
          ],
        }),
      ),
    );
    const notices = await screen.findByTestId('dashboard-source-notices');
    expect(notices).toHaveTextContent('Fonte B sem atualização desde 08:54');
    expect(notices).toHaveTextContent('Fonte C com falha; última atualização às 08:00');

    await act(async () => channel.push(sseBlock('data.status', { items: [sourceStatus()] })));
    // Manual validation of the founder: no "Dados: OK HH:MM" line; the band shows only what needs attention.
    await waitFor(() => expect(screen.queryByTestId('dashboard-source-notices')).toBeNull());
    expect(screen.queryByTestId('dashboard-sources-ok')).toBeNull();
    expect(screen.getByTestId('dashboard-data-notices')).not.toHaveTextContent('Dados: OK');
  });

  it('without data.status in 5 s, the sources come from the scanner list', async () => {
    jest.useFakeTimers({ now: NOW });
    const { api } = renderDashboard(
      botsApi([], {
        listTokens: jest.fn(async () => ({
          items: [],
          nextCursor: null,
          total: 0,
          sources: [sourceStatus({ status: 'DEGRADED' })],
          excludedByUnknown: 0,
          pendingNewTokens: 0,
          dataSource: { kind: 'SIMULATED' as const },
        })),
      }),
    );

    await act(async () => {
      await jest.advanceTimersByTimeAsync(4_999);
    });
    expect(api.listTokens).toHaveBeenCalledTimes(1);
    expect(api.listTokens).toHaveBeenCalledWith({ cursor: null, limit: 4 });
    expect(screen.queryByTestId('dashboard-source-notices')).toBeNull();
    await act(async () => {
      await jest.advanceTimersByTimeAsync(1);
    });

    expect(api.listTokens).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('dashboard-source-notices')).toHaveTextContent(
      'Fonte A sem atualização',
    );
  });

  it('a source turns late by age within 30 s, without a new call', async () => {
    jest.useFakeTimers({ now: NOW });
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    renderDashboard(botsApi([]), { net, now: () => new Date(Date.now()) });
    await act(async () =>
      channel.push(
        sseBlock('data.status', {
          items: [sourceStatus({ lastUpdatedAt: '2026-10-28T11:56:00Z' })],
        }),
      ),
    );
    expect(screen.queryByTestId('dashboard-source-notices')).toBeNull();

    await act(async () => {
      await jest.advanceTimersByTimeAsync(90_000);
    });

    expect(screen.getByTestId('dashboard-source-notices')).toHaveTextContent(
      'Fonte A sem atualização desde 08:56',
    );
  });

  it('a dropped channel shows the outdated notice and "Tentar de novo" reopens it and reads the cards', async () => {
    const first = fakeChannel();
    const net = fakeFetch();
    net.respond(first.response, fakeChannel().response);
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    const { api } = renderDashboard(botsApi([]), { net });
    await screen.findByTestId('dashboard-balance-paper-value');

    await act(async () => first.end());
    const notice = await screen.findByTestId('dashboard-stale-notice');
    expect(notice).toHaveTextContent(
      'Os valores podem estar desatualizados; última atualização às 09:00',
    );
    const pnlCalls = api.getPnlByMode.mock.calls.length;
    const equityCalls = api.getPaperEquity.mock.calls.length;
    await userEvent.click(within(notice).getByTestId('dashboard-stale-retry-button'));

    await waitFor(() => expect(screen.queryByTestId('dashboard-stale-notice')).toBeNull());
    expect(net.requests).toHaveLength(2);
    await waitFor(() => expect(api.getPnlByMode.mock.calls.length).toBeGreaterThan(pnlCalls));
    expect(api.getPaperEquity.mock.calls.length).toBeGreaterThan(equityCalls);
  });

  it('announces only changes, joined within 2 s, and never the heartbeat', async () => {
    jest.useFakeTimers({ now: NOW });
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    renderDashboard(botsApi([ACTIVE]), { net });
    await act(async () => {
      await jest.advanceTimersByTimeAsync(10);
    });
    const region = screen.getByTestId('app-notices-region');

    await act(async () => channel.push(sseBlock('heartbeat', { at: NOW.toISOString() })));
    await act(async () => {
      await jest.advanceTimersByTimeAsync(3_000);
    });
    expect(region).toHaveTextContent('');

    await act(async () => {
      channel.push(
        sseBlock('bot.state', {
          items: [
            {
              ...ACTIVE,
              state: 'PAUSED',
              pauseReasons: ['SYSTEM'],
              updatedAt: '2026-10-28T11:59:00Z',
            },
          ],
          activeCount: 0,
        }),
      );
      channel.push(sseBlock('trade.recorded', { items: [tradeNotice()] }));
    });
    await act(async () => {
      await jest.advanceTimersByTimeAsync(1_000);
    });
    expect(region).toHaveTextContent('');
    await act(async () => {
      await jest.advanceTimersByTimeAsync(1_000);
    });

    expect(region).toHaveTextContent('Bot Alfa: Pausado (pausado pelo sistema)');
    expect(region).toHaveTextContent('Nova operação simulada do bot Alfa: Venda');
    expect(document.activeElement).toBe(
      screen.getByRole('heading', { level: 2, name: 'Simulado · PAPER' }),
    );
  });

  it('at 00:00 UTC nothing is read again: the balances and the P&L of the bots follow events only', async () => {
    jest.useFakeTimers({ now: new Date('2026-10-28T23:59:00Z') });
    const { api } = renderDashboard(botsApi([]), { now: () => new Date(Date.now()) });
    await act(async () => {
      await jest.advanceTimersByTimeAsync(10);
    });
    const calls = api.getPnlByMode.mock.calls.length;
    const equity = api.getPaperEquity.mock.calls.length;

    await act(async () => {
      await jest.advanceTimersByTimeAsync(60_000);
    });

    expect(api.getPnlByMode).toHaveBeenCalledTimes(calls);
    expect(api.getPaperEquity).toHaveBeenCalledTimes(equity);
    expect(api.getPnl).not.toHaveBeenCalled();
  });

  it('a failed renewal of the channel sends the person to the entry with the return to the dashboard', async () => {
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    const api = botsApi([]);
    renderDashboard(api, { net });
    await screen.findByTestId('dashboard-balance-paper-value');

    await act(async () =>
      channel.push(sseBlock('auth.expired', { expiredAt: '2026-10-28T12:00:00Z' })),
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/entrar?origem=%2F&expirada=1'));
    expect(api.refreshSession).toHaveBeenCalledTimes(1);
    expect(net.requests).toHaveLength(1);
  });
});

/** 261213-canvas-fidelity U2 (BR5.1 to BR5.8) and 261216-web-canvas-fidelity U2 (board Main): the dashboard of the canvas. */
describe('S2 dashboard of the canvas', () => {
  const sim = { sourceId: 'sim-a', name: 'Fonte simulada A', simulated: true };
  const priceKnown = (value: string) => ({
    status: 'KNOWN' as const,
    value,
    source: sim,
    observedAt: '2026-10-28T11:59:00Z',
    stale: false,
  });
  const scannerRow = (mint: string, symbol: string, overrides: Record<string, unknown> = {}) => ({
    chain: 'solana',
    mint,
    symbol,
    name: symbol,
    price: priceKnown('0.004812'),
    change24h: {
      status: 'KNOWN',
      ratio: '0.12400000',
      referenceObservedAt: '2026-10-27T12:00:00Z',
    },
    ...overrides,
  });
  const scannerPage = (items: unknown[]) => ({
    items,
    nextCursor: null,
    total: items.length,
    sources: [sourceStatus({ source: sim })],
    excludedByUnknown: 0,
    pendingNewTokens: 0,
    dataSource: { kind: 'SIMULATED' as const },
  });

  it('the card "Do scanner" reads limit=4 once, as a list in the order of the answer, with "desconhecido" and "sem dado"', async () => {
    const listTokens = jest.fn(async () =>
      scannerPage([
        scannerRow('MintOne', 'ONE'),
        scannerRow('MintTwo', 'TWO', {
          price: { status: 'UNKNOWN', reason: 'NOT_PROVIDED' },
          change24h: { status: 'UNKNOWN', reason: 'NO_CURRENT_PRICE' },
        }),
      ]),
    );
    const { api } = renderDashboard(botsApi([], { listTokens } as Partial<GuestApi>));

    const card = await screen.findByTestId('dashboard-scanner-card');
    expect(within(card).getByRole('heading', { level: 2, name: text.scanner.title })).toBeVisible();
    expect(await within(card).findByTestId('dashboard-scanner-row-MintOne')).toHaveTextContent(
      'ONE',
    );
    const items = within(card).getAllByRole('listitem');
    expect(items.map((item) => item.getAttribute('data-testid'))).toEqual([
      'dashboard-scanner-row-MintOne',
      'dashboard-scanner-row-MintTwo',
    ]);
    expect(within(card).queryByRole('columnheader')).toBeNull();
    expect(within(card).getByTestId('dashboard-scanner-price-MintOne')).toHaveTextContent(
      'US$ 0,004812',
    );
    expect(within(card).getByTestId('dashboard-scanner-change-MintOne')).toHaveTextContent(
      '▲ 12,4%',
    );
    expect(within(card).getByTestId('dashboard-scanner-source-MintOne')).toHaveTextContent(
      'Fonte simulada A',
    );
    expect(within(card).getByTestId('dashboard-scanner-price-MintTwo')).toHaveAttribute(
      'data-status',
      'UNKNOWN',
    );
    expect(within(card).getByTestId('dashboard-scanner-price-MintTwo')).toHaveTextContent(
      'desconhecido',
    );
    expect(within(card).getByTestId('dashboard-scanner-change-MintTwo')).toHaveTextContent(
      'sem dado',
    );
    expect(items[0]?.querySelector('[data-slot="token-avatar"]')).toHaveTextContent('ON');
    expect(within(card).queryAllByRole('link')).toHaveLength(0);
    expect(api.listTokens).toHaveBeenCalledTimes(1);
    expect(api.listTokens).toHaveBeenCalledWith({ cursor: null, limit: 4 });
    expect(api.getScannerTrends).not.toHaveBeenCalled();
    expect(card.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('a 429 of the card shows its error with "Tentar de novo" and the rest of the dashboard goes on', async () => {
    const listTokens = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED', undefined, 'c', [], [], 30))
      .mockResolvedValue(scannerPage([]));
    renderDashboard(botsApi([ACTIVE], { listTokens } as Partial<GuestApi>));

    const card = await screen.findByTestId('dashboard-scanner-card');
    expect(await within(card).findByTestId('dashboard-card-error-scanner')).toBeInTheDocument();
    expect(await screen.findByTestId(`dashboard-bot-row-${BOT_A}`)).toBeInTheDocument();
    expect(screen.getByTestId('dashboard-balance-cards')).toBeInTheDocument();

    await userEvent.click(within(card).getByTestId('dashboard-card-retry-scanner'));
    expect(await within(card).findByTestId('dashboard-scanner-empty')).toHaveTextContent(
      text.scanner.empty,
    );
    expect(listTokens).toHaveBeenCalledTimes(2);
  });

  it('shows no notice of the simulated source, the chart at the whole width with "Do scanner" below, without any style attribute', async () => {
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    const listTokens = jest.fn(async () => scannerPage([scannerRow('MintOne', 'ONE')]));
    renderDashboard(botsApi([ACTIVE], { listTokens } as Partial<GuestApi>), { net });
    await screen.findByTestId(`dashboard-bot-row-${BOT_A}`);
    await act(async () => channel.push(sseBlock('data.status', { items: [sourceStatus()] })));

    // Manual validation of the founder: the simulated source has no notice on the dashboard.
    const notices = screen.getByTestId('dashboard-data-notices');
    expect(screen.queryByTestId('dashboard-simulated-notice')).toBeNull();
    expect(notices).not.toHaveTextContent('Fonte simulada ativa.');
    const balances = screen.getByTestId('dashboard-balance-cards');
    const row = screen.getByTestId('dashboard-main-row');
    expect(row).toContainElement(screen.getByTestId('dashboard-pnl-chart'));
    expect(row).toContainElement(screen.getByTestId('dashboard-scanner-card'));
    expect(
      screen
        .getByTestId('dashboard-pnl-chart')
        .compareDocumentPosition(screen.getByTestId('dashboard-scanner-card')) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(
      notices.compareDocumentPosition(balances) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(balances.compareDocumentPosition(row) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(
      row.compareDocumentPosition(screen.getByTestId('dashboard-bots-card')) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(screen.getByRole('main')).toHaveClass('max-w-content', 'mx-0');
    expect(document.querySelector('main [style]')).toBeNull();
  });
});

// Keep the shared fixtures referenced (the blocks of the P&L the double answers by default).
void PAPER_BLOCK;
void REAL_BLOCK;
