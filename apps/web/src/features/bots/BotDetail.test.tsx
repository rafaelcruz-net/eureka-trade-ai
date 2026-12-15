import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi, PnlReport } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotDetail } from '@/features/bots/BotDetail';
import {
  BOT_ID,
  decision,
  detail,
  LIMITS,
  MINT,
  OTHER_MINT,
  summary,
} from '@/features/bots/fixtures';
import { resetDeletionState, takePendingUndo } from '@/features/bots/deletion-state';
import { botMessages } from '@/features/bots/messages';
import { LINES_PAGE_2, PAPER_BLOCK, REAL_BLOCK } from '@/features/pnl/fixtures';
import BotPage from '@/app/bots/[botId]/page';

const replace = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({ botId: '0b0e0000-0000-4000-8000-000000000001' }),
}));

const text = botMessages.detail;
const NOW = () => new Date('2026-10-28T15:00:00Z');

const ACTIVE = detail({
  state: 'ACTIVE',
  limits: LIMITS,
  limitsVersion: 2,
  virtualBalance: '1000.000000',
  activatedAt: '2026-10-28T10:00:00Z',
  tokenSelection: {
    tokens: [{ chain: 'solana', mint: MINT }],
    rules: [{ field: 'LIQUIDITY', operator: 'GTE', value: '10000' }],
  },
});

const WITH_POSITION: PnlReport = {
  from: '2026-10-28T10:00:00Z',
  to: '2026-10-28T15:01:00Z',
  realized: '0.000000',
  unrealized: { status: 'KNOWN', value: '5.000000' },
  fees: '0.100000',
  partial: false,
  empty: false,
  unrealizedAsOf: '2026-10-28T15:00:00Z',
  byToken: [
    {
      chain: 'solana',
      mint: MINT,
      realized: '0.000000',
      unrealized: { status: 'KNOWN', value: '5.000000' },
      fees: '0.100000',
      mark: {
        status: 'KNOWN',
        value: '1.2',
        source: { sourceId: 's', name: 'sim', simulated: true },
        observedAt: '2026-10-28T15:00:00Z',
      },
      noLiquidity: false,
    },
    {
      chain: 'solana',
      mint: OTHER_MINT,
      realized: '1.000000',
      unrealized: { status: 'KNOWN', value: '0.000000' },
      fees: '0.100000',
      mark: {
        status: 'KNOWN',
        value: '1.0',
        source: { sourceId: 's', name: 'sim', simulated: true },
        observedAt: '2026-10-28T15:00:00Z',
      },
      noLiquidity: false,
    },
  ],
} as PnlReport;

function renderBot(api: jest.Mocked<GuestApi>, timeZone = 'America/Sao_Paulo') {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <BotDetail timeZone={timeZone} now={NOW} />
    </Providers>,
  );
  return api;
}

beforeEach(() => {
  replace.mockReset();
  tokenStore.clear();
});

