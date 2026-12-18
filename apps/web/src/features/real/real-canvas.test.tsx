import { act, fireEvent, render, screen, within } from '@testing-library/react';
import type { ReactNode } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { LEGAL_CURRENT } from '@/features/auth/test-support';
import { settle } from '@/features/dashboard/test-support';
import { realMessages as text } from '@/features/real/messages';
import { resetSessionReal, updateSessionReal } from '@/features/real/session-real';
import { toSigningSession } from '@/features/real/api';
import {
  BOT_ADDRESS,
  MINT,
  ORDER_ID,
  orderDto,
  pnlDto,
  problem,
  RealProviders,
  realApi,
  sessionDto,
  signingWallet,
  walletDto,
} from '@/features/real/test-support';
import { CONDITIONAL_STATE_VARIANTS } from '@/features/real/components/ConditionalsTab';
import { ConditionalDialog } from '@/features/real/components/ConditionalDialog';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { SigningDialog } from '@/features/real/components/SigningDialog';
import { ActivationScreen } from '@/features/real/screens/ActivationScreen';
import { DepositWithdrawScreen } from '@/features/real/screens/DepositWithdrawScreen';
import { ModeScreen } from '@/features/real/screens/ModeScreen';
import { OrdersScreen } from '@/features/real/screens/OrdersScreen';
import { OverviewScreen } from '@/features/real/screens/OverviewScreen';

/**
 * 261216-web-canvas-fidelity U4, Step 11, written after the code of Steps 4 to 10 (US4.1 to US4.5; BR4.4 to BR4.13;
 * NFR1.4, NFR3.3 to NFR3.5, NFR5.5, NFR8.28): the five REAL screens rebuilt from the boards WebReal, WebRealAtivacao,
 * WebRealSaque, WebRealModo and WebRealOrdens. These check what the visual change could break without anybody seeing it:
 * the reads of each screen, the roles and the look of the dialogs (both branches of ModalDialog), the classes of the
 * canvas kept by cn() over the shared kit, the notices, the option cards, the fixed note of the cap, the badges of the
 * conditionals and one h1 per screen. Texts, roles and data-testid are those of the specs.
 */
const replace = jest.fn();
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/real',
}));

async function renderReal(api: jest.Mocked<GuestApi>, node: ReactNode) {
  tokenStore.set('access-token-value');
  const result = render(<RealProviders api={api}>{node}</RealProviders>);
  await act(async () => settle(20));
  return result;
}

async function click(testId: string) {
  await act(async () => {
    fireEvent.click(screen.getByTestId(testId));
  });
  await act(async () => settle(20));
}

/** The shell already knows the REAL of the session: its own reads stay out of the counts of the screen. */
function shellKnowsTheReal() {
  updateSessionReal({ available: true, mode: 'AUTO_FULL' });
}

/** The order in which the mocks were first called. */
function firstCall(mock: { mock: { invocationCallOrder: number[] } }): number {
  return mock.mock.invocationCallOrder[0] ?? Number.POSITIVE_INFINITY;
}

const noWallet = () =>
  jest.fn(async () => {
    throw problem(404, 'NOT_FOUND');
  });

/** The classes of the content of the dialog of the canvas and of the shared dialog they replace (NFR5.5). */
const CANVAS_CONTENT = [
  'shadow-(--shadow-dialog)',
  'rounded-xl',
  'p-7',
  'bg-card',
  'text-card-foreground',
  'flex',
  'gap-3.5',
];
const REPLACED_CONTENT = [
  'shadow-lg',
  'p-6',
  'rounded-lg',
  'bg-popover',
  'text-popover-foreground',
  'grid',
  'gap-4',
];

function expectCanvasDialog(dialog: HTMLElement) {
  expect(dialog).toHaveClass(...CANVAS_CONTENT);
  for (const replaced of REPLACED_CONTENT) {
    expect(dialog).not.toHaveClass(replaced);
  }
  const title = dialog.querySelector('h2');
  expect(title).toHaveClass('text-[1.25rem]', 'font-bold');
  expect(title).not.toHaveClass('text-lg');
  expect(title).not.toHaveClass('font-semibold');
  expect(dialog.querySelectorAll('[style]')).toHaveLength(0);
}

beforeEach(() => {
  resetSessionReal();
  replace.mockClear();
});
afterEach(() => tokenStore.clear());

