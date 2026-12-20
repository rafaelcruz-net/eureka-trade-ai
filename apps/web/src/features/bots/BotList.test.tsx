import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError, RequestCancelled } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { BotPage, GuestApi, PnlByMode } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotList } from '@/features/bots/BotList';
import { summary } from '@/features/bots/fixtures';
import { handOverUndo, resetDeletionState, takePendingUndo } from '@/features/bots/deletion-state';
import {
  BY_MODE,
  PAPER_BLOCK,
  PAPER_BOT_ID,
  REAL_BLOCK,
  REAL_BOT_ID,
} from '@/features/pnl/fixtures';

const replace = jest.fn();
let search = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => search,
  useParams: () => ({}),
}));

beforeEach(() => {
  replace.mockReset();
  search = new URLSearchParams();
});

const DRAFT_ID = 'b0700000-0000-4000-8000-0000000000d3';

function page() {
  return {
    items: [
      summary({
        botId: REAL_BOT_ID,
        name: 'Real B',
        market: 'REAL',
        mode: 'REAL',
        state: 'PAUSED',
        pauseReasons: ['PERSON'],
      }),
      summary({
        botId: PAPER_BOT_ID,
        name: 'Simulado A',
        market: 'PAPER',
        mode: 'PAPER',
        state: 'ACTIVE',
      }),
      summary({
        botId: DRAFT_ID,
        name: 'Rascunho',
        market: 'PAPER',
        mode: 'PAPER',
        state: 'DRAFT',
      }),
    ],
    nextCursor: null,
    activeCount: 1,
    activeLimit: 3,
    matchingCount: 3,
    totalCount: 3,
  };
}

function renderList(overrides: Partial<GuestApi> = {}) {
  tokenStore.set('access-token-value');
  const api = fakeApi({
    listBots: jest.fn(async () => page()),
    getPnlByMode: jest.fn(async () => BY_MODE),
    ...overrides,
  });
  render(
    <Providers api={api}>
      <BotList timeZone="America/Sao_Paulo" />
    </Providers>,
  );
  return api;
}

/**
 * 261121-paper-real-unico U1, Step 19 (US2.1, US2.2; BR4.2 to BR4.4, BR6.1, BR9.3; AC2.1.x, AC2.2.x): one list for both
 * modes, each line with its mode in text and its P&L in the currency of its mode, read from C4 without any arithmetic.
 */
