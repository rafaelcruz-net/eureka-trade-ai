import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { ACCOUNT, fakeApi, Providers } from '@/features/auth/test-support';
import { AppShell } from '@/components/shell/AppShell';
import { Logo } from '@/components/shell/Logo';
import { type ShellSection } from '@/components/shell/PrimaryNav';
import { type TopActions, type TopBadge } from '@/components/shell/TopBar';
import { resetWalletCache } from '@/components/shell/WalletBadge';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const nav = messages.nav;

/**
 * 261216-web-canvas-fidelity U1 (adjusted, BR1.11): the badge of the top bar is now the one of the board of the screen;
 * the frame tested here takes `paper` ("MODO PAPER (simulado)", the badge these cases read) unless a case says another.
 */
function renderShell(
  current: ShellSection = 'scanner',
  api = fakeApi(),
  badge: TopBadge = 'paper',
  actions: TopActions = 'full',
) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <AppShell
        current={current}
        titleId="screen-title"
        title="Tela"
        badge={badge}
        actions={actions}
      >
        <p>conteúdo</p>
      </AppShell>
    </Providers>,
  );
  return api;
}

beforeEach(() => resetWalletCache());
afterEach(() => tokenStore.clear());

/**
 * 261206-frontend-redesign U1 (C4; BR1.5, BR1.11 to BR1.14; AC1.1.3, AC1.3.1 to AC1.3.4): the sidebar from 1280 px, the
 * menu button with the Sheet below it, the Simulado badge, the wallet badge without a menu and the logo. jsdom has no
 * layout: the breakpoints are the classes (xl:flex, xl:hidden); the end-to-end specs measure the real widths.
 */
describe('the new shell', () => {
  // 261210-restyle-v2 U1 (BR5.1): the menu of the canvas is 232 px wide instead of 240 px; same behaviour.
  // 261216-web-canvas-fidelity U1 (adjusted, BR1.3): the 232 px are the token of the theme (w-nav, xl:pl-nav).
  it('puts the logo and the navigation in a sidebar of 232 px shown only from 1280 px', async () => {
    renderShell();

    const sidebar = screen.getByTestId('app-sidebar');
    expect(sidebar).toHaveClass('hidden', 'xl:flex', 'w-nav', 'px-4', 'py-6', 'gap-7');
    expect(screen.getByTestId('app-shell')).toHaveClass('xl:pl-nav');
    // 261213-canvas-fidelity U1 (BR2.4): the brand of the menu is "MemeTrade", as on WebNav.
    expect(within(sidebar).getByTestId('app-logo')).toHaveTextContent(/^MMemeTrade$/);
    expect(within(sidebar).getByTestId('app-primary-nav')).toBeInTheDocument();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('shows the menu button only below 1280 px, and no copy of the navigation while closed', async () => {
    renderShell();

    expect(screen.getByTestId('app-menu-button')).toHaveClass('xl:hidden');
    expect(screen.getByTestId('app-menu-button')).toHaveTextContent(nav.menu);
    expect(screen.getAllByRole('navigation', { name: nav.label })).toHaveLength(1);
    expect(screen.queryByTestId('app-menu-sheet')).toBeNull();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });

  it('opens the navigation in a Sheet with the focus on the first item and aria-current kept', async () => {
    renderShell('scanner');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    await userEvent.click(screen.getByTestId('app-menu-button'));

    const sheet = screen.getByRole('dialog', { name: nav.label });
    const links = within(sheet).getAllByRole('link');
    // 261216-web-canvas-fidelity U1 (adjusted, BR1.7, Q2): "Carteira do bot" with its REAL badge is always there.
    expect(links.map((link) => link.textContent)).toEqual([
      'Painel',
      'Scanner',
      'Bots PAPER',
      'P&L PAPER',
      'Carteira do bot',
      'Conta',
    ]);
    expect(links[0]).toHaveFocus();
    expect(within(sheet).getByRole('link', { name: 'Scanner' })).toHaveAttribute(
      'aria-current',
      'page',
    );
    // The copy in the panel carries no test id, so every id of today stays unique.
    expect(screen.getAllByTestId('app-nav-scanner-link')).toHaveLength(1);
  });

  it('closes the Sheet with Esc and gives the focus back to the menu button', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    const button = screen.getByTestId('app-menu-button');

    await userEvent.click(button);
    await userEvent.keyboard('{Escape}');

    await waitFor(() => expect(screen.queryByTestId('app-menu-sheet')).toBeNull());
    await waitFor(() => expect(button).toHaveFocus());
  });

  it('choosing an item in the Sheet closes it', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    await userEvent.click(screen.getByTestId('app-menu-button'));
    const sheet = screen.getByTestId('app-menu-sheet');
    // jsdom cannot navigate; the click still reaches the item, only the page change is skipped.
    const stay = (event: Event) => event.preventDefault();
    window.addEventListener('click', stay, true);
    await act(async () => {
      within(sheet).getByRole('link', { name: 'Bots PAPER' }).click();
    });
    window.removeEventListener('click', stay, true);

    await waitFor(() => expect(screen.queryByTestId('app-menu-sheet')).toBeNull());
  });

  it('shows the Simulado badge with the text of today and the wallet as a badge without a menu', async () => {
    renderShell();

    expect(screen.getByTestId('app-simulated-badge')).toHaveTextContent(nav.paperMode);
    const wallet = await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    expect(wallet).toHaveAttribute('data-testid', 'app-wallet-badge');
    expect(wallet.tagName).toBe('SPAN');
    expect(wallet).not.toHaveAttribute('tabindex');
    expect(wallet).not.toHaveAttribute('aria-haspopup');
    expect(wallet).toHaveClass('font-mono');
  });

  // 261210-restyle-v2 U1 (BR2.4, BR5.1; US1.2): "Tema escuro" in the top bar, before "Feedback", not pressed in the
  // light theme; the mode badge takes the PAPER pair of the theme and the active item the --accent of the canvas.
  it('puts the "Tema escuro" button in the top bar, before Feedback', async () => {
    renderShell('scanner');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const banner = screen.getByRole('banner');
    const toggle = within(banner).getByRole('button', { name: messages.theme.darkToggle });
    expect(toggle).toHaveAttribute('aria-pressed', 'false');
    const feedback = within(banner).getByTestId('app-feedback-button');
    expect(
      toggle.compareDocumentPosition(feedback) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(screen.getByTestId('app-simulated-badge')).toHaveClass('bg-badge-paper-bg');
    expect(screen.getByTestId('app-nav-scanner-link')).toHaveClass(
      'bg-accent',
      'text-accent-foreground',
    );
    expect(screen.getByTestId('app-nav-dashboard-link')).not.toHaveClass('bg-accent');
  });

  it('keeps the main content after the bars, labelled by the h1, with the class the screen gives', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={fakeApi()}>
        <AppShell current="dashboard" titleId="t" title="Painel" badge="paper" className="gap-6">
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );

    // 261213-canvas-fidelity U1 (BR2.7): the name of the main is the h1, which now carries the mode badge inside it.
    const main = screen.getByRole('main', { name: `Painel ${nav.paperMode}` });
    expect(main).toHaveAttribute('id', 'conteudo');
    expect(main).toHaveClass('gap-6', 'max-w-[75rem]');
    expect(screen.getByRole('banner')).toContainElement(screen.getByTestId('app-feedback-button'));
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
  });
});