describe('the reads of each REAL screen when it opens (NFR8.28; performance-design.md)', () => {
  it('/real: the wallet only after the release, and the P&L only with the wallet read', async () => {
    shellKnowsTheReal();
    const api = realApi({ listRealConditionals: jest.fn() });
    await renderReal(api, <OverviewScreen timeZone="America/Sao_Paulo" />);

    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    expect(api.getRealPnl).toHaveBeenCalledTimes(1);
    expect(firstCall(api.getRealRelease)).toBeLessThan(firstCall(api.getBotWallet));
    expect(firstCall(api.getBotWallet)).toBeLessThan(firstCall(api.getRealPnl));
    expect(api.listRealOrders).not.toHaveBeenCalledWith(expect.objectContaining({ limit: 20 }));
    expect(api.listRealConditionals).not.toHaveBeenCalled();
  });

  it('outside the withdrawal the wallet is never read while the release has not answered', async () => {
    shellKnowsTheReal();
    const api = realApi({ getRealRelease: jest.fn(() => new Promise<never>(() => undefined)) });
    await renderReal(api, <OverviewScreen timeZone="America/Sao_Paulo" />);

    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).not.toHaveBeenCalled();
    expect(api.getRealPnl).not.toHaveBeenCalled();
    expect(screen.getByTestId('real-loading')).toBeInTheDocument();
  });

  it('/real/modo reads only the release and the wallet', async () => {
    shellKnowsTheReal();
    const api = realApi({ listRealConditionals: jest.fn() });
    await renderReal(api, <ModeScreen />);

    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    expect(firstCall(api.getRealRelease)).toBeLessThan(firstCall(api.getBotWallet));
    expect(api.getRealPnl).not.toHaveBeenCalled();
    expect(api.listRealConditionals).not.toHaveBeenCalled();
  });

  it('/real/ordens reads the release, the wallet and one page of 20 orders; the conditionals only with their tab', async () => {
    shellKnowsTheReal();
    const api = realApi({
      listRealOrders: jest.fn(async () => ({ items: [], total: 0 })),
      listRealConditionals: jest.fn(async () => ({ items: [], total: 0 })),
    });
    await renderReal(api, <OrdersScreen timeZone="America/Sao_Paulo" />);

    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    expect(firstCall(api.getRealRelease)).toBeLessThan(firstCall(api.getBotWallet));
    expect(api.listRealOrders).toHaveBeenCalledWith({ limit: 20 });
    expect(api.getRealPnl).not.toHaveBeenCalled();
    expect(api.listRealConditionals).not.toHaveBeenCalled();
  });

  it('/real/ativacao with a release not in force reads only the release', async () => {
    shellKnowsTheReal();
    const api = realApi({
      getRealRelease: jest.fn(async () => ({
        network: 'LOCALNET',
        release: { state: 'QUARANTINE' as const, effectiveAt: '2026-11-20T12:00:00Z' },
        exitsEnabled: false,
      })),
    });
    await renderReal(api, <ActivationScreen timeZone="America/Sao_Paulo" />);

    expect(screen.getByTestId('real-release-status')).toBeInTheDocument();
    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).not.toHaveBeenCalled();
    expect(api.getCurrentLegalDocuments).not.toHaveBeenCalled();
  });

  it('/real/ativacao with the release in force reads the release, then the wallet; the consent reads no document', async () => {
    shellKnowsTheReal();
    const api = realApi({ getBotWallet: noWallet() });
    await renderReal(api, <ActivationScreen timeZone="America/Sao_Paulo" />);

    expect(screen.getByTestId('real-activation-consent')).toBeInTheDocument();
    expect(api.getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    expect(firstCall(api.getRealRelease)).toBeLessThan(firstCall(api.getBotWallet));
    expect(api.getCurrentLegalDocuments).not.toHaveBeenCalled();
  });

  it('/real/ativacao on the step of the terms reads the current document and never the wallet', async () => {
    shellKnowsTheReal();
    const api = realApi({
      getRealRelease: jest.fn(async () => {
        throw problem(403, 'TERMS_REACCEPTANCE_REQUIRED');
      }),
      getCurrentLegalDocuments: jest.fn(async () => LEGAL_CURRENT),
    });
    await renderReal(api, <ActivationScreen timeZone="America/Sao_Paulo" />);

    expect(screen.getByTestId('real-activation-terms')).toBeInTheDocument();
    expect(api.getCurrentLegalDocuments).toHaveBeenCalledTimes(1);
    expect(api.getBotWallet).not.toHaveBeenCalled();
  });
});