describe('S5 bot screen /bots/{botId}', () => {
  it('shows state, limits with version, day usage and the empty trades sentence with the rules in use', async () => {
    const api = renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE) }));

    expect(await screen.findByTestId('bot-state')).toHaveTextContent('Ativo');
    // 261121-paper-real-unico U3 (BR9.3): the badge of the mode replaces "MODO PAPER (simulado)" in the title.
    expect(screen.getByTestId('bot-title')).toHaveTextContent('SIMULADO');
    expect(screen.getByTestId('bot-title')).not.toHaveTextContent(botMessages.paperLabel);
    // 261213-canvas-fidelity U1 (BR2.1, BR2.7): the h1 is in the top bar, with the badge of the bot inside it.
    expect(screen.getByRole('banner')).toContainElement(screen.getByTestId('bot-title'));
    expect(screen.getByTestId('bot-title')).toContainElement(screen.getByTestId('bot-mode-badge'));
    expect(screen.getByText(text.limitsVersion(2))).toBeInTheDocument();
    expect(screen.getByTestId('bot-limit-maxOrderSize')).toHaveTextContent('100,000000 USDC');
    expect(await screen.findByTestId('bot-day-loss')).toHaveTextContent(
      'Perda do dia: 0,000000 de 50,000000 USDC',
    );
    expect(await screen.findByTestId('bot-no-trades')).toHaveTextContent(text.noTrades);
    expect(screen.getByTestId('bot-rules')).toHaveTextContent(
      'Liquidez (USDC) maior ou igual a 10.000',
    );
    expect(screen.getByTestId('bot-pause')).toBeInTheDocument();
    expect(screen.queryByTestId('bot-resume')).toBeNull();
    expect(api.getPnl).toHaveBeenCalledWith({
      from: '2026-10-28T10:00:00Z',
      to: '2026-10-28T15:01:00.000Z',
      botId: BOT_ID,
    });
  });

  // 261210-restyle-v2 U2 (BR1.1, BR1.2): after "Estado:", only the text of the state in the badge of its variant, with
  // bot-state; the header is a card of the theme and the reasons stay outside the badge.
  it('shows the state in the highlighted badge with bot-state, inside the bot-header card', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE) }));

    const state = await screen.findByTestId('bot-state');
    expect(state).toHaveAttribute('data-slot', 'badge');
    expect(state.textContent).toBe('Ativo');
    expect(state).toHaveClass('bg-badge-success-bg', 'text-base');
    const header = screen.getByTestId('bot-header');
    expect(header).toHaveAttribute('data-slot', 'card');
    expect(header).toContainElement(state);
    expect(header).toHaveTextContent(`${text.state}: Ativo`);
  });

  it('keeps the pause reasons outside the warning badge of a paused bot', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => ({ ...ACTIVE, state: 'PAUSED', pauseReasons: ['PERSON'] })),
      }),
    );

    const state = await screen.findByTestId('bot-state');
    expect(state.textContent).toBe('Pausado');
    expect(state).toHaveClass('bg-badge-warning-bg');
    expect(state).not.toContainElement(screen.getByTestId('bot-reasons'));
  });

  it('pauses and shows the confirmed state; a refused command keeps the last confirmed state and says so', async () => {
    const getBot = jest
      .fn()
      .mockResolvedValueOnce(ACTIVE)
      .mockResolvedValue({ ...ACTIVE, state: 'PAUSED', pauseReasons: ['PERSON'] });
    const api = fakeApi({
      getBot,
      runBotCommand: jest
        .fn()
        .mockResolvedValueOnce(summary({ state: 'PAUSED' }))
        .mockRejectedValueOnce(new ApiError(409, 'DAILY_LOSS_LIMIT_REACHED', '62.5')),
    });
    renderBot(api);

    await userEvent.click(await screen.findByTestId('bot-pause'));
    await waitFor(() => expect(screen.getByTestId('bot-state')).toHaveTextContent('Pausado'));
    expect(screen.getByTestId('bot-reasons')).toHaveTextContent('pausado por você');

    await userEvent.click(screen.getByTestId('bot-resume'));
    expect(await screen.findByTestId('bot-notice')).toHaveTextContent(text.resumeLoss('62,5'));
    expect(screen.getByTestId('bot-state')).toHaveTextContent('Pausado');
  });

  it('warns that positions stay open while paused and shows the system restart in the person time zone', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => ({
          ...ACTIVE,
          state: 'PAUSED',
          pauseReasons: ['DAILY_LOSS'],
          resumesAt: '2026-10-29T00:00:00Z',
        })),
        getPnl: jest.fn(async () => WITH_POSITION),
      }),
    );

    expect(await screen.findByTestId('bot-paused-positions')).toHaveTextContent(
      text.pausedPositions,
    );
    expect(screen.getByTestId('bot-restart')).toHaveTextContent(
      'volta a operar às 21:00, horário de Brasília',
    );
  });

  it('the stop dialog lists the open positions, keeps the focus inside, closes on Esc and returns the focus', async () => {
    const api = fakeApi({
      getBot: jest.fn(async () => ACTIVE),
      getPnl: jest.fn(async () => WITH_POSITION),
      runBotCommand: jest.fn(async () => summary({ state: 'STOPPED' })),
    });
    renderBot(api);

    const stop = await screen.findByTestId('bot-stop');
    await userEvent.click(stop);
    const dialog = screen.getByTestId('bot-stop-dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(within(dialog).getByTestId('bot-stop-positions')).toHaveTextContent('Test…1111');
    expect(within(dialog).queryByText('Test…2222')).toBeNull();
    expect(screen.getByTestId('bot-stop-cancel')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('bot-stop-confirm')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('bot-stop-cancel')).toHaveFocus();
    await userEvent.tab({ shift: true });
    expect(screen.getByTestId('bot-stop-confirm')).toHaveFocus();

    await userEvent.keyboard('{Escape}');
    expect(screen.queryByTestId('bot-stop-dialog')).toBeNull();
    expect(stop).toHaveFocus();
    expect(api.runBotCommand).not.toHaveBeenCalled();

    await userEvent.click(stop);
    await userEvent.click(screen.getByTestId('bot-stop-confirm'));
    expect(api.runBotCommand).toHaveBeenCalledWith(BOT_ID, 'stop');
  });

  it('edits the limits as a new version, refusing incoherent values before sending', async () => {
    const api = fakeApi({
      getBot: jest.fn(async () => ACTIVE),
      changeBotLimits: jest.fn(async () => summary({ limitsVersion: 3 })),
    });
    renderBot(api);

    await userEvent.click(await screen.findByTestId('bot-edit-limits'));
    expect(screen.getByTestId('bot-limits-dialog')).toHaveTextContent(
      botMessages.limitsDialog.intro,
    );
    const order = screen.getByTestId('bot-limits-form-maxOrderSize');
    await userEvent.clear(order);
    await userEvent.type(order, '300');
    await userEvent.click(screen.getByTestId('bot-limits-save'));
    expect(screen.getByTestId('bot-limits-form-maxOrderSize-error')).toHaveTextContent(
      botMessages.validation.orderAboveToken,
    );
    expect(api.changeBotLimits).not.toHaveBeenCalled();

    await userEvent.clear(order);
    await userEvent.type(order, '150');
    await userEvent.click(screen.getByTestId('bot-limits-save'));
    expect(api.changeBotLimits).toHaveBeenCalledWith(BOT_ID, { ...LIMITS, maxOrderSize: '150' });
    await waitFor(() => expect(screen.queryByTestId('bot-limits-dialog')).toBeNull());
  });

  it('a refused limit change keeps the dialog with the sentence; Cancelar closes without effect', async () => {
    const api = fakeApi({
      getBot: jest.fn(async () => ACTIVE),
      changeBotLimits: jest.fn(async () => {
        throw new ApiError(409, 'INVALID_TRANSITION');
      }),
    });
    renderBot(api);

    await userEvent.click(await screen.findByTestId('bot-edit-limits'));
    await userEvent.click(screen.getByTestId('bot-limits-save'));
    expect(await screen.findByTestId('bot-limits-notice')).toHaveTextContent(
      text.invalidTransition,
    );
    await userEvent.click(screen.getByTestId('bot-limits-cancel'));
    expect(screen.queryByTestId('bot-limits-dialog')).toBeNull();
  });

  it('rejections: a 404 of C21 is "Nenhuma recusa."', async () => {
    const listBotRejections = jest.fn().mockRejectedValueOnce(new ApiError(404, 'NOT_FOUND'));
    const api = fakeApi({ getBot: jest.fn(async () => ACTIVE), listBotRejections });

    renderBot(api);
    await userEvent.click(await screen.findByTestId('bot-rejections-open'));
    expect(await screen.findByTestId('bot-rejections-empty')).toHaveTextContent(text.noRejections);
  });

  it('a duplicate rejection is written as already evaluated, and a failure says so', async () => {
    const listBotRejections = jest.fn().mockResolvedValueOnce({
      items: [
        {
          decisionId: 'd-9',
          evaluatedAt: '2026-10-28T12:00:00Z',
          reasons: ['DUPLICATE'],
          details: [],
          limitsVersion: 1,
          mode: 'PAPER',
          pauseTriggers: [],
        },
      ],
      nextCursor: null,
      total: 1,
    });
    renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE), listBotRejections }));

    await userEvent.click(await screen.findByTestId('bot-rejections-open'));
    expect(await screen.findByTestId('bot-rejection-d-9')).toHaveTextContent(text.duplicate);
  });

  it('a rejection failure shows its own sentence', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => ACTIVE),
        listBotRejections: jest.fn(async () => {
          throw new ApiError(503, 'SERVICE_UNAVAILABLE');
        }),
      }),
    );

    await userEvent.click(await screen.findByTestId('bot-rejections-open'));
    expect(await screen.findByTestId('bot-rejections-error')).toHaveTextContent(
      text.rejectionsError,
    );
  });

  it('shows the stale-data notice with the last observation time, and the explained decisions with unknown', async () => {
    const stale = decision({
      decisionId: 'd-2',
      action: 'NO_TRADE',
      noTradeReason: 'STALE_DATA',
      inputs: [
        { status: 'KNOWN', value: '1', observedAt: '2026-10-28T11:50:00Z', stale: true },
        { status: 'UNKNOWN', reason: 'SOURCE_UNAVAILABLE' },
      ],
    });
    const listBotDecisions = jest
      .fn()
      .mockImplementation(
        async (_bot: string, request: { cursor?: string | null; limit?: number }) => {
          if (request.limit === 1) {
            return { items: [stale], nextCursor: 'x' };
          }
          return request.cursor
            ? { items: [decision({ decisionId: 'd-old' })], nextCursor: null }
            : { items: [stale, decision()], nextCursor: 'next' };
        },
      );
    renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE), listBotDecisions }));

    expect(await screen.findByTestId('bot-stale')).toHaveTextContent('28/10/2026, 08:50:00');
    const buy = await screen.findByTestId('bot-decision-d-1');
    expect(buy).toHaveTextContent('Comprar');
    expect(buy).toHaveTextContent('Variação de preço: 3,5 (2)');
    // 261213-canvas-fidelity U1 (BR3.3): the screen text of a missing input is "desconhecido".
    expect(buy).toHaveTextContent('volume: desconhecido');
    expect(screen.getByTestId('bot-factor-d-1-1')).toHaveTextContent(text.notSatisfied);
    expect(screen.getByTestId('bot-decision-d-2')).toHaveTextContent('Não operar');

    await userEvent.click(screen.getByTestId('bot-decisions-more'));
    expect(await screen.findByTestId('bot-decision-d-old')).toBeInTheDocument();
    expect(screen.queryByTestId('bot-decisions-more')).toBeNull();
  });

  it('a stale decision without observation time still warns; decisions failure has its sentence', async () => {
    const listBotDecisions = jest
      .fn()
      .mockImplementation(async (_bot: string, request: { limit?: number }) => {
        if (request.limit === 1) {
          return {
            items: [decision({ noTradeReason: 'STALE_DATA', action: 'NO_TRADE' })],
            nextCursor: null,
          };
        }
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      });
    renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE), listBotDecisions }));

    expect(await screen.findByTestId('bot-stale')).toHaveTextContent(text.staleUnknownTime);
    expect(await screen.findByTestId('bot-decisions-error')).toHaveTextContent(text.decisionsError);
  });

  it('with operations shows the trades table of U7; without day usage says when it appears', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => ACTIVE),
        listBotTrades: jest.fn(async () => {
          throw new ApiError(503, 'SERVICE_UNAVAILABLE');
        }),
        getDayUsage: jest.fn(async () => {
          throw new ApiError(404, 'NOT_FOUND');
        }),
      }),
    );

    expect(await screen.findByTestId('bot-trades')).toBeInTheDocument();
    expect(await screen.findByTestId('bot-day-usage-unavailable')).toHaveTextContent(
      text.dayUsageUnavailable,
    );
  });

  it('a validated bot links back to the wizard and offers no command here', async () => {
    renderBot(
      fakeApi({ getBot: jest.fn(async () => detail({ state: 'VALIDATED', draftStep: 3 })) }),
    );

    expect(await screen.findByTestId('bot-open-wizard')).toHaveAttribute(
      'href',
      `/bots/new/${BOT_ID}`,
    );
    expect(screen.queryByTestId('bot-start')).toBeNull();
    expect(screen.queryByTestId('bot-edit-limits')).toBeNull();
    expect(screen.queryByTestId('bot-day-usage')).toBeNull();
  });

  it('the page says the bot was not found on a 404 (another person bot is never shown)', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers
        api={fakeApi({
          getBot: jest.fn(async () => {
            throw new ApiError(404, 'NOT_FOUND');
          }),
        })}
      >
        <BotPage />
      </Providers>,
    );

    expect(await screen.findByTestId('bot-not-found')).toHaveTextContent(text.notFound);
  });

  it('a technical failure offers a retry that reloads the bot', async () => {
    const getBot = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(ACTIVE);
    renderBot(fakeApi({ getBot }));

    await userEvent.click(await screen.findByTestId('bot-retry'));
    expect(await screen.findByTestId('bot-state')).toHaveTextContent('Ativo');
  });

  it('a 401 hands over to the session expiry', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => {
          throw new ApiError(401, 'UNAUTHENTICATED');
        }),
      }),
    );

    await waitFor(() =>
      expect(replace).toHaveBeenCalledWith(`/entrar?origem=%2Fbots%2F${BOT_ID}&expirada=1`),
    );
  });
});

