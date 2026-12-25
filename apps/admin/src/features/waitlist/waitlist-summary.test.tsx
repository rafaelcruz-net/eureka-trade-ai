import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import WaitlistRoute from '@/app/lista-de-espera/page';
import type { WaitlistSummary } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi, screenCalls } from '@/test-support';

// 261221-site-comercial U6 (US5.2; BR4.4 to BR4.6): the summary in its place, in the route of the waitlist.

const text = messages.waitlist.summary;

const SUMMARY: WaitlistSummary = {
  asOf: '2026-12-24T12:00:00Z',
  periods: [
    { period: 'TODAY', visits: 0, requests: 1, conversion: null },
    { period: 'LAST_7_DAYS', visits: 1204, requests: 85, conversion: '0.0705' },
    { period: 'LAST_28_DAYS', visits: 5, requests: 6, conversion: '1.2000' },
  ],
};
const REQUEST = {
  requestId: 'ana',
  email: 'ana@example.com',
  requestedAt: '2026-12-21T12:00:00Z',
  deleteBy: '2027-03-21T12:00:00Z',
};
const DOWN = new ApiError(503, 'SERVICE_UNAVAILABLE');

function open(overrides: Parameters<typeof fakeAdminApi>[0] = {}) {
  const api = fakeAdminApi({
    waitlistSummary: jest.fn(async () => SUMMARY),
    listWaitlist: jest.fn(async () => ({ items: [REQUEST], nextCursor: null })),
    ...overrides,
  });
  render(
    <Providers api={api}>
      <WaitlistRoute />
    </Providers>,
  );
  return api;
}

const block = () => screen.findByTestId('waitlist-summary');

beforeEach(() => tokenStore.clear());

describe('the summary of the site above the waitlist', () => {
  it('is a table with its title, the four headers and one row header per period', async () => {
    open();

    const table = await screen.findByRole('table', { name: 'Resumo do site' });
    expect(
      within(table)
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['Período', 'Visitas', 'Pedidos', 'Conversão']);
    expect(
      within(table)
        .getAllByRole('rowheader')
        .map((header) => header.textContent),
    ).toEqual(['Hoje', 'Últimos 7 dias', 'Últimos 28 dias']);
    expect(
      within(table)
        .getAllByRole('cell')
        .map((cell) => cell.textContent),
    ).toEqual(['0', '1', 'sem dados', '1.204', '85', '7,1%', '5', '6', '120,0%']);
    expect(screen.getByText('Números indicativos. Dias contados em UTC.')).toBeInTheDocument();
  });

  it('stays above the list, scrolls in its own region and has no style attribute', async () => {
    open();

    const region = await screen.findByRole('region', { name: text.title });
    expect(region).toHaveAttribute('tabindex', '0');
    const list = await screen.findByTestId('waitlist-table');
    expect(region.compareDocumentPosition(list)).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
    expect((await block()).querySelectorAll('[style]')).toHaveLength(0);
  });

  it('shows its loading in the block while the list is already there', async () => {
    let answer!: (summary: WaitlistSummary) => void;
    open({ waitlistSummary: jest.fn(() => new Promise((resolve) => (answer = resolve))) });

    expect(await screen.findByTestId('waitlist-row-ana')).toBeInTheDocument();
    expect(within(await block()).getByTestId('waitlist-summary-loading')).toHaveTextContent(
      text.loading,
    );
    await act(async () => answer(SUMMARY));

    expect(screen.getByTestId('waitlist-summary-table')).toBeInTheDocument();
    expect(screen.queryByTestId('waitlist-summary-loading')).toBeNull();
  });

  it('tells its failure without interrupting, and the list works the same', async () => {
    open({
      waitlistSummary: jest.fn(async () => {
        throw DOWN;
      }),
    });

    await waitFor(() =>
      expect(screen.getByTestId('waitlist-summary-error')).toHaveTextContent(
        'Não foi possível carregar o resumo.',
      ),
    );
    expect(screen.getByTestId('waitlist-summary-error')).toHaveAttribute('role', 'status');
    expect(await screen.findByTestId('waitlist-row-ana')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).toBeNull();
    expect(screen.queryByTestId('waitlist-summary-table')).toBeNull();
  });

  it('"Tentar de novo" reads only the summary and keeps the focus in the block', async () => {
    const api = open({
      waitlistSummary: jest.fn().mockRejectedValueOnce(DOWN).mockResolvedValueOnce(SUMMARY),
    });
    await screen.findByTestId('waitlist-row-ana');

    await userEvent.click(await screen.findByTestId('waitlist-summary-retry'));

    expect(await screen.findByTestId('waitlist-summary-table')).toBeInTheDocument();
    expect(await block()).toHaveFocus();
    expect(screen.getByTestId('waitlist-summary-error')).toBeEmptyDOMElement();
    expect(api.waitlistSummary).toHaveBeenCalledTimes(2);
    expect(api.listWaitlist).toHaveBeenCalledTimes(1);
  });

  it('appears even when the list fails', async () => {
    open({
      listWaitlist: jest.fn(async () => {
        throw DOWN;
      }),
    });

    expect(await screen.findByTestId('waitlist-error')).toHaveTextContent(messages.waitlist.error);
    expect(await screen.findByTestId('waitlist-summary-table')).toBeInTheDocument();
  });

  it('an account without the role goes to "Acesso restrito", as on the other screens', async () => {
    open({
      waitlistSummary: jest.fn(async () => {
        throw new ApiError(403, 'FORBIDDEN_ROLE');
      }),
    });

    expect(await screen.findByText(messages.restricted.title)).toBeInTheDocument();
    expect(screen.queryByTestId('waitlist-summary')).toBeNull();
  });

  it('a session that ended returns to the entry, as on the other screens', async () => {
    open({
      waitlistSummary: jest.fn(async () => {
        throw new ApiError(401, 'UNAUTHENTICATED');
      }),
    });

    await waitFor(() => expect(screen.queryByTestId('waitlist-page')).toBeNull());
  });

  it('is read once when the screen opens, and not again after an action on the list', async () => {
    const api = open({ deleteWaitlistRequest: jest.fn(async () => undefined) });
    await screen.findByTestId('waitlist-summary-table');
    expect(screenCalls(api, { inShell: true })).toEqual(['listWaitlist', 'waitlistSummary']);

    await userEvent.click(await screen.findByTestId('waitlist-delete-ana'));
    await userEvent.click(await screen.findByTestId('waitlist-delete-confirm'));

    await waitFor(() => expect(screen.queryByTestId('waitlist-row-ana')).toBeNull());
    expect(api.waitlistSummary).toHaveBeenCalledTimes(1);
  });
});