describe('the dialogs of the REAL in the look of the canvas, roles unchanged (BR4.9; NFR1.4, NFR5.5)', () => {
  const idleAction = {
    state: { kind: 'idle' as const },
    sending: false,
    retry: jest.fn(async () => null),
  };

  it('MoneyConfirmDialog is an alertdialog named by its title, the first focus on "Cancelar", the buttons at the end', async () => {
    const onClose = jest.fn();
    const onConfirm = jest.fn();
    render(
      <MoneyConfirmDialog
        title="Sacar"
        amount="0,500000000 SOL"
        destination="Main…1111"
        effect="O valor vai para a sua carteira principal."
        action={idleAction}
        onConfirm={onConfirm}
        onClose={onClose}
        testId="real-withdraw-confirm"
      />,
    );
    await act(async () => settle(5));

    const dialog = screen.getByRole('alertdialog', { name: 'Sacar' });
    expect(dialog).toBe(screen.getByTestId('real-withdraw-confirm'));
    expectCanvasDialog(dialog);
    expect(screen.getByTestId('real-withdraw-confirm-cancel')).toHaveFocus();
    // The pairs Valor, Destino and Efeito stay (D4-13).
    expect(within(dialog).getByText(text.confirmDialog.amount)).toBeInTheDocument();
    expect(within(dialog).getByText(text.confirmDialog.destination)).toBeInTheDocument();
    expect(within(dialog).getByText(text.confirmDialog.effect)).toBeInTheDocument();
    const actions = screen.getByTestId('real-withdraw-confirm-actions');
    expect(actions).toHaveClass('justify-end', 'gap-2.5');
    expect(screen.getByTestId('real-withdraw-confirm-cancel')).toHaveClass('border-btn-border');
    expect(screen.getByTestId('real-withdraw-confirm-submit')).toHaveClass(
      'bg-primary',
      'font-bold',
    );
    expect(screen.getByTestId('real-withdraw-confirm-submit')).not.toHaveClass('bg-destructive');
    fireEvent.click(screen.getByTestId('real-withdraw-confirm-submit'));
    expect(onConfirm).toHaveBeenCalledTimes(1);
  });

  it('without amount nor destination the effect is a plain paragraph in the support color', async () => {
    render(
      <MoneyConfirmDialog
        title="Voltar para Assinada"
        effect={text.mode.lowerEffect}
        action={idleAction}
        onConfirm={jest.fn()}
        onClose={jest.fn()}
        testId="real-mode-confirm"
      />,
    );
    await act(async () => settle(5));

    const effect = screen.getByTestId('real-mode-confirm-effect');
    expect(effect.tagName).toBe('P');
    expect(effect).toHaveClass('text-text-secondary');
    expect(screen.queryByText(text.confirmDialog.effect)).toBeNull();
  });

  it('ConditionalDialog is a dialog (not an alertdialog) in the look of the canvas, the first focus on "Cancelar"', async () => {
    const api = realApi({
      quoteRealConditional: jest.fn(() => new Promise<never>(() => undefined)),
    });
    await renderReal(
      api,
      <ConditionalDialog
        api={api}
        mint={MINT}
        tokenLabel="Test…1111"
        pickWallet={async () => signingWallet()}
        onClose={jest.fn()}
        onCreated={jest.fn()}
      />,
    );

    const dialog = screen.getByRole('dialog', { name: text.exits.dialogTitle });
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(dialog).toBe(screen.getByTestId('real-exits-dialog'));
    expect(dialog).toHaveClass(...CANVAS_CONTENT);
    for (const replaced of REPLACED_CONTENT) {
      expect(dialog).not.toHaveClass(replaced);
    }
    expect(dialog.querySelectorAll('[style]')).toHaveLength(0);
    expect(screen.getByTestId('real-exits-dialog-close')).toHaveFocus();
    expect(screen.getByTestId('real-exits-dialog-close')).toHaveClass('border-btn-border');
  });

  it('SigningDialog is a dialog in the look of the canvas, the first focus on "Assinar na carteira"', async () => {
    const api = realApi();
    await renderReal(
      api,
      <SigningDialog
        api={api}
        proposal={{
          realOrderId: ORDER_ID,
          deadline: '2026-11-16T12:00:10Z',
          session: toSigningSession(sessionDto()),
          receivedAtMs: 0,
        }}
        seconds={10}
        wallet={signingWallet()}
        returnFocusTo={null}
        onClose={jest.fn()}
        onOutcome={jest.fn()}
      />,
    );

    const dialog = screen.getByTestId('real-signing-dialog');
    expect(dialog).toHaveAttribute('role', 'dialog');
    expect(dialog).toHaveAccessibleName(/.+/);
    expectCanvasDialog(dialog);
    expect(screen.getByTestId('real-signing-sign')).toHaveFocus();
    expect(screen.getByTestId('real-signing-sign')).toHaveClass('bg-primary', 'font-bold');
    expect(screen.getByTestId('real-signing-reject')).toHaveClass('border-btn-border');
  });
});

