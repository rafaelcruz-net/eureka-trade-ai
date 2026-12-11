import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SkipLink } from '@/components/SkipLink';
import { messages } from '@/lib/i18n/messages';
import { tokenStore } from '@/lib/auth/token-store';
import { AdminShell } from '@/features/layout/AdminShell';
import { isCurrent } from '@/features/layout/AdminNav';
import { KILL_SWITCH_OFF, Providers, fakeAdminApi } from '@/test-support';

let mockPath = '/';
jest.mock('next/navigation', () => ({
  usePathname: () => mockPath,
  useRouter: () => ({ push: jest.fn(), replace: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

/**
 * 261206-frontend-redesign U4 (BR4.7, BR4.8, BR4.12; US4.1, AC4.1.2, AC4.1.3): the new frame of the admin. The sidebar
 * navigation keeps its items and test ids with `aria-current` on the current route; below 1280 px the menu button opens
 * the same navigation in a Sheet and the focus returns to it; the top bar has the name of the app, "Administração",
 * the wallet, "Sair" and the note about the data of the guests; the footer closes the page; the skip link is the first
 * focus; and the admin never shows the desktop notice of apps/web.
 */
async function renderShell(path = '/', api = fakeAdminApi()) {
  mockPath = path;
  render(
    <Providers api={api}>
      <AdminShell>
        <h1>Conteúdo</h1>
      </AdminShell>
    </Providers>,
  );
  await screen.findByTestId('admin-navigation');
  return api;
}

describe('the frame of the admin', () => {
  beforeEach(() => tokenStore.clear());

  it('marks the item of the current route with aria-current="page", sub-routes included', async () => {
    await renderShell('/real/tokens');

    const nav = screen.getByTestId('admin-navigation');
    expect(within(nav).getByTestId('admin-nav-real')).toHaveAttribute('aria-current', 'page');
    expect(within(nav).getByTestId('admin-nav-status')).not.toHaveAttribute('aria-current');
    expect(within(nav).getAllByRole('link', { current: 'page' })).toHaveLength(1);
  });

  it('marks "Estado" only on the home and never a prefix of another item', () => {
    expect(isCurrent('/', '/')).toBe(true);
    expect(isCurrent('/', '/convites')).toBe(false);
    expect(isCurrent('/kill-switch', '/real/kill-switch')).toBe(false);
    expect(isCurrent('/pedidos', '/pedidos/novo')).toBe(true);
    expect(isCurrent('/real', null)).toBe(false);
  });

  it('opens the navigation in a Sheet from the menu button, with the focus on the first item', async () => {
    await renderShell('/convites');
    await userEvent.click(screen.getByTestId('admin-menu-button'));

    const sheet = screen.getByRole('dialog', { name: messages.app.navigation });
    expect(sheet).toHaveAttribute('data-testid', 'admin-menu-sheet');
    expect(within(sheet).getByRole('link', { name: 'Estado' })).toHaveFocus();
    expect(within(sheet).getByRole('link', { name: 'Convites' })).toHaveAttribute(
      'aria-current',
      'page',
    );
    // The copy in the panel has no test ids, so every id of today stays unique.
    expect(screen.getAllByTestId('admin-nav-invites')).toHaveLength(1);
  });

  it('closes the Sheet with Esc and returns the focus to the menu button', async () => {
    await renderShell();
    const button = screen.getByTestId('admin-menu-button');
    await userEvent.click(button);

    await userEvent.keyboard('{Escape}');
    await act(async () => new Promise((resolve) => setTimeout(resolve, 0)));

    expect(screen.queryByTestId('admin-menu-sheet')).toBeNull();
    expect(button).toHaveFocus();
  });

  it('closes the Sheet when an item is chosen', async () => {
    await renderShell();
    await userEvent.click(screen.getByTestId('admin-menu-button'));

    const sheet = screen.getByTestId('admin-menu-sheet');
    await userEvent.click(within(sheet).getByRole('link', { name: 'Feedback' }));

    expect(screen.queryByTestId('admin-menu-sheet')).toBeNull();
  });

  it('shows the name of the app, "Administração", the wallet, "Sair" and the note in the top bar', async () => {
    await renderShell();

    expect(screen.getByTestId('admin-app-name')).toHaveTextContent('MemeTrade Admin');
    const header = screen.getByRole('banner');
    expect(within(header).getByText('Administração')).toBeInTheDocument();
    // The wallet of the session (empty after a renewal by cookie, as today) sits beside "Sair".
    expect(within(header).getByTestId('admin-wallet')).toBeInTheDocument();
    expect(within(header).getByTestId('admin-sign-out')).toHaveTextContent('Sair');
    expect(within(header).getByTestId('admin-no-personal-data')).toHaveTextContent(
      messages.app.noPersonalData,
    );
  });

  it('keeps the content in main#conteudo and the footer at the end of the page', async () => {
    await renderShell();

    const main = screen.getByRole('main');
    expect(main).toHaveAttribute('id', 'conteudo');
    const footer = screen.getByTestId('site-footer');
    expect(main.compareDocumentPosition(footer) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(within(footer).getByTestId('site-footer-terms-link')).toHaveAttribute('href', '/termos');
  });

  it('never shows the desktop notice of apps/web', async () => {
    await renderShell();

    expect(screen.queryByTestId('desktop-only-notice')).toBeNull();
  });

  // 261210-restyle-v2 U4 (BR4.1; Q2; US4.1, AC4.1.1): the "Tema escuro" button in the top bar, beside "Sair".
  it('puts the "Tema escuro" button in the top bar, which switches the theme of the page', async () => {
    await renderShell();

    const header = screen.getByRole('banner');
    const toggle = within(header).getByRole('button', { name: messages.theme.darkToggle });
    expect(toggle).toHaveAttribute('aria-pressed', 'false');
    expect(screen.getAllByTestId('theme-toggle')).toHaveLength(1);

    await userEvent.click(toggle);
    expect(document.documentElement).toHaveClass('dark');
    expect(toggle).toHaveAttribute('aria-pressed', 'true');
    document.documentElement.classList.remove('dark');
    window.localStorage.clear();
  });

  it('keeps the h1 on the screen, never in the top bar (Q2)', async () => {
    await renderShell();

    const header = screen.getByRole('banner');
    expect(within(header).queryByRole('heading')).toBeNull();
    expect(within(screen.getByRole('main')).getByRole('heading', { level: 1 })).toHaveTextContent(
      'Conteúdo',
    );
  });

  // 261210-restyle-v2 U4 (BR4.2; artboard AdminNav): the active item in --muted with --foreground in bold, icons hidden.
  it('draws the active item of the menu in --muted with bold --foreground, and the icons hidden and without text', async () => {
    await renderShell('/convites');

    const nav = screen.getByTestId('admin-navigation');
    const active = within(nav).getByTestId('admin-nav-invites');
    expect(active).toHaveClass('bg-muted', 'text-foreground', 'font-semibold');
    expect(active).not.toHaveClass('bg-primary');
    const other = within(nav).getByTestId('admin-nav-status');
    expect(other).toHaveClass('text-text-secondary', 'font-normal');
    expect(other).not.toHaveClass('bg-muted');
    for (const link of within(nav).getAllByRole('link')) {
      const icon = link.querySelector('svg');
      expect(icon).toHaveAttribute('aria-hidden', 'true');
      expect(icon?.textContent).toBe('');
    }
    expect(within(nav).getByTestId('admin-nav-status').textContent).toBe('Estado');
  });

  it('shows the graphite mark of the brand beside the name of the app in the sidebar', async () => {
    await renderShell();

    const sidebar = screen.getByTestId('admin-sidebar');
    expect(within(sidebar).getByTestId('admin-brand-mark')).toHaveAttribute('aria-hidden', 'true');
    expect(within(sidebar).getByTestId('admin-app-name')).toHaveTextContent(/^MemeTrade Admin$/);
  });

  it('shows the kill switch banner as an Alert, with the state in text', async () => {
    await renderShell(
      '/',
      fakeAdminApi({
        getKillSwitch: jest.fn(async () => ({ ...KILL_SWITCH_OFF, state: 'ON' as const })),
      }),
    );

    const banner = await screen.findByTestId('kill-switch-banner');
    expect(banner).toHaveAttribute('role', 'status');
    expect(banner).toHaveAttribute('data-slot', 'alert');
    expect(banner).toHaveClass('border-l-destructive');
    expect(banner).toHaveTextContent(messages.banner.on);
  });
});

describe('the skip link', () => {
  it('leads to main#conteudo, hidden until it receives the focus', async () => {
    render(<SkipLink />);

    const link = screen.getByRole('link', { name: 'Pular para o conteúdo' });
    expect(link).toHaveAttribute('href', '#conteudo');
    expect(link).toHaveAttribute('data-testid', 'admin-skip-to-content');
    expect(link).toHaveClass('sr-only', 'focus:not-sr-only');
    await userEvent.tab();
    expect(link).toHaveFocus();
  });
});
