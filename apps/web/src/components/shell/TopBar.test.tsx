import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { ACCOUNT, fakeApi, Providers } from '@/features/auth/test-support';
import { AppShell } from '@/components/shell/AppShell';
import { Logo } from '@/components/shell/Logo';
import { type ShellSection } from '@/components/shell/PrimaryNav';
import { resetWalletCache } from '@/components/shell/WalletBadge';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const nav = messages.nav;

function renderShell(current: ShellSection = 'scanner', api = fakeApi()) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <AppShell current={current} titleId="screen-title">
        <h1 id="screen-title">Tela</h1>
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
  // 261210-restyle-v2 U1 (BR5.1): the menu of the canvas is 232 px wide (w-58) instead of 240 px; same behaviour.
  it('puts the logo and the navigation in a sidebar of 232 px shown only from 1280 px', async () => {
    renderShell();

    const sidebar = screen.getByTestId('app-sidebar');
    expect(sidebar).toHaveClass('hidden', 'xl:flex', 'w-58');
    expect(screen.getByTestId('app-shell')).toHaveClass('xl:pl-58');
    expect(within(sidebar).getByTestId('app-logo')).toHaveTextContent(nav.appName);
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
    expect(links.map((link) => link.textContent)).toEqual([
      'Painel',
      'Scanner',
      'Bots PAPER',
      'P&L PAPER',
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
        <AppShell current="dashboard" titleId="t" className="gap-6">
          <h1 id="t">Painel</h1>
        </AppShell>
      </Providers>,
    );

    const main = screen.getByRole('main', { name: 'Painel' });
    expect(main).toHaveAttribute('id', 'conteudo');
    expect(main).toHaveClass('gap-6', 'max-w-[75rem]');
    expect(screen.getByRole('banner')).toContainElement(screen.getByTestId('app-feedback-button'));
    await screen.findByText(`Carteira ${ACCOUNT.walletAddressMasked}`);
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
