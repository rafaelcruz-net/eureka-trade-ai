import { act, render, screen, within } from '@testing-library/react';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { DashboardScreen } from '@/features/dashboard/DashboardScreen';
import { botPage, settle } from '@/features/dashboard/test-support';
import { resetWalletCache } from '@/components/shell/WalletBadge';
import { resetSessionReal } from '@/features/real/session-real';
import { BY_MODE } from '@/features/pnl/fixtures';
import { pnlDto, RealProviders, realApi, walletDto } from '@/features/real/test-support';

/**
 * 261113-trading-real-bot U6, Step 10, written after the code (BR7.2, S31; U6-NFR2.1; team.md "separação entre REAL e
 * PAPER"): the dashboard with PAPER and REAL shows the two modes side by side, the REAL one with its label, and never
 * adds them.
 *
 * 261121-paper-real-unico U3 (BR7.1): the DashboardRealPnl (P&L REAL of `GET /real/pnl`) left the dashboard; the two
 * cards by mode, both from C4, took its place.
 *
 * 261216-web-canvas-fidelity U2 (US2.1; board Main; adjusted): the two cards by mode became the two balance cards,
 * "Simulado · PAPER" (the PAPER equity, US$) and "Real · carteira do bot" (the balance of the bot wallet, SOL), each
 * with the "P&L do período" of C4 in its own unit. The three cases keep their intent against the balance cards.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

function dashboardApi(overrides: Partial<GuestApi> = {}) {
  return realApi({
    getRealEligibility: jest.fn(async () => ({ available: true })),
    getBotWallet: jest.fn(async () => walletDto({ mode: 'AUTO_FULL' })),
    listBots: jest.fn(async () => botPage([])),
    getRealPnl: jest.fn(async () => pnlDto({ realizedLamports: '84000000' })),
    getPnlByMode: jest.fn(async () => BY_MODE),
    getPaperEquity: jest.fn(async () => ({
      kind: 'AT' as const,
      currency: 'USD' as const,
      amount: '1000.000000',
      asOf: '2026-11-16T11:59:00Z',
    })),
    ...overrides,
  });
}

async function renderDashboard(api: jest.Mocked<GuestApi>) {
  tokenStore.set('access-token-value');
  render(
    <RealProviders api={api}>
      <DashboardScreen now={() => new Date('2026-11-16T12:00:00Z')} timeZone="America/Sao_Paulo" />
    </RealProviders>,
  );
  await act(async () => settle(30));
}

beforeEach(() => {
  resetSessionReal();
  resetWalletCache();
});
afterEach(() => tokenStore.clear());

describe('dashboard P&L REAL', () => {
  it('shows the REAL card beside the PAPER one, each with only its own values (S31, BR7.2)', async () => {
    await renderDashboard(dashboardApi());

    const paper = screen.getByTestId('dashboard-balance-paper');
    const real = screen.getByTestId('dashboard-balance-real');
    expect(within(real).getByRole('heading', { level: 2 })).toHaveTextContent('Real');
    expect(screen.getByTestId('dashboard-balance-real-value')).toHaveTextContent('1,46 SOL');
    expect(screen.getByTestId('dashboard-balance-real-period')).toHaveTextContent('+0,0312 SOL');
    expect(screen.getByTestId('dashboard-balance-paper-value')).toHaveTextContent('US$ 1.000,00');
    expect(paper).not.toHaveTextContent('SOL');
    expect(real).not.toHaveTextContent('US$');
    expect(within(paper).getByRole('heading', { level: 2 })).toHaveTextContent('Simulado');
  });

  it('the dashboard never reads the P&L REAL of /real/pnl: the REAL period comes from C4', async () => {
    const api = dashboardApi({
      getBotWallet: jest.fn(async () => {
        throw new Error('404');
      }),
    });
    await renderDashboard(api);

    expect(screen.getByTestId('dashboard-balance-paper')).toBeInTheDocument();
    expect(screen.getByTestId('dashboard-balance-real')).toBeInTheDocument();
    expect(screen.queryByTestId('real-pnl-card')).toBeNull();
    expect(api.getRealPnl).not.toHaveBeenCalled();
  });

  it('a failing REAL block shows only in its card', async () => {
    await renderDashboard(
      dashboardApi({
        getPnlByMode: jest.fn(async () => ({
          ...BY_MODE,
          real: {
            status: 'UNAVAILABLE' as const,
            market: 'REAL' as const,
            currency: 'SOL' as const,
            code: 'SERVICE_UNAVAILABLE',
            correlationId: 'corr-real',
          },
        })),
      }),
    );

    expect(screen.getByTestId('dashboard-balance-real-period')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('dashboard-balance-real-value')).toHaveTextContent('1,46 SOL');
    expect(screen.getByTestId('dashboard-balance-paper-period')).toHaveTextContent('+US$ 12,00');
  });
});
