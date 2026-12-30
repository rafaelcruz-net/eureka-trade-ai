import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError, createApiClient } from '@/lib/api/client';
import { guestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { ACCEPTANCE_STORAGE_KEY } from '@/features/auth/acceptance-store';
import { InviteScreen, PHANTOM_DOWNLOAD, SOLFLARE_DOWNLOAD } from '@/features/auth/InviteScreen';
import {
  fakeApi,
  fakeWallet,
  INVITE,
  LEGAL_CURRENT,
  Providers,
} from '@/features/auth/test-support';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import { toRegistration } from '@/features/registration/checks';
import { registrationMessages } from '@/features/registration/messages';
import { PERSON } from '@/features/registration/test-support';
import type { WalletPort } from '@/features/auth/wallets';
import InvitePage from '@/app/convite/[codigo]/page';
import InviteWithoutCodePage from '@/app/convite/page';

const replace = jest.fn();
const push = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push }),
  useSearchParams: () => new URLSearchParams(),
}));

const CODE = 'AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8';
const text = messages.invite;

function walletsSource(wallets: WalletPort[]) {
  return (onChange: (w: WalletPort[]) => void) => {
    onChange(wallets);
    return () => undefined;
  };
}

function renderInvite(
  api = fakeApi(),
  wallets: WalletPort[] = [fakeWallet()],
  code: string | null = CODE,
) {
  const view = render(
    <Providers api={api}>
      <InviteScreen
        code={code ?? undefined}
        walletSource={walletsSource(wallets)}
        timeZone="America/Sao_Paulo"
      />
    </Providers>,
  );
  return { api, ...view };
}

async function acceptBoth() {
  await userEvent.click(await screen.findByTestId('invite-accept-terms'));
  await userEvent.click(screen.getByTestId('invite-accept-risk'));
}

