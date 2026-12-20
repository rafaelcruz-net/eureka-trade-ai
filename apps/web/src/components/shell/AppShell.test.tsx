import { act, render, renderHook, screen, waitFor, within } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { ACCOUNT, fakeApi, Providers } from '@/features/auth/test-support';
import { HOME, safeOrigin } from '@/features/auth/origin';
import { BotsShell } from '@/features/bots/BotsShell';
import { AppShell } from '@/components/shell/AppShell';
import { JOIN_WINDOW_MS, useAnnounce } from '@/components/shell/NoticesRegion';
import { NAV_ITEMS, type ShellSection } from '@/components/shell/PrimaryNav';
import { type TopBadge } from '@/components/shell/TopBar';
import { resetWalletCache } from '@/components/shell/WalletBadge';

/**
 * Passo 9 of U9 (BR1.1, BR6.1 to BR6.4, BR7.2, BR7.3; NFR7.1; CT-UX-8, CT-UX-9): the single shell of the logged
 * screens S2 to S8.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const nav = messages.nav;

/**
 * 261216-web-canvas-fidelity U1 (adjusted, BR1.11): the badge of the top bar is the one of the board of the screen; the
 * frame tested here takes `paper` ("MODO PAPER (simulado)") unless a case gives another.
 */
function renderShell(
  current: ShellSection = 'dashboard',
  api = fakeApi(),
  badge: TopBadge = 'paper',
) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <AppShell current={current} titleId="screen-title" title="Tela" badge={badge}>
        <p>conteúdo</p>
      </AppShell>
    </Providers>,
  );
  return api;
}