/** 261201-bot-delete-discovery U1, Step 23 (US1.2, US1.4; BR1.5, BR4.3): the selection on the bot screen. */
describe('S5 bot screen with the selection of the bot', () => {
  it('a bot in the discovery shows the default filter in use and the tokens of the last cycle', async () => {
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({ state: 'ACTIVE', limits: LIMITS, activatedAt: '2026-10-28T10:00:00Z' }),
        ),
        getBotLastCycle: jest.fn(async () => ({
          filterKind: 'DEFAULT' as const,
          filterVersion: 1,
          cycleAt: '2026-10-28T14:55:00Z',
          outcome: 'SELECTED' as const,
          tokens: [],
        })),
      }),
    );

    expect(await screen.findByTestId('bot-filter-default-version')).toHaveTextContent(
      'Filtro padrão (versão 1)',
    );
    expect(await screen.findByTestId('bot-last-cycle-empty')).toHaveTextContent(
      botMessages.discovery.emptyCycle,
    );
    expect(api.getDefaultFilter).toHaveBeenCalledTimes(1);
    // ACTIVE: the edit of the selection is disabled with the reason in text.
    expect(screen.getByTestId('bot-edit-selection')).toBeDisabled();
    expect(screen.getByTestId('bot-edit-selection-blocked')).toHaveTextContent(
      'Pause o bot para editar a seleção.',
    );
  });

  it('a paused bot edits its selection and reloads the screen', async () => {
    const getBot = jest
      .fn()
      .mockResolvedValueOnce(
        detail({ state: 'PAUSED', pauseReasons: ['PERSON'], limits: LIMITS, version: 4 }),
      )
      .mockResolvedValue(
        detail({
          state: 'PAUSED',
          pauseReasons: ['PERSON'],
          limits: LIMITS,
          version: 5,
          tokenSelection: { kind: 'TOKENS', tokens: [{ chain: 'solana', mint: MINT }], rules: [] },
        }),
      );
    const api = renderBot(
      fakeApi({
        getBot,
        changeBotSelection: jest.fn(async () => summary({ state: 'PAUSED' })),
      }),
    );

    await userEvent.click(await screen.findByTestId('bot-edit-selection'));
    await userEvent.click(screen.getByTestId('bot-selection-kind-TOKENS'));
    await userEvent.type(screen.getByTestId('bot-selection-mint'), MINT);
    await userEvent.click(screen.getByTestId('bot-selection-add-token'));
    await userEvent.click(screen.getByTestId('bot-selection-save'));

    await waitFor(() => expect(screen.queryByTestId('bot-selection-dialog')).toBeNull());
    expect(api.changeBotSelection).toHaveBeenCalledWith(
      BOT_ID,
      { kind: 'TOKENS', tokens: [{ chain: 'solana', mint: MINT }], rules: [] },
      4,
      expect.any(String),
    );
    expect(await screen.findByTestId('bot-filter-tokens')).toHaveTextContent('Test…1111');
  });
});

