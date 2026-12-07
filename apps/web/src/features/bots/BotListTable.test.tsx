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

  it('has one column header per cell: name, mode, state, P&L and actions', async () => {
    renderList();

    const list = await screen.findByTestId('bots-list');
    expect(
      within(list)
        .getAllByRole('columnheader')
        .map((cell) => cell.textContent),
    ).toEqual([table.name, 'Modo', table.state, 'P&L', table.actions]);
  });

  it('each bot is a row of the tbody with bots-row-<id> and its five cells', async () => {
    renderList();

    const row = await screen.findByTestId(`bots-row-${REAL_BOT_ID}`);
    expect(row.tagName).toBe('TR');
    expect(row.parentElement?.tagName).toBe('TBODY');
    const cells = within(row).getAllByRole('cell');
    expect(cells).toHaveLength(5);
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
      within(cells[4] as HTMLElement).getByTestId(`bots-open-${REAL_BOT_ID}`),
    ).toBeInTheDocument();
    expect(
      within(cells[4] as HTMLElement).getByTestId(`bots-delete-${REAL_BOT_ID}`),
    ).toBeInTheDocument();
  });

  it('the P&L cell keeps data-sign with the sign and the word in text', async () => {
    renderList();

    const pnl = await screen.findByTestId(`bots-pnl-${PAPER_BOT_ID}`);
    expect(pnl.closest('td')).not.toBeNull();
    expect(pnl).toHaveAttribute('data-sign', 'gain');
    expect(pnl).toHaveTextContent(/^\+US\$ 12,00 \(.+\)$/);
    expect(pnl).toHaveClass('text-gain');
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

  it('while it loads, the status of today sits next to a decorative Skeleton', async () => {
    renderList({ listBots: jest.fn(() => new Promise<never>(() => undefined)) });

    const loading = await screen.findByTestId('bots-loading');
    expect(loading).toHaveAttribute('role', 'status');
    const skeletons = loading.parentElement?.querySelectorAll('[data-slot="skeleton"]') ?? [];
    expect(skeletons.length).toBeGreaterThan(0);
    for (const skeleton of skeletons) {
      expect(skeleton).toHaveAttribute('aria-hidden', 'true');
    }
  });
});