describe('invitation entry /convite/[codigo]', () => {
  beforeEach(() => {
    replace.mockReset();
    push.mockReset();
    tokenStore.clear();
    window.sessionStorage.clear();
  });

  // 261216-web-canvas-fidelity U3 (BR3.17; Q10, D3-8; WebConvite): the texts in full left the invitation; the links of
  // the documents and the summary of the current version, as on the new acceptance, take their place.
  it('shows the loading state, then the links and the summary of the documents instead of the texts in full', async () => {
    renderInvite();

    expect(screen.getByTestId('invite-loading')).toHaveTextContent(text.loading);
    expect(await screen.findByTestId('invite-doc-summary')).toBeInTheDocument();
    expect(screen.getByTestId('invite-summary')).toBeInTheDocument();
    expect(screen.queryByTestId('invite-terms')).toBeNull();
    expect(screen.queryByTestId('invite-risk')).toBeNull();
    expect(screen.queryByText('Versão provisória, pendente de revisão jurídica.')).toBeNull();
    expect(screen.getByTestId('invite-valid-until')).toHaveTextContent('29/10/2026');
    expect(screen.getByRole('banner')).toHaveAttribute('data-slot', 'simple-header');
  });

  it('keeps "Conectar carteira" unavailable, with the reason written, until both marks are made', async () => {
    renderInvite();

    await userEvent.click(await screen.findByTestId('invite-accept-terms'));

    expect(screen.getByTestId('invite-connect-disabled')).toBeDisabled();
    expect(screen.getByTestId('invite-connect-disabled')).toHaveAccessibleDescription(
      text.connectUnavailable,
    );
    expect(screen.getByTestId('invite-connect-reason')).toHaveTextContent(text.connectUnavailable);
    await userEvent.click(screen.getByTestId('invite-accept-risk'));
    expect(screen.queryByTestId('invite-connect-disabled')).toBeNull();
    expect(screen.getByTestId('invite-connect-phantom')).toBeEnabled();
  });

  it('creates the account with the code and the accepted version, opens the session and goes home', async () => {
    const { api } = renderInvite();
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    // U9 (BR1.1): the home page is the dashboard.
    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
    expect(api.verifyLogin).toHaveBeenCalledWith(
      expect.objectContaining({
        inviteCode: CODE,
        acceptedTermsVersion: 'v1',
        provider: 'PHANTOM',
      }),
    );
    expect(tokenStore.get()).toBe('access-token-value');
    expect(window.sessionStorage.getItem(ACCEPTANCE_STORAGE_KEY)).toBeNull();
  });

  it('keeps the marks in the browser session when the person leaves and comes back, never the code', async () => {
    const first = renderInvite();
    await acceptBoth();
    first.unmount();

    renderInvite();

    expect(await screen.findByTestId('invite-accept-terms')).toBeChecked();
    expect(screen.getByTestId('invite-accept-risk')).toBeChecked();
    expect(window.sessionStorage.getItem(ACCEPTANCE_STORAGE_KEY)).not.toContain(CODE);
  });

  it('does not reuse marks saved for another version of the terms', async () => {
    window.sessionStorage.setItem(
      ACCEPTANCE_STORAGE_KEY,
      JSON.stringify({ version: 'v0', terms: true, risk: true }),
    );

    renderInvite();

    expect(await screen.findByTestId('invite-accept-terms')).not.toBeChecked();
  });

  it('without a detected wallet links to install Phantom or Solflare and keeps the marks', async () => {
    renderInvite(fakeApi(), []);
    await acceptBoth();

    expect(screen.getByTestId('invite-no-wallet')).toHaveTextContent(text.noWallet);
    expect(screen.getByTestId('invite-install-phantom')).toHaveAttribute('href', PHANTOM_DOWNLOAD);
    expect(screen.getByTestId('invite-install-solflare')).toHaveAttribute(
      'href',
      SOLFLARE_DOWNLOAD,
    );
    expect(JSON.parse(window.sessionStorage.getItem(ACCEPTANCE_STORAGE_KEY) ?? '{}')).toEqual({
      version: 'v1',
      terms: true,
      risk: true,
    });
  });

  it('without a code shows the field to paste it and where to find it', async () => {
    renderInvite(fakeApi(), [fakeWallet()], null);

    expect(screen.getByLabelText(text.codeLabel)).toHaveAccessibleDescription(text.codeHelp);
    await userEvent.type(screen.getByTestId('invite-code-input'), `  ${CODE} `);
    await userEvent.click(screen.getByTestId('invite-code-submit'));

    expect(push).toHaveBeenCalledWith(`/convite/${CODE}`);
  });

  it.each([
    ['EXPIRED', text.status.EXPIRED],
    ['REVOKED', text.status.REVOKED],
    ['USED', text.status.USED],
  ])(
    'an invitation %s shows the state in text, asks for another and offers no connect button',
    async (status, message) => {
      renderInvite(
        fakeApi({ lookupInvite: jest.fn(async () => ({ ...INVITE, status: status as 'USED' })) }),
      );

      const notice = await screen.findByTestId('invite-status');
      expect(notice).toHaveTextContent(message as string);
      expect(notice).toHaveTextContent(text.askAnother);
      expect(screen.queryByRole('button', { name: /Conectar/ })).toBeNull();
    },
  );

  it('an unknown code, too many lookups and a technical error are distinct states', async () => {
    const lookupInvite = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(404, 'INVITE_NOT_FOUND'))
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED', 'IP_LIMIT', 'c', [], [], 42))
      .mockRejectedValueOnce(new ApiError(0, 'NETWORK'))
      .mockResolvedValueOnce(INVITE);
    const api = fakeApi({ lookupInvite });

    const first = renderInvite(api);
    expect(await screen.findByTestId('invite-not-found')).toHaveTextContent(text.notFound);
    first.unmount();
    const second = renderInvite(api);
    expect(await screen.findByTestId('invite-rate-limited')).toHaveTextContent(
      text.rateLimited(42),
    );
    second.unmount();
    renderInvite(api);
    expect(await screen.findByTestId('invite-error')).toHaveTextContent(text.errorTitle);

    await userEvent.click(screen.getByTestId('invite-retry'));
    expect(await screen.findByTestId('invite-invited')).toBeInTheDocument();
  });

  it('a wallet that already has an account is sent to the normal entry', async () => {
    renderInvite(
      fakeApi({
        verifyLogin: jest.fn(async () =>
          Promise.reject(new ApiError(409, 'WALLET_ALREADY_LINKED')),
        ),
      }),
    );
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    expect(await screen.findByTestId('invite-wallet-linked')).toHaveTextContent(text.walletLinked);
    expect(screen.getByTestId('invite-go-to-entry')).toHaveAttribute('href', '/entrar');
    expect(tokenStore.get()).toBeNull();
  });

  it('an invitation revoked during the acceptance shows the state; a refused signature offers a new attempt', async () => {
    const verifyLogin = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(401, 'LOGIN_CHALLENGE_REJECTED', 'EXPIRED'))
      .mockRejectedValueOnce(new ApiError(422, 'INVITE_INVALID', 'REVOKED'));
    const { api } = renderInvite(fakeApi({ verifyLogin }));
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent(
      text.rejected.EXPIRED as string,
    );
    await userEvent.click(screen.getByTestId('invite-try-again'));
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    expect(await screen.findByTestId('invite-status')).toHaveTextContent(
      text.status.REVOKED as string,
    );
    expect(api.requestChallenge).toHaveBeenCalledTimes(2);
  });

  it('a tenant that is not active and an administrator wallet are refused in text', async () => {
    const verifyLogin = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(422, 'INVITE_INVALID', 'TENANT_INACTIVE'))
      .mockRejectedValueOnce(new ApiError(403, 'FORBIDDEN_ROLE', 'ADMIN_WALLET'));
    renderInvite(fakeApi({ verifyLogin }));
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent(
      text.rejected.TENANT_INACTIVE as string,
    );
    await userEvent.click(screen.getByTestId('invite-try-again'));
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent(
      text.rejected.ADMIN_WALLET as string,
    );
  });

  it('when the terms changed it reloads them and asks for the marks again', async () => {
    const lookupInvite = jest
      .fn()
      .mockResolvedValueOnce(INVITE)
      .mockResolvedValueOnce({ ...INVITE, termsVersion: 'v2', termsText: 'Termos novos.' });
    renderInvite(
      fakeApi({
        lookupInvite,
        verifyLogin: jest.fn(async () => Promise.reject(new ApiError(422, 'TERMS_NOT_ACCEPTED'))),
      }),
    );
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    expect(await screen.findByTestId('invite-terms-changed')).toHaveTextContent(text.termsChanged);
    // 261216-web-canvas-fidelity U3 (Q10): the version of the reloaded terms is read on the link of the documents.
    await waitFor(() =>
      expect(screen.getByTestId('invite-terms-link')).toHaveTextContent(/versão v2/),
    );
    expect(screen.getByTestId('invite-accept-terms')).not.toBeChecked();
  });

  it('a code unknown at the verification shows "not found"', async () => {
    renderInvite(
      fakeApi({
        verifyLogin: jest.fn(async () => Promise.reject(new ApiError(404, 'INVITE_NOT_FOUND'))),
      }),
    );
    await acceptBoth();

    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    expect(await screen.findByTestId('invite-not-found')).toBeInTheDocument();
  });

  // 261216-web-canvas-fidelity U3 (Q10): the texts in full left the invitation; the summary of the documents is text.
  it('never interprets HTML in the summary and never asks for a secret phrase or key', async () => {
    renderInvite(
      fakeApi({
        lookupInvite: jest.fn(async () => ({ ...INVITE, termsText: '<b>negrito</b>' })),
        getCurrentLegalDocuments: jest.fn(async () => ({
          ...(await fakeApi().getCurrentLegalDocuments()),
          terms: { summary: ['<b>negrito</b>'] },
        })) as never,
      }),
    );

    const summary = await screen.findByTestId('invite-doc-terms-summary');
    expect(summary).toHaveTextContent('<b>negrito</b>');
    expect(summary.querySelector('b')).toBeNull();
    expect(screen.queryByText('negrito', { selector: 'b' })).toBeNull();
    expect(screen.getByText(text.neverAskSecret)).toBeInTheDocument();
    expect(screen.queryAllByRole('textbox')).toHaveLength(0);
  });

  it('is operable by keyboard with visible labels on both marks and the heading focused first', async () => {
    renderInvite();

    expect(screen.getByRole('heading', { level: 1, name: text.title })).toHaveFocus();
    expect(await screen.findByLabelText(text.acceptTerms)).toBeInTheDocument();
    expect(screen.getByLabelText(text.acceptRisk)).toBeInTheDocument();
    // u3-reacceptance (NFR4.1): the links of the summary come before the boxes.
    await waitFor(() => expect(screen.getByTestId('invite-accept-terms')).toBeEnabled());
    await userEvent.tab();
    expect(screen.getByTestId('invite-terms-link')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('invite-privacy-link')).toHaveFocus();
    // 261216-web-canvas-fidelity U3 (Q10): the links of the summary follow, before the boxes.
    await userEvent.tab();
    expect(screen.getByTestId('invite-doc-terms-link')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('invite-doc-privacy-link')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('invite-accept-terms')).toHaveFocus();
    await userEvent.keyboard(' ');
    await userEvent.tab();
    await userEvent.keyboard(' ');
    await userEvent.tab();
    expect(screen.getByTestId('invite-connect-phantom')).toHaveFocus();
  });

  it('the pages render the invitation entry with and without a code', async () => {
    render(
      <Providers api={fakeApi()}>
        {await InvitePage({ params: Promise.resolve({ codigo: CODE }) })}
      </Providers>,
    );
    expect(await screen.findByRole('heading', { level: 1, name: text.title })).toBeInTheDocument();
    render(
      <Providers api={fakeApi()}>
        <InviteWithoutCodePage />
      </Providers>,
    );
    expect(screen.getAllByTestId('invite-code-form')).toHaveLength(1);
  });
});