/** 261121-paper-real-unico U3, Step 21 (BR4.5, BR4.6, BR8.2, BR9.3; AC3.10.1, AC3.10.3, AC4.2.4). */
describe('S5 bot screen with the P&L of its mode', () => {
  const REAL_DETAIL = detail({
    botId: BOT_ID,
    name: 'Real B',
    market: 'REAL',
    mode: 'REAL',
    state: 'ACTIVE',
    activatedAt: '2026-10-28T10:00:00Z',
  });
  const realBlock = {
    ...REAL_BLOCK,
    bots: REAL_BLOCK.bots.map((bot) => ({ ...bot, botId: BOT_ID, name: 'Real B' })),
  };
  const paperBlock = {
    ...PAPER_BLOCK,
    bots: PAPER_BLOCK.bots.map((bot) => ({ ...bot, botId: BOT_ID, name: 'Meu bot' })),
  };

  it('a REAL bot: one getBot, one C4 with market REAL and one C5; its line, no disclaimer', async () => {
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () => REAL_DETAIL),
        getPnlByMode: jest.fn(async () => ({ period: { kind: 'ALL' as const }, real: realBlock })),
        listBotPnlLines: jest.fn(async () => LINES_PAGE_2),
      }),
    );

    expect(await screen.findByTestId('bot-pnl-total')).toHaveTextContent('+0,0312 SOL');
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Real B');
    expect(screen.getByTestId('bot-title')).toHaveTextContent('REAL');
    // 261213-canvas-fidelity U1 (BR2.7): the REAL badge of the bot sits inside the h1 of the top bar.
    expect(screen.getByTestId('bot-title')).toContainElement(screen.getByTestId('bot-mode-badge'));
    expect(screen.getByRole('banner')).toContainElement(screen.getByTestId('bot-title'));
    expect(screen.getByTestId('bot-mode-line')).toHaveTextContent(
      'Modo: Real · não pode ser trocado',
    );
    expect(screen.getByRole('heading', { level: 2, name: /P&L do bot/ })).toBeInTheDocument();
    expect(
      await screen.findByRole('heading', { level: 2, name: 'Linhas do P&L' }),
    ).toBeInTheDocument();
    expect(await screen.findByTestId('bot-lines-row-0')).toBeInTheDocument();
    expect(api.getBot).toHaveBeenCalledTimes(1);
    expect(api.getPnlByMode).toHaveBeenCalledTimes(1);
    expect(api.getPnlByMode).toHaveBeenCalledWith({ market: 'REAL' });
    expect(api.listBotPnlLines).toHaveBeenCalledTimes(1);
    expect(api.getPnl).not.toHaveBeenCalled();
    expect(screen.queryByTestId('bot-pnl-disclaimer')).toBeNull();
    expect(screen.queryByText('O resultado simulado não garante o resultado real.')).toBeNull();
  });

  it('a PAPER bot: one C4 with market PAPER, the disclaimer and no request to C5', async () => {
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () => ACTIVE),
        getPnlByMode: jest.fn(async () => ({
          period: { kind: 'ALL' as const },
          paper: paperBlock,
        })),
      }),
    );

    expect(await screen.findByTestId('bot-pnl-total')).toHaveTextContent('+US$ 12,00');
    expect(screen.getByTestId('bot-pnl-disclaimer')).toHaveTextContent(
      'O resultado simulado não garante o resultado real.',
    );
    expect(screen.getByTestId('bot-mode-line')).toHaveTextContent(
      'Modo: Simulado · não pode ser trocado',
    );
    expect(api.getPnlByMode).toHaveBeenCalledWith({ market: 'PAPER' });
    expect(api.listBotPnlLines).not.toHaveBeenCalled();
    expect(screen.queryByTestId('bot-lines')).toBeNull();
  });

  it('a bot without a line in C4 shows "—"', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => ACTIVE) }));

    expect(await screen.findByTestId('bot-pnl-none')).toHaveTextContent('—');
  });

  it('a 404 of C5 shows only "Bot não encontrado." with the way back, no name, mode, P&L nor code', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => REAL_DETAIL),
        getPnlByMode: jest.fn(async () => ({ period: { kind: 'ALL' as const }, real: realBlock })),
        listBotPnlLines: jest.fn(async () => {
          throw new ApiError(404, 'NOT_FOUND', undefined, 'corr-404');
        }),
      }),
    );

    const notFound = await screen.findByTestId('bot-not-found');
    expect(notFound).toHaveAttribute('role', 'alert');
    expect(notFound).toHaveTextContent('Bot não encontrado.');
    // 261201-bot-delete-discovery U2 (M11): the same screen for a deleted bot, with "Ver meus bots".
    expect(screen.getByTestId('bot-not-found-back')).toHaveTextContent('Ver meus bots');
    expect(screen.getByTestId('bot-not-found-back')).toHaveAttribute('href', '/bots');
    const main = screen.getByRole('main');
    expect(main).not.toHaveTextContent('Real B');
    expect(main).not.toHaveTextContent('SOL');
    expect(main).not.toHaveTextContent('corr-404');
    expect(main).not.toHaveTextContent(/Modo:/);
  });

  it('an unavailable block of C4 is an error of the P&L of the bot with its code', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => ACTIVE),
        getPnlByMode: jest.fn(async () => ({
          period: { kind: 'ALL' as const },
          paper: {
            status: 'UNAVAILABLE' as const,
            market: 'PAPER' as const,
            currency: 'USD' as const,
            code: 'SERVICE_UNAVAILABLE',
            correlationId: 'corr-11',
          },
        })),
      }),
    );

    expect(await screen.findByTestId('bot-pnl-code')).toHaveTextContent('corr-11');
  });
});

