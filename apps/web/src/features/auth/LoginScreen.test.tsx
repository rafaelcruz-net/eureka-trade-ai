import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { LoginScreen } from '@/features/auth/LoginScreen';
import { fakeApi, fakeWallet, Providers } from '@/features/auth/test-support';
import type { WalletPort } from '@/features/auth/wallets';
import EntrarPage from '@/app/entrar/page';

const replace = jest.fn();
let search = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => search,
}));

function walletsSource(wallets: WalletPort[]) {
  return (onChange: (w: WalletPort[]) => void) => {
    onChange(wallets);
    return () => undefined;
  };
}

function renderLogin(api = fakeApi(), wallets: WalletPort[] = [fakeWallet()]) {
  render(
    <Providers api={api}>
      <LoginScreen walletSource={walletsSource(wallets)} />
    </Providers>,
  );
  return api;
}

describe('S1 login screen', () => {
  beforeEach(() => {
    replace.mockReset();
    search = new URLSearchParams();
    tokenStore.clear();
  });

  // 261213-canvas-fidelity U1 (BR4.3): "Conectar Phantom" is always visible now, as on the canvas; without a wallet
  // the same explanation of today is shown and the button connects nothing (it was hidden before).
  it('explains that no compatible wallet was found, with "Conectar Phantom" still visible', async () => {
    const api = renderLogin(fakeApi(), []);

    expect(screen.getByTestId('login-no-wallet')).toHaveTextContent(messages.login.noWallet);
    const phantom = screen.getByRole('button', { name: 'Conectar Phantom' });
    expect(phantom).toHaveAttribute('aria-describedby', 'login-no-wallet');
    await userEvent.click(phantom);
    expect(api.requestChallenge).not.toHaveBeenCalled();
    expect(replace).not.toHaveBeenCalled();
  });

  it('offers Phantom and Solflare through the same path', () => {
    renderLogin(fakeApi(), [fakeWallet(), fakeWallet({ name: 'Solflare', provider: 'SOLFLARE' })]);

    expect(screen.getByTestId('login-connect-phantom')).toHaveTextContent('Conectar Phantom');
    expect(screen.getByTestId('login-connect-solflare')).toHaveTextContent('Conectar Solflare');
  });

  it('signs in, keeps the token in memory and returns to the screen of origin', async () => {
    search = new URLSearchParams({ origem: '/scanner?pagina=2' });
    const api = renderLogin();

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/scanner?pagina=2'));
    expect(tokenStore.get()).toBe('access-token-value');
    expect(api.verifyLogin).toHaveBeenCalledTimes(1);
  });

  // 261213-canvas-fidelity U2 (BR4.5; founder decision Q7): the return of "Criar bot PAPER com este token".
  it('returns to /bots/new with chain and mint intact after the sign in', async () => {
    const origin = '/bots/new?chain=solana&mint=TestMintSearch111111111111111111111111111111';
    search = new URLSearchParams({ origem: origin, expirada: '1' });
    renderLogin();

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    await waitFor(() => expect(replace).toHaveBeenCalledWith(origin));
  });

  it('shows the signing state while the wallet asks for confirmation', async () => {
    let finish: (value: Uint8Array) => void = () => undefined;
    const wallet = fakeWallet({
      signMessage: () => new Promise<Uint8Array>((resolve) => (finish = resolve)),
    });
    renderLogin(fakeApi(), [wallet]);

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    expect(await screen.findByTestId('login-signing')).toHaveTextContent(messages.login.signing);
    expect(screen.getByTestId('login-connect-phantom')).toBeDisabled();
    finish(new Uint8Array([1]));
    await waitFor(() => expect(replace).toHaveBeenCalled());
  });

  it.each([
    ['EXPIRED', messages.login.rejected.EXPIRED],
    ['NONCE_ALREADY_USED', messages.login.rejected.NONCE_ALREADY_USED],
    ['UNKNOWN_ACCOUNT', messages.login.rejected.UNKNOWN_ACCOUNT],
    ['ADMIN_WALLET', messages.login.rejected.ADMIN_WALLET],
  ])('shows the refusal %s as text', async (reason, text) => {
    const api = fakeApi({
      verifyLogin: jest.fn(async () => {
        throw new ApiError(401, 'LOGIN_CHALLENGE_REJECTED', reason);
      }),
    });
    renderLogin(api);

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    expect(await screen.findByTestId('login-rejected-reason')).toHaveTextContent(text as string);
    expect(tokenStore.get()).toBeNull();
  });

  it('distinguishes rate limiting, network errors and a cancelled signature', async () => {
    const api = fakeApi({
      requestChallenge: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED', 'IP_LIMIT'))
        .mockRejectedValueOnce(new ApiError(0, 'NETWORK')),
    });
    const wallet = fakeWallet();
    renderLogin(api, [wallet]);

    await userEvent.click(screen.getByTestId('login-connect-phantom'));
    expect(await screen.findByTestId('login-rejected-reason')).toHaveTextContent(
      messages.login.rejected.RATE_LIMITED as string,
    );

    await userEvent.click(screen.getByTestId('login-retry'));
    await userEvent.click(screen.getByTestId('login-connect-phantom'));
    expect(await screen.findByTestId('login-rejected-reason')).toHaveTextContent(
      messages.login.rejected.NETWORK as string,
    );
  });

  it('reports a signature the person cancelled in the wallet', async () => {
    const wallet = fakeWallet({
      signMessage: jest.fn(async () => {
        throw new Error('User rejected the request.');
      }),
    });
    renderLogin(fakeApi(), [wallet]);

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    expect(await screen.findByTestId('login-rejected-reason')).toHaveTextContent(
      messages.login.rejected.USER_CANCELLED as string,
    );
  });

  it('shows the expired-session notice when coming back from an expired session', () => {
    search = new URLSearchParams({ expirada: '1', origem: '/scanner' });
    renderLogin();

    expect(screen.getByTestId('login-session-expired')).toHaveTextContent(
      messages.login.sessionExpired,
    );
  });

  it('never asks for a secret phrase or private key', () => {
    renderLogin();

    expect(screen.queryAllByRole('textbox')).toHaveLength(0);
    expect(document.querySelectorAll('input, textarea')).toHaveLength(0);
    expect(screen.getByText(messages.login.neverAskSecret)).toBeInTheDocument();
  });

  it('is operable with the keyboard only, with the heading focused first', async () => {
    renderLogin();

    expect(screen.getByRole('heading', { level: 1, name: messages.login.title })).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('login-connect-phantom')).toHaveFocus();
    await userEvent.keyboard('{Enter}');
    // U9 (BR1.1): without a pending origin the entry leads to the dashboard.
    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
  });

  it('the /entrar page renders the login screen', async () => {
    render(
      <Providers api={fakeApi()}>
        <EntrarPage />
      </Providers>,
    );

    expect(
      await screen.findByRole('heading', { level: 1, name: messages.login.title }),
    ).toBeInTheDocument();
  });
});