/** Passo 10 of u3-reacceptance (BR3.8, BR3.9; US2.3; NFR4.1, NFR4.2): the summary of L1 on the invitation. */
describe('invitation with the summary of the current version', () => {
  beforeEach(() => {
    replace.mockReset();
    push.mockReset();
    tokenStore.clear();
    window.sessionStorage.clear();
  });

  // 261213-canvas-fidelity U3 (BR7.3; deviation 29): the invitation lists the two links with their versions (the texts
  // of the terms and of the risk follow in full), instead of the summary.
  it('shows the links of the terms and of the privacy policy with their versions, in another tab', async () => {
    renderInvite();

    const summary = await screen.findByTestId('invite-summary');
    expect(within(summary).getAllByRole('link')).toHaveLength(2);
    expect(screen.getByTestId('invite-terms-link')).toHaveAccessibleName(
      'Termos de uso (versão v1) (abre em outra aba)',
    );
    expect(screen.getByTestId('invite-privacy-link')).toHaveTextContent(/^Política de privacidade/);
    expect(screen.getByTestId('invite-terms-link')).toHaveAttribute('target', '_blank');
    expect(screen.getByTestId('invite-privacy-link')).toHaveAttribute('rel', 'noopener noreferrer');
  });

  it('keeps the boxes disabled with the state in text while the documents load', async () => {
    const api = fakeApi({
      getCurrentLegalDocuments: jest.fn(() => new Promise<never>(() => undefined)),
    });
    renderInvite(api);

    expect(await screen.findByTestId('invite-legal-loading')).toHaveTextContent(
      reacceptanceMessages.invite.loading,
    );
    expect(screen.getByTestId('invite-accept-terms')).toBeDisabled();
    expect(screen.getByTestId('invite-accept-risk')).toBeDisabled();
    expect(screen.getByTestId('invite-connect-reason')).toHaveTextContent(
      reacceptanceMessages.waitDocuments,
    );
  });

  it('a failure of the documents disables the boxes, explains it and "Tentar de novo" loads again', async () => {
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    const api = fakeApi({
      getCurrentLegalDocuments: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(0, 'NETWORK'))
        .mockResolvedValueOnce(LEGAL_CURRENT),
    });
    renderInvite(api);

    expect(await screen.findByTestId('invite-legal-error')).toHaveTextContent(
      reacceptanceMessages.invite.error,
    );
    expect(screen.getByTestId('invite-accept-terms')).toBeDisabled();
    await userEvent.click(screen.getByTestId('invite-legal-retry'));

    expect(await screen.findByTestId('invite-summary')).toBeInTheDocument();
    expect(screen.getByTestId('invite-accept-terms')).toBeEnabled();
  });

  it('never lets a wallet connect while the documents are missing, even with the marks kept in the tab', async () => {
    window.sessionStorage.clear();
    const api = fakeApi({
      getCurrentLegalDocuments: jest.fn(() => new Promise<never>(() => undefined)),
    });
    renderInvite(api);
    await screen.findByTestId('invite-legal-loading');

    expect(screen.getByTestId('invite-connect-disabled')).toBeDisabled();
    expect(screen.queryByTestId('invite-connect-phantom')).toBeNull();
  });

  it('the marks survive a reload of the documents', async () => {
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    const api = fakeApi({
      getCurrentLegalDocuments: jest
        .fn()
        .mockResolvedValueOnce(LEGAL_CURRENT)
        .mockResolvedValueOnce(LEGAL_CURRENT),
    });
    renderInvite(api);
    await screen.findByTestId('invite-summary');
    await acceptBoth();

    expect(screen.getByTestId('invite-accept-terms')).toBeChecked();
    expect(screen.getByTestId('invite-connect-phantom')).toBeEnabled();
  });
});