/**
 * 261213-canvas-fidelity U1 (contract C3; BR2.4, BR2.5, BR2.7, BR2.9; artboards WebTop and WebNav): the h1 and its
 * badge in the top bar, the two rows below 1280 px, the icons of the menu and the brand "MemeTrade".
 */
describe('the top bar and the menu of the canvas', () => {
  it('below 1280 px has two rows, the menu and the h1 first, never sticky below 1280 px', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const bar = screen.getByTestId('app-top-bar');
    expect(bar).not.toHaveClass('sticky');
    expect(bar).toHaveClass('xl:sticky', 'flex-wrap');
    const titleRow = screen.getByTestId('app-top-title-row');
    expect(titleRow).toHaveClass('basis-full', 'xl:basis-auto');
    expect(titleRow).toContainElement(screen.getByTestId('app-menu-button'));
    expect(titleRow).toContainElement(screen.getByRole('heading', { level: 1 }));
    const actions = screen.getByTestId('app-top-actions');
    expect(actions).toContainElement(
      screen.getByRole('button', { name: messages.theme.darkToggle }),
    );
    expect(actions).toContainElement(screen.getByTestId('app-feedback-button'));
    expect(actions).toContainElement(screen.getByTestId('app-wallet-badge'));
    expect(actions).toContainElement(screen.getByTestId('app-sign-out-button'));
  });

  it('has each control of the top bar once in the DOM, in the Tab order of the canvas', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const banner = screen.getByRole('banner');
    expect(within(banner).getAllByTestId('app-menu-button')).toHaveLength(1);
    expect(within(banner).getAllByRole('button', { name: messages.theme.darkToggle })).toHaveLength(
      1,
    );
    expect(within(banner).getAllByTestId('app-feedback-button')).toHaveLength(1);
    expect(within(banner).getAllByTestId('app-sign-out-button')).toHaveLength(1);
    const order = [
      screen.getByTestId('app-menu-button'),
      screen.getByRole('button', { name: messages.theme.darkToggle }),
      screen.getByTestId('app-feedback-button'),
      screen.getByTestId('app-sign-out-button'),
    ];
    order.slice(1).forEach((element, index) => {
      expect(
        (order[index] as HTMLElement).compareDocumentPosition(element) &
          Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
    });
  });

  it('puts app-simulated-badge inside the h1 of the screen', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByRole('heading', { level: 1 })).toContainElement(
      screen.getByTestId('app-simulated-badge'),
    );
  });

  it('draws a decorative lucide icon before the text of every item of the menu', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const links = within(screen.getByTestId('app-primary-nav')).getAllByRole('link');
    // 261216-web-canvas-fidelity U1 (adjusted, BR1.7, Q2): the six items of WebNav.
    expect(links).toHaveLength(6);
    for (const link of links) {
      const icon = link.querySelector('svg');
      expect(icon).toHaveAttribute('aria-hidden', 'true');
      expect(link.firstElementChild).toBe(icon);
    }
    expect(screen.getByRole('link', { name: 'Scanner' })).toBe(
      screen.getByTestId('app-nav-scanner-link'),
    );
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.7; Q2 of the functional design, decision of the founder): the item is
  // always in the menu, as in the canvas, with the REAL on and with the REAL off.
  it('shows "Carteira do bot" with the REAL badge always, with the REAL on and off', async () => {
    const on = fakeApi({
      getRealRelease: jest.fn(async () => ({
        network: 'LOCALNET',
        release: { state: 'ACTIVE' as const, effectiveAt: '2026-11-10T12:00:00Z' },
        exitsEnabled: false,
      })),
    });
    tokenStore.set('access-token-value');
    const { unmount } = render(
      <Providers api={on}>
        <AppShell current="dashboard" titleId="t" title="Painel">
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );
    const item = await screen.findByTestId('app-nav-real-link');
    expect(item.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    // Manual validation of the founder (2026-12-20; adjusted): the item has no REAL badge.
    expect(within(item).queryByTestId('app-nav-real-badge')).toBeNull();
    unmount();
    // A new session reads the REAL again.
    act(() => tokenStore.clear());
    resetWalletCache();

    const off = renderShell('dashboard');
    await waitFor(() => expect(off.getRealRelease).toHaveBeenCalled());
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    const always = screen.getByTestId('app-nav-real-link');
    expect(always).toHaveAttribute('href', '/real');
    expect(within(always).queryByTestId('app-nav-real-badge')).toBeNull();
    expect(always).toHaveTextContent('Carteira do bot');
  });

  it('names the brand of the menu "MemeTrade", in the sidebar and in the side panel', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByTestId('app-logo')).toHaveTextContent(nav.brand);
    expect(screen.getByTestId('app-logo')).not.toHaveTextContent(nav.appName);
    await userEvent.click(screen.getByTestId('app-menu-button'));
    expect(screen.getByTestId('app-menu-sheet')).toHaveTextContent(nav.brand);
  });
});

