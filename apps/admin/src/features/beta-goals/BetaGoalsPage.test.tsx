import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { BetaGoalsPage, percent } from '@/features/beta-goals/BetaGoalsPage';
import { AdminShell } from '@/features/layout/AdminShell';
import type { BetaGoalsReport } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi, screenCalls } from '@/test-support';

const text = messages.betaGoals;

const NO_DATA: BetaGoalsReport = {
  discoveryShare: { numerator: 0, denominator: 0, threshold: '0.5', status: 'NO_DATA' },
  firstBotWithinFiveMinutes: { numerator: 0, denominator: 0, status: 'NO_DATA' },
  firstOrderWithin24h: { numerator: 0, denominator: 0, status: 'NO_DATA', pending: 0 },
  guests: [],
  note: 'DELETED_BOTS_COUNT_ERASED_DRAFTS_DO_NOT',
  computedAt: '2026-12-05T12:00:00Z',
};

const REPORT: BetaGoalsReport = {
  windowStart: '2026-12-01T10:00:00Z',
  windowEnd: '2026-12-31T10:00:00Z',
  discoveryShare: {
    numerator: 3,
    denominator: 4,
    share: '0.7500',
    threshold: '0.5',
    status: 'MET',
  },
  firstBotWithinFiveMinutes: {
    numerator: 1,
    denominator: 2,
    share: '0.5000',
    status: 'NO_THRESHOLD',
  },
  firstOrderWithin24h: {
    numerator: 1,
    denominator: 3,
    share: '0.3333',
    status: 'NO_THRESHOLD',
    pending: 2,
  },
  guests: [
    {
      accountRef: 'a1b2c3d4',
      firstLoginAt: '2026-12-01T10:00:00Z',
      firstBotAt: '2026-12-01T10:04:00Z',
      minutesToFirstBot: 4,
      firstBotSelectionKind: 'DISCOVERY',
      firstDiscoveryBotTradedWithin24h: 'YES',
    },
    {
      accountRef: 'e5f6a7b8',
      firstLoginAt: '2026-12-02T09:00:00Z',
      firstDiscoveryBotTradedWithin24h: 'NOT_APPLICABLE',
    },
  ],
  note: 'DELETED_BOTS_COUNT_ERASED_DRAFTS_DO_NOT',
  computedAt: '2026-12-05T12:00:00Z',
};

function renderGoals(report: BetaGoalsReport) {
  const api = fakeAdminApi({ getBetaGoals: jest.fn(async () => report) });
  render(
    <Providers api={api}>
      <AdminShell title={messages.betaGoals.title} titleId="beta-goals-title">
        <BetaGoalsPage timeZone="UTC" />
      </AdminShell>
    </Providers>,
  );
  return api;
}

