import { act, fireEvent, render, screen, within } from '@testing-library/react';
import { AppShell } from '@/components/shell/AppShell';
import { ExitShell } from '@/components/shell/ExitShell';
import { ApiError } from '@/lib/api/client';
import type { AccountStanding, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { Providers } from '@/features/auth/test-support';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import { realApi, walletDto } from '@/features/real/test-support';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/**
 * 261229-cadastro-usuario U5, Step 8, written right after the frame (SD-5; F8; NFR5.1, NFR9.4; US3.2): the frame of who
 * can only leave, and the notice of today's frame when the standing could not be read.
 */
const replace = jest.fn();
const router = { replace, push: replace };

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/bots',
}));

const PENDING: AccountStanding = { state: 'REGISTRATION_PENDING', refusalReason: null };
const REFUSED: AccountStanding = {
  state: 'REGISTRATION_REFUSED',
  refusalReason: 'NOT_ACCEPTED',
};
const SENTENCE = 'O saque está sempre disponível.';

const flush = () => act(async () => void (await jest.advanceTimersByTimeAsync(0)));

async function mount(
  getAccountStanding: () => Promise<AccountStanding>,
  overrides: Partial<GuestApi> = {},
) {
  const api = realApi({ getAccountStanding: jest.fn(getAccountStanding), ...overrides });
  render(
    <Providers api={api} readStanding>
      <LiveChannelProvider>
        <SaleToSignProvider>
          <StandingSwitch
            full={
              <AppShell current="bots" titleId="full-title" title="Bots">
                hoje
              </AppShell>
            }
            exits={
              <ExitShell current="bots" titleId="exit-title" title="Bots" sentence={SENTENCE}>
                saídas
              </ExitShell>
            }
          />
        </SaleToSignProvider>
      </LiveChannelProvider>
    </Providers>,
  );
  await flush();
  await flush();
  return api;
}

const menu = () =>
  within(screen.getByTestId('exit-nav'))
    .getAllByRole('link')
    .map((link) => [link.textContent, link.getAttribute('href')]);

beforeEach(() => {
  jest.useFakeTimers();
  replace.mockReset();
  tokenStore.set('token-1');
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('ExitShell', () => {
  it('has the short menu, the wallet from the bot wallet and no "Feedback"', async () => {
    const api = await mount(async () => PENDING);

    expect(menu()).toEqual([
      ['Início', '/cadastro'],
      ['Bots', '/bots'],
      ['Saque', '/real/deposito-saque'],
      ['Ordens', '/real/ordens'],
      ['Conta', '/conta'],
    ]);
    expect(screen.getByTestId('exit-nav-bots-link')).toHaveAttribute('aria-current', 'page');
    expect(screen.getByTestId('app-wallet-badge')).toHaveTextContent('Carteira Main…1111');
    expect(screen.getByTestId('app-sign-out-button')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /feedback/i })).toBeNull();
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    expect(api.getAccount).not.toHaveBeenCalled();
    expect(api.getRealRelease).not.toHaveBeenCalled();
  });

  it('hides "Saque" and "Ordens" only when the API answered that there is no wallet', async () => {
    await mount(async () => PENDING, {
      getBotWallet: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
    });

    expect(menu().map(([label]) => label)).toEqual(['Início', 'Bots', 'Conta']);
    expect(screen.getByTestId('app-wallet-badge')).toHaveTextContent(/^Carteira$/);
  });

  it.each([
    ['fails', () => Promise.reject(new ApiError(503, 'SERVICE_UNAVAILABLE'))],
    ['has not answered yet', () => new Promise<never>(() => undefined)],
  ])('keeps them when the wallet %s', async (_name, getBotWallet) => {
    await mount(async () => PENDING, { getBotWallet: jest.fn(getBotWallet) });

    expect(menu().map(([label]) => label)).toEqual(['Início', 'Bots', 'Saque', 'Ordens', 'Conta']);
    expect(screen.getByTestId('app-wallet-badge')).toHaveTextContent(/^Carteira$/);
  });

  it.each([
    [PENDING, 'Cadastro pendente: só saídas', '/cadastro'],
    [REFUSED, 'Cadastro recusado: só saídas', '/cadastro'],
    [
      { state: 'BLOCKED', refusalReason: null } as AccountStanding,
      'Conta bloqueada: só saídas',
      '/conta-bloqueada',
    ],
  ])(
    'the band says why, what the screen does and where the rest is (%#)',
    async (standing, why, home) => {
      await mount(async () => standing);

      const band = screen.getByTestId('exit-only-notice');
      expect(band).toHaveTextContent(why);
      expect(band).toHaveTextContent(SENTENCE);
      expect(screen.getByTestId('exit-only-link')).toHaveAttribute('href', home);
      expect(menu()[0]).toEqual(['Início', home]);
    },
  );

  it('opens the same menu in the side panel below 1280 px', async () => {
    await mount(async () => PENDING, { getBotWallet: jest.fn(async () => walletDto()) });

    fireEvent.click(screen.getByTestId('app-menu-button'));
    await flush();

    const panel = screen.getByTestId('app-menu-sheet');
    expect(
      within(panel)
        .getAllByRole('link')
        .map((link) => link.textContent),
    ).toEqual(['Início', 'Bots', 'Saque', 'Ordens', 'Conta']);
  });
});

describe('StandingUnreadNotice in today’s frame', () => {
  it('says that the withdrawal is still available, and "Tentar de novo" changes the mode', async () => {
    const answers = [
      () => Promise.reject(new ApiError(503, 'SERVICE_UNAVAILABLE')),
      () => Promise.resolve(PENDING),
    ];
    await mount(() => (answers.shift() ?? (async () => PENDING))());

    expect(screen.getByTestId('app-shell')).toBeInTheDocument();
    expect(screen.getByTestId('standing-unread')).toHaveTextContent(
      'Não foi possível conferir a situação da sua conta. O saque continua disponível.',
    );
    expect(screen.getByTestId('standing-unread-withdraw')).toHaveAttribute(
      'href',
      '/real/deposito-saque',
    );

    fireEvent.click(screen.getByTestId('standing-unread-retry'));
    await flush();
    expect(screen.queryByTestId('app-shell')).toBeNull();
    expect(screen.getByTestId('exit-shell')).toBeInTheDocument();
  });

  it('does not exist for an active account, whose menu is the one of today', async () => {
    await mount(async () => ({ state: 'ACTIVE', refusalReason: null }));

    expect(screen.queryByTestId('standing-unread')).toBeNull();
    expect(
      within(screen.getByTestId('app-primary-nav'))
        .getAllByRole('link')
        .map((link) => link.getAttribute('href')),
    ).toEqual(['/', '/scanner', '/bots', '/pnl', '/real', '/conta']);
  });
});