/**
 * 261201-bot-delete-discovery U2, Step 21 (M5, M7, M11; BR7.2, BR7.4; US2.1, US3.2): "Excluir" on the screen of the
 * bot hands the notice "Desfazer" to the list and goes there; a REFUSED bot offers "Parar o bot", which opens the
 * confirmation of the stop; a deleted bot opened by a link shows "Bot não encontrado".
 */
describe('S5 bot screen with the deletion', () => {
  beforeEach(() => resetDeletionState());

  it('a MARKED deletion goes to the list with the notice of the bot', async () => {
    const user = userEvent.setup();
    const stopped = detail({
      state: 'STOPPED',
      deletionKind: 'MARK',
      limits: LIMITS,
      limitsVersion: 2,
    });
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () => stopped),
        deleteBot: jest.fn(async () => ({
          outcome: 'MARKED' as const,
          undoDeadline: '2026-10-28T15:00:15Z',
        })),
      }),
    );

    await user.click(await screen.findByTestId('bot-delete'));
    await user.click(screen.getByTestId('bot-delete-confirm'));

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/bots'));
    expect(api.deleteBot).toHaveBeenCalledWith(stopped.botId, expect.any(String));
    expect(takePendingUndo()).toEqual({ botId: stopped.botId, name: stopped.name });
  });

  it('after a reload, "Ver encerramento" follows the open request the server sent with the bot (U4)', async () => {
    const user = userEvent.setup();
    const open = 'bbbbbbbb-0000-4000-8000-0000000000aa';
    // A first render of the screen is what a reload gives: only the read of the bot knows the request.
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({
            market: 'REAL',
            mode: 'REAL',
            state: 'STOPPED',
            deletionKind: 'MARK',
            openCloseRequestId: open,
          }),
        ),
        deleteBot: jest.fn(async () => {
          throw new ApiError(
            409,
            'BOT_DELETE_NOT_ALLOWED',
            'CLOSE_PENDING',
            'c-real',
            [],
            [],
            undefined,
            undefined,
            undefined,
            { state: 'STOPPED', openPositions: 0 },
          );
        }),
        getPositionCloseRequest: jest.fn(async () => ({
          requestId: open,
          status: 'OPEN' as const,
          positions: [
            {
              mint: MINT,
              status: 'CLOSING' as const,
              failureReason: null,
              plannedBaseUnits: '1000',
            },
          ],
          botVersion: null,
        })),
      }),
    );

    await user.click(await screen.findByTestId('bot-delete'));
    await user.click(screen.getByTestId('bot-delete-confirm'));
    await user.click(await screen.findByTestId('bot-delete-close-positions'));

    expect(await screen.findByTestId('real-close-status')).toHaveTextContent('em andamento');
    expect(api.getPositionCloseRequest).toHaveBeenCalledWith(BOT_ID, open);
    expect(api.previewPositionClose).not.toHaveBeenCalled();
  });

  it('an ACTIVE bot offers "Parar o bot", which opens the confirmation of the stop', async () => {
    const user = userEvent.setup();
    renderBot(
      fakeApi({ getBot: jest.fn(async () => ({ ...ACTIVE, deletionKind: 'REFUSED' as const })) }),
    );

    await user.click(await screen.findByTestId('bot-delete'));
    await user.click(screen.getByTestId('bot-delete-stop'));

    expect(screen.queryByTestId('bot-delete-dialog')).toBeNull();
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });

  it('a deleted bot opened by a link is "Bot não encontrado", with no data of the bot', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => {
          throw new ApiError(404, 'NOT_FOUND');
        }),
      }),
    );

    const notFound = await screen.findByTestId('bot-not-found');
    expect(notFound).toHaveTextContent('Bot não encontrado.');
    expect(notFound).toHaveTextContent('Ele pode ter sido excluído.');
    expect(screen.queryByTestId('bot-delete')).toBeNull();
  });
});