describe('the canvas classes survive cn() over the shared kit (NFR5.5)', () => {
  it('"Assinar na carteira" and "Cancelar" are 48 px, "Assinar" with 24 px of padding', async () => {
    shellKnowsTheReal();
    await renderReal(
      realApi({ getBotWallet: noWallet() }),
      <ActivationScreen timeZone="America/Sao_Paulo" />,
    );

    const sign = screen.getByTestId('real-activation-sign');
    expect(sign).toHaveClass('h-12', 'px-6', 'bg-primary', 'font-bold');
    expect(sign).not.toHaveClass('px-5');
    const cancel = screen.getByTestId('real-activation-cancel');
    expect(cancel).toHaveClass('h-12', 'border-btn-border', 'no-underline');
    // The order of the Tab of today: the field of the cap, then "Assinar", then "Cancelar".
    const field = screen.getByLabelText(text.activation.capLabel);
    expect(field.compareDocumentPosition(sign) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(sign.compareDocumentPosition(cancel) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('"Sacar" keeps 22 px of padding over the primary pill; the two others are secondary', async () => {
    await renderReal(realApi(), <DepositWithdrawScreen />);

    const submit = screen.getByTestId('real-withdraw-submit');
    expect(submit).toHaveClass('px-[1.375rem]', 'bg-primary', 'font-bold');
    expect(submit).not.toHaveClass('px-5');
    // The spec real-ui (case 6) reads a visible outline on the focus of "Sacar": the style of the outline comes back
    // on :focus-visible over the outline-none of the pill of the canvas, which cn() keeps.
    expect(submit).toHaveClass('focus-visible:outline-solid', 'outline-none');
    for (const testId of ['real-withdraw-all', 'real-sell-all', 'real-deposit-copy']) {
      expect(screen.getByTestId(testId)).toHaveClass('border-btn-border', 'bg-card');
      expect(screen.getByTestId(testId)).not.toHaveClass('border-input');
    }
  });

  it('"Salvar modo" keeps 24 px of padding over the primary pill', async () => {
    await renderReal(realApi(), <ModeScreen />);

    const save = screen.getByTestId('real-mode-save');
    expect(save).toHaveClass('px-6', 'bg-primary', 'font-bold');
    expect(save).not.toHaveClass('px-5');
  });
});

describe('/real in the look of WebReal (US4.1; BR4.4, BR4.5, BR4.12)', () => {
  it('the large card of the balance (28 px) and the compact cards of Modo, Teto and P&L (24 px), all data-slot card', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    const balance = screen.getByTestId('real-overview-balance');
    expect(balance).toHaveClass('md:p-7', 'rounded-lg', 'bg-card', 'border-border');
    const mode = screen.getByRole('region', { name: text.overview.mode });
    for (const card of [
      mode,
      screen.getByTestId('real-cap'),
      screen.getByTestId('real-pnl-card'),
    ]) {
      expect(card.tagName).toBe('SECTION');
      expect(card).toHaveAttribute('data-slot', 'card');
      expect(card).toHaveClass('md:p-6', 'rounded-lg', 'gap-3');
      expect(card).not.toHaveClass('md:p-7');
      expect(card.querySelector('h2')).toHaveClass('text-card-title');
    }
  });

  it('the blocks of the balance: label 12 px, value in JetBrains Mono without 500, never broken; the time stays', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    for (const id of ['free', 'reserved', 'fee-reserve', 'above-cap']) {
      const value = screen.getByTestId(`real-overview-${id}`);
      expect(value).toHaveClass('font-mono', 'whitespace-nowrap', 'text-base');
      expect(value).not.toHaveClass('font-medium');
      expect(value.previousElementSibling).toHaveClass('text-xs', 'text-muted-foreground');
    }
    expect(screen.getByTestId('real-overview-free')).toHaveTextContent('1,250000000 SOL');
    expect(screen.getByTestId('real-overview-as-of')).toBeInTheDocument();
  });

  it('the shortcuts are the pills of the canvas: "Depósito e saque" primary, "Ordens" secondary, "Trocar modo" of 40 px', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    expect(screen.getByTestId('real-overview-deposit-link')).toHaveClass(
      'bg-primary',
      'font-bold',
      'no-underline',
    );
    expect(screen.getByTestId('real-overview-orders-link')).toHaveClass(
      'border-btn-border',
      'no-underline',
    );
    expect(screen.getByTestId('real-overview-mode-link')).toHaveClass(
      'min-h-10',
      'border-btn-border',
    );
    expect(screen.getByTestId('real-cap-save')).toHaveClass('bg-primary', 'font-bold');
  });

  it('the note of the cap is fixed, with its two sentences each in its own element, and describes the field', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    // Shown before anything is typed, both at once (it was a hint that changed with the value).
    const lower = screen.getByText(text.cap.lowerPath);
    const raise = screen.getByText(text.cap.raisePath);
    expect(lower.tagName).toBe('SPAN');
    expect(raise.tagName).toBe('SPAN');
    const note = screen.getByTestId('real-cap-note');
    expect(note).toContainElement(lower);
    expect(note).toContainElement(raise);
    expect(note).toHaveClass('text-support', 'text-muted-foreground');
    const field = screen.getByLabelText(text.cap.label);
    expect(field.getAttribute('aria-describedby')).toContain('real-cap-note');
    expect(document.getElementById('real-cap-input-hint')).toBeNull();

    fireEvent.change(field, { target: { value: '5' } });
    expect(screen.getAllByText(text.cap.raisePath)).toHaveLength(1);
    expect(screen.getAllByText(text.cap.lowerPath)).toHaveLength(1);
    // The line of the current cap stays (D4-3).
    expect(screen.getByTestId('real-cap-current')).toHaveTextContent('Teto: 3,000000000 SOL');
  });

  it('the field of the cap is the field of the canvas, 44 px with the border of the canvas', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    const field = screen.getByTestId('real-cap-input');
    expect(field).toHaveClass('h-11', 'rounded-md', 'border-btn-border', 'font-mono');
    expect(field.closest('div')?.parentElement).toHaveClass('items-end');
  });

  it('the pause and the release not in force are warning notices with role status, the icon hidden next to the text', async () => {
    await renderReal(
      realApi({
        getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'DIVERGENCE' })),
        getRealRelease: jest.fn(async () => ({
          network: 'LOCALNET',
          release: { state: 'REVOKED' as const },
          exitsEnabled: false,
        })),
      }),
      <OverviewScreen timeZone="America/Sao_Paulo" />,
    );

    for (const testId of ['real-pause-banner', 'real-release-status']) {
      const notice = screen.getByTestId(testId);
      expect(notice).toHaveAttribute('role', 'status');
      expect(notice).toHaveAttribute('data-variant', 'warning');
      const icon = notice.querySelector('svg');
      expect(icon).toHaveAttribute('aria-hidden', 'true');
      expect(notice.textContent?.trim()).not.toBe('');
    }
    expect(screen.getByTestId('real-pause-banner')).toHaveTextContent(text.paused.withdrawStill);
  });
});