/**
 * 261213-canvas-fidelity U1 (BR4.1 to BR4.3, BR2.8; NFR10.1, NFR10.2, NFR15.3; artboard Entrar): the presentation
 * panel, the single h1, the two public legal links, no sentence of the acceptance, "Conectar Phantom" always visible
 * and the Tab order measured from the skip link of the root layout.
 */
describe('the entry of the canvas', () => {
  beforeEach(() => {
    replace.mockReset();
    search = new URLSearchParams();
    tokenStore.clear();
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.8; artboard Entrar): the panel carries "MemeTrade Analytics", as on
  // the board, beside a mark of 36 px.
  it('shows the panel "Sobre o MemeTrade" with its sentences, without pills, and the brand "MemeTrade Analytics"', () => {
    renderLogin();

    const hero = screen.getByRole('region', { name: messages.login.hero.label });
    expect(hero).toHaveTextContent(messages.login.hero.headline);
    expect(hero).toHaveTextContent(messages.login.hero.body);
    // The two pills of the board left by founder decision (2026-12-29).
    expect(within(hero).queryByRole('list')).toBeNull();
    expect(hero).not.toHaveTextContent(/Beta por convite|real em SOL/);
    expect(messages.login.brand).toBe('MemeTrade Analytics');
    const brand = within(hero).getByTestId('login-brand');
    expect(brand).toHaveTextContent(`M${messages.login.brand}`);
    expect(within(brand).getByText(messages.login.brand)).toHaveClass('text-lg');
    expect(brand.querySelector('[aria-hidden="true"]')).toHaveClass('size-9', 'rounded-[11px]');
    expect(within(hero).queryByRole('heading')).toBeNull();
    expect(hero).toHaveClass('bg-hero');
  });

  it('draws the sentence of 44 px (28 px on a phone), the large card of 420 px and the line height of 1.55', () => {
    renderLogin();

    expect(screen.getByTestId('login-page')).toHaveClass('leading-[1.55]');
    expect(screen.getByTestId('login-headline')).toHaveClass(
      'text-[1.75rem]',
      'md:text-[2.75rem]',
      'leading-[1.12]',
      'font-bold',
      'tracking-[-0.03em]',
    );
    const card = screen.getByTestId('login-card');
    expect(card).toHaveClass(
      'max-w-[26.25rem]',
      'rounded-xl',
      'md:p-9',
      'shadow-(--shadow-card-lg)',
    );
    expect(screen.getByRole('heading', { level: 1 })).toHaveClass(
      'text-[1.75rem]',
      'font-bold',
      'tracking-title',
    );
    expect(screen.getByTestId('login-notice')).toHaveTextContent(messages.login.neverAskSecret);
    expect(screen.getByTestId('login-notice').querySelector('svg')).toHaveAttribute(
      'aria-hidden',
      'true',
    );
    expect(screen.getByTestId('login-connect-phantom')).toHaveClass(
      'min-h-13',
      'w-full',
      'font-bold',
      'no-underline',
    );
    expect(document.querySelector('[style]')).toBeNull();
  });

  it('has a single h1, "Entrar", in the card of the main', () => {
    renderLogin();

    const headings = screen.getAllByRole('heading', { level: 1 });
    expect(headings).toHaveLength(1);
    expect(headings[0]).toHaveTextContent(/^Entrar$/);
    expect(screen.getByRole('main')).toContainElement(headings[0] as HTMLElement);
  });

  it('links "Termos de uso" and "Política de privacidade" to the public pages of the app', () => {
    renderLogin();

    expect(screen.getByRole('link', { name: messages.login.termsLink })).toHaveAttribute(
      'href',
      '/termos',
    );
    expect(screen.getByRole('link', { name: messages.login.privacyLink })).toHaveAttribute(
      'href',
      '/privacidade',
    );
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.8; decision of the founder): the line of the acceptance of the board
  // comes back, with the two links in the link color of the theme; it is only informative.
  it('shows "Ao entrar, você aceita os Termos de uso e a Política de privacidade." with the two links', () => {
    renderLogin();

    const line = screen.getByTestId('login-acceptance');
    expect(line).toHaveTextContent(
      /^Ao entrar, você aceita os Termos de uso e a Política de privacidade\.$/,
    );
    expect(line).toHaveClass('text-center', 'text-support');
    for (const name of [messages.login.termsLink, messages.login.privacyLink]) {
      const link = within(line).getByRole('link', { name });
      expect(link).toHaveClass('text-link', 'underline', 'hover:text-link-hover');
      expect(link).not.toHaveClass('text-primary');
    }
  });

  it('records no acceptance when the person signs in (the line is only informative)', async () => {
    const api = renderLogin();

    await userEvent.click(screen.getByTestId('login-connect-phantom'));

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
    expect(api.verifyLogin).toHaveBeenCalledTimes(1);
    expect(api.acceptTerms).not.toHaveBeenCalled();
  });

  it('keeps "Conectar Phantom" in the list "Carteiras disponíveis" when only Solflare is found', () => {
    renderLogin(fakeApi(), [fakeWallet({ name: 'Solflare', provider: 'SOLFLARE' })]);

    const list = screen.getByRole('list', { name: messages.login.walletsLabel });
    expect(within(list).getByRole('button', { name: 'Conectar Phantom' })).toBeVisible();
    expect(within(list).getByRole('button', { name: 'Conectar Solflare' })).toBeVisible();
    expect(screen.queryByTestId('login-no-wallet')).toBeNull();
  });

  it('has "Pular para o conteúdo" as the first stop of the Tab, from the root layout', async () => {
    renderWithSkipLink();
    (document.activeElement as HTMLElement | null)?.blur();

    await userEvent.tab();
    expect(screen.getByRole('link', { name: messages.app.skipToContent })).toHaveFocus();
  });

  it('reaches "Conectar Phantom" in 3 stops from the start and 1 from the focused h1 (NFR10.2)', async () => {
    renderWithSkipLink();
    const phantom = screen.getByTestId('login-connect-phantom');
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
    await userEvent.tab();
    expect(phantom).toHaveFocus();

    (document.activeElement as HTMLElement | null)?.blur();
    const stops: string[] = [];
    while (document.activeElement !== phantom && stops.length < 10) {
      await userEvent.tab();
      stops.push(document.activeElement?.textContent ?? '');
    }
    expect(stops).toEqual([
      messages.app.skipToContent,
      messages.theme.darkToggle,
      'Conectar Phantom',
    ]);
    await userEvent.tab();
    expect(screen.getByRole('link', { name: messages.login.termsLink })).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByRole('link', { name: messages.login.privacyLink })).toHaveFocus();
  });

  function renderWithSkipLink() {
    render(
      <Providers api={fakeApi()}>
        <a href="#conteudo">{messages.app.skipToContent}</a>
        <LoginScreen walletSource={walletsSource([fakeWallet()])} />
      </Providers>,
    );
  }
});