describe('goals of the beta (BR6.4, BR6.5)', () => {
  beforeEach(() => tokenStore.clear());

  it('says "Sem dados" on every indicator without a guest and explains the window', async () => {
    renderGoals(NO_DATA);

    expect(await screen.findByTestId('beta-goals-window')).toHaveTextContent(text.noWindow);
    for (const name of ['discoveryShare', 'firstBotWithinFiveMinutes', 'firstOrderWithin24h']) {
      expect(screen.getByTestId(`beta-goals-${name}-status`)).toHaveTextContent(
        text.status.NO_DATA,
      );
    }
    expect(screen.getByTestId('beta-goals-guests-empty')).toHaveTextContent(text.guestsEmpty);
  });

  it('says "Sem limite definido" where the requirements fix no threshold and shows the pending bots', async () => {
    renderGoals(REPORT);

    expect(
      await screen.findByTestId('beta-goals-firstBotWithinFiveMinutes-status'),
    ).toHaveTextContent(text.status.NO_THRESHOLD);
    expect(screen.getByTestId('beta-goals-firstOrderWithin24h')).toHaveTextContent(
      text.ratio('1', '3'),
    );
    expect(screen.getByTestId('beta-goals-firstOrderWithin24h-pending')).toHaveTextContent(
      text.pending('2'),
    );
    expect(screen.getByTestId('beta-goals-firstBotWithinFiveMinutes')).not.toHaveTextContent(
      'Meta:',
    );
    expect(screen.getByTestId('beta-goals-discoveryShare')).toHaveTextContent(
      text.threshold('50%'),
    );
    expect(screen.getByTestId('beta-goals-window')).toHaveTextContent('01/12/2026, 10:00');
  });

  // 261210-restyle-v2 U4 (BR3.7; Q1; AC4.2.1): the result of each goal in its badge, the text of today.
  it.each([
    ['MET', 'success'],
    ['NOT_MET', 'error'],
    ['NO_DATA', 'neutral'],
    ['NO_THRESHOLD', 'neutral'],
  ] as const)('shows the result %s in the %s badge', async (status, variant) => {
    renderGoals({ ...REPORT, discoveryShare: { ...REPORT.discoveryShare, status } });

    const cell = await screen.findByTestId('beta-goals-discoveryShare-status');
    const badge = cell.querySelector('[data-slot="badge"]');
    expect(badge).toHaveTextContent(text.status[status]);
    expect(badge).toHaveClass(`bg-badge-${variant}-bg`);
  });

  it('says every status in text, never only by a colour', async () => {
    renderGoals(REPORT);

    expect(await screen.findByTestId('beta-goals-discoveryShare-status')).toHaveTextContent(
      text.status.MET,
    );
    expect(screen.getByTestId('beta-goals-discoveryShare')).toHaveTextContent(text.share('75%'));
    const row = screen.getByTestId('beta-goals-guest-e5f6a7b8');
    expect(row).toHaveTextContent(text.traded.NOT_APPLICABLE);
    expect(screen.getByTestId('beta-goals-guest-a1b2c3d4')).toHaveTextContent(text.traded.YES);
    expect(screen.getByTestId('beta-goals-guest-a1b2c3d4')).toHaveTextContent(text.kinds.DISCOVERY);
    expect(percent('0.3333')).toBe('33,33%');
    expect(percent('0.0000')).toBe('0%');
    expect(percent('1.0000')).toBe('100%');
  });

  it('never shows a total that adds the two modes nor a wallet', async () => {
    renderGoals(REPORT);

    const page = await screen.findByTestId('beta-goals-indicators');
    expect(page.textContent ?? '').not.toMatch(/total/i);
    const table = screen.getByRole('region', { name: text.guestsRegion });
    expect(
      within(table)
        .getAllByRole('columnheader')
        .map((cell) => cell.textContent),
    ).toEqual(Object.values(text.columns));
    expect(table.textContent ?? '').not.toMatch(/total|carteira/i);
  });

  it('shows the fixed note about deleted bots and retries after an error', async () => {
    const api = fakeAdminApi({
      getBetaGoals: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
        .mockResolvedValueOnce(REPORT),
    });
    render(
      <Providers api={api}>
        <AdminShell title={messages.betaGoals.title} titleId="beta-goals-title">
          <BetaGoalsPage timeZone="UTC" />
        </AdminShell>
      </Providers>,
    );

    expect(await screen.findByTestId('beta-goals-error')).toHaveTextContent(text.error);
    await userEvent.click(screen.getByTestId('beta-goals-retry'));
    expect(await screen.findByTestId('beta-goals-note')).toHaveTextContent(text.note);
    expect(screen.getByRole('heading', { level: 1, name: text.title })).toBeInTheDocument();
  });

  // 261213-canvas-fidelity U5 (BR7.1, BR7.2; artboard AdminMetas; NFR12.2, NFR13.2).
  it('names the three cards by an h2, in order, and the guests by their own h2', async () => {
    renderGoals(REPORT);
    await screen.findByTestId('beta-goals-indicators');

    const cards = within(screen.getByTestId('beta-goals-indicators')).getAllByRole('heading', {
      level: 2,
    });
    expect(cards.map((heading) => heading.textContent)).toEqual([
      text.indicators.discoveryShare,
      text.indicators.firstBotWithinFiveMinutes,
      text.indicators.firstOrderWithin24h,
    ]);
    const guests = screen.getByRole('region', { name: text.guestsTitle });
    expect(within(guests).getByRole('heading', { level: 2 })).toHaveTextContent(text.guestsTitle);
    expect(within(guests).getByRole('region', { name: text.guestsRegion })).toBeInTheDocument();
    expect(within(guests).getAllByRole('columnheader')).toHaveLength(6);
  });

  it('keeps the note as discreet text, without the class of a notice', async () => {
    renderGoals(REPORT);

    const note = await screen.findByTestId('beta-goals-note');
    expect(note).toHaveClass('text-muted-foreground');
    expect(note.className).not.toMatch(/border-l/);
  });

  it('reads only the goals on opening, with no style attribute', async () => {
    const api = renderGoals(REPORT);
    await screen.findByTestId('beta-goals-indicators');
    await waitFor(() => expect(api.getKillSwitch).toHaveBeenCalled());

    expect(screenCalls(api, { inShell: true })).toEqual(['getBetaGoals']);
    expect(api.getBetaGoals).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('beta-goals-page').querySelectorAll('[style]')).toHaveLength(0);
  });
});
