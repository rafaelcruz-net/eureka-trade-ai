import { act, fireEvent, render, screen, within } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import type { BotDetail, BotPosition, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { Providers } from '@/features/auth/test-support';
import { ExitBotDetail } from '@/features/bots/ExitBotDetail';
import { ExitBotList } from '@/features/bots/ExitBotList';
import { BOT_ID, detail, MINT, summary } from '@/features/bots/fixtures';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import { realApi } from '@/features/real/test-support';

/**
 * 261229-cadastro-usuario U5, Step 9, written right after the screens (F6; PD-4; NFR5.3, NFR5.6, NFR7.5; US3.2): the
 * bots of who can only leave, screens 11 and 19.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/bots',
  useParams: () => ({ botId: '0b0e0000-0000-4000-8000-000000000001' }),
}));

const unavailable = async (): Promise<never> => {
  throw new ApiError(503, 'POSITIONS_UNAVAILABLE');
};
const position = (overrides: Partial<BotPosition> = {}): BotPosition => ({
  mint: MINT,
  quantity: '1200.5',
  symbol: 'TST',
  ...overrides,
});

async function advance(ms: number) {
  await act(async () => void (await jest.advanceTimersByTimeAsync(ms)));
}

async function mount(screenUnderTest: React.ReactNode, overrides: Partial<GuestApi>) {
  const api = realApi({
    getAccountStanding: jest.fn(async () => ({
      state: 'REGISTRATION_PENDING' as const,
      refusalReason: null,
    })),
    ...overrides,
  });
  render(
    <Providers api={api} readStanding>
      <SaleToSignProvider>{screenUnderTest}</SaleToSignProvider>
    </Providers>,
  );
  await advance(0);
  await advance(0);
  return api;
}

function mountBot(
  bots: Partial<BotDetail>[],
  positions: BotPosition[] | (() => Promise<never>) = [],
  overrides: Partial<GuestApi> = {},
) {
  const left = [...bots];
  return mount(<ExitBotDetail />, {
    getBot: jest.fn(async () => detail(left.length > 1 ? left.shift() : left[0])),
    listBotPositions: jest.fn(async () =>
      typeof positions === 'function' ? positions() : { mode: 'REAL' as const, items: positions },
    ),
    listBotTrades: jest.fn(async () => ({ items: [], total: 12 })) as never,
    runBotCommand: jest.fn(async () => summary({ state: 'CLOSING_PENDING' })),
    ...overrides,
  });
}

beforeEach(() => {
  jest.useFakeTimers();
  tokenStore.set('token-1');
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('screen 11: the bots', () => {
  it('lists every bot, of every page, with its mode and state; a draft has no link', async () => {
    const other = '0b0e0000-0000-4000-8000-000000000002';
    const draft = '0b0e0000-0000-4000-8000-000000000003';
    const listBots = jest
      .fn()
      .mockResolvedValueOnce({
        items: [
          summary({ botId: BOT_ID, name: 'Bot A', state: 'ACTIVE', market: 'REAL' }),
          summary({ botId: draft, name: 'Rascunho', state: 'DRAFT' }),
        ],
        nextCursor: 'c2',
      })
      .mockResolvedValueOnce({
        items: [summary({ botId: other, name: 'Bot B', state: 'STOPPED', market: 'PAPER' })],
        nextCursor: null,
      });
    const api = await mount(<ExitBotList />, { listBots });

    expect(
      within(screen.getByRole('region', { name: 'Seus bots' }))
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['Bot', 'Modo', 'Estado']);
    expect(screen.getByTestId(`exit-bot-link-${BOT_ID}`)).toHaveAttribute(
      'href',
      `/bots/${BOT_ID}`,
    );
    expect(screen.getByTestId(`exit-bot-link-${other}`)).toBeInTheDocument();
    expect(screen.getByTestId(`exit-bot-row-${draft}`)).toHaveTextContent('Rascunho');
    expect(screen.queryByTestId(`exit-bot-link-${draft}`)).toBeNull();
    expect(screen.getByTestId(`exit-bot-mode-${BOT_ID}`)).toHaveTextContent('REAL');
    expect(api.getPnlByMode).not.toHaveBeenCalled();
  });

  it('a failure is not an empty list, and "Tentar de novo" reads again', async () => {
    const listBots = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({ items: [], nextCursor: null });
    await mount(<ExitBotList />, { listBots });

    expect(screen.getByTestId('exit-bots-error')).toBeInTheDocument();
    expect(screen.queryByTestId('exit-bots-empty')).toBeNull();

    fireEvent.click(screen.getByTestId('exit-bots-retry'));
    await advance(0);
    expect(screen.getByTestId('exit-bots-empty')).toHaveTextContent('Você não tem bots.');
  });
});

describe('screen 19: one bot', () => {
  it('a PAPER bot shows its orders, its positions and that there is no manual sale', async () => {
    await mountBot([{ state: 'ACTIVE' }], [position(), position({ mint: 'Mint2', symbol: null })]);

    expect(screen.getByTestId('exit-bot-hint')).toHaveTextContent(
      'Ordens: 12. No simulado não há venda manual de uma posição.',
    );
    const region = screen.getByRole('region', { name: 'Posições de Meu bot' });
    expect(
      within(region)
        .getAllByRole('row')
        .map((row) => row.textContent),
    ).toEqual(['TokenQuantidade', 'TST1.200,5', 'Mint21.200,5']);
    expect(screen.queryByTestId('exit-bot-close-positions')).toBeNull();
  });

  it('stops with the confirmation of today, then follows the end', async () => {
    const api = await mountBot(
      [
        { state: 'ACTIVE' },
        { state: 'CLOSING_PENDING' },
        { state: 'CLOSING_PENDING' },
        { state: 'STOPPED' },
      ],
      [position()],
    );

    fireEvent.click(screen.getByTestId('exit-bot-stop'));
    expect(screen.getByTestId('bot-stop-positions')).toHaveTextContent('Test…1111');
    expect(api.runBotCommand).not.toHaveBeenCalled();
    fireEvent.click(screen.getByTestId('bot-stop-confirm'));
    await advance(0);

    expect(api.runBotCommand).toHaveBeenCalledWith(BOT_ID, 'stop');
    expect(screen.getByTestId('exit-bot-following')).toHaveAttribute('role', 'status');
    expect(screen.queryByTestId('exit-bot-stop')).toBeNull();
    await advance(3_000);
    expect(screen.getByTestId('exit-bot-following')).toBeInTheDocument();
    await advance(3_000);
    expect(screen.getByTestId('exit-bot-state')).toHaveTextContent('Encerrado');
    expect(screen.queryByTestId('exit-bot-following')).toBeNull();

    const reads = api.getBot.mock.calls.length;
    await advance(60_000);
    expect(api.getBot).toHaveBeenCalledTimes(reads);
  });

  it('after 2 minutes it says so and offers "Atualizar"', async () => {
    const api = await mountBot([{ state: 'CLOSING_PENDING', market: 'REAL' }]);

    await advance(121_000);
    expect(screen.getByTestId('exit-bot-still-stopping')).toHaveTextContent(
      'O bot ainda está encerrando.',
    );
    const reads = api.getBot.mock.calls.length;
    expect(reads).toBeLessThanOrEqual(41);
    await advance(60_000);
    expect(api.getBot).toHaveBeenCalledTimes(reads);

    fireEvent.click(screen.getByTestId('exit-bot-refresh'));
    await advance(0);
    expect(api.getBot).toHaveBeenCalledTimes(reads + 1);
    expect(screen.getByTestId('exit-bot-following')).toBeInTheDocument();
  });

  it('with the positions unreadable it says so, never "no positions", and still stops', async () => {
    const api = await mountBot([{ state: 'PAUSED', market: 'REAL' }], unavailable);

    expect(screen.getByTestId('exit-bot-positions-error')).toBeInTheDocument();
    expect(screen.queryByTestId('exit-bot-no-positions')).toBeNull();
    fireEvent.click(screen.getByTestId('exit-bot-stop'));
    expect(screen.getByTestId('bot-stop-positions-unread')).toHaveTextContent(
      'Não foi possível ler as posições agora. Encerrar o bot continua possível.',
    );
    fireEvent.click(screen.getByTestId('bot-stop-confirm'));
    await advance(0);
    expect(api.runBotCommand).toHaveBeenCalledTimes(1);
  });

  it('with the positions still being read it does not speak of a failure, and still stops', async () => {
    await mountBot([{ state: 'ACTIVE' }], () => new Promise<never>(() => undefined));

    fireEvent.click(screen.getByTestId('exit-bot-stop'));
    expect(screen.getByTestId('bot-stop-positions-loading')).toHaveTextContent(
      'Lendo as posições…',
    );
    expect(screen.queryByTestId('bot-stop-positions-unread')).toBeNull();
    expect(screen.getByTestId('bot-stop-confirm')).toBeEnabled();
  });

  it('a refused stop keeps the bot and says why', async () => {
    await mountBot([{ state: 'ACTIVE' }], [], {
      runBotCommand: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });

    fireEvent.click(screen.getByTestId('exit-bot-stop'));
    fireEvent.click(screen.getByTestId('bot-stop-confirm'));
    await advance(0);

    expect(screen.getByTestId('exit-bot-notice')).toHaveAttribute('role', 'alert');
    expect(screen.getByTestId('exit-bot-stop')).toBeEnabled();
  });

  it('an active REAL bot must be stopped before its positions are sold', async () => {
    await mountBot([{ state: 'ACTIVE', market: 'REAL' }], [position()]);

    expect(screen.getByTestId('exit-bot-hint')).toHaveTextContent(
      'Para vender as posições, encerre o bot primeiro.',
    );
    expect(screen.queryByTestId('exit-bot-close-positions')).toBeNull();
  });

  it.each([
    ['it has a position', {}, [position()]],
    ['a request is in progress', { openCloseRequestId: BOT_ID }, []],
    ['the positions could not be read', {}, unavailable],
  ])('a stopped REAL bot sells what is left when %s', async (_name, bot, positions) => {
    await mountBot([{ state: 'STOPPED', market: 'REAL', ...bot }], positions);

    expect(screen.getByTestId('exit-bot-close-positions')).toHaveTextContent('Encerrar posições');
    expect(screen.queryByTestId('exit-bot-stop')).toBeNull();
  });

  it('a stopped REAL bot without positions has nothing to sell', async () => {
    await mountBot([{ state: 'STOPPED', market: 'REAL' }]);

    expect(screen.queryByTestId('exit-bot-close-positions')).toBeNull();
    expect(screen.getByTestId('exit-bot-hint')).toHaveTextContent('O bot está encerrado.');
  });

  it('the dialog of the sale ends without speaking of deleting the bot', async () => {
    await mountBot(
      [{ state: 'STOPPED', market: 'REAL', openCloseRequestId: BOT_ID }],
      [position()],
      {
        getPositionCloseRequest: jest.fn(async () => ({
          requestId: BOT_ID,
          status: 'COMPLETED' as const,
          positions: [],
        })) as never,
      },
    );

    fireEvent.click(screen.getByTestId('exit-bot-close-positions'));
    await advance(0);

    expect(screen.getByTestId('real-close-status')).toHaveTextContent(
      'Todas as posições foram vendidas. O SOL está na carteira do bot.',
    );
    expect(screen.getByTestId('real-close-dialog')).not.toHaveTextContent(/exclu/i);
    expect(screen.queryByTestId('real-close-delete')).toBeNull();
  });

  it('a bot of another account, or deleted, shows only the way back', async () => {
    await mount(<ExitBotDetail />, {
      getBot: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
    });

    expect(screen.getByTestId('bot-not-found-back')).toHaveAttribute('href', '/bots');
    expect(screen.queryByTestId('exit-bot')).toBeNull();
  });
});
