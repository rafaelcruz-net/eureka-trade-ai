import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotList } from '@/features/bots/BotList';
import { summary } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';
import { BY_MODE, PAPER_BOT_ID, REAL_BOT_ID } from '@/features/pnl/fixtures';

/**
 * 261206-frontend-redesign U2 (W4; BR2.1, BR2.11, BR2.13, BR2.17; AC2.1.1, AC2.1.4): the bot list is a Table inside
 * its TableScroll: `bots-list` on the table, one `tr` per bot with `bots-row-<id>` and the cells name, mode, state, P&L
 * and actions with every data-testid of today; the filter radios stay native; loading, error and empty as today.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({}),
}));

const table = botMessages.listTable;

function bots() {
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
    ],
    nextCursor: null,
    activeCount: 1,
    activeLimit: 3,
    matchingCount: 2,
    totalCount: 2,
  };
}

function renderList(overrides: Partial<GuestApi> = {}) {
  tokenStore.set('access-token-value');
  render(
    <Providers
      api={fakeApi({
        listBots: jest.fn(async () => bots()),
        getPnlByMode: jest.fn(async () => BY_MODE),
        ...overrides,
      })}
    >
      <BotList timeZone="America/Sao_Paulo" />
    </Providers>,
  );
}

beforeEach(() => {
  tokenStore.clear();
});

describe('the bot list as a table (W4)', () => {
  it('puts bots-list on a table inside the named, keyboard-reachable TableScroll region', async () => {
    renderList();

    const list = await screen.findByTestId('bots-list');
    expect(list.tagName).toBe('TABLE');
    const region = screen.getByRole('region', { name: table.region });
    expect(region).toContainElement(list);
    expect(region).toHaveAttribute('tabindex', '0');
  });

  // 261213-canvas-fidelity U3 (BR1.3, BR1.4): "Seleção" enters between Estado and P&L.
  it('has one column header per cell: name, mode, state, selection, P&L and actions', async () => {
    renderList();

    const list = await screen.findByTestId('bots-list');
    expect(
      within(list)
        .getAllByRole('columnheader')
        .map((cell) => cell.textContent),
    ).toEqual([table.name, 'Modo', table.state, 'Seleção', 'P&L', table.actions]);
  });

  it('each bot is a row of the tbody with bots-row-<id> and its six cells', async () => {
    renderList();

    const row = await screen.findByTestId(`bots-row-${REAL_BOT_ID}`);
    expect(row.tagName).toBe('TR');
    expect(row.parentElement?.tagName).toBe('TBODY');
    const cells = within(row).getAllByRole('cell');
    expect(cells).toHaveLength(6);
    expect(cells[0]).toHaveTextContent('Real B');
    expect(
      within(cells[1] as HTMLElement).getByTestId(`bots-mode-badge-${REAL_BOT_ID}`),
    ).toHaveTextContent('REAL');
    expect(
      within(cells[2] as HTMLElement).getByTestId(`bots-state-${REAL_BOT_ID}`),
    ).toBeInTheDocument();
    expect(
      within(cells[2] as HTMLElement).getByTestId(`bots-reasons-${REAL_BOT_ID}`),
    ).toBeInTheDocument();
    expect(
      within(cells[5] as HTMLElement).getByTestId(`bots-open-${REAL_BOT_ID}`),
    ).toBeInTheDocument();
    // 261216-web-canvas-fidelity U3 (BR3.10; Q1): the cell Ações has only "Abrir" (or "Retomar" on a draft).
    expect(within(cells[5] as HTMLElement).getAllByRole('link')).toHaveLength(1);
    expect(within(cells[5] as HTMLElement).queryByRole('button')).toBeNull();
  });

  // 261213-canvas-fidelity U3 (BR1.4, BR1.8): the cell "Seleção" reads the optional selectionKind of the item.
  it.each([
    ['DISCOVERY', 'Descoberta automática'],
    ['TOKENS', 'Escolher tokens'],
    ['CUSTOM_RULES', 'Meus filtros'],
  ] as const)('shows the label of the catalogue for the kind %s', async (kind, label) => {
    renderList({
      listBots: jest.fn(async () => ({
        ...bots(),
        items: bots().items.map((bot) => ({ ...bot, selectionKind: kind })),
      })),
    });

    const cell = await screen.findByTestId(`bots-selection-${PAPER_BOT_ID}`);
    expect(cell).toHaveTextContent(label);
    expect(cell.closest('td')).not.toBeNull();
  });

  it('shows "desconhecido" in the neutral badge without the field and with a value out of the list', async () => {
    renderList({
      listBots: jest.fn(async () => ({
        ...bots(),
        items: bots().items.map((bot) =>
          bot.botId === PAPER_BOT_ID ? { ...bot, selectionKind: 'OTHER' as never } : bot,
        ),
      })),
    });

    for (const id of [REAL_BOT_ID, PAPER_BOT_ID]) {
      const cell = await screen.findByTestId(`bots-selection-${id}`);
      expect(cell).toHaveTextContent('desconhecido');
      expect(cell).toHaveAttribute('data-status', 'UNKNOWN');
      expect(cell).not.toHaveTextContent('0');
    }
  });

  // 261216-web-canvas-fidelity U3 (BR3.10; Q1): Pausar, the quick Retomar and Excluir left the line; they live on the
  // screen of the bot (BotDetail.test.tsx keeps their cases).
  it('"Retomar" takes a draft to the wizard, "Abrir" any other bot to its screen, without the quick buttons', async () => {
    renderList({
      listBots: jest.fn(async () => ({
        ...bots(),
        items: [
          ...bots().items,
          summary({ botId: 'draft-9', name: 'Rascunho', state: 'DRAFT' }),
          summary({ botId: 'valid-9', name: 'Pronto', state: 'VALIDATED' }),
        ],
      })),
    });

    expect(await screen.findByTestId('bots-open-draft-9')).toHaveAttribute(
      'href',
      '/bots/new/draft-9',
    );
    expect(screen.getByTestId('bots-open-draft-9')).toHaveTextContent(botMessages.resumeDraft);
    expect(screen.getByTestId('bots-open-valid-9')).toHaveAttribute('href', '/bots/valid-9');
    expect(screen.getByTestId('bots-open-valid-9')).toHaveTextContent(botMessages.open);
    expect(screen.queryByTestId(`bots-resume-${REAL_BOT_ID}`)).toBeNull();
    expect(screen.queryByTestId(`bots-pause-${PAPER_BOT_ID}`)).toBeNull();
    expect(screen.queryByRole('button', { name: 'Excluir o bot Real B' })).toBeNull();
  });

  it('the card "Lista de bots" holds the region, and no element of the list carries a style attribute', async () => {
    renderList();

    const list = await screen.findByTestId('bots-list');
    const card = screen.getByRole('region', { name: table.card });
    expect(card).toContainElement(list);
    expect(document.querySelector('[style]')).toBeNull();
  });

  // 261216-web-canvas-fidelity U3 (BR3.10; WebBots): the value of the board, Mono 13 px at the end of the cell, with the
  // sign in the text (never the color alone).
  it('the P&L cell keeps data-sign with the sign in text, in Mono 13 px at the end of the cell', async () => {
    renderList();

    const pnl = await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`);
    expect(pnl.closest('td')).toHaveClass('text-right');
    expect(pnl).toHaveAttribute('data-sign', 'gain');
    expect(pnl).toHaveTextContent(/^\+US\$ 12,00$/);
    expect(pnl).toHaveClass('text-gain', 'font-mono', 'text-support');
  });

  it('the filter of the mode keeps three native radios', async () => {
    renderList();

    for (const option of ['ALL', 'PAPER', 'REAL']) {
      const radio = await screen.findByTestId(`bots-mode-filter-${option}`);
      expect(radio.tagName).toBe('INPUT');
      expect(radio).toHaveAttribute('type', 'radio');
    }
    expect(screen.getByTestId('bots-filter').tagName).toBe('SELECT');
  });

  it('an error of the list is an alert with "Tentar de novo" that reads the list again', async () => {
    const listBots = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(500, 'INTERNAL'))
      .mockResolvedValue(bots());
    renderList({ listBots });

    const error = await screen.findByTestId('bots-error');
    expect(error).toHaveAttribute('role', 'alert');
    await userEvent.click(within(error).getByTestId('bots-retry'));
    expect(await screen.findByTestId('bots-list')).toBeInTheDocument();
  });

  it('a person without bots sees the empty state with "Criar o primeiro bot" and no table', async () => {
    renderList({
      listBots: jest.fn(async () => ({ ...bots(), items: [], matchingCount: 0, totalCount: 0 })),
    });

    expect(await screen.findByTestId('bots-empty')).toHaveTextContent(botMessages.empty);
    expect(screen.getByTestId('bots-create-first')).toHaveAttribute('href', '/bots/new');
    expect(screen.queryByRole('table')).toBeNull();
  });

  // 261216-web-canvas-fidelity U3 (BR3.20): while it loads, the status sits in the card of the board.
  it('while it loads, the status of today sits in the card of the canvas', async () => {
    renderList({ listBots: jest.fn(() => new Promise<never>(() => undefined)) });

    const loading = await screen.findByTestId('bots-loading');
    expect(loading).toHaveAttribute('role', 'status');
    expect(loading.closest('[data-slot="canvas-card"]')).not.toBeNull();
  });
});