describe('/real/ativacao in the look of WebRealAtivacao (US4.2; BR4.6)', () => {
  it('the consent: the notice of the canvas with the plain shield, the large card and the field of the canvas', async () => {
    await renderReal(
      realApi({ getBotWallet: noWallet() }),
      <ActivationScreen timeZone="America/Sao_Paulo" />,
    );

    const consent = screen.getByTestId('real-activation-consent');
    expect(consent).toHaveClass('md:p-7');
    expect(within(consent).getByRole('heading', { level: 2 })).toHaveClass('text-[1.375rem]');
    const notice = screen.getByTestId('real-activation-consent-notice');
    expect(notice).toHaveAttribute('data-slot', 'canvas-notice');
    expect(notice).toHaveTextContent('Esta assinatura não é a do login e não movimenta fundos.');
    expect(notice).not.toHaveClass('font-medium');
    const icon = notice.querySelector('svg');
    expect(icon).toHaveAttribute('aria-hidden', 'true');
    expect(icon).toHaveClass('lucide-shield');
    expect(icon).not.toHaveClass('lucide-shield-check');
    expect(screen.getByTestId('real-activation-cap')).toHaveClass('border-btn-border', 'h-11');
  });

  it('the terms: the large card, the scroll box on the muted block of 14 px and "Continuar" of 48 px after the native box', async () => {
    await renderReal(
      realApi({
        getRealRelease: jest.fn(async () => {
          throw problem(403, 'TERMS_REACCEPTANCE_REQUIRED');
        }),
        getCurrentLegalDocuments: jest.fn(async () => LEGAL_CURRENT),
      }),
      <ActivationScreen timeZone="America/Sao_Paulo" />,
    );

    expect(screen.getByTestId('real-activation-terms')).toHaveClass('md:p-7');
    expect(screen.getByTestId('real-terms-text')).toHaveClass('rounded-inner', 'bg-muted');
    const box = screen.getByTestId('real-terms-box');
    expect(box.tagName).toBe('INPUT');
    const next = screen.getByTestId('real-terms-continue');
    expect(next).toHaveClass('h-12', 'px-6', 'bg-primary');
    expect(box.compareDocumentPosition(next) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('"Pronto" only after the activation: the dashed compact card, the whole address with "Copiar" (D4-5)', async () => {
    const api = realApi({
      getBotWallet: noWallet(),
      requestRealChallenge: jest.fn(async () => ({
        challengeId: '0c0c0000-0000-4000-8000-000000000001',
        message: 'Eureka Trader - consentimento REAL v1\npurpose: ACTIVATE',
        nonce: 'n',
        expiresAt: '2026-11-16T12:05:00Z',
      })),
      activateBotWallet: jest.fn(async () => walletDto()),
    });
    await renderReal(
      api,
      <ActivationScreen pickWallet={async () => signingWallet()} timeZone="America/Sao_Paulo" />,
    );
    expect(screen.queryByTestId('real-activation-done')).toBeNull();

    await click('real-activation-sign');
    await click('real-activation-confirm-submit');

    const done = screen.getByTestId('real-activation-done');
    expect(done.tagName).toBe('SECTION');
    expect(done).toHaveAttribute('data-slot', 'card');
    expect(done).toHaveClass('border-dashed', 'border-btn-border', 'rounded-lg', 'md:p-6');
    expect(screen.getByTestId('real-activation-address')).toHaveTextContent(BOT_ADDRESS);
    expect(screen.getByTestId('real-activation-address')).toHaveClass('rounded-md', 'font-mono');
    expect(screen.getByTestId('real-activation-copy')).toHaveClass('border-btn-border');
    expect(screen.getByTestId('real-activation-deposit-link')).toHaveClass('bg-primary');
    expect(done.querySelectorAll('[style]')).toHaveLength(0);
  });
});

describe('/real/deposito-saque in the look of WebRealSaque (US4.3; BR4.7, BR4.12)', () => {
  it('the blocks of the withdrawal: one column until the card "Sacar" is 384 px wide (container query), then two, 12 px, never broken in the middle', async () => {
    await renderReal(realApi(), <DepositWithdrawScreen />);

    const blocks = screen.getByTestId('real-withdraw-blocks');
    expect(blocks).toHaveClass('grid-cols-1', '@sm:grid-cols-2');
    expect(blocks).not.toHaveClass('md:grid-cols-2');
    expect(screen.getByTestId('real-withdraw')).toHaveClass('@container');
    for (const testId of ['real-withdraw-available', 'real-withdraw-reserved']) {
      const value = screen.getByTestId(testId);
      expect(value).toHaveClass('whitespace-nowrap', 'font-mono');
      expect(value.parentElement).toHaveClass('p-3', 'rounded-inner', 'bg-muted');
      expect(value.previousElementSibling).toHaveClass('text-xs');
    }
    // The field of the amount in the width of the card.
    expect(screen.getByTestId('real-withdraw-amount')).toHaveClass('w-full');
    expect(screen.getByTestId('real-withdraw-amount').parentElement).not.toHaveClass('max-w-sm');
  });

  it('the address of the deposit is whole on a block of radius 12', async () => {
    await renderReal(realApi(), <DepositWithdrawScreen />);

    const address = screen.getByTestId('real-deposit-address');
    expect(address).toHaveTextContent(BOT_ADDRESS);
    expect(address).toHaveClass('rounded-md', 'bg-muted', 'font-mono');
  });

  it('without the new acceptance the notice of the terms is a warning notice with role status and its icon', async () => {
    await renderReal(
      realApi({
        getRealRelease: jest.fn(async () => {
          throw problem(403, 'TERMS_REACCEPTANCE_REQUIRED');
        }),
      }),
      <DepositWithdrawScreen />,
    );

    const notice = screen.getByTestId('real-terms-pending');
    expect(notice).toHaveAttribute('role', 'status');
    expect(notice).toHaveAttribute('data-variant', 'warning');
    expect(notice.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(notice).toHaveTextContent(text.depositWithdraw.termsPending);
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
  });
});

describe('/real/modo in the look of WebRealModo (US4.4; BR4.8; NFR3.4)', () => {
  it('each card: the label with only the name, the description by aria-describedby, the classes of the option card', async () => {
    await renderReal(realApi(), <ModeScreen />);

    const radio = screen.getByTestId('real-mode-option-AUTO_FULL');
    expect(radio).toHaveAccessibleName('Automática total');
    expect(radio).toHaveAccessibleDescription(text.mode.options.AUTO_FULL?.description as string);
    const card = screen.getByTestId('real-mode-card-AUTO_FULL');
    expect(card).toHaveClass(
      'rounded-option',
      'has-[input:checked]:bg-option-selected',
      'gap-x-3.5',
    );
    expect(card.tagName).toBe('P');
    expect(screen.getByTestId('real-mode-form')).toHaveClass('md:p-7');
    expect(screen.getByTestId('real-mode-selector').querySelector('legend')).toHaveClass(
      'text-xl',
      'font-bold',
    );
  });

  it('with the exits off "Automática nas saídas" is disabled with "Em breve", in a card at 60%', async () => {
    await renderReal(realApi(), <ModeScreen />);

    const radio = screen.getByTestId('real-mode-option-AUTO_EXITS');
    expect(radio).toBeDisabled();
    expect(radio).toHaveAccessibleDescription(text.mode.soon);
    expect(screen.getByTestId('real-mode-card-AUTO_EXITS')).toHaveClass(
      'has-[input:disabled]:opacity-60',
    );
  });

  it('"Salvar modo" stays disabled with its reason while nothing changed (D4-8)', async () => {
    await renderReal(realApi(), <ModeScreen />);

    expect(screen.getByTestId('real-mode-save')).toBeDisabled();
    expect(screen.getByTestId('real-mode-save')).toHaveAccessibleDescription(text.mode.unchanged);
    fireEvent.click(screen.getByTestId('real-mode-option-AUTO_FULL'));
    expect(screen.getByTestId('real-mode-save')).toBeEnabled();
  });
});

describe('/real/ordens in the look of WebRealOrdens (US4.5; BR4.10, BR4.11)', () => {
  function conditional(id: string, state: string) {
    return {
      conditionalOrderId: id,
      positionMint: MINT,
      kind: 'OCO' as const,
      stopPriceUsd: '0.00008',
      takeProfitPriceUsd: '0.00015',
      amountBaseUnits: '5000',
      state: state as 'OPEN',
      needsUserCancellation: false,
      createdAt: '2026-11-17T12:00:00Z',
    };
  }

  it('the tabs on the rail of the canvas: 40 px, 0 18 px, the other one in the support color, none with a border', async () => {
    await renderReal(
      realApi({ listRealOrders: jest.fn(async () => ({ items: [], total: 0 })) }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );

    expect(screen.getByTestId('real-orders-tabs')).toHaveClass('rounded-full', 'bg-muted', 'p-1');
    for (const tab of screen.getAllByRole('tab')) {
      expect(tab).toHaveClass('min-h-10', 'px-[1.125rem]', 'text-text-secondary', 'border-0');
      expect(tab).not.toHaveClass('border-border');
      expect(tab).not.toHaveClass('aria-selected:shadow-(--shadow-segment)');
    }
  });

  it('the header of the table in upper case 12 px 600 muted, and "Carregar mais" secondary', async () => {
    await renderReal(
      realApi({
        listRealOrders: jest.fn(async () => ({
          items: [orderDto({ state: 'CONFIRMED' })],
          total: 2,
          nextCursor: 'next',
        })),
      }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );

    expect(screen.getByTestId('real-orders-table')).toHaveClass(
      '[&_thead_th]:uppercase',
      '[&_thead_th]:text-xs',
      '[&_thead_th]:font-semibold',
      '[&_thead_th]:text-muted-foreground',
    );
    expect(screen.getByTestId('real-orders-scroll')).toHaveClass('rounded-lg', 'px-3', 'py-2');
    expect(screen.getByTestId('real-orders-more')).toHaveClass('border-btn-border');
  });

  it('the conditionals sit in the same table, each state written in the badge of its meaning', async () => {
    const states = Object.keys(CONDITIONAL_STATE_VARIANTS);
    await renderReal(
      realApi({
        listRealOrders: jest.fn(async () => ({ items: [], total: 0 })),
        listRealConditionals: jest.fn(async () => ({
          items: states.map((state, index) => conditional(`c-${index}`, state)),
          total: states.length,
        })),
      }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );
    await click('real-orders-tab-conditionals');

    const list = screen.getByTestId('real-exits-list');
    expect(list).toHaveClass('rounded-lg', 'bg-card', 'border-border', 'px-3', 'py-2');
    expect(within(list).getByRole('table')).toHaveClass('[&_thead_th]:uppercase');
    states.forEach((state, index) => {
      const badge = screen.getByTestId(`real-exits-state-badge-c-${index}`);
      expect(badge).toHaveAttribute('data-slot', 'badge');
      const variant = CONDITIONAL_STATE_VARIANTS[state as keyof typeof CONDITIONAL_STATE_VARIANTS];
      expect(badge).toHaveClass(`bg-badge-${variant}-bg`, `text-badge-${variant}-fg`);
      expect(screen.getByTestId(`real-exits-state-c-${index}`)).toHaveTextContent(
        text.exits.states[state] as string,
      );
    });
    expect(screen.getByTestId('real-exits-state-badge-c-1')).toHaveTextContent(/^Aberta$/);
    expect(screen.getByTestId('real-exits-cancel-c-1')).toHaveClass('border-btn-border');
  });

  it('the export stays below the tabs, in the large card with the fields of the canvas and the secondary button', async () => {
    await renderReal(
      realApi({ listRealOrders: jest.fn(async () => ({ items: [], total: 0 })) }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );

    const panel = screen.getByTestId('real-fiscal-export');
    expect(panel).toHaveClass('md:p-7');
    expect(screen.getByTestId('real-fiscal-from')).toHaveClass('border-btn-border', 'h-11');
    expect(screen.getByTestId('real-fiscal-button')).toHaveClass('border-btn-border');
    expect(
      screen.getByTestId('real-orders-tabs').compareDocumentPosition(panel) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });
});

describe('one h1 per REAL screen, and no style attribute (NFR1.4, NFR3.3)', () => {
  it.each([
    ['/real', () => <OverviewScreen timeZone="America/Sao_Paulo" />],
    ['/real/deposito-saque', () => <DepositWithdrawScreen />],
    ['/real/modo', () => <ModeScreen />],
    ['/real/ordens', () => <OrdersScreen timeZone="America/Sao_Paulo" />],
  ])('%s has one h1 with the REAL badge', async (_path, node) => {
    const { container } = await renderReal(
      realApi({ listRealOrders: jest.fn(async () => ({ items: [], total: 0 })) }),
      node(),
    );

    const titles = screen.getAllByRole('heading', { level: 1 });
    expect(titles).toHaveLength(1);
    expect(titles[0]).toHaveTextContent(/REAL$/);
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('/real/ativacao has one h1 with the REAL badge', async () => {
    const { container } = await renderReal(
      realApi({ getBotWallet: noWallet() }),
      <ActivationScreen timeZone="America/Sao_Paulo" />,
    );

    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });
});

/**
 * 261216-web-canvas-fidelity U4, Step 11 (unit-test-instructions "Cobertura esperada": every REAL screen and component
 * that changed at 90% of lines at least): the branches of today of the cap and of the signing dialog that no test
 * reached, now inside the dialogs of the canvas. The behaviour is the one of today.
 */
describe('the cap and the signing dialog of today, inside the dialogs of the canvas (BR4.9, BR4.13)', () => {
  function capApi(overrides: Partial<GuestApi> = {}) {
    return realApi({
      requestRealChallenge: jest.fn(async () => ({
        challengeId: '0c0c0000-0000-4000-8000-000000000002',
        message: 'RAISE_CAP 5000000000',
        nonce: 'n',
        expiresAt: '2026-11-16T12:05:00Z',
      })),
      changeRealPreferences: jest.fn(async () => walletDto({ capLamports: '5000000000' })),
      ...overrides,
    });
  }

  async function openRaise(
    api: jest.Mocked<GuestApi>,
    wallet: ReturnType<typeof signingWallet> | null,
  ) {
    await renderReal(
      api,
      <OverviewScreen pickWallet={async () => wallet} timeZone="America/Sao_Paulo" />,
    );
    fireEvent.change(screen.getByLabelText(text.cap.label), { target: { value: '5' } });
    await click('real-cap-save');
    expect(
      screen.getByRole('alertdialog', { name: text.cap.confirmRaiseTitle }),
    ).toBeInTheDocument();
  }

  it('raising without a compatible wallet says so inside the dialog and sends nothing', async () => {
    const api = capApi();
    await openRaise(api, null);
    await click('real-cap-confirm-submit');

    expect(screen.getByTestId('real-cap-confirm-notice')).toHaveTextContent(
      text.activation.noWallet,
    );
    expect(api.requestRealChallenge).not.toHaveBeenCalled();
    expect(api.changeRealPreferences).not.toHaveBeenCalled();
  });

  it('a wallet that refuses to sign says so, and "Cancelar" closes the dialog without any request', async () => {
    const api = capApi();
    const wallet = signingWallet({
      signMessage: jest.fn(async () => {
        throw new Error('User rejected');
      }),
    });
    await openRaise(api, wallet);
    await click('real-cap-confirm-submit');

    expect(screen.getByTestId('real-cap-confirm-notice')).toHaveTextContent(text.walletRefused);
    expect(api.changeRealPreferences).not.toHaveBeenCalled();
    await click('real-cap-confirm-cancel');
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.queryByTestId('real-cap-problem')).toBeNull();
  });

  it('a refused challenge shows the text of the server inside the dialog', async () => {
    const api = capApi({
      requestRealChallenge: jest.fn(async () => {
        throw problem(422, 'CAP_ABOVE_MAXIMUM');
      }),
    });
    await openRaise(api, signingWallet());
    await click('real-cap-confirm-submit');

    expect(screen.getByTestId('real-cap-confirm-notice')).toHaveTextContent('O teto máximo');
    expect(api.changeRealPreferences).not.toHaveBeenCalled();
  });

  it('a failed raise keeps the dialog with "Tentar de novo", which resends the same body', async () => {
    const changeRealPreferences = jest
      .fn()
      .mockRejectedValueOnce(problem(0, 'NETWORK'))
      .mockResolvedValue(walletDto({ capLamports: '5000000000' }));
    const api = capApi({ changeRealPreferences });
    await openRaise(api, signingWallet());
    await click('real-cap-confirm-submit');
    expect(screen.getByTestId('real-cap-confirm-error')).toHaveTextContent(text.errors.NETWORK);

    await click('real-cap-confirm-error-retry');

    expect(changeRealPreferences).toHaveBeenCalledTimes(2);
    expect(changeRealPreferences.mock.calls[1]).toEqual(changeRealPreferences.mock.calls[0]);
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.getByTestId('real-cap-notice')).toHaveTextContent(text.cap.saved);
  });

  it('a failed lowering shows its error with "Tentar de novo" (secondary), which saves it', async () => {
    const changeRealPreferences = jest
      .fn()
      .mockRejectedValueOnce(problem(0, 'NETWORK'))
      .mockResolvedValue(walletDto({ capLamports: '1000000000' }));
    await renderReal(
      capApi({ changeRealPreferences }),
      <OverviewScreen timeZone="America/Sao_Paulo" />,
    );
    fireEvent.change(screen.getByLabelText(text.cap.label), { target: { value: '1' } });
    await click('real-cap-save');
    expect(screen.getByTestId('real-cap-error-retry')).toHaveClass('border-btn-border');

    await click('real-cap-error-retry');

    expect(changeRealPreferences).toHaveBeenCalledTimes(2);
    expect(screen.getByTestId('real-cap-notice')).toHaveTextContent(text.cap.saved);
  });

  it('"Definir stop e alvo" opens the dialog of the exits, and "Cancelar" closes it', async () => {
    await renderReal(
      realApi({
        getRealRelease: jest.fn(async () => ({
          network: 'LOCALNET',
          release: { state: 'ACTIVE' as const, effectiveAt: '2026-11-10T12:00:00Z' },
          exitsEnabled: true,
        })),
        getBotWallet: jest.fn(async () => walletDto({ mode: 'AUTO_EXITS' })),
        getRealPnl: jest.fn(async () =>
          pnlDto({
            positions: [
              {
                mint: MINT,
                baseUnits: '5000',
                costLamports: '50000000',
                priceStatus: 'KNOWN',
                valueLamports: '60000000',
                unrealizedLamports: '10000000',
              },
            ],
          }),
        ),
        quoteRealConditional: jest.fn(() => new Promise<never>(() => undefined)),
      }),
      <OverviewScreen pickWallet={async () => signingWallet()} timeZone="America/Sao_Paulo" />,
    );
    const define = screen.getByTestId(`real-exits-define-${MINT}`);
    expect(define).toHaveClass('border-btn-border', 'min-h-10');

    await click(`real-exits-define-${MINT}`);
    expect(screen.getByRole('dialog', { name: text.exits.dialogTitle })).toBeInTheDocument();
    await click('real-exits-dialog-close');

    expect(screen.queryByRole('dialog')).toBeNull();
  });

  async function renderSigning(api: jest.Mocked<GuestApi>, wallet = signingWallet()) {
    const onOutcome = jest.fn();
    await renderReal(
      api,
      <SigningDialog
        api={api}
        proposal={{
          realOrderId: ORDER_ID,
          deadline: '2026-11-16T12:00:10Z',
          session: null,
          receivedAtMs: 0,
        }}
        seconds={10}
        wallet={wallet}
        returnFocusTo={null}
        onClose={jest.fn()}
        onOutcome={onOutcome}
      />,
    );
    return onOutcome;
  }

  it('the signing dialog reads the session it does not have yet, then shows the proposal', async () => {
    const api = realApi({ getRealSigningSession: jest.fn(async () => sessionDto()) });
    await renderSigning(api);

    expect(api.getRealSigningSession).toHaveBeenCalledWith(ORDER_ID);
    expect(screen.getByTestId('real-signing-input')).toHaveTextContent('0,200000000 SOL');
    expect(screen.getByTestId('real-signing-sign')).toBeEnabled();
  });

  it.each([
    ['SIGNING_DEADLINE_EXPIRED', 422, 'expired'],
    ['SIGNED_MESSAGE_MISMATCH', 422, 'mismatch'],
    ['SIGNING_POLICY_REFUSED', 422, 'policyRefused'],
    ['NOT_FOUND', 404, 'notWaiting'],
    ['INTERNAL', 500, 'notWaiting'],
  ])(
    'a session that cannot be read with %s ends the dialog as %s',
    async (code, status, outcome) => {
      const onOutcome = await renderSigning(
        realApi({
          getRealSigningSession: jest.fn(async () => {
            throw problem(status, code);
          }),
        }),
      );

      expect(onOutcome).toHaveBeenCalledWith(outcome);
    },
  );

  it('a wallet that cannot sign transactions ends the dialog as walletCannotSign, with nothing sent', async () => {
    const api = realApi({
      getRealSigningSession: jest.fn(async () => sessionDto()),
      submitRealSignedTransaction: jest.fn(),
    });
    const onOutcome = await renderSigning(api, signingWallet({ canSignTransaction: false }));
    await click('real-signing-sign');

    expect(onOutcome).toHaveBeenCalledWith('walletCannotSign');
    expect(api.submitRealSignedTransaction).not.toHaveBeenCalled();
  });
});