/** 261213-canvas-fidelity U3 (BR7.1 to BR7.3; deviations 7 and 29; WebConvite): the invitation of the canvas. */
describe('invitation in the layout of the canvas', () => {
  beforeEach(() => {
    replace.mockReset();
    push.mockReset();
    tokenStore.clear();
    window.sessionStorage.clear();
  });

  it('has the brand "MemeTrade" and, without a code, the sentence of the canvas below the h1', async () => {
    render(
      <Providers api={fakeApi()}>
        <InviteWithoutCodePage />
      </Providers>,
    );

    expect(screen.getByText('MemeTrade')).toBeInTheDocument();
    expect(screen.getByTestId('invite-no-code')).toHaveTextContent(
      'O beta é só por convite. Cole o código que você recebeu.',
    );
  });

  it('with a code: the h2 "Você foi convidado", the validity sentence with the date, then the links, texts and boxes', async () => {
    renderInvite();

    const invited = await screen.findByRole('heading', { level: 2, name: 'Você foi convidado' });
    expect(screen.getByTestId('invite-valid-until')).toHaveTextContent(
      /^Convite válido até .*29\/10\/2026.*\. Leia os documentos e conecte a sua carteira para criar a conta\.$/,
    );
    await screen.findByTestId('invite-summary');
    const order = [
      invited,
      screen.getByTestId('invite-valid-until'),
      screen.getByTestId('invite-summary'),
      // 261216-web-canvas-fidelity U3 (Q10): the summary of the documents instead of the texts in full.
      await screen.findByTestId('invite-doc-summary'),
      screen.getByTestId('invite-accept-terms'),
    ];
    for (let index = 1; index < order.length; index += 1) {
      expect(
        (order[index - 1] as HTMLElement).compareDocumentPosition(order[index] as HTMLElement) &
          Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
    }
  });

  it('keeps the connect button disabled until both boxes, and closes the card with the sentence about secrets', async () => {
    renderInvite();

    expect(await screen.findByTestId('invite-connect-disabled')).toBeDisabled();
    const secret = screen.getByTestId('invite-never-ask-secret');
    expect(secret).toHaveTextContent('Nunca pedimos sua frase secreta nem sua chave privada.');
    expect(
      screen.getByTestId('invite-connect-disabled').compareDocumentPosition(secret) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });
});

/**
 * 261229-cadastro-usuario U1 (BR7.1 to BR7.6, SD-8, NFR3.1, NFR3.3, NFR8.8; F1 to F5; boards 1 to 7 and 18): the
 * invitation that asks for the registration.
 */
describe('invitation with the registration', () => {
  const WITH_REGISTRATION = { ...INVITE, registrationRequired: true };
  const field = registrationMessages.fields;

  function registrationApi(overrides: Parameters<typeof fakeApi>[0] = {}) {
    return fakeApi({ lookupInvite: jest.fn(async () => WITH_REGISTRATION), ...overrides });
  }

  function refusing(failure: unknown) {
    return jest.fn(async () => Promise.reject(failure));
  }

  async function fillAndContinue() {
    // Pasted, not typed key by key: RegistrationForm.test.tsx types; here the 26 cases stay fast on a slow machine.
    await screen.findByTestId('registration-form');
    for (const name of ['fullName', 'email', 'birthDate', 'cpf'] as const) {
      await userEvent.click(screen.getByLabelText(field[name].label));
      await userEvent.paste(PERSON[name]);
    }
    await userEvent.click(screen.getByTestId('registration-submit'));
  }

  async function toWallet() {
    await fillAndContinue();
    await acceptBoth();
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
  }

  function expectDataKept() {
    expect(screen.getByLabelText(field.fullName.label)).toHaveValue(PERSON.fullName);
    expect(screen.getByLabelText(field.email.label)).toHaveValue(PERSON.email);
    expect(screen.getByLabelText(field.birthDate.label)).toHaveValue(PERSON.birthDate);
    expect(screen.getByLabelText(field.cpf.label)).toHaveValue(PERSON.cpf);
  }

  beforeEach(() => {
    replace.mockReset();
    push.mockReset();
    tokenStore.clear();
    window.sessionStorage.clear();
  });

  it('says what the person needs and what a reload loses before any field, and shows no consent yet', async () => {
    renderInvite(registrationApi());

    expect(
      await screen.findByRole('heading', { level: 1, name: 'Seu cadastro' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('invite-step')).toHaveTextContent(/^Passo 1 de 2 · .*29\/10\/2026/);
    const before = screen.getByTestId('registration-before');
    expect(before).toHaveTextContent('carteira Phantom ou Solflare instalada');
    expect(before).toHaveTextContent('Se você recarregar ou fechar a página');
    expect(
      before.compareDocumentPosition(screen.getByLabelText(field.fullName.label)) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(screen.queryByTestId('invite-accept-terms')).toBeNull();
  });

  it('checks the data on the server and goes to the consent with the focus on the title', async () => {
    const { api } = renderInvite(registrationApi());
    await fillAndContinue();

    const title = await screen.findByRole('heading', { level: 1, name: 'Aceites e carteira' });
    expect(title).toHaveFocus();
    expect(screen.getByTestId('invite-step')).toHaveTextContent('Passo 2 de 2');
    expect(api.checkRegistration).toHaveBeenCalledWith(CODE, {
      fullName: PERSON.fullName,
      email: PERSON.email,
      country: 'BR',
      birthDate: '1990-12-31',
      cpf: PERSON.cpf,
    });
    expect(screen.getByTestId('invite-consent')).toHaveAccessibleDescription(
      registrationMessages.acceptancesKept,
    );
  });

  it('creates the account with the registration, without a repetition by itself, and goes home', async () => {
    const { api } = renderInvite(registrationApi());
    await toWallet();

    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
    expect(api.verifyLogin).toHaveBeenCalledWith(
      expect.objectContaining({
        inviteCode: CODE,
        registration: expect.objectContaining({ birthDate: '1990-12-31', cpf: PERSON.cpf }),
      }),
    );
    expect(api.requestChallenge).toHaveBeenCalledWith(expect.any(String), { retry: false });
  });

  it('says it is checking while the server answers', async () => {
    renderInvite(
      registrationApi({ checkRegistration: jest.fn(() => new Promise<never>(() => undefined)) }),
    );
    await fillAndContinue();

    expect(screen.getByTestId('registration-checking')).toHaveTextContent(
      registrationMessages.checking,
    );
    expectDataKept();
  });

  it('"Voltar ao cadastro" keeps what was typed', async () => {
    renderInvite(registrationApi());
    await fillAndContinue();

    await userEvent.click(await screen.findByTestId('registration-back'));

    expect(screen.getByRole('heading', { level: 1, name: 'Seu cadastro' })).toHaveFocus();
    expectDataKept();
  });

  it('the e-mail of another person is an error of the field, and never names the right one', async () => {
    renderInvite(
      registrationApi({
        checkRegistration: refusing(new ApiError(422, 'INVITE_EMAIL_MISMATCH')),
      }),
    );
    await fillAndContinue();

    expect(await screen.findByTestId('registration-email-error')).toHaveTextContent(
      field.email.mismatch,
    );
    expect(screen.getByLabelText(field.email.label)).toHaveFocus();
    expectDataKept();
  });

  it('the fields the check refused are marked', async () => {
    renderInvite(
      registrationApi({
        checkRegistration: refusing(
          new ApiError(422, 'VALIDATION_FAILED', undefined, 'c', [
            { field: 'birthDate', message: 'm' },
            { field: 'cpf', message: 'm' },
          ]),
        ),
      }),
    );
    await fillAndContinue();

    expect(await screen.findByTestId('registration-summary')).toHaveTextContent(
      'Confira 2 campos.',
    );
    expect(screen.getByLabelText(field.birthDate.label)).toHaveFocus();
  });

  it('a person under 18 reads why, with the focus on the notice, and can correct the date', async () => {
    renderInvite(registrationApi({ checkRegistration: refusing(new ApiError(422, 'UNDERAGE')) }));
    await fillAndContinue();

    const notice = await screen.findByTestId('registration-underage');
    expect(notice).toHaveFocus();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Você ainda não pode');
    await userEvent.click(screen.getByTestId('registration-fix-date'));
    expectDataKept();
  });

  it('too many attempts say how long to wait and keep the data', async () => {
    renderInvite(
      registrationApi({
        checkRegistration: refusing(new ApiError(429, 'RATE_LIMITED', 'X', 'c', [], [], 40)),
      }),
    );
    await fillAndContinue();

    expect(await screen.findByTestId('registration-limited')).toHaveTextContent(
      'Muitas tentativas. Tente de novo em 40 s.',
    );
    expectDataKept();
  });

  it('a check without an answer is not repeated by itself; "Tentar de novo" sends it again', async () => {
    const checkRegistration = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(0, 'TIMEOUT'))
      .mockResolvedValueOnce(undefined);
    renderInvite(registrationApi({ checkRegistration }));
    await fillAndContinue();

    await screen.findByTestId('registration-check-failed');
    expect(checkRegistration).toHaveBeenCalledTimes(1);
    expectDataKept();
    await userEvent.click(screen.getByTestId('registration-check-retry'));
    expect(await screen.findByTestId('invite-consent')).toBeInTheDocument();
  });

  it.each([
    [new ApiError(422, 'INVITE_INVALID', 'REVOKED'), text.status.REVOKED],
    [new ApiError(422, 'INVITE_INVALID', 'EMAIL_MISSING'), text.askAnother],
    [new ApiError(422, 'INVITE_INVALID', 'TENANT_INACTIVE'), text.rejected.TENANT_INACTIVE],
  ])('an invitation that stops being worth during the check drops the data: %s', async (f, t) => {
    renderInvite(registrationApi({ checkRegistration: refusing(f) }));
    await fillAndContinue();

    const notice = await screen.findByTestId('invite-status');
    expect(notice).toHaveTextContent(t as string);
    expect(notice).toHaveFocus();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Este convite não vale mais',
    );
    expect(screen.queryByTestId('registration-form')).toBeNull();
  });

  it('an unknown code during the check shows "not found"', async () => {
    renderInvite(
      registrationApi({ checkRegistration: refusing(new ApiError(404, 'INVITE_NOT_FOUND')) }),
    );
    await fillAndContinue();

    expect(await screen.findByTestId('invite-not-found')).toBeInTheDocument();
  });

  it('a used invitation says the account may exist and leads to the entry, not to another invitation', async () => {
    renderInvite(
      registrationApi({
        lookupInvite: jest.fn(async () => ({ ...WITH_REGISTRATION, status: 'USED' as const })),
      }),
    );

    const notice = await screen.findByTestId('invite-status');
    expect(notice).toHaveTextContent('já foi usado');
    expect(notice).toHaveTextContent('pode já ter sido criada');
    expect(notice).not.toHaveTextContent(text.askAnother);
    expect(screen.getByTestId('invite-go-to-entry')).toHaveAttribute('href', '/entrar');
  });

  it('an invitation without an e-mail asks for another one', async () => {
    renderInvite(
      registrationApi({
        lookupInvite: jest.fn(async () => ({
          ...WITH_REGISTRATION,
          status: 'EMAIL_MISSING' as const,
        })),
      }),
    );

    expect(await screen.findByTestId('invite-status')).toHaveTextContent(text.askAnother);
  });

  it('a CPF of another account shows only the neutral text and the support, and goes back to the data', async () => {
    renderInvite(
      registrationApi({
        verifyLogin: refusing(new ApiError(409, 'REGISTRATION_NOT_ACCEPTED')),
        getCurrentLegalDocuments: jest.fn(async () => ({
          ...LEGAL_CURRENT,
          deployment: { ...LEGAL_CURRENT.deployment, dpoEmail: 'suporte@example.test' },
        })),
      }),
    );
    await toWallet();

    const notice = await screen.findByTestId('registration-not-concluded');
    expect(notice).toHaveTextContent(registrationMessages.notConcluded.body);
    expect(notice).not.toHaveTextContent(/CPF|outra conta/);
    expect(notice).toHaveFocus();
    expect(screen.getByTestId('registration-support')).toHaveAttribute(
      'href',
      'mailto:suporte@example.test',
    );
    await userEvent.click(screen.getByTestId('registration-back'));
    expectDataKept();
  });

  it('without a configured contact, the support is found in the privacy policy', async () => {
    renderInvite(
      registrationApi({ verifyLogin: refusing(new ApiError(409, 'REGISTRATION_NOT_ACCEPTED')) }),
    );
    await toWallet();

    expect(await screen.findByTestId('registration-support')).toHaveAttribute(
      'href',
      '/privacidade',
    );
  });

  it('a signature refused in the wallet keeps the data and a new attempt works', async () => {
    const signMessage = jest
      .fn()
      .mockRejectedValueOnce(new Error('User rejected the request'))
      .mockResolvedValueOnce(new Uint8Array([1]));
    renderInvite(registrationApi(), [fakeWallet({ signMessage })]);
    await toWallet();

    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent(
      registrationMessages.walletRefused,
    );
    await userEvent.click(screen.getByTestId('invite-try-again'));
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
  });

  it('a lost answer says the account may exist; the new attempt finds the invitation used', async () => {
    const verifyLogin = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(0, 'TIMEOUT'))
      .mockRejectedValueOnce(new ApiError(422, 'INVITE_INVALID', 'USED'));
    renderInvite(registrationApi({ verifyLogin }));
    await toWallet();

    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent(
      registrationMessages.creationFailed,
    );
    expect(verifyLogin).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('invite-go-to-entry')).toHaveAttribute('href', '/entrar');
    await userEvent.click(screen.getByTestId('invite-try-again'));
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    expect(await screen.findByTestId('invite-status')).toHaveTextContent('já ter sido criada');
  });

  it('too many attempts at the creation keep the person at the wallet', async () => {
    renderInvite(
      registrationApi({
        verifyLogin: refusing(new ApiError(429, 'RATE_LIMITED', 'X', 'c', [], [], 30)),
      }),
    );
    await toWallet();

    expect(await screen.findByTestId('invite-rejected-reason')).toHaveTextContent('em 30 s.');
  });

  it('a wallet that already has an account is told the account may have just been created', async () => {
    renderInvite(
      registrationApi({ verifyLogin: refusing(new ApiError(409, 'WALLET_ALREADY_LINKED')) }),
    );
    await toWallet();

    expect(await screen.findByTestId('invite-wallet-linked')).toHaveTextContent(
      registrationMessages.walletLinked,
    );
  });

  it('the fields the creation refused, with their prefix, take the person back to the data', async () => {
    renderInvite(
      registrationApi({
        verifyLogin: refusing(
          new ApiError(422, 'VALIDATION_FAILED', undefined, 'c', [
            { field: 'registration.cpf', message: 'm' },
          ]),
        ),
      }),
    );
    await toWallet();

    expect(await screen.findByTestId('registration-cpf-error')).toHaveTextContent(field.cpf.error);
    expectDataKept();
  });

  it('new terms ask for the consent again and keep the registration filled', async () => {
    const lookupInvite = jest
      .fn()
      .mockResolvedValueOnce(WITH_REGISTRATION)
      .mockResolvedValueOnce({ ...WITH_REGISTRATION, termsVersion: 'v2' });
    renderInvite(
      registrationApi({
        lookupInvite,
        verifyLogin: refusing(new ApiError(422, 'TERMS_NOT_ACCEPTED')),
      }),
    );
    await toWallet();

    expect(await screen.findByTestId('invite-terms-changed')).toHaveTextContent(
      registrationMessages.termsChanged,
    );
    expect(screen.getByTestId('invite-accept-terms')).not.toBeChecked();
    await userEvent.click(screen.getByTestId('registration-back'));
    expectDataKept();
  });

  it('when the registration is turned off with the page open, the invitation opens again without it', async () => {
    const lookupInvite = jest
      .fn()
      .mockResolvedValueOnce(WITH_REGISTRATION)
      .mockResolvedValueOnce(INVITE);
    const { api } = renderInvite(
      registrationApi({
        lookupInvite,
        checkRegistration: refusing(new ApiError(404, 'NOT_FOUND')),
      }),
    );
    await fillAndContinue();

    expect(await screen.findByTestId('invite-invited')).toBeInTheDocument();
    await acceptBoth();
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));
    await waitFor(() => expect(replace).toHaveBeenCalledWith('/'));
    expect(api.verifyLogin).toHaveBeenCalledWith(
      expect.not.objectContaining({ registration: expect.anything() }),
    );
  });

  it('when the registration is turned on with the page open, the invitation opens again with the form', async () => {
    const lookupInvite = jest
      .fn()
      .mockResolvedValueOnce(INVITE)
      .mockResolvedValueOnce(WITH_REGISTRATION);
    renderInvite(
      fakeApi({
        lookupInvite,
        verifyLogin: refusing(
          new ApiError(422, 'VALIDATION_FAILED', undefined, 'c', [
            { field: 'registration', message: 'm' },
          ]),
        ),
      }),
    );
    await acceptBoth();
    await userEvent.click(screen.getByTestId('invite-connect-phantom'));

    expect(await screen.findByTestId('registration-form')).toBeInTheDocument();
  });

  it('keeps nothing of the registration in the storage, in a cookie nor in the console', async () => {
    const calls = (['log', 'info', 'warn', 'error', 'debug'] as const).map((method) =>
      jest.spyOn(console, method).mockImplementation(() => undefined),
    );
    renderInvite(registrationApi({ verifyLogin: refusing(new ApiError(0, 'NETWORK')) }));
    await toWallet();
    await screen.findByTestId('invite-rejected');

    const stored = JSON.stringify([{ ...window.localStorage }, { ...window.sessionStorage }]);
    const written = JSON.stringify(calls.flatMap((call) => call.mock.calls));
    for (const value of [PERSON.fullName, PERSON.email, PERSON.cpf, '1990', CODE]) {
      expect(stored + document.cookie + written).not.toContain(value);
    }
    for (const call of calls) {
      call.mockRestore();
    }
  });
});

/** 261229-cadastro-usuario U1 (SD-8, NFR8.8): what the client sends for the two requests with the registration. */
describe('requests with the registration', () => {
  it('never enter the cache and are never repeated by themselves', async () => {
    const calls: Array<[string, RequestInit]> = [];
    const client = createApiClient({
      baseUrl: 'http://api',
      sleep: async () => undefined,
      newId: () => 'id',
      fetchImpl: (async (url: string, init: RequestInit) => {
        calls.push([url, init]);
        return { ok: false, status: 503, json: async () => ({}) };
      }) as never,
    });
    const api = guestApi(client);
    const registration = toRegistration(PERSON);

    await expect(api.checkRegistration(CODE, registration)).rejects.toThrow('503');
    await expect(
      api.verifyLogin({
        walletAddress: 'w',
        message: 'm',
        signature: 's',
        provider: 'PHANTOM',
        registration,
      }),
    ).rejects.toThrow('503');

    expect(calls.map(([url, init]) => [url, init.cache])).toEqual([
      [`http://api/api/v1/invites/${CODE}/registration-check`, 'no-store'],
      ['http://api/api/v1/auth/verify', 'no-store'],
    ]);
    expect(calls[0]?.[0]).not.toContain(PERSON.email);
  });
});