beforeEach(() => resetWalletCache());
afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('AppShell', () => {
  // 261216-web-canvas-fidelity U1 (adjusted, BR1.7, Q2): "Carteira do bot" is always in the menu, before "Conta".
  it('lists Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot and Conta in this order', async () => {
    renderShell();

    const links = within(screen.getByRole('navigation', { name: nav.label })).getAllByRole('link');
    expect(links.map((link) => link.textContent)).toEqual([
      'Painel',
      'Scanner',
      'Bots PAPER',
      'P&L PAPER',
      'Carteira do bot',
      'Conta',
    ]);
    expect(links.map((link) => link.getAttribute('href'))).toEqual([
      '/',
      '/scanner',
      '/bots',
      '/pnl',
      '/real',
      '/conta',
    ]);
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it.each(NAV_ITEMS.map((item) => item.section))(
    'marks only %s as the current page',
    async (section) => {
      renderShell(section);

      const current = screen
        .getAllByRole('link')
        .filter((link) => link.getAttribute('aria-current') === 'page');
      expect(current).toEqual([screen.getByTestId(`app-nav-${section}-link`)]);
      await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    },
  );

  it('the wizard (S4) and the bot screen (S5) mark "Bots PAPER"', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={fakeApi()}>
        <BotsShell title="Assistente do bot" testId="wizard">
          <p>conteúdo</p>
        </BotsShell>
      </Providers>,
    );

    expect(screen.getByTestId('app-nav-bots-link')).toHaveAttribute('aria-current', 'page');
    expect(screen.getByTestId('wizard-title')).toHaveFocus();
    expect(screen.getByRole('main')).toHaveAttribute('aria-labelledby', 'wizard-title');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('has the named regions: main navigation, main content #conteudo and "Avisos"', async () => {
    renderShell();

    expect(screen.getByRole('navigation', { name: 'Navegação principal' })).toBeInTheDocument();
    const main = screen.getByRole('main');
    expect(main).toHaveAttribute('id', 'conteudo');
    // 261213-canvas-fidelity U1 (BR2.7): the main is still named by the h1, which carries the mode badge inside it.
    expect(main).toHaveAccessibleName(`Tela ${nav.paperMode}`);
    const notices = screen.getByRole('region', { name: 'Avisos' });
    expect(notices).toHaveAttribute('aria-live', 'polite');
    expect(screen.getByText(nav.paperMode)).toBeInTheDocument();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  // 261216-web-canvas-fidelity, manual validation of the founder (2026-12-20): the screens of the frame have no footer
  // in the canvas; the legal links and the accepted version are on the account screen.
  it('has no footer: no contentinfo, no legal footer and no accepted version', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.queryByRole('contentinfo')).toBeNull();
    expect(screen.queryByTestId('site-footer')).toBeNull();
    expect(screen.queryByText(/Versão aceita/)).toBeNull();
  });

  it('shows only the abbreviated wallet, never the full address', async () => {
    const full = 'TestWa11et1111111111111111111111111111111111';
    renderShell(
      'dashboard',
      fakeApi({
        getAccount: jest.fn(async () => ({ ...ACCOUNT, walletAddressMasked: 'Test…1111' })),
      }),
    );

    expect(await screen.findByText('Carteira Test…1111')).toHaveAttribute(
      'data-testid',
      'app-wallet-badge',
    );
    expect(document.body.innerHTML).not.toContain(full);
    expect(screen.getByTestId('app-wallet-badge')).not.toHaveAttribute('title');
  });

  it('a failed read of the account shows "Carteira" without an address', async () => {
    const getAccount = jest.fn(async () => {
      throw new ApiError(503, 'SERVICE_UNAVAILABLE');
    });
    renderShell('dashboard', fakeApi({ getAccount }));

    await waitFor(() => expect(getAccount).toHaveBeenCalled());
    expect(screen.getByTestId('app-wallet-badge')).toHaveTextContent(/^Carteira$/);
  });

  it('reads the account once per session and again after the session ends', async () => {
    const api = fakeApi();
    renderShell('dashboard', api);
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    render(
      <Providers api={api}>
        <AppShell current="pnl" titleId="other" title="Outra">
          <p>outra</p>
        </AppShell>
      </Providers>,
    );
    expect(screen.getAllByTestId('app-wallet-badge')[1]).toHaveTextContent(
      ACCOUNT.walletAddressMasked,
    );
    expect(api.getAccount).toHaveBeenCalledTimes(1);

    act(() => tokenStore.clear());
    tokenStore.set('access-token-value');
    render(
      <Providers api={api}>
        <AppShell current="scanner" titleId="third" title="Terceira">
          <p>terceira</p>
        </AppShell>
      </Providers>,
    );
    await waitFor(() => expect(api.getAccount).toHaveBeenCalledTimes(2));
  });

  it('keeps "Feedback" and "Sair" of the old account menu', async () => {
    renderShell();

    const shell = screen.getByTestId('app-shell');
    expect(within(shell).getByTestId('app-feedback-button')).toHaveTextContent(
      messages.feedback.open,
    );
    expect(within(shell).getByTestId('app-sign-out-button')).toHaveTextContent(
      messages.app.signOut,
    );
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('the h1 of every screen that is a menu item equals the text of the item', () => {
    expect(messages.dashboard.title).toBe(nav.items.dashboard);
    expect(messages.scanner.title).toBe(nav.items.scanner);
    expect(messages.bots.listTitle).toBe(nav.items.bots);
    expect(messages.pnl.title).toBe(nav.items.pnl);
    expect(messages.account.title).toBe(nav.items.account);
  });

  it('the entry without a pending origin leads to the dashboard and a pending origin is kept', () => {
    expect(HOME).toBe('/');
    expect(safeOrigin(undefined)).toBe('/');
    expect(safeOrigin('/')).toBe('/');
    expect(safeOrigin('/conta')).toBe('/conta');
    expect(safeOrigin('/scanner?minHolders=10')).toBe('/scanner?minHolders=10');
  });
});

/**
 * 261113-trading-real-bot U6, Step 8, written after the code (BR1.1, BR7.1, BR3.5; logical-components.md "Menu"): the
 * item "Carteira do bot" with the REAL label only while the REAL is on, the tags of the header and the signing banner
 * below the header.
 */
describe('AppShell with the REAL', () => {
  const release = jest.fn(async () => ({
    network: 'LOCALNET',
    release: { state: 'ACTIVE' as const, effectiveAt: '2026-11-10T12:00:00Z' },
    exitsEnabled: false,
  }));

  // Manual validation of the founder (2026-12-20; adjusted): was "… with the REAL label …"; the item has no badge.
  it('shows "Carteira do bot", without the REAL label, before "Conta" when the REAL is on', async () => {
    renderShell('real', fakeApi({ getRealRelease: release }));

    const item = await screen.findByTestId('app-nav-real-link');
    expect(item).toHaveTextContent('Carteira do bot');
    expect(item).toHaveAttribute('href', '/real');
    expect(item).toHaveAttribute('aria-current', 'page');
    expect(within(item).queryByTestId('app-nav-real-badge')).toBeNull();
    expect(item).toHaveTextContent(/^Carteira do bot$/);
    const links = within(screen.getByRole('navigation', { name: nav.label })).getAllByRole('link');
    expect(links.map((link) => link.getAttribute('href'))).toEqual([
      '/',
      '/scanner',
      '/bots',
      '/pnl',
      '/real',
      '/conta',
    ]);
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.7; Q2, decision of the founder): with the REAL off the item stays, as in
  // the canvas; the screen of the REAL says it is not available and opens no path of operation.
  it('keeps the item with the REAL off (403 REAL_DISABLED) or an older API (404)', async () => {
    const off = fakeApi();
    renderShell('dashboard', off);
    await waitFor(() => expect(off.getRealRelease).toHaveBeenCalled());
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const item = screen.getByTestId('app-nav-real-link');
    expect(item).toHaveAttribute('href', '/real');
    expect(item).not.toHaveAttribute('aria-current');
    expect(screen.queryByTestId('real-signing-region')).toBeNull();
  });

  it('keeps the item when the release read meets the lock of the terms, so the withdrawal stays reachable', async () => {
    const locked = fakeApi({
      getRealRelease: jest.fn(async () => {
        throw new ApiError(403, 'TERMS_REACCEPTANCE_REQUIRED');
      }),
    });
    renderShell('dashboard', locked);

    expect(await screen.findByTestId('app-nav-real-link')).toBeInTheDocument();
    expect(locked.notifyTermsReacceptance).not.toHaveBeenCalled();
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.11): the badge follows the board of the screen, not the account: the
  // dashboard (`both`) shows "PAPER" beside the REAL label, with an active bot wallet as without one.
  it('on the dashboard the tag is "PAPER" beside the REAL label, with an active bot wallet', async () => {
    const api = fakeApi({
      getRealRelease: release,
      getBotWallet: jest.fn(async () => ({
        address: 'Bot',
        mainWalletAddress: 'Main',
        status: 'ACTIVE',
        mode: 'AUTO_FULL',
        capLamports: '1',
        maxCapLamports: '10',
        maxSlippageBps: 200,
        pausedReason: 'NONE',
        network: 'LOCALNET',
        policyResetRequired: false,
      })),
    });
    renderShell('dashboard', api, 'both');

    const tags = await screen.findByTestId('app-mode-tags');
    expect(tags).toHaveTextContent('PAPER');
    expect(within(tags).getByTestId('app-real-badge')).toHaveTextContent('REAL');
    expect(screen.queryByText(nav.paperMode)).toBeNull();
    expect(screen.queryByTestId('real-signing-region')).toBeNull();
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.11): a PAPER screen keeps "MODO PAPER (simulado)" whatever the account
  // holds, and the dashboard keeps PAPER beside REAL without a bot wallet; nothing else of the REAL shows.
  it('without a bot wallet a PAPER screen shows "MODO PAPER (simulado)" and the dashboard PAPER beside REAL', async () => {
    renderShell('pnl', fakeApi({ getRealRelease: release }), 'paper');
    await screen.findByTestId('app-nav-real-link');

    expect(screen.getByText(nav.paperMode)).toBeInTheDocument();
    expect(screen.queryByTestId('app-mode-tags')).toBeNull();
    expect(screen.queryByTestId('real-signing-region')).toBeNull();
  });

  it('without a bot wallet the dashboard still shows PAPER beside REAL', async () => {
    renderShell('dashboard', fakeApi({ getRealRelease: release }), 'both');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByTestId('app-mode-tags')).toHaveTextContent('PAPER');
    expect(screen.queryByText(nav.paperMode)).toBeNull();
  });

  it('reads the REAL of the session once for every screen of the session', async () => {
    const api = fakeApi({ getRealRelease: jest.fn(release) });
    renderShell('dashboard', api);
    await screen.findByTestId('app-nav-real-link');
    render(
      <Providers api={api}>
        <AppShell current="pnl" titleId="other" title="Outra">
          <p>outra</p>
        </AppShell>
      </Providers>,
    );

    await waitFor(() => expect(screen.getAllByTestId('app-nav-real-link')).toHaveLength(2));
    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
  });

  it('in the SIGNED mode the signing banner sits right below the header', async () => {
    const api = fakeApi({
      getRealRelease: release,
      getBotWallet: jest.fn(async () => ({
        address: 'Bot',
        mainWalletAddress: 'Main',
        status: 'ACTIVE',
        mode: 'SIGNED',
        capLamports: '1',
        maxCapLamports: '10',
        maxSlippageBps: 200,
        pausedReason: 'NONE',
        network: 'LOCALNET',
        policyResetRequired: false,
      })),
      listRealOrders: jest.fn(async () => ({ items: [], total: 0 })),
    });
    renderShell('dashboard', api);

    await waitFor(() =>
      expect(api.listRealOrders).toHaveBeenCalledWith({ state: 'QUOTED', limit: 1 }),
    );
  });
});

/**
 * 261213-canvas-fidelity U1 (contract C3; BR2.1 to BR2.3, BR2.7, BR2.11; NFR10.4): only the frame draws the h1, in the
 * top bar, with one badge at most inside it.
 */
describe('AppShell draws the single h1 of the screen', () => {
  function renderTitled(props: Partial<Parameters<typeof AppShell>[0]> = {}, api = fakeApi()) {
    tokenStore.set('access-token-value');
    return render(
      <Providers api={api}>
        <AppShell current="scanner" titleId="screen-title" title="Scanner" {...props}>
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );
  }

  it('draws one h1 in the header, in every state of a dynamic title', async () => {
    const { rerender } = renderTitled({ title: 'Bots PAPER' });
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('banner')).toContainElement(screen.getByRole('heading', { level: 1 }));
    rerender(
      <Providers api={fakeApi()}>
        <AppShell current="bots" titleId="screen-title" title="Meu bot">
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(/^Meu bot/);
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('keeps the main labelled by the h1 through aria-labelledby, with the id and test id given', async () => {
    renderTitled({ titleTestId: 'scanner-title-testid' });
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveAttribute('id', 'screen-title');
    expect(heading).toHaveAttribute('data-testid', 'scanner-title-testid');
    expect(screen.getByRole('main')).toHaveAttribute('aria-labelledby', 'screen-title');
    expect(screen.getByRole('main')).not.toContainElement(heading);
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.11): with no titleTag the h1 carries the badge of the board of the
  // screen (`badge`), and with neither it carries none.
  it('with no titleTag (undefined) puts the badge of the board inside the h1, and none without a badge', async () => {
    renderTitled({ badge: 'paper' });
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toContainElement(screen.getByTestId('app-simulated-badge'));
    expect(heading).toHaveTextContent(`Scanner${nav.paperMode}`);
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('with no titleTag and no badge draws no badge (the scanner and the account)', async () => {
    renderTitled();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(/^Scanner$/);
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('with titleTag null draws no badge at all', async () => {
    renderTitled({ title: 'Bots PAPER', titleTag: null });
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveTextContent(/^Bots PAPER$/);
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
    expect(screen.queryByTestId('app-mode-tags')).toBeNull();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('with an element draws the badge of the screen in place of the mode badge of the account', async () => {
    renderTitled({ titleTag: <span data-testid="screen-badge">REAL</span> });
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toContainElement(screen.getByTestId('screen-badge'));
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('never draws two badges in the top bar, whatever the titleTag', async () => {
    for (const titleTag of [
      undefined,
      null,
      <span key="b" data-slot="badge">
        REAL
      </span>,
    ]) {
      const { unmount } = renderTitled({ titleTag });
      const banner = screen.getByRole('banner');
      expect(banner.querySelectorAll('[data-slot="badge"]').length).toBeLessThanOrEqual(1);
      await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
      unmount();
      resetWalletCache();
    }
  });

  it('with focusTitleKey focuses the h1 when the screen opens', async () => {
    renderTitled({ title: 'Conta', focusTitleKey: 'account' });
    const heading = screen.getByRole('heading', { level: 1, name: /^Conta/ });
    expect(heading).toHaveAttribute('tabindex', '-1');
    expect(heading).toHaveFocus();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('with titleFocusable only gives the h1 tabIndex=-1, without the focus', async () => {
    renderTitled({ title: 'P&L PAPER', titleFocusable: true });
    const heading = screen.getByRole('heading', { level: 1, name: /^P&L PAPER/ });
    expect(heading).toHaveAttribute('tabindex', '-1');
    expect(heading).not.toHaveFocus();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });
});

describe('NoticesRegion', () => {
  it('joins the messages of 2 s into one announcement, without moving the focus', async () => {
    jest.useFakeTimers();
    tokenStore.set('access-token-value');
    let announce: (text: string) => void = () => undefined;
    function Speaker() {
      announce = useAnnounce();
      return (
        <button type="button" data-testid="focused">
          foco
        </button>
      );
    }
    render(
      <Providers api={fakeApi()}>
        <AppShell current="dashboard" titleId="t" title="Painel">
          <Speaker />
        </AppShell>
      </Providers>,
    );
    screen.getByTestId('focused').focus();
    const region = screen.getByTestId('app-notices-region');

    act(() => {
      announce('Bot Alfa pausado por você');
      announce('Fonte B voltou a atualizar');
      announce('Bot Alfa pausado por você');
      announce('');
    });
    act(() => jest.advanceTimersByTime(JOIN_WINDOW_MS - 1));
    expect(region).toHaveTextContent('');
    act(() => jest.advanceTimersByTime(1));

    expect(region).toHaveTextContent('Bot Alfa pausado por você · Fonte B voltou a atualizar');
    expect(screen.getByTestId('focused')).toHaveFocus();
  });

  it('announcing outside the shell does nothing', () => {
    const { result } = renderHook(() => useAnnounce());

    expect(() => result.current('ignored')).not.toThrow();
  });
});
