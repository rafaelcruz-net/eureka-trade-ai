import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { GuestApi, PaperPnlHistory, PnlHistoryPeriod } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { resetWalletCache } from '@/components/shell/WalletBadge';
import { DashboardScreen } from '@/features/dashboard/DashboardScreen';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import {
  botPage,
  fakeChannel,
  fakeFetch,
  reconciliation,
  ZONE,
} from '@/features/dashboard/test-support';
import { BY_MODE } from '@/features/pnl/fixtures';
import { dashboardMessages } from '@/features/dashboard/messages';

/**
 * 261211-canvas-charts U1, Step 21 (F3; BR5.1 to BR5.4, BR5.8; NFR1.5, NFR7.10, NFR9.4; US1.1 to US1.3, US1.5): the card
 * of the chart of the P&L PAPER on the dashboard, with the API double typed by the generated contract, fake timers and
 * a fixed random delay.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const text = dashboardMessages.chart;
const NOW = new Date('2026-10-28T12:00:00Z');

function history(
  period: PnlHistoryPeriod,
  cells: Array<string | 'NR' | 'BH'>,
  extra: Partial<PaperPnlHistory> = {},
) {
  const answer: PaperPnlHistory = {
    period,
    bucket: period === '30D' ? 'PT4H' : 'PT1H',
    currency: 'USD',
    hasPaperBot: true,
    firstSnapshotAt: '2026-10-27T00:00:00Z',
    points: cells.map((cell, index) => ({
      at: new Date(
        Date.parse('2026-10-28T11:00:00Z') - (cells.length - 1 - index) * 3_600_000,
      ).toISOString(),
      value:
        cell === 'NR'
          ? { status: 'UNKNOWN', reason: 'NOT_RECORDED' }
          : cell === 'BH'
            ? { status: 'UNKNOWN', reason: 'BEFORE_HISTORY' }
            : { status: 'KNOWN', value: cell },
    })),
    ...extra,
  };
  return answer;
}

async function renderDashboard(getPaperPnlHistory: GuestApi['getPaperPnlHistory']) {
  jest.useFakeTimers({ now: NOW });
  jest.spyOn(Math, 'random').mockReturnValue(0);
  const channel = fakeChannel();
  const net = fakeFetch();
  net.respond(channel.response);
  const api = fakeApi({
    listBots: jest.fn(async () => botPage([])),
    getReconciliation: jest.fn(async () => reconciliation()),
    getPnlByMode: jest.fn(async () => BY_MODE),
    getPaperPnlHistory: jest.fn(getPaperPnlHistory),
  });
  tokenStore.set('access-token-value');
  const view = render(
    <Providers api={api}>
      <LiveChannelProvider fetchImpl={net.impl}>
        <DashboardScreen now={() => new Date(Date.now())} timeZone={ZONE} />
      </LiveChannelProvider>
    </Providers>,
  );
  await settle();
  return { api, view };
}

async function settle(ms = 10) {
  await act(async () => {
    await jest.advanceTimersByTimeAsync(ms);
  });
}

const card = () => screen.getByTestId('dashboard-pnl-chart');
const periodsOf = (api: jest.Mocked<GuestApi>) =>
  api.getPaperPnlHistory.mock.calls.map(([request]) => request.period);

describe('PnlChartCard', () => {
  beforeEach(() => {
    resetWalletCache();
  });

  afterEach(() => {
    jest.restoreAllMocks();
    jest.useRealTimers();
    tokenStore.clear();
  });

  // 261213-canvas-fidelity U2 (BR5.6; Q5): was "opens on 1D, …"; the board "Main" opens the chart on 7D.
  it('opens on 7D, below the cards by mode, with the line and the name of the period and the direction', async () => {
    const { api } = await renderDashboard(async ({ period }) =>
      // 261216-web-canvas-fidelity (manual validation): the 7D draws blocks of 4 hours; three blocks, going up.
      history(period, [
        ...Array<string>(4).fill('1.000000'),
        ...Array<string>(4).fill('2.000000'),
        ...Array<string>(4).fill('3.000000'),
      ]),
    );

    expect(periodsOf(api)).toEqual(['7D']);
    expect(within(card()).getByRole('heading', { level: 2, name: text.title })).toBeInTheDocument();
    const group = within(card()).getByRole('group', { name: text.period });
    expect(within(group).getByRole('button', { name: '7D' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    expect(within(group).getByRole('button', { name: '1D' })).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    expect(
      within(card()).getByRole('img', { name: 'Gráfico do P&L PAPER simulado, 7 dias, em alta' }),
    ).toBeInTheDocument();
    // 261216-web-canvas-fidelity U2 (board Main; adjusted test): the chart sits above "Do scanner" at the whole width
    // (manual validation of the founder), below the balance cards, 220 px tall from 768 px (160 px below).
    expect(screen.getByTestId('dashboard-main-row')).toContainElement(card());
    expect(screen.getByTestId('dashboard-balance-cards')).not.toContainElement(card());
    expect(card()).not.toHaveClass('flex-[999_1_480px]');
    expect(card().querySelector('svg')).toHaveClass('h-40', 'md:h-[220px]');
    expect(card().querySelectorAll('[style]')).toHaveLength(0);
  });

  it('a change of period reads the new one and drops the answer of an older read', async () => {
    const user = userEvent.setup({ advanceTimers: jest.advanceTimersByTime });
    let releaseSlow: (value: PaperPnlHistory) => void = () => undefined;
    let readsOf1D = 0;
    const { api } = await renderDashboard(async ({ period }) => {
      if (period !== '1D') {
        return history(period, ['5', '4', '3']);
      }
      readsOf1D += 1;
      // The first 1D answers at once; the second stays open until the end of the test.
      return readsOf1D === 1
        ? history('1D', ['1', '2'])
        : new Promise<PaperPnlHistory>((resolve) => {
            releaseSlow = resolve;
          });
    });

    // 261213-canvas-fidelity U2 (BR5.6): the chart opens on 7D, so the first 1D is one click away.
    await user.click(within(card()).getByRole('button', { name: '1D' }));
    await settle();
    await user.click(within(card()).getByRole('button', { name: '7D' }));
    await settle();
    await user.click(within(card()).getByRole('button', { name: '1D' }));
    await settle();
    await user.click(within(card()).getByRole('button', { name: '30D' }));
    await settle();
    await act(async () => {
      releaseSlow(history('1D', ['1', '9']));
      await jest.advanceTimersByTimeAsync(10);
    });

    expect(periodsOf(api)).toEqual(['7D', '1D', '7D', '1D', '30D']);
    expect(within(card()).getByRole('button', { name: '30D' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    expect(within(card()).getByRole('img', { name: /30 dias, em baixa/ })).toBeInTheDocument();
    expect(within(card()).queryByRole('img', { name: /1 dia/ })).toBeNull();
  });

  it('with the screen open it reads again after hh:20 UTC plus the random delay, and stops on unmount', async () => {
    const { api, view } = await renderDashboard(async ({ period }) => history(period, ['1', '2']));
    expect(periodsOf(api)).toHaveLength(1);

    await settle(19 * 60_000);
    expect(periodsOf(api)).toHaveLength(1);
    await settle(61_000);
    // 261213-canvas-fidelity U2 (BR5.6): the period open is 7D.
    expect(periodsOf(api)).toEqual(['7D', '7D']);

    view.unmount();
    await settle(2 * 3_600_000);
    expect(periodsOf(api)).toHaveLength(2);
  });

  it('a failure stays inside the card with "Tentar de novo", and the rest of the dashboard keeps working', async () => {
    const user = userEvent.setup({ advanceTimers: jest.advanceTimersByTime });
    let fail = true;
    const { api } = await renderDashboard(async ({ period }) => {
      if (fail) {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }
      return history(period, ['1', '2']);
    });

    expect(within(card()).getByTestId('dashboard-card-error-chart')).toHaveTextContent(text.error);
    // 261216-web-canvas-fidelity U2 (adjusted test): the card of the bots is "Seus bots".
    expect(screen.getByRole('heading', { level: 2, name: /Seus bots/ })).toBeInTheDocument();
    expect(screen.queryByTestId('dashboard-card-error-bots')).toBeNull();

    fail = false;
    await user.click(within(card()).getByTestId('dashboard-card-retry-chart'));
    await settle();

    // 261213-canvas-fidelity U2 (BR5.6): the period open is 7D.
    expect(periodsOf(api)).toEqual(['7D', '7D']);
    expect(within(card()).getByRole('img')).toBeInTheDocument();
    expect(within(card()).queryByTestId('dashboard-card-error-chart')).toBeNull();
  });

  it('shows the gap with its legend and the neutral unknown badge, crossed only by a dashed bridge', async () => {
    // 261216-web-canvas-fidelity (manual validation): in the 7D a whole block of 4 hours without data is the gap.
    await renderDashboard(async ({ period }) =>
      history(period, [
        ...Array<string>(4).fill('1'),
        ...Array<'NR'>(4).fill('NR'),
        ...Array<string>(4).fill('3'),
      ]),
    );

    // Manual validation of the founder (2026-12-20): no legend over the chart, the name still says it.
    expect(within(card()).queryByTestId('dashboard-pnl-chart-gap-legend')).toBeNull();
    expect(card()).not.toHaveTextContent(text.gapLegend);
    expect(card()).not.toHaveTextContent(text.unknown);
    expect(within(card()).getAllByTestId('line-chart-gap')).toHaveLength(1);
    // Decision of the founder (2026-12-20): the gap is crossed by a dashed bridge, never by the solid line.
    expect(within(card()).getAllByTestId('line-chart-bridge')).toHaveLength(1);
    // In the 7D the two sides are single blocks (dots); the solid line never crosses the gap.
    expect(within(card()).getAllByTestId('line-chart-dot')).toHaveLength(2);
    expect(within(card()).queryByTestId('line-chart-line')).toBeNull();
    expect(within(card()).getByRole('img', { name: /com horas sem dado/ })).toBeInTheDocument();
  });

  it('shows the two empty states: without any PAPER bot, and with a bot but no snapshot yet', async () => {
    await renderDashboard(async ({ period }) =>
      history(period, ['BH', 'BH'], { hasPaperBot: false, firstSnapshotAt: undefined }),
    );
    expect(within(card()).getByText(text.emptyNoBot)).toBeInTheDocument();
    expect(within(card()).queryByRole('img')).toBeNull();
  });

  it('with a PAPER bot and no snapshot yet it says the first point comes within one hour', async () => {
    await renderDashboard(async ({ period }) =>
      history(period, ['BH', 'BH'], { firstSnapshotAt: undefined }),
    );

    expect(within(card()).getByText(text.emptyWithBot)).toBeInTheDocument();
  });

  it('shows "Carregando o gráfico…" while the first read runs', async () => {
    await renderDashboard(() => new Promise<PaperPnlHistory>(() => undefined));

    expect(within(card()).getByText(text.loading)).toBeInTheDocument();
  });
});