const PAUSED_WITH_TRADES = detail({
  state: 'PAUSED',
  pauseReasons: ['PERSON'],
  limits: LIMITS,
  limitsVersion: 1,
  virtualBalance: '1000.000000',
  activatedAt: '2026-10-28T10:00:00Z',
  tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] },
});

/**
 * 261213-canvas-fidelity U3 (BR4.2 to BR4.4, BR4.8; NFR13.2, NFR13.3; deviation 32; WebBot): the section "Estado do
 * bot" with the line of the selection and of the cycle, the summary cards and their reads.
 */
describe('S5 bot screen in the layout of the canvas', () => {
  it('writes the kind of the selection and the cycle of 5 minutes under the state', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => PAUSED_WITH_TRADES) }));

    expect(await screen.findByTestId('bot-selection-line')).toHaveTextContent(
      'Descoberta automática · ciclo a cada 5 min',
    );
    const header = screen.getByRole('region', { name: 'Estado do bot' });
    expect(header).toContainElement(screen.getByTestId('bot-selection-line'));
  });

  it('a draft without a stored selection writes only the kind', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    expect(await screen.findByTestId('bot-selection-line')).toHaveTextContent(
      /^Descoberta automática$/,
    );
  });

  it('keeps bot-mode-line, bot-notice and bot-paused-positions inside the section "Estado do bot"', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => PAUSED_WITH_TRADES),
        getPnl: jest.fn(async () => WITH_POSITION),
        runBotCommand: jest.fn(async () => {
          throw new ApiError(503, 'SERVICE_UNAVAILABLE');
        }),
      }),
    );

    const header = await screen.findByTestId('bot-header');
    expect(await within(header).findByTestId('bot-paused-positions')).toHaveTextContent(
      text.pausedPositions,
    );
    expect(within(header).getByTestId('bot-mode-line')).toHaveTextContent(
      'Modo: Simulado · não pode ser trocado',
    );
    await userEvent.click(within(header).getByTestId('bot-resume'));
    expect(await within(header).findByTestId('bot-notice')).toBeInTheDocument();
  });

  it('a PAPER bot has the four cards, with "Ordens PAPER" from the total of the orders', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () => PAUSED_WITH_TRADES),
        getPnl: jest.fn(async () => WITH_POSITION),
        listBotTrades: jest.fn(async () => ({
          items: [{} as never],
          nextCursor: 'next',
          total: 120,
        })),
      }),
    );

    expect(await screen.findByTestId('bot-card-orders')).toHaveTextContent('Ordens PAPER120');
    expect(screen.getByTestId('bot-card-balance')).toHaveTextContent('US$ 1.000,00');
    expect(await screen.findByTestId('bot-card-positions')).toHaveTextContent('Posições abertas1');
    expect(screen.getByTestId('bot-card-pnl')).toBeInTheDocument();
  });

  it('a failure of getPnl is the error of the card, never 0, and hides bot-paused-positions', async () => {
    const getPnl = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(WITH_POSITION);
    const api = renderBot(fakeApi({ getBot: jest.fn(async () => PAUSED_WITH_TRADES), getPnl }));

    const card = await screen.findByTestId('bot-card-positions');
    expect(await within(card).findByTestId('bot-card-positions-error')).toBeInTheDocument();
    expect(card).not.toHaveTextContent(/Posições abertas0/);
    expect(screen.queryByTestId('bot-paused-positions')).toBeNull();
    await userEvent.click(
      within(card).getByRole('button', { name: 'Tentar de novo: Posições abertas' }),
    );
    expect(await screen.findByTestId('bot-paused-positions')).toBeInTheDocument();
    expect(getPnl).toHaveBeenCalledTimes(2);
    expect(api.getBot).toHaveBeenCalledTimes(1);
    expect(api.listBotTrades).toHaveBeenCalledTimes(1);
  });

  it('reads the orders once on opening and once per command, always with limit 1', async () => {
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () => PAUSED_WITH_TRADES),
        runBotCommand: jest.fn(async () => summary({ state: 'ACTIVE' })),
      }),
    );

    await screen.findByTestId('bot-card-orders');
    await waitFor(() => expect(api.listBotTrades).toHaveBeenCalledTimes(1));
    await userEvent.click(screen.getByTestId('bot-resume'));
    await waitFor(() => expect(api.listBotTrades).toHaveBeenCalledTimes(2));
    expect(api.listBotTrades.mock.calls.every((call) => call[1]?.limit === 1)).toBe(true);
  });

  it('the "Tentar de novo" of the orders repeats only the read of the orders', async () => {
    const listBotTrades = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({ items: [], nextCursor: null, total: 0 });
    const api = renderBot(
      fakeApi({ getBot: jest.fn(async () => PAUSED_WITH_TRADES), listBotTrades }),
    );

    await userEvent.click(
      await screen.findByRole('button', { name: 'Tentar de novo: Ordens PAPER' }),
    );

    expect(await screen.findByTestId('bot-card-orders')).toHaveTextContent('Ordens PAPER0');
    // The reads with limit 1 are the card's; the table of the orders (shown on a failure, as before) reads its own page.
    expect(listBotTrades.mock.calls.filter((call) => call[1]?.limit === 1)).toHaveLength(2);
    expect(api.getPnl).toHaveBeenCalledTimes(1);
    expect(api.getPnlByMode).toHaveBeenCalledTimes(1);
  });

  it('a REAL bot has only the card "P&L" and never reads getPnl nor listBotTrades', async () => {
    const api = renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({
            market: 'REAL',
            mode: 'REAL',
            state: 'ACTIVE',
            activatedAt: '2026-10-28T10:00:00Z',
          }),
        ),
      }),
    );

    expect(await screen.findByTestId('bot-card-pnl')).toBeInTheDocument();
    expect(screen.queryByText('Posições abertas')).toBeNull();
    expect(screen.queryByTestId('bot-card-orders')).toBeNull();
    expect(api.getPnl).not.toHaveBeenCalled();
    expect(api.listBotTrades).not.toHaveBeenCalled();
  });
});

