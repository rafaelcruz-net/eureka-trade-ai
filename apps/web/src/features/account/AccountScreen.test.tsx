import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { AccountScreen } from '@/features/account/AccountScreen';
import { ACCOUNT, fakeApi, Providers } from '@/features/auth/test-support';
import AccountPage from '@/app/conta/page';

const replace = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => new URLSearchParams(),
}));

const text = messages.account;

function renderAccount(api = fakeApi(), timeZone = 'America/Sao_Paulo') {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <AccountScreen timeZone={timeZone} />
    </Providers>,
  );
  return api;
}

describe('Account screen /conta', () => {
  beforeEach(() => {
    replace.mockReset();
    tokenStore.clear();
  });

  // 261216-web-canvas-fidelity U3 (BR3.9, BR3.16; Q9; WebConta): the provider and the session left the account; the
  // three boxes are Carteira, "Conta criada em" and "Termos aceitos". The cases "the provider and the session end" and
  // "converts the session end to the browser time zone" became the two cases below.
  it('shows the loading state and then the three boxes: the wallet, the creation of the account and the terms', async () => {
    renderAccount();

    expect(screen.getByTestId('account-loading')).toHaveTextContent(text.loading);
    expect(await screen.findByTestId('account-wallet')).toHaveTextContent('TestW…1111');
    const details = screen.getByTestId('account-details');
    expect(
      within(details)
        .getAllByRole('term')
        .map((term) => term.textContent),
    ).toEqual(['Carteira', 'Conta criada em', 'Termos aceitos']);
    // 2026-10-12T14:30:00Z is 12/10/2026 in São Paulo.
    expect(screen.getByTestId('account-created-at')).toHaveTextContent('12/10/2026');
    expect(screen.queryByTestId('account-provider')).toBeNull();
    expect(screen.queryByTestId('account-session')).toBeNull();
  });

  it('converts the creation of the account to the day of the browser time zone', async () => {
    renderAccount(
      fakeApi({
        getAccount: jest.fn(async () => ({ ...ACCOUNT, createdAt: '2026-10-12T01:30:00Z' })),
      }),
      'America/Sao_Paulo',
    );

    // 01:30 UTC is still the 11th in São Paulo (UTC-3).
    expect(await screen.findByTestId('account-created-at')).toHaveTextContent('11/10/2026');
    expect(screen.getByTestId('account-created-at')).toHaveAttribute(
      'dateTime',
      '2026-10-12T01:30:00Z',
    );
  });

  it('the wallet is read-only text with no control to change or unlink it', async () => {
    renderAccount();

    await screen.findByTestId('account-wallet');
    // u4-data-requests: the form of the section "Meus dados (LGPD)" is the only control of the screen; the account
    // details themselves have none.
    expect(
      screen.getByTestId('account-details').querySelectorAll('input, textarea, select'),
    ).toHaveLength(0);
    expect(
      screen.getByTestId('data-requests-section').querySelectorAll('input, textarea, select'),
    ).toHaveLength(2);
    expect(screen.queryByRole('button', { name: /desvincular|desconectar|trocar/i })).toBeNull();
    // 261216-web-canvas-fidelity U3 (Q9): the help of the wallet is gone.
    expect(screen.queryByText(text.walletHelp)).toBeNull();
  });

  // 261216-web-canvas-fidelity U3 (BR3.16; Q9; WebConta): "Versão N, em data" in the box; "ver/ocultar" the accepted texts
  // left the account (the case "ver shows the text of that version" became this one), and the sentence of the board
  // links both documents.
  it('shows "Versão N, em data" of the acceptance in the zone of the person and the sentence with the two links', async () => {
    renderAccount();

    expect(await screen.findByTestId('account-terms-version')).toHaveTextContent(
      'Versão v1, em 28/10/2026',
    );
    expect(screen.queryByTestId('account-terms-toggle')).toBeNull();
    expect(screen.getByTestId('account-documents')).toHaveTextContent(
      'Leia os Termos de uso e a Política de privacidade.',
    );
    expect(screen.getByTestId('account-terms-link')).toHaveAttribute('href', '/termos');
    expect(screen.getByTestId('account-privacy-link')).toHaveAttribute('href', '/privacidade');
    expect(screen.getByTestId('account-terms-link')).toHaveClass('text-link', 'underline');
  });

  // 261213-canvas-fidelity U3 (BR6.2; deviation 11): the line of the REAL left the account; still no control for REAL.
  // 261216-web-canvas-fidelity U1 (BR1.7, Q2): the menu of the frame always has "Carteira do bot" with its REAL badge,
  // so the check reads the content of the account (main), where no control of the REAL may appear.
  it('has no line "Modo REAL" and no control for REAL at all', async () => {
    renderAccount();

    await screen.findByTestId('account-wallet');
    expect(screen.queryByTestId('account-real-mode')).toBeNull();
    expect(screen.queryByText(/Modo REAL/)).toBeNull();
    const main = within(screen.getByRole('main'));
    const controls = [
      ...main.queryAllByRole('button'),
      ...main.queryAllByRole('link'),
      ...main.queryAllByRole('checkbox'),
      ...main.queryAllByRole('switch'),
    ];
    expect(controls.some((control) => /real/i.test(control.textContent ?? ''))).toBe(false);
  });

  /** u3-reacceptance (BR3.10, F5): the situation before the current version on the Account. */
  it('an account up to date shows the accepted version and no way to the new acceptance', async () => {
    renderAccount();

    expect(await screen.findByTestId('terms-status-up-to-date')).toBeInTheDocument();
    expect(screen.getByTestId('terms-status-accepted')).toHaveTextContent('versão v1');
    expect(screen.queryByTestId('terms-status-accept-link')).toBeNull();
  });

  it('an outdated account offers "Aceitar a nova versão" to /novo-aceite and back to /conta', async () => {
    renderAccount(
      fakeApi({
        getAccount: jest.fn(async () => ({
          ...ACCOUNT,
          terms: {
            acceptedVersion: 'v1',
            currentVersion: 'v2',
            acceptedAt: '2026-10-28T12:00:00Z',
            upToDate: false,
          },
        })),
      }),
    );

    const link = await screen.findByTestId('terms-status-accept-link');
    expect(link).toHaveAttribute('href', '/novo-aceite?voltar=%2Fconta');
    expect(screen.getByTestId('terms-status-outdated')).toHaveTextContent('v2');
  });

  it('an account without any acceptance also offers the new acceptance', async () => {
    renderAccount(
      fakeApi({
        getAccount: jest.fn(async () => ({
          ...ACCOUNT,
          acceptedTerms: undefined,
          terms: undefined,
        })),
      }),
    );

    expect(await screen.findByTestId('terms-status-accept-link')).toBeInTheDocument();
  });

  it('an account without accepted terms says so', async () => {
    renderAccount(
      fakeApi({ getAccount: jest.fn(async () => ({ ...ACCOUNT, acceptedTerms: undefined })) }),
    );

    expect(await screen.findByTestId('account-no-terms')).toHaveTextContent(text.noTerms);
    expect(screen.queryByTestId('account-terms-toggle')).toBeNull();
  });

  // 261216-web-canvas-fidelity U3 (Q9, Q12): the case "a version whose text is not available says so" was deleted with
  // "ver/ocultar" the accepted texts.
  it('renders no style attribute in the content of the account', async () => {
    renderAccount();

    await screen.findByTestId('account-wallet');
    expect(screen.getByRole('main').querySelector('[style]')).toBeNull();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  it('a technical error is a distinct state with a retry', async () => {
    // U9: the wallet of the shell reads the account too; both first reads fail.
    const getAccount = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(ACCOUNT);
    renderAccount(fakeApi({ getAccount }));

    expect(await screen.findByTestId('account-error')).toHaveTextContent(text.errorTitle);
    expect(screen.getByTestId('app-wallet-badge')).toHaveTextContent(/^Carteira$/);
    await userEvent.click(screen.getByTestId('account-retry'));
    expect(await screen.findByTestId('account-wallet')).toBeInTheDocument();
  });

  it('a session that expired leads to the entry with the expired notice and the origin /conta', async () => {
    renderAccount(
      fakeApi({
        getAccount: jest.fn(async () => Promise.reject(new ApiError(401, 'UNAUTHENTICATED'))),
      }),
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/entrar?origem=%2Fconta&expirada=1'));
    expect(tokenStore.get()).toBeNull();
  });

  it('without a session it goes to the entry keeping the origin', async () => {
    render(
      <Providers api={fakeApi()}>
        <AccountScreen />
      </Providers>,
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/entrar?origem=%2Fconta'));
  });

  it('"Sair" ends the session, drops the token and goes back to the entry', async () => {
    const api = renderAccount();
    await screen.findByTestId('account-wallet');

    await userEvent.click(screen.getByTestId('app-sign-out-button'));

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/entrar'));
    expect(api.logout).toHaveBeenCalledTimes(1);
    expect(tokenStore.get()).toBeNull();
  });

  it('the main navigation links to /conta, marks it current and offers "Sair"; the page renders the screen', async () => {
    tokenStore.set('access-token-value');
    render(
      <Providers api={fakeApi()}>
        <AccountPage />
      </Providers>,
    );

    const menu = screen.getByTestId('app-primary-nav');
    expect(within(menu).getByTestId('app-nav-account-link')).toHaveAttribute('href', '/conta');
    expect(within(menu).getByTestId('app-nav-account-link')).toHaveAttribute(
      'aria-current',
      'page',
    );
    expect(screen.getByTestId('app-shell')).toContainElement(
      screen.getByTestId('app-sign-out-button'),
    );
    expect(screen.getByTestId('app-sign-out-button')).toHaveTextContent(messages.app.signOut);
    // 261213-canvas-fidelity U1 (BR2.1, BR2.7, BR2.11): the h1 is in the top bar (header), with the mode badge inside
    // it, and still takes the focus when the screen opens.
    const heading = screen.getByRole('heading', { level: 1, name: new RegExp(`^${text.title}`) });
    expect(screen.getByRole('banner')).toContainElement(heading);
    expect(heading).toHaveAttribute('id', 'account-title');
    expect(heading).toHaveFocus();
    expect(await screen.findByTestId('account-details')).toBeInTheDocument();
  });
});

/** 261213-canvas-fidelity U3 (BR6.1 to BR6.3; deviation 28; WebConta): the card "Seus dados" of the canvas. */
describe('Account screen in the layout of the canvas', () => {
  it('has the h2 "Seus dados" before the h2 of the requests (LGPD)', async () => {
    renderAccount();

    await screen.findByTestId('account-details');
    const headings = screen.getAllByRole('heading', { level: 2 }).map((h) => h.textContent);
    expect(headings.indexOf('Seus dados')).toBeGreaterThanOrEqual(0);
    expect(headings.indexOf('Seus dados')).toBeLessThan(
      headings.indexOf('Pedidos sobre os seus dados (LGPD)'),
    );
  });

  // 261216-web-canvas-fidelity U3 (BR3.16; Q9; WebConta): the boxes, the sentence with the links and the situation of
  // the terms, in this order; the provider and the session left the card.
  it('lists the wallet, the creation, the terms, the links and the situation, in this order', async () => {
    renderAccount();

    const card = (await screen.findByRole('region', { name: 'Seus dados' })) as HTMLElement;
    const order = Array.from(
      card.querySelectorAll(
        '[data-testid="account-wallet"], [data-testid="account-created-at"], [data-testid="account-terms-version"], [data-testid="account-terms-link"], [data-testid^="terms-status"]',
      ),
    ).map((node) => node.getAttribute('data-testid') ?? '');
    const first = (id: string) => order.findIndex((value) => value.startsWith(id));
    expect(first('account-wallet')).toBeLessThan(first('account-created-at'));
    expect(first('account-created-at')).toBeLessThan(first('account-terms-version'));
    expect(first('account-terms-version')).toBeLessThan(first('account-terms-link'));
    expect(first('account-terms-link')).toBeLessThan(first('terms-status'));
    expect(within(card).queryByTestId('account-provider')).toBeNull();
  });

  // 261216-web-canvas-fidelity U3 (BR3.9): "Conta criada em" is on the account now; still no button of the REAL.
  it('says "Conta criada em" and has no button with "real" in its name', async () => {
    renderAccount();

    await screen.findByTestId('account-details');
    expect(screen.getByText('Conta criada em')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /real/i })).toBeNull();
  });
});