describe('BotList with the mode', () => {
  it('shows PAPER and REAL bots together, each with its mode label in text', async () => {
    renderList();

    expect(await screen.findByTestId(`bots-mode-badge-${REAL_BOT_ID}`)).toHaveTextContent('REAL');
    expect(screen.getByTestId(`bots-mode-badge-${PAPER_BOT_ID}`)).toHaveTextContent('SIMULADO');
    // Manual validation of the founder (2026-12-20): the column "Modo" has no icon, only the text.
    expect(screen.getByTestId(`bots-mode-badge-${PAPER_BOT_ID}`).textContent).toBe('SIMULADO');
    expect(screen.getByTestId(`bots-mode-badge-${REAL_BOT_ID}`).textContent).toBe('REAL');
    expect(
      screen
        .getByTestId(`bots-mode-badge-${PAPER_BOT_ID}`)
        .querySelector('[aria-hidden="true"], svg'),
    ).toBeNull();
    // 261216-web-canvas-fidelity U3 (BR3.10; Q1, D3-1): the list keeps both modes, so the h1 is "Bots".
    expect(screen.getByTestId('bots-title')).toHaveTextContent(/^Bots/);
    expect(screen.getByTestId('bots-title')).not.toHaveTextContent('Bots PAPER');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  // 261213-canvas-fidelity U3 (BR1.4, BR1.9, NFR13.2): the column "Seleção" comes from the list item; no read per bot.
  it('reads the list once and never a bot on its own, even with three bots', async () => {
    const listBots = jest.fn(async () => page());
    const getBot = jest.fn();
    renderList({ listBots, getBot });

    await screen.findByTestId(`bots-row-${DRAFT_ID}`);
    expect(listBots).toHaveBeenCalledTimes(1);
    expect(getBot).not.toHaveBeenCalled();
  });

  // 261213-canvas-fidelity U3 (BR1.5): the intro of before is gone. Manual validation of the founder (2026-12-20;
  // adjusted): the disclaimer of the simulated mode left this screen too (the P&L screen keeps it).
  it('has no intro paragraph nor the disclaimer of the simulated mode', async () => {
    renderList();

    await screen.findByTestId('bots-list');
    expect(screen.queryByText(/operam só com saldo virtual/)).toBeNull();
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
    expect(screen.getByRole('main')).not.toHaveTextContent('não garante o resultado real');
  });

  it('lines up the filter by mode with the filter by state: the count of the filter is an item of its own', async () => {
    renderList();

    await screen.findByTestId('bots-list');
    const controls = screen.getByTestId('bots-controls');
    expect(controls).toHaveClass('items-end');
    expect(screen.getByTestId('bots-shown').parentElement).toBe(controls);
    expect(screen.getByTestId('bots-mode-filter')).not.toContainElement(
      screen.getByTestId('bots-shown'),
    );
  });

  // 261213-canvas-fidelity U3 (BR1.2): the controls in one row, "Criar bot" last. 261216-web-canvas-fidelity U3 (WebBots):
  // the filter by state first, as on the board, then the filter by mode (D3-1).
  it('puts the filters, the counter and "Criar bot" in one row of controls, in that order', async () => {
    renderList();

    await screen.findByTestId('bots-list');
    const controls = screen.getByTestId('bots-controls');
    const order = Array.from(
      controls.querySelectorAll(
        '[data-testid="bots-mode-filter"], [data-testid="bots-filter"], [data-testid="bots-counter"], [data-testid="bots-create"]',
      ),
    ).map((element) => element.getAttribute('data-testid'));
    expect(order).toEqual(['bots-filter', 'bots-mode-filter', 'bots-counter', 'bots-create']);
  });

  // 261213-canvas-fidelity U3 (BR1.6): a draft shows "—" and a P&L without price "desconhecido", never 0; no line
  // sums the modes.
  it('a draft shows "—", an unknown P&L "desconhecido", and no line sums the modes', async () => {
    const unknownPaper: PnlByMode = {
      ...BY_MODE,
      paper: {
        ...(BY_MODE.paper as Extract<PnlByMode['paper'], { status: 'AVAILABLE' }>),
        bots: (BY_MODE.paper as Extract<PnlByMode['paper'], { status: 'AVAILABLE' }>).bots.map(
          (line) =>
            line.botId === PAPER_BOT_ID
              ? { ...line, total: { status: 'UNKNOWN', reason: 'NO_PRICE' } as never }
              : line,
        ),
      },
    };
    renderList({ getPnlByMode: jest.fn(async () => unknownPaper) });

    expect(await screen.findByTestId(`bots-pnl-${DRAFT_ID}`)).toHaveTextContent('—');
    const unknown = await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`);
    expect(unknown).toHaveTextContent('desconhecido');
    expect(unknown).not.toHaveTextContent(/US\$ 0,00|^0$/);
    expect(screen.getByTestId(`bots-pnl-${REAL_BOT_ID}`)).not.toHaveTextContent('US$');
    expect(screen.getByTestId('bots-list')).not.toHaveTextContent(/total geral/i);
  });

  it('the P&L of each bot is in the currency of its mode: US$ for PAPER, SOL for REAL', async () => {
    renderList();

    expect(await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`)).toHaveTextContent('+US$ 12,00');
    expect(await screen.findByTestId(`bots-pnl-${REAL_BOT_ID}`)).toHaveTextContent('+0,0312 SOL');
    expect(screen.getByTestId(`bots-pnl-${PAPER_BOT_ID}`)).not.toHaveTextContent('SOL');
    expect(screen.getByTestId(`bots-pnl-${REAL_BOT_ID}`)).not.toHaveTextContent('US$');
  });

  // Manual validation of the founder (2026-12-20; adjusted): was "… and the disclaimer appears above a list with a
  // simulated bot"; the disclaimer left the screen.
  it('a draft shows a dash and no disclaimer appears above a list with a simulated bot', async () => {
    renderList();

    expect(await screen.findByTestId(`bots-pnl-${DRAFT_ID}`)).toHaveTextContent('—');
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
  });

  it('an unavailable REAL block leaves only the REAL lines "P&L indisponível agora"', async () => {
    renderList({
      getPnlByMode: jest.fn(async () => ({
        ...BY_MODE,
        real: {
          status: 'UNAVAILABLE' as const,
          market: 'REAL' as const,
          currency: 'SOL' as const,
          code: 'SERVICE_UNAVAILABLE',
          correlationId: 'corr-1',
        },
      })),
    });

    expect(await screen.findByTestId(`bots-pnl-${REAL_BOT_ID}`)).toHaveTextContent(
      'P&L indisponível agora',
    );
    expect(screen.getByTestId(`bots-pnl-${PAPER_BOT_ID}`)).toHaveTextContent('+US$ 12,00');
  });

  it('a failed P&L never blocks the list', async () => {
    renderList({
      getPnlByMode: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });

    expect(await screen.findByTestId(`bots-row-${PAPER_BOT_ID}`)).toBeInTheDocument();
    expect(await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`)).toHaveTextContent(
      'P&L indisponível agora',
    );
  });

  it('an unknown P&L says "desconhecido" with its reason, never zero', async () => {
    const real = BY_MODE.real;
    if (real === undefined || real.status !== 'AVAILABLE') {
      throw new Error('the fixture BY_MODE has an AVAILABLE REAL block');
    }
    renderList({
      getPnlByMode: jest.fn(async () => ({
        ...BY_MODE,
        real: {
          ...real,
          bots: real.bots.map((bot) => ({
            ...bot,
            totalLamports: { status: 'UNKNOWN' as const, reason: 'PRICE_UNKNOWN' as const },
          })),
        },
      })),
    });

    expect(await screen.findByTestId(`bots-pnl-${REAL_BOT_ID}`)).toHaveTextContent(
      'desconhecido (sem preço)',
    );
  });

  // 261210-restyle-v2 U2 (BR4.1, BR1.3, BR6.2): the unknown is the neutral badge with the same test id, data-status and
  // text, and it wraps a long reason at 360 px.
  it('shows an unknown P&L in the neutral badge with data-status UNKNOWN, wrapping', async () => {
    const real = BY_MODE.real;
    if (real === undefined || real.status !== 'AVAILABLE') {
      throw new Error('the fixture BY_MODE has an AVAILABLE REAL block');
    }
    renderList({
      getPnlByMode: jest.fn(async () => ({
        ...BY_MODE,
        real: {
          ...real,
          bots: real.bots.map((bot) => ({
            ...bot,
            totalLamports: { status: 'UNKNOWN' as const, reason: 'PRICE_UNKNOWN' as const },
          })),
        },
      })),
    });

    const pnl = await screen.findByTestId(`bots-pnl-${REAL_BOT_ID}`);
    expect(pnl).toHaveAttribute('data-slot', 'badge');
    expect(pnl).toHaveAttribute('data-status', 'UNKNOWN');
    expect(pnl).toHaveClass('bg-badge-neutral-bg', 'whitespace-normal', '[overflow-wrap:anywhere]');
    expect(pnl).not.toHaveClass('italic');
    expect(pnl.textContent).toBe('desconhecido (sem preço)');
  });

  // 261210-restyle-v2 U2 (BR1.1, BR1.2): the state of each row in its badge, with the test id and the text of today.
  it('shows the state of each row in the badge of its variant with bots-state-<id>', async () => {
    renderList();

    const real = await screen.findByTestId(`bots-state-${REAL_BOT_ID}`);
    expect(real).toHaveAttribute('data-slot', 'badge');
    expect(real.textContent).toBe('Pausado');
    expect(real).toHaveClass('bg-badge-warning-bg');
    const paper = screen.getByTestId(`bots-state-${PAPER_BOT_ID}`);
    expect(paper.textContent).toBe('Ativo');
    expect(paper).toHaveClass('bg-badge-success-bg');
  });

  // 261216-web-canvas-fidelity U3 (BR3.10; WebBots): the card of the canvas, 8 px 12 px around the region.
  it('keeps the table inside a card of the canvas', async () => {
    renderList();

    const region = await screen.findByTestId('bots-list-scroll');
    expect(region.parentElement).toHaveAttribute('data-slot', 'canvas-card');
    expect(region.parentElement).toHaveClass('px-3', 'py-2');
  });

  it('a list with only REAL bots shows no simulated disclaimer', async () => {
    renderList({
      listBots: jest.fn(async () => ({ ...page(), items: [page().items[0]!] })),
    });

    expect(await screen.findByTestId(`bots-row-${REAL_BOT_ID}`)).toBeInTheDocument();
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
  });
});

/** The answer of listBots for a market, as the server filters it (the screen never filters). */
function pageOf(market?: 'PAPER' | 'REAL'): BotPage {
  const all = page();
  const items = market ? all.items.filter((bot) => bot.market === market) : all.items;
  return { ...all, items, matchingCount: items.length, totalCount: all.items.length };
}

/** C4 as the server answers it: with a market, the key of the other block is absent. */
function byModeOf(market?: 'PAPER' | 'REAL'): PnlByMode {
  if (market === 'PAPER') {
    return { period: { kind: 'ALL' }, paper: PAPER_BLOCK };
  }
  if (market === 'REAL') {
    return { period: { kind: 'ALL' }, real: REAL_BLOCK };
  }
  return BY_MODE;
}

function filteredApi(overrides: Partial<GuestApi> = {}) {
  return renderList({
    listBots: jest.fn(async (request: { market?: 'PAPER' | 'REAL' } = {}) =>
      pageOf(request.market),
    ) as unknown as GuestApi['listBots'],
    getPnlByMode: jest.fn(async (request: { market?: 'PAPER' | 'REAL' } = {}) =>
      byModeOf(request.market),
    ) as unknown as GuestApi['getPnlByMode'],
    ...overrides,
  });
}

/**
 * 261121-paper-real-unico U3, Step 17 (BR1.1 to BR1.7, BR3.2, BR6.3; AC2.3.1 to AC2.3.5): the filter by mode, applied
 * by the server, in the address, with one listBots and at most one C4 per change.
 */
describe('BotList with the filter by mode', () => {
  it('starts on Todos with the focus on its radio and reads both without market', async () => {
    const api = filteredApi();

    expect(await screen.findByTestId('bots-mode-filter-ALL')).toHaveFocus();
    expect(api.listBots).toHaveBeenCalledWith(
      { state: undefined, market: undefined },
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
    expect(api.getPnlByMode).toHaveBeenCalledWith(
      { market: undefined },
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
  });

  it('a change makes one listBots and one C4 with the same market, and replaces the address', async () => {
    const api = filteredApi();
    await screen.findByTestId(`bots-row-${PAPER_BOT_ID}`);
    const lists = api.listBots.mock.calls.length;
    const pnls = api.getPnlByMode.mock.calls.length;

    await userEvent.click(screen.getByTestId('bots-mode-filter-REAL'));

    await screen.findByText('Mostrando 1 de 3 bots.');
    expect(api.listBots).toHaveBeenCalledTimes(lists + 1);
    expect(api.getPnlByMode).toHaveBeenCalledTimes(pnls + 1);
    expect(api.listBots).toHaveBeenLastCalledWith(
      { state: undefined, market: 'REAL' },
      expect.anything(),
    );
    expect(api.getPnlByMode).toHaveBeenLastCalledWith({ market: 'REAL' }, expect.anything());
    expect(replace).toHaveBeenCalledWith('/bots?mode=REAL');
    // No bot of another mode with the filter checked, no disclaimer with Real, the P&L from the REAL block only.
    expect(screen.queryByTestId(`bots-row-${PAPER_BOT_ID}`)).toBeNull();
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
    expect(screen.getByTestId(`bots-pnl-${REAL_BOT_ID}`)).toHaveTextContent('+0,0312 SOL');
    expect(screen.getByRole('main')).not.toHaveTextContent(/total geral/i);
  });

  it('Todos takes the mode out of the address', async () => {
    search = new URLSearchParams('mode=PAPER');
    filteredApi();
    await screen.findByText('Mostrando 2 de 3 bots.');

    await userEvent.click(screen.getByTestId('bots-mode-filter-ALL'));

    expect(replace).toHaveBeenLastCalledWith('/bots');
  });

  it('?mode=PAPER opens on Simulado with only PAPER bots, without the disclaimer', async () => {
    search = new URLSearchParams('mode=PAPER');
    const api = filteredApi();

    expect(await screen.findByTestId(`bots-row-${PAPER_BOT_ID}`)).toBeInTheDocument();
    expect(screen.getByTestId('bots-mode-filter-PAPER')).toBeChecked();
    expect(screen.queryByTestId(`bots-row-${REAL_BOT_ID}`)).toBeNull();
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
    expect(api.listBots).toHaveBeenCalledTimes(1);
  });

  it('an invalid ?mode is Todos, leaves the address and makes no request of its own', async () => {
    search = new URLSearchParams('mode=simulado');
    const api = filteredApi();

    expect(await screen.findByTestId(`bots-row-${REAL_BOT_ID}`)).toBeInTheDocument();
    expect(screen.getByTestId('bots-mode-filter-ALL')).toBeChecked();
    expect(replace).toHaveBeenCalledWith('/bots');
    expect(api.listBots).toHaveBeenCalledTimes(1);
    expect(api.listBots).toHaveBeenCalledWith(
      { state: undefined, market: undefined },
      expect.anything(),
    );
  });

  it('the two empty texts by filter differ, and "Ver todos os bots" goes back to Todos with the focus', async () => {
    const empty = (market?: 'PAPER' | 'REAL'): BotPage => ({
      ...page(),
      items: market ? [] : page().items,
      matchingCount: market ? 0 : 3,
      totalCount: 3,
    });
    search = new URLSearchParams('mode=REAL');
    filteredApi({
      listBots: jest.fn(async (request: { market?: 'PAPER' | 'REAL' } = {}) =>
        empty(request.market),
      ) as unknown as GuestApi['listBots'],
    });

    const real = await screen.findByTestId('bots-empty-mode');
    expect(real).toHaveTextContent('Você não tem bots reais.');
    await userEvent.click(screen.getByTestId('bots-mode-filter-PAPER'));
    await waitFor(() =>
      expect(screen.getByTestId('bots-empty-mode')).toHaveTextContent(
        'Você não tem bots simulados.',
      ),
    );
    expect(screen.queryByTestId('bots-empty')).toBeNull();

    await userEvent.click(screen.getByTestId('bots-show-all'));

    expect(await screen.findByTestId(`bots-row-${REAL_BOT_ID}`)).toBeInTheDocument();
    expect(screen.getByTestId('bots-mode-filter-ALL')).toBeChecked();
    expect(screen.getByTestId('bots-mode-filter-ALL')).toHaveFocus();
    expect(replace).toHaveBeenLastCalledWith('/bots');
  });

  it('a person without any bot sees "Você ainda não tem bots." and no filter', async () => {
    renderList({
      listBots: jest.fn(async () => ({
        ...page(),
        items: [],
        matchingCount: 0,
        totalCount: 0,
      })),
    });

    expect(await screen.findByTestId('bots-empty')).toHaveTextContent('Você ainda não tem bots.');
    expect(screen.queryByTestId('bots-mode-filter')).toBeNull();
    expect(screen.queryByTestId('bots-disclaimer')).toBeNull();
  });

  it('an older answer is discarded: only the answer of the last request reaches the screen', async () => {
    let releaseFirst: (value: BotPage) => void = () => undefined;
    const listBots = jest.fn((request: { market?: 'PAPER' | 'REAL' } = {}, options = {}) => {
      if (request.market === undefined && listBots.mock.calls.length === 1) {
        return new Promise<BotPage>((resolve, reject) => {
          releaseFirst = resolve;
          (options as { signal?: AbortSignal }).signal?.addEventListener('abort', () =>
            reject(new RequestCancelled()),
          );
        });
      }
      return Promise.resolve(pageOf(request.market));
    });
    filteredApi({ listBots: listBots as unknown as GuestApi['listBots'] });
    await waitFor(() => expect(listBots).toHaveBeenCalledTimes(1));
    // The filter is not mounted before the first answer; the address carries the change instead.
    releaseFirst(pageOf());
    await screen.findByTestId(`bots-row-${PAPER_BOT_ID}`);

    await userEvent.click(screen.getByTestId('bots-mode-filter-PAPER'));

    await screen.findByText('Mostrando 2 de 3 bots.');
    expect(screen.queryByTestId(`bots-row-${REAL_BOT_ID}`)).toBeNull();
  });

  it('"Tentar de novo" of a failed P&L reads only C4 again', async () => {
    const getPnlByMode = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(BY_MODE);
    const api = filteredApi({ getPnlByMode });
    await screen.findByTestId('bots-pnl-failed');
    const lists = api.listBots.mock.calls.length;

    await userEvent.click(screen.getByTestId('bots-pnl-retry'));

    expect(await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`)).toHaveTextContent('+US$ 12,00');
    expect(getPnlByMode).toHaveBeenCalledTimes(2);
    expect(api.listBots).toHaveBeenCalledTimes(lists);
  });

  it('keeps the order of the API in every filter and shows no total', async () => {
    filteredApi();

    await screen.findByTestId(`bots-row-${REAL_BOT_ID}`);
    const rows = screen.getAllByTestId(/^bots-row-/).map((row) => row.getAttribute('data-testid'));
    expect(rows).toEqual(page().items.map((bot) => `bots-row-${bot.botId}`));
    expect(screen.getByRole('main')).not.toHaveTextContent(/total/i);
  });
});

