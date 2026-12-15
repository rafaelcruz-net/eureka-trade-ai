import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SkipLink } from '@/components/SkipLink';
import { messages } from '@/lib/i18n/messages';
import { tokenStore } from '@/lib/auth/token-store';
import type { AdminDataRequest } from '@/lib/api/admin-api';
import { AdminDataRequestDetail } from '@/features/data-requests/AdminDataRequestDetail';
import { RealLabel, RealSection } from '@/features/real/components/RealSection';
import { AdminSessionGate, AdminShell } from '@/features/layout/AdminShell';
import { isCurrent } from '@/features/layout/AdminNav';
import { KILL_SWITCH_OFF, Providers, fakeAdminApi, screenCalls } from '@/test-support';

/** A data request of an access, for the dynamic title of its detail. */
const DATA_REQUEST: AdminDataRequest = {
  requestId: 'req-1',
  type: 'ACCESS',
  status: 'RECEIVED',
  origin: 'ACCOUNT',
  receivedAt: '2026-11-01T12:00:00Z',
  dueAt: '2026-11-16T12:00:00Z',
  details: 'Texto do pedido',
  userId: 'user-1',
  contact: null,
  response: null,
  refusalReason: null,
  identityVerified: false,
  verification: null,
  accessSummary: null,
  accessSummaryPreview: null,
  replySentAt: null,
  overdue: false,
  dueSoon: false,
  accountAnonymized: false,
};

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
      <AdminShell title="Conteúdo" titleId="content-title">
        <p>conteúdo</p>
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

  // 261213-canvas-fidelity U5 (Q1; BR1.1; BR12.1 table): "Administração" leaves the top bar and stays in the menu.
  it('shows the name of the app and "Administração" in the menu, and the wallet, "Sair" and the note in the top bar', async () => {
    await renderShell();

    expect(screen.getByTestId('admin-app-name')).toHaveTextContent('MemeTrade Admin');
    const header = screen.getByRole('banner');
    expect(within(header).queryByText('Administração')).toBeNull();
    expect(screen.queryByTestId('admin-area')).toBeNull();
    expect(
      within(screen.getByTestId('admin-sidebar')).getByText('Administração'),
    ).toBeInTheDocument();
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

  // 261213-canvas-fidelity U1 (contract C4; BR2.1, BR2.10): the decision Q2 of the restyle-v2 is reversed by the canvas
  // fidelity: the h1 of the screen is in the top bar now, drawn by the frame, and the main has none.
  // 261213-canvas-fidelity U5 (Q1; BR1.1; BR12.1 table): "Administração" no longer sits below the h1 of the top bar.
  it('draws the single h1 in the top bar, without "Administração" in the top bar, and none in the main', async () => {
    await renderShell();

    const header = screen.getByRole('banner');
    const heading = within(header).getByRole('heading', { level: 1 });
    expect(heading).toHaveTextContent('Conteúdo');
    expect(heading).toHaveAttribute('id', 'content-title');
    expect(within(screen.getByRole('main')).queryByRole('heading', { level: 1 })).toBeNull();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('main')).toHaveAttribute('aria-labelledby', 'content-title');
    expect(screen.queryByTestId('admin-area')).toBeNull();
    expect(within(header).queryByText(messages.app.area)).toBeNull();
  });

  // 261213-canvas-fidelity U5 (BR1.4; deviation nº 17): the note about the data of the guests describes the h1.
  it('links the note about the data of the guests to the h1 as its description, right below its line', async () => {
    await renderShell();

    const heading = screen.getByRole('heading', { level: 1 });
    const note = screen.getByTestId('admin-no-personal-data');
    expect(note).toHaveAttribute('id', 'admin-no-personal-data-note');
    expect(heading).toHaveAttribute('aria-describedby', 'admin-no-personal-data-note');
    expect(heading).toHaveAccessibleDescription(messages.app.noPersonalData);
    expect(heading.compareDocumentPosition(note) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(note).toHaveClass('text-muted-foreground');
  });

  it('keeps the content up to 1180 px', async () => {
    await renderShell();

    expect(screen.getByRole('main')).toHaveClass('max-w-[73.75rem]');
  });

  // 261213-canvas-fidelity U5 (NFR13.2): the frame alone reads only the PAPER kill switch.
  it('reads only the kill switch of the banner, with no style attribute', async () => {
    const api = await renderShell();
    await act(async () => new Promise((resolve) => setTimeout(resolve, 0)));

    expect(screenCalls(api)).toEqual(['getKillSwitch']);
    expect(document.body.querySelectorAll('[style]')).toHaveLength(0);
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

/**
 * 261213-canvas-fidelity U1 (contract C4; BR2.1, BR2.4, BR2.9 to BR2.11; NFR12.7; artboards AdminTop and AdminNav): the
 * frame of the admin draws the h1 of every screen, the REAL label inside it, the dynamic title of a data request with
 * the focus when it loads, the two rows below 1280 px, the NavItem of the kit and no style attribute.
 */
describe('the h1 of the admin in the frame', () => {
  beforeEach(() => tokenStore.clear());

  it('draws the dynamic title of a data request and focuses it when the request loads', async () => {
    mockPath = '/pedidos/req-1';
    let answer: (request: AdminDataRequest) => void = () => undefined;
    const api = fakeAdminApi({
      getDataRequest: jest.fn(() => new Promise<AdminDataRequest>((resolve) => (answer = resolve))),
    });
    render(
      <Providers api={api}>
        <AdminSessionGate>
          <AdminDataRequestDetail requestId="req-1" timeZone="UTC" />
        </AdminSessionGate>
      </Providers>,
    );

    const loading = await screen.findByRole('heading', { level: 1 });
    expect(loading).toHaveTextContent(messages.dataRequests.title);
    expect(loading).toHaveAttribute('id', 'data-request-title');
    expect(loading).not.toHaveFocus();
    await act(async () => answer(DATA_REQUEST));
    await screen.findByTestId('data-request-detail');
    const ready = screen.getByRole('heading', { level: 1 });
    expect(ready).toHaveTextContent(
      messages.dataRequests.detailTitle(messages.dataRequests.types.ACCESS ?? 'ACCESS'),
    );
    expect(ready).toHaveFocus();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  it('puts the REAL label inside the h1 of the screens of the REAL section', async () => {
    mockPath = '/real/tokens';
    render(
      <Providers api={fakeAdminApi()}>
        <RealSection title="REAL · Tokens bloqueados" testId="admin-real-tokens">
          <p>conteúdo</p>
        </RealSection>
      </Providers>,
    );

    const heading = await screen.findByRole('heading', { level: 1 });
    expect(heading).toHaveAttribute('id', 'admin-real-tokens-title');
    expect(heading).toContainElement(screen.getByTestId('admin-real-badge'));
    expect(screen.getByRole('banner')).toContainElement(heading);
    expect(screen.getByTestId('admin-real-tokens')).toHaveAttribute(
      'aria-labelledby',
      'admin-real-tokens-title',
    );
  });

  it('below 1280 px has two rows, the menu and the h1 first, never sticky below 1280 px', async () => {
    await renderShell();

    const bar = screen.getByTestId('admin-top-bar');
    expect(bar).not.toHaveClass('sticky');
    expect(bar).toHaveClass('xl:sticky', 'flex-wrap');
    const row = screen.getByTestId('admin-top-title-row');
    expect(row).toHaveClass('basis-full', 'xl:basis-auto');
    expect(row).toContainElement(screen.getByTestId('admin-menu-button'));
    expect(row).toContainElement(screen.getByRole('heading', { level: 1 }));
    const actions = screen.getByTestId('admin-top-actions');
    expect(actions).toContainElement(screen.getByTestId('theme-toggle'));
    expect(actions).toContainElement(screen.getByTestId('admin-sign-out'));
    expect(within(screen.getByRole('banner')).getAllByTestId('admin-sign-out')).toHaveLength(1);
  });

  it('draws each item of the menu with the NavItem of the kit and aria-current on the route', async () => {
    await renderShell('/metas');

    const item = within(screen.getByTestId('admin-navigation')).getByTestId('admin-nav-beta-goals');
    expect(item).toHaveAttribute('aria-current', 'page');
    expect(item).toHaveClass('min-h-11', 'text-base', 'bg-muted');
    expect(item.querySelector('svg')).toHaveAttribute('stroke-width', '1.8');
  });

  it('renders the AdminLayout with its h1, badge, menu and top bar without any style attribute (NFR12.7)', async () => {
    mockPath = '/real';
    const { container } = render(
      <Providers api={fakeAdminApi()}>
        <AdminShell title="REAL · Usuários" titleId="t" titleTag={<RealLabel />}>
          <p>conteúdo</p>
        </AdminShell>
      </Providers>,
    );
    await screen.findByTestId('admin-navigation');

    expect(container.querySelectorAll('[style]')).toHaveLength(0);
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