const parts = botMessages.detailParts;

/**
 * 261213-canvas-fidelity U3 (BR4.8; Q7): the cases of DetailShortcuts.test.tsx, which left with the bar of shortcuts.
 * Each one now checks, on the bot screen, what the bar guaranteed: every part has its h2 with the id bot-part-*, in
 * the order of the screen, reachable by the keyboard, and no nav of shortcuts exists.
 */
describe('BotDetail parts, after the shortcuts', () => {
  it('has no nav of shortcuts; each part is a region named by its h2 with the id bot-part-<part>', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    await screen.findByTestId('bot-header');
    expect(screen.queryByRole('navigation', { name: 'Partes do bot' })).toBeNull();
    expect(screen.queryByTestId('bot-shortcuts')).toBeNull();
    const activity = screen.getByRole('region', { name: parts.activity });
    expect(within(activity).getByRole('heading', { level: 2 })).toHaveAttribute(
      'id',
      'bot-part-activity',
    );
  });

  it('each h2 of a part keeps tabIndex -1, so a link to #bot-part-<part> still puts the focus on it', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    const heading = await screen.findByRole('heading', { level: 2, name: parts.activity });
    expect(heading).toHaveAttribute('tabindex', '-1');
    heading.focus();
    expect(heading).toHaveFocus();
  });

  it('nothing scrolls the page when the screen opens', async () => {
    const scrollIntoView = jest.fn();
    Element.prototype.scrollIntoView = scrollIntoView;
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    await screen.findByTestId('bot-header');
    expect(scrollIntoView).not.toHaveBeenCalled();
  });

  it('the ids of the parts are unique on the page', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => PAUSED_WITH_TRADES) }));

    await screen.findByTestId('bot-part-card-limits');
    const ids = Array.from(document.querySelectorAll('[id^="bot-part-"]')).map((node) => node.id);
    expect(new Set(ids).size).toBe(ids.length);
  });

  it('a draft without limits has no empty part card', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    await screen.findByTestId('bot-part-card-activity');
    expect(screen.queryByTestId('bot-part-card-limits')).toBeNull();
    expect(screen.queryByTestId('bot-part-card-summary')).toBeNull();
    expect(screen.queryByTestId('bot-part-card-filters')).toBeNull();
  });

  it('opens without matchMedia', async () => {
    const original = window.matchMedia;
    Object.defineProperty(window, 'matchMedia', { configurable: true, value: undefined });
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    expect(await screen.findByTestId('bot-header')).toBeInTheDocument();
    Object.defineProperty(window, 'matchMedia', { configurable: true, value: original });
  });

  it('no h2 of a part removes the global focus outline', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    await screen.findByTestId('bot-part-card-activity');
    for (const heading of screen.getAllByRole('heading', { level: 2 })) {
      expect(heading.className).not.toMatch(/outline-none/);
    }
  });

  it('a DRAFT without limits: the parts result and activity visible without a click, no limits', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => detail({ state: 'DRAFT' })) }));

    for (const name of [parts.result, parts.activity]) {
      expect(await screen.findByRole('heading', { level: 2, name })).toBeVisible();
    }
    expect(screen.queryByRole('heading', { level: 2, name: parts.limits })).toBeNull();
    expect(screen.getByRole('heading', { level: 2, name: 'Filtros em uso' })).toBeVisible();
    expect(screen.queryByRole('tablist')).toBeNull();
  });

  it('a VALIDATED bot with limits has the parts result, limits and activity', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({ state: 'VALIDATED', limits: LIMITS, limitsVersion: 1 }),
        ),
      }),
    );

    expect(await screen.findByTestId('bot-limits')).toBeInTheDocument();
    for (const name of [parts.result, parts.limits, parts.activity]) {
      expect(screen.getByRole('heading', { level: 2, name })).toBeInTheDocument();
    }
    expect(screen.queryByTestId('bot-day-usage')).toBeNull();
  });

  it('an active PAPER bot puts the use of the day in "Limites e uso" and the trades in "Atividade"', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({
            state: 'ACTIVE',
            limits: LIMITS,
            limitsVersion: 2,
            activatedAt: '2026-10-28T10:00:00Z',
          }),
        ),
      }),
    );

    const limits = await screen.findByTestId('bot-part-card-limits');
    expect(within(limits).getByTestId('bot-day-usage')).toBeInTheDocument();
    const activity = screen.getByTestId('bot-part-card-activity');
    expect(within(activity).getByTestId('bot-rejections')).toBeInTheDocument();
    expect(within(activity).getByTestId('bot-decisions')).toBeInTheDocument();
  });

  it('a REAL bot without limits: no "Limites e uso" and no PAPER-only block in "Atividade"', async () => {
    renderBot(
      fakeApi({
        getBot: jest.fn(async () =>
          detail({
            botId: BOT_ID,
            market: 'REAL',
            mode: 'REAL',
            state: 'ACTIVE',
            activatedAt: '2026-10-28T10:00:00Z',
          }),
        ),
      }),
    );

    const activity = await screen.findByTestId('bot-part-card-activity');
    expect(screen.queryByTestId('bot-part-card-limits')).toBeNull();
    expect(within(activity).queryByTestId('bot-rejections')).toBeNull();
    expect(within(activity).getByTestId('bot-decisions')).toBeInTheDocument();
  });

  it('the state section, the cards, the filters and the parts follow the order of the screen for the keyboard', async () => {
    renderBot(fakeApi({ getBot: jest.fn(async () => PAUSED_WITH_TRADES) }));

    await screen.findByTestId('bot-part-card-activity');
    const order = Array.from(
      document.querySelectorAll(
        '[data-testid="bot-header"], [data-testid="bot-summary-cards"], [data-testid="bot-filters-card"], [data-testid="bot-last-cycle"], [data-testid^="bot-part-card-"]',
      ),
    ).map((node) => node.getAttribute('data-testid'));
    expect(order).toEqual([
      'bot-header',
      'bot-summary-cards',
      'bot-filters-card',
      'bot-last-cycle',
      'bot-part-card-result',
      'bot-part-card-limits',
      'bot-part-card-activity',
    ]);
    // In the content of the screen, the first control the Tab reaches is inside the state section.
    const first = screen
      .getByRole('main')
      .querySelector<HTMLElement>('a[href], button:not([disabled]), input, select, [tabindex="0"]');
    expect(screen.getByTestId('bot-header')).toContainElement(first);
  });
});