const OWN_QUANTITY_NOTICE =
  'Cada bot real vende só a quantidade que ele mesmo comprou. Posições herdadas ou de outros bots continuam na carteira e podem ser vendidas em Vender tudo e sacar.';

/** The answer of listBots with the flag of the U4 as the api reports it (C7); `undefined` is an api before the U4. */
function pageWithFlag(flag: boolean | undefined, items?: BotPage['items']): BotPage {
  const base = {
    ...page(),
    ...(items === undefined ? {} : { items, matchingCount: items.length }),
  };
  return flag === undefined ? base : { ...base, realOwnQuantitySell: flag };
}

function renderWithFlag(flag: boolean | undefined, items?: BotPage['items']) {
  return renderList({
    listBots: jest.fn(async () => pageWithFlag(flag, items)) as unknown as GuestApi['listBots'],
  });
}

/**
 * 261121-paper-real-unico U4, Etapa 20, T15 to T17 (written before the code of the screen; FR6.2, BR6.1 to BR6.3, D5,
 * AC6.2.1 to AC6.2.3): the notice of the own quantity shows when the api reports the flag on and the filter is "Todos"
 * or "Real", whatever the current page holds; never with the flag off or absent, nor with the filter "Simulado".
 */
describe('BotList with the notice of the own quantity', () => {
  it('T15: shows the exact notice with the flag on in "Todos"', async () => {
    renderWithFlag(true);

    const notice = await screen.findByRole('status', { name: OWN_QUANTITY_NOTICE });
    expect(notice).toHaveTextContent(OWN_QUANTITY_NOTICE);
    expect(notice).toHaveAttribute('data-testid', 'bots-own-quantity-notice');
  });

  it('T15: shows it in "Real" and when the current page has only simulated bots or none (D5)', async () => {
    search = new URLSearchParams('mode=REAL');
    renderWithFlag(true, []);
    expect(await screen.findByRole('status', { name: OWN_QUANTITY_NOTICE })).toBeInTheDocument();
  });

  it('T15: the page decides nothing: a page of simulated bots in "Todos" still shows it', async () => {
    renderWithFlag(
      true,
      page().items.filter((bot) => bot.market === 'PAPER'),
    );
    expect(await screen.findByRole('status', { name: OWN_QUANTITY_NOTICE })).toBeInTheDocument();
  });

  it('T16: never shows with the flag off, with the field absent (api before the U4) or in "Simulado"', async () => {
    renderWithFlag(false);
    await screen.findByTestId(`bots-row-${REAL_BOT_ID}`);
    expect(screen.queryByTestId('bots-own-quantity-notice')).toBeNull();
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('T16: the field absent is the list of today, without an error', async () => {
    renderWithFlag(undefined);
    await screen.findByTestId(`bots-row-${REAL_BOT_ID}`);
    expect(screen.queryByTestId('bots-own-quantity-notice')).toBeNull();
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('T16: the filter "Simulado" hides it even with the flag on', async () => {
    search = new URLSearchParams('mode=PAPER');
    renderWithFlag(true);
    await screen.findByTestId('bots-list');
    expect(screen.queryByTestId('bots-own-quantity-notice')).toBeNull();
  });

  it('T17: its accessible name is the exact text, plain text with no money word, outside the simulated notice', async () => {
    renderWithFlag(true);

    const notice = await screen.findByRole('status', { name: OWN_QUANTITY_NOTICE });
    expect(notice.textContent).toBe(OWN_QUANTITY_NOTICE);
    expect(notice.querySelector('svg, img')).toBeNull();
    expect(notice.textContent?.toLowerCase()).not.toMatch(/lucro|garant/);
    expect(notice.closest('[data-testid="bots-disclaimer"]')).toBeNull();
    expect(notice.closest('[data-testid="bots-list"]')).toBeNull();
  });
});

/**
 * 261201-bot-delete-discovery U2, Step 21 (M5, M7; BR7.1, BR7.2; US2.1, US2.4): "Excluir" in each line opens the dialog
 * of its kind; a MARKED deletion shows the notice "Desfazer" with the name, a new one replaces it, the undo brings the
 * bot back, and a deletion made on the screen of the bot shows its notice here once.
 */
describe('BotList with the deletion', () => {
  const stopped = summary({
    botId: PAPER_BOT_ID,
    name: 'Simulado A',
    market: 'PAPER',
    mode: 'PAPER',
    state: 'STOPPED',
    deletionKind: 'MARK',
  });
  const other = summary({
    botId: 'b0700000-0000-4000-8000-0000000000d4',
    name: 'Simulado B',
    market: 'PAPER',
    mode: 'PAPER',
    state: 'VALIDATED',
    deletionKind: 'MARK',
  });

  beforeEach(() => resetDeletionState());

  function listOf(items: BotPage['items']) {
    return jest.fn(async () => ({ ...page(), items })) as unknown as GuestApi['listBots'];
  }

  // 261216-web-canvas-fidelity U3 (BR3.10; Q1, Q12): the deletion left the line of the list (it is made on the screen
  // of the bot, BotDetail.test.tsx); the cases "Excluir opens the dialog", "a new deletion replaces the notice" and "a
  // draft really deleted has no notice" were deleted with it. "Desfazer" stays on the list.
  it('has no "Excluir" on the line, and "Desfazer" of a deletion made on the screen of the bot undoes it', async () => {
    const user = userEvent.setup();
    handOverUndo({ botId: PAPER_BOT_ID, name: 'Simulado A' });
    const listBots = listOf([other]);
    const api = renderList({ listBots, undoBotDeletion: jest.fn(async () => stopped) });

    await user.click(await screen.findByRole('button', { name: 'Desfazer' }));

    expect(await screen.findByText('“Simulado A” voltou para a sua lista.')).toBeInTheDocument();
    expect(api.undoBotDeletion).toHaveBeenCalledWith(PAPER_BOT_ID, expect.any(String));
    await waitFor(() => expect(listBots).toHaveBeenCalledTimes(2));
    expect(screen.queryByRole('button', { name: /^Excluir o bot/ })).toBeNull();
    expect(screen.getByTestId('bots-undo-toast')).toHaveAttribute('role', 'status');
  });

  it('a deletion made on the screen of the bot shows its notice on the list, once', async () => {
    handOverUndo({ botId: PAPER_BOT_ID, name: 'Simulado A' });
    renderList({ listBots: listOf([other]) });

    expect(await screen.findByTestId('bots-undo-toast')).toHaveTextContent(
      '“Simulado A” foi excluído.',
    );
    expect(takePendingUndo()).toBeNull();
  });
});
