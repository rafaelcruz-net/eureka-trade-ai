import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { messages } from '@/lib/i18n/messages';
import { tokenStore } from '@/lib/auth/token-store';
import { THEME_STORAGE_KEY } from '@/lib/theme/theme';
import { AdminSignIn } from '@/features/auth/AdminSignIn';
import { RestrictedAccess } from '@/features/auth/RestrictedAccess';
import { AdminEntryHeader, BrandMark } from '@/features/layout/AdminEntryHeader';
import { Providers, fakeAdminApi, walletsOf } from '@/test-support';

/**
 * 261210-restyle-v2 U4 (BR4.4; Q4; US4.1, AC4.1.1, AC4.2.2): the header of the screens without the frame. The brand
 * "MemeTrade Admin" with its decorative mark and the "Tema escuro" button, above the central card of the entry and of
 * "Acesso restrito"; the h1, the texts and the test ids of the card stay those of today.
 */
describe('AdminEntryHeader', () => {
  beforeEach(() => tokenStore.clear());

  afterEach(() => {
    window.localStorage.clear();
    document.documentElement.classList.remove('dark');
  });

  it('shows the brand with its decorative mark and the "Tema escuro" button, and no heading', () => {
    render(<AdminEntryHeader />);

    const header = screen.getByRole('banner');
    expect(header).toHaveAttribute('data-testid', 'admin-entry-header');
    expect(header).toHaveTextContent(messages.app.name);
    expect(within(header).getByTestId('admin-brand-mark')).toHaveAttribute('aria-hidden', 'true');
    expect(within(header).getByRole('button', { name: messages.theme.darkToggle })).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    expect(within(header).queryByRole('heading')).toBeNull();
  });

  it('the button of the header switches the theme and keeps the choice', async () => {
    render(<AdminEntryHeader />);

    await userEvent.click(screen.getByRole('button', { name: messages.theme.darkToggle }));

    expect(document.documentElement).toHaveClass('dark');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');
  });

  it('the mark is the graphite primary of the theme with its text color, never a loose color', () => {
    render(<BrandMark className="size-10" />);

    const mark = screen.getByTestId('admin-brand-mark');
    expect(mark).toHaveClass('bg-primary', 'text-primary-foreground', 'size-10');
    expect(mark).toHaveTextContent('M');
  });

  it('sits above the central card of the entry, which keeps its h1 and test ids', async () => {
    render(
      <Providers
        api={fakeAdminApi({ refreshSession: jest.fn(async () => Promise.reject(new Error('no'))) })}
      >
        <AdminSignIn walletsSource={walletsOf([])} />
      </Providers>,
    );

    const header = await screen.findByTestId('admin-entry-header');
    const main = screen.getByTestId('admin-sign-in');
    expect(main).toHaveAttribute('id', 'conteudo');
    expect(header.compareDocumentPosition(main) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(main).not.toContainElement(header);
    expect(within(main).getByRole('heading', { level: 1 })).toHaveTextContent(
      messages.signIn.title,
    );
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByTestId('admin-sign-in-no-wallet')).toBeInTheDocument();
  });

  it('sits above the card of "Acesso restrito", which keeps its h1, its hidden symbol and "Sair"', async () => {
    render(
      <Providers api={fakeAdminApi()}>
        <RestrictedAccess />
      </Providers>,
    );

    const header = await screen.findByTestId('admin-entry-header');
    const main = screen.getByTestId('admin-restricted');
    expect(main).not.toContainElement(header);
    expect(within(header).getByRole('button', { name: 'Tema escuro' })).toBeInTheDocument();
    const h1 = within(main).getByRole('heading', { level: 1 });
    expect(h1).toHaveTextContent(messages.restricted.title);
    expect(h1.querySelector('[aria-hidden="true"]')).toHaveTextContent('⛔');
    expect(screen.getByTestId('admin-restricted-sign-out')).toHaveTextContent('Sair');
  });
});