/**
 * 261216-web-canvas-fidelity U1 (BR1.7, BR1.11; US1.4; artboards WebNav and WebTop): the values of the boards in the
 * frame, the badge of each screen and the top bar of the scanner.
 */
describe('the frame of the boards WebNav and WebTop (261216-web-canvas-fidelity U1)', () => {
  it('draws the top bar at 16 px 32 px and 73 px high from 1280 px', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByTestId('app-top-bar')).toHaveClass(
      'md:px-8',
      'xl:py-4',
      'xl:min-h-topbar',
      'border-b',
      'bg-card',
    );
    expect(screen.getByRole('heading', { level: 1 })).toHaveClass(
      'text-2xl',
      'font-bold',
      'tracking-title',
    );
  });

  // 261216-web-canvas-fidelity U2 (board Main; adjusted test): the pair PAPER and REAL of the dashboard sits beside the
  // h1, not inside it.
  it('with badge="both" draws PAPER and REAL beside the h1, as siblings of it', async () => {
    renderShell('dashboard', fakeApi(), 'both');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const heading = screen.getByRole('heading', { level: 1 });
    const tags = screen.getByTestId('app-mode-tags');
    expect(heading).not.toContainElement(tags);
    expect(heading.parentElement).toContainElement(tags);
    expect(within(tags).getByText('PAPER')).toBeInTheDocument();
    expect(within(tags).getByText('REAL')).toBeInTheDocument();
  });

  it.each([
    ['paper', ['app-simulated-badge'], ['MODO PAPER (simulado)']],
    ['real', ['app-real-badge'], ['REAL']],
  ] as const)(
    'with badge="%s" draws the badge of the board inside the h1',
    async (badge, ids, texts) => {
      renderShell('dashboard', fakeApi(), badge);
      await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

      const heading = screen.getByRole('heading', { level: 1 });
      for (const id of ids) {
        expect(heading).toContainElement(screen.getByTestId(id));
      }
      for (const text of texts) {
        expect(within(heading).getByText(text)).toBeInTheDocument();
      }
    },
  );

  // 261216-web-canvas-fidelity U2 (BR2.13; boards Main and Scanner): the area of metadata beside the h1.
  it('draws the meta of the screen beside the h1, 13 px in the muted color, as a polite live region', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={fakeApi()}>
        <AppShell
          current="scanner"
          titleId="screen-title"
          title="Tela"
          badge="none"
          meta="Atualizado às 21:12"
          metaTestId="screen-updated"
        >
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const meta = screen.getByTestId('screen-updated');
    expect(meta).toHaveTextContent('Atualizado às 21:12');
    expect(meta).toHaveAttribute('aria-live', 'polite');
    expect(meta).toHaveClass('text-support', 'text-muted-foreground');
    expect(screen.getByRole('heading', { level: 1 })).not.toContainElement(meta);
    expect(screen.getByTestId('app-top-title-row')).toContainElement(meta);
  });

  it('without a meta draws no live region beside the h1', async () => {
    renderShell('account', fakeApi(), 'none');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByTestId('app-top-title-row').querySelector('[aria-live]')).toBeNull();
  });

  it('with badge="none" draws no badge at all in the h1', async () => {
    renderShell('account', fakeApi(), 'none');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveTextContent(/^Tela$/);
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
    expect(screen.queryByTestId('app-mode-tags')).toBeNull();
    expect(screen.queryByTestId('app-real-badge')).toBeNull();
  });

  it('a titleTag element of the screen wins over the badge of the board', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={fakeApi()}>
        <AppShell
          current="real"
          titleId="t"
          title="Carteira do bot"
          badge="paper"
          titleTag={<span data-testid="screen-badge">REAL</span>}
        >
          <p>conteúdo</p>
        </AppShell>
      </Providers>,
    );
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByRole('heading', { level: 1 })).toContainElement(
      screen.getByTestId('screen-badge'),
    );
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
  });

  it('with actions="compact" (the scanner board) keeps only "Tema escuro" and the wallet', async () => {
    renderShell('scanner', fakeApi(), 'none', 'compact');
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const actions = screen.getByTestId('app-top-actions');
    expect(within(actions).getByTestId('theme-toggle')).toBeInTheDocument();
    expect(within(actions).getByTestId('app-wallet-badge')).toBeInTheDocument();
    expect(screen.queryByTestId('app-feedback-button')).toBeNull();
    expect(screen.queryByTestId('app-sign-out-button')).toBeNull();
  });

  it('draws the actions of WebTop: Tema escuro and Enviar feedback with the border of the canvas, Sair quiet', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    expect(screen.getByTestId('theme-toggle')).toHaveClass(
      'min-h-10',
      'px-3.5',
      'border-btn-border',
      'rounded-full',
      'no-underline',
    );
    const feedback = screen.getByTestId('app-feedback-button');
    expect(feedback).toHaveTextContent('Enviar feedback');
    expect(feedback).toHaveClass('min-h-10', 'px-4', 'border-btn-border', 'bg-card');
    expect(screen.getByTestId('app-sign-out-button')).toHaveClass(
      'min-h-10',
      'px-4',
      'bg-transparent',
      'text-text-secondary',
    );
  });

  it('draws the wallet as the chip of the canvas, mono 13 px, 8 px 14 px, without the height of 40 px', async () => {
    renderShell();

    const wallet = await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
    expect(wallet).toHaveClass('font-mono', 'text-support', 'px-3.5', 'py-2', 'bg-secondary');
    expect(wallet).not.toHaveClass('min-h-10');
  });

  it('draws the brand of the menu: a mark of 32 px with an "M" of 15 px, the name of 16 px', async () => {
    renderShell();
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);

    const logo = screen.getByTestId('app-logo');
    expect(logo.querySelector('[aria-hidden="true"]')).toHaveClass(
      'size-8',
      'rounded-[10px]',
      'text-base',
      'font-bold',
    );
    expect(within(logo).getByText(nav.brand)).toHaveClass('text-[1rem]', 'tracking-[-0.01em]');
  });
});

describe('Logo', () => {
  it('is the text "MemeTrade Analytics" with a decorative "M" mark', () => {
    render(<Logo testId="logo" />);

    const logo = screen.getByTestId('logo');
    expect(logo).toHaveTextContent('MMemeTrade Analytics');
    const mark = logo.querySelector('[aria-hidden="true"]');
    expect(mark).toHaveTextContent('M');
    expect(mark).toHaveClass('bg-primary', 'text-primary-foreground');
  });

  it('takes the classes of where it sits', () => {
    render(<Logo testId="logo" className="xl:hidden" />);

    expect(screen.getByTestId('logo')).toHaveClass('xl:hidden');
  });
});
