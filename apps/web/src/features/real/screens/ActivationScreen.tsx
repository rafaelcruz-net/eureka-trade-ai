'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Info, Shield } from 'lucide-react';
import { useQuietApi } from '@/lib/api/ApiProvider';
import type { CurrentLegalDocuments } from '@/lib/api/guest-api';
import { encodeBase58 } from '@/lib/base58';
import { cn } from '@/lib/utils';
import { AppShell } from '@/components/shell/AppShell';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { CardSection } from '@/components/ui/card';
import { nativeControlClasses } from '@/components/ui/native-controls';
import {
  actionsClasses,
  mutedText,
  noticeClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { useRequireSession } from '@/features/auth/useRequireSession';
import type { WalletPort } from '@/features/auth/wallets';
import {
  realCall,
  realReads,
  toBotWallet,
  toRealError,
  type BotWallet,
  type RealError,
} from '@/features/real/api';
import { useLoad } from '@/features/real/hooks/useLoad';
import { useMoneyAction } from '@/features/real/hooks/useMoneyAction';
import { formatSolAmount, MAX_CAP_LAMPORTS, parseSol } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { isRealUnavailable } from '@/features/real/components/RealArea';
import {
  realChoiceClasses,
  realLargeTitleClasses,
  realNarrowMainClasses,
  realPanelClasses,
  realNoteClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';
import { ActivationSteps } from '@/features/real/components/ActivationSteps';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { RealBadge } from '@/features/real/components/RealBadge';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { ReleaseStatus } from '@/features/real/components/ReleaseStatus';
import { SolAmountInput } from '@/features/real/components/SolAmountInput';
import { firstWallet } from '@/features/real/components/SigningBanner';
import { updateSessionReal } from '@/features/real/session-real';

const copy = text.activation;
const TITLE_ID = 'real-activation-title';

/**
 * 261210-restyle-v2 U3 (W16 WebRealAtivacao; BR2.3): each step in its own card, with the h2 of today in the size of the
 * canvas. 261213-canvas-fidelity U4 (BR2.2 to BR2.5; founder Q2): the rail "Etapas da ativação" above the card takes the
 * place of "Passo N de 3"; the h2 of the terms and of the consent in 22 px, the one of "Pronto" in 20 px.
 */
const stepTitleClasses = realLargeTitleClasses;
const doneTitleClasses = 'my-0 text-xl leading-7 font-bold';

/** The step of the rail of each step of the screen; the other states have no rail. */
const RAIL_STEP: Partial<Record<Step['kind'], 1 | 2 | 3>> = { terms: 1, consent: 2, done: 3 };

type Step =
  | { kind: 'loading' }
  | { kind: 'unavailable' }
  | { kind: 'error'; error: RealError; retry: () => void }
  | { kind: 'release' }
  | { kind: 'terms' }
  | { kind: 'consent' }
  | { kind: 'done'; wallet: BotWallet };

/**
 * 261113-trading-real-bot U6, R1 `/real/ativacao` (US1.1, US1.2; BR1.2, BR2.1 to BR2.5, BR6.1 to BR6.3; S2 to S7, S43):
 *
 * 1. Without an effective release it shows the state of the release instead of the steps (BR2.5).
 * 2. Without the acceptance of the current terms: step 1, the text of the current version and the box; "Continuar"
 *    stays disabled with the reason in text until the box is marked; the acceptance goes through the existing route.
 * 3. Step 2: the initial cap (1 SOL by default, at most 10), the confirmation, the challenge ACTIVATE signed by the main
 *    wallet with `signMessage`, unchanged, and the activation with the Idempotency-Key of that exact body.
 * 4. Step 3: the address with "Copiar" and "Ir para Depósito e saque".
 *
 * It reads through the API without the handler of the reacceptance lock, because step 1 IS the acceptance; with an
 * active wallet it goes to `/real` (BR1.2).
 */
export function ActivationScreen({
  pickWallet = firstWallet,
  timeZone,
  newKey,
}: {
  pickWallet?: () => Promise<WalletPort | null>;
  timeZone?: string;
  newKey?: () => string;
}) {
  const status = useRequireSession('/real/ativacao');
  const api = useQuietApi();
  const reads = useMemo(() => realReads(api), [api]);
  const router = useRouter();
  const authenticated = status === 'authenticated';
  const release = useLoad(reads.release, authenticated);
  const releaseActive =
    release.load.kind === 'ready' && release.load.data.release.state === 'ACTIVE';
  const wallet = useLoad(reads.wallet, authenticated && releaseActive);
  const [done, setDone] = useState<BotWallet | null>(null);
  const hasWallet = wallet.load.kind === 'ready' && done === null;

  useEffect(() => {
    if (hasWallet) {
      router.replace('/real');
    }
  }, [hasWallet, router]);

  const step = ((): Step => {
    if (done) {
      return { kind: 'done', wallet: done };
    }
    if (release.load.kind === 'loading') {
      return { kind: 'loading' };
    }
    if (release.load.kind === 'error') {
      const { error } = release.load;
      if (error.code === 'TERMS_REACCEPTANCE_REQUIRED') {
        return { kind: 'terms' };
      }
      if (isRealUnavailable(error.code, error.status)) {
        return { kind: 'unavailable' };
      }
      return { kind: 'error', error, retry: release.reload };
    }
    if (!releaseActive) {
      return { kind: 'release' };
    }
    if (wallet.load.kind === 'loading' || wallet.load.kind === 'ready') {
      return { kind: 'loading' };
    }
    if (wallet.load.error.status === 404) {
      return { kind: 'consent' };
    }
    return { kind: 'error', error: wallet.load.error, retry: wallet.reload };
  })();
  const railStep = RAIL_STEP[step.kind];

  return (
    // 261206-frontend-redesign U3 (BR3.1): the main and the title of the REAL area; each step in a REAL Card.
    // 261213-canvas-fidelity U1 (BR2.1, BR2.7): the h1 is drawn by the frame, with the REAL badge of today inside it.
    <AppShell
      current="real"
      titleId={TITLE_ID}
      title={copy.title}
      titleTag={<RealBadge testId="real-activation-badge" />}
      className={realNarrowMainClasses}
    >
      {railStep !== undefined && (
        <ActivationSteps
          current={railStep}
          steps={copy.stepNames}
          label={copy.stepsLabel}
          doneLabel={copy.stepDone}
          stepItem={copy.stepItem}
        />
      )}
      {step.kind === 'loading' && (
        <p role="status" className="my-0" data-testid="real-loading">
          {text.loading}
        </p>
      )}
      {step.kind === 'unavailable' && (
        <p
          role="status"
          className={noticeClasses('default', 'flex items-start gap-2')}
          data-testid="real-unavailable"
        >
          <Info aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-primary" />
          <span>{text.unavailable}</span>
        </p>
      )}
      {step.kind === 'error' && (
        <RealErrorNotice error={step.error} onRetry={step.retry} testId="real-activation-error" />
      )}
      {step.kind === 'release' && release.load.kind === 'ready' && (
        <ReleaseStatus release={release.load.data.release} timeZone={timeZone} />
      )}
      {step.kind === 'terms' && <TermsStep onAccepted={release.reload} newKey={newKey} />}
      {step.kind === 'consent' && (
        <ConsentStep
          pickWallet={pickWallet}
          newKey={newKey}
          onActivated={(activated) => {
            updateSessionReal({ available: true, mode: activated.mode });
            setDone(activated);
          }}
        />
      )}
      {step.kind === 'done' && <DoneStep wallet={step.wallet} />}
    </AppShell>
  );
}

/** Step 1 (BR2.1, BR2.2, S4, S5): the text of the current terms, the box and the acceptance. */
function TermsStep({ onAccepted, newKey }: { onAccepted: () => void; newKey?: () => string }) {
  const api = useQuietApi();
  const [documents, setDocuments] = useState<CurrentLegalDocuments | null>(null);
  const [loadError, setLoadError] = useState<RealError | null>(null);
  const [checked, setChecked] = useState(false);
  const accept = useMoneyAction(
    (version: string, key: string) => realCall(() => api.acceptTerms(version, key)),
    { newKey },
  );

  const load = useCallback(() => {
    setLoadError(null);
    api
      .getCurrentLegalDocuments()
      .then(setDocuments, (failure: unknown) => setLoadError(toRealError(failure)));
  }, [api]);
  useEffect(load, [load]);

  async function submit() {
    if (documents && (await accept.submit(documents.version))) {
      onAccepted();
    }
  }

  return (
    <CardSection
      aria-labelledby="real-terms-title"
      className={realPanelClasses}
      data-testid="real-activation-terms"
    >
      <h2 id="real-terms-title" className={stepTitleClasses}>
        {copy.termsTitle}
      </h2>
      {!documents && !loadError && (
        <p role="status" className="my-0">
          {copy.termsLoading}
        </p>
      )}
      {loadError && (
        <RealErrorNotice
          error={loadError}
          message={copy.termsError}
          onRetry={load}
          testId="real-terms-load-error"
        />
      )}
      {documents && (
        // A scroll box reachable by keyboard (Tab, then the arrows); the global outline shows its focus.
        <div
          className="grid max-h-80 gap-3 overflow-y-auto rounded-inner bg-muted p-3.5 text-sm"
          tabIndex={0}
          data-testid="real-terms-text"
        >
          {documents.terms.sections.map((section) => (
            <section key={section.id} className="grid gap-2">
              <h3 className={subTitleClasses}>{section.title}</h3>
              {section.paragraphs.map((paragraph, index) => (
                <p key={index} className="my-0">
                  {paragraph}
                </p>
              ))}
            </section>
          ))}
        </div>
      )}
      <p className={realChoiceClasses}>
        <input
          id="real-terms-box"
          type="checkbox"
          checked={checked}
          disabled={!documents || accept.sending}
          className={nativeControlClasses.checkbox}
          onChange={(event) => setChecked(event.target.checked)}
          data-testid="real-terms-box"
        />{' '}
        <label htmlFor="real-terms-box" className="cursor-pointer">
          {copy.termsBox}
        </label>
      </p>
      {!checked && (
        <p className={mutedText} id="real-terms-reason" data-testid="real-terms-reason">
          {copy.continueDisabled}
        </p>
      )}
      {accept.state.kind === 'error' && (
        <RealErrorNotice
          error={accept.state.error}
          message={copy.termsFailed}
          onRetry={() => void accept.retry().then((result) => result && onAccepted())}
          testId="real-terms-error"
        />
      )}
      <button
        type="button"
        className={cn(canvasButtonVariants({ variant: 'primary' }), 'h-12 self-start px-6')}
        disabled={!checked || !documents || accept.sending}
        aria-describedby={checked ? undefined : 'real-terms-reason'}
        onClick={() => void submit()}
        data-testid="real-terms-continue"
      >
        {accept.sending ? text.sending : copy.continue}
      </button>
    </CardSection>
  );
}

/** Step 2 (BR2.4, BR5.1, BR5.2, BR6.1 to BR6.3, S7): the initial cap and the consent ACTIVATE signed by the main wallet. */
function ConsentStep({
  pickWallet,
  newKey,
  onActivated,
}: {
  pickWallet: () => Promise<WalletPort | null>;
  newKey?: () => string;
  onActivated: (wallet: BotWallet) => void;
}) {
  const api = useQuietApi();
  const [cap, setCap] = useState('1');
  const [confirming, setConfirming] = useState(false);
  const [signing, setSigning] = useState(false);
  const [problem, setProblem] = useState<string | null>(null);
  const opener = useRef<HTMLButtonElement>(null);
  const parsed = parseSol(cap, { max: MAX_CAP_LAMPORTS });
  const capError = parsed.ok ? null : (text.cap.invalid[parsed.reason] ?? null);
  const activate = useMoneyAction(
    (body: { challengeId: string; signature: string }, key: string) =>
      realCall(() => api.activateBotWallet(body, key)).then(toBotWallet),
    { newKey },
  );

  async function confirm() {
    if (!parsed.ok || signing || activate.sending) {
      return;
    }
    setProblem(null);
    const wallet = await pickWallet();
    if (!wallet) {
      setProblem(copy.noWallet);
      return;
    }
    setSigning(true);
    let body: { challengeId: string; signature: string };
    try {
      await wallet.connect();
      const challenge = await realCall(() =>
        api.requestRealChallenge({ kind: 'ACTIVATE', capLamports: parsed.lamports.toString() }),
      );
      const signature = await wallet.signMessage(new TextEncoder().encode(challenge.message ?? ''));
      body = { challengeId: challenge.challengeId ?? '', signature: encodeBase58(signature) };
    } catch (failure) {
      setSigning(false);
      setProblem(
        failure instanceof Error && failure.name === 'RealError'
          ? toRealError(failure).text
          : copy.walletRefused,
      );
      return;
    }
    setSigning(false);
    finished(await activate.submit(body));
  }

  function finished(activated: BotWallet | null) {
    if (activated) {
      setConfirming(false);
      onActivated(activated);
    }
  }

  return (
    <CardSection
      aria-labelledby="real-consent-title"
      className={realPanelClasses}
      data-testid="real-activation-consent"
    >
      <h2 id="real-consent-title" className={stepTitleClasses}>
        {copy.consentTitle}
      </h2>
      <p className="my-0 text-text-secondary">{copy.consentIntro}</p>
      {/* 261210-restyle-v2 U3 (W16 WebRealAtivacao): the note of the consent on the muted surface, with the shield.
          261213-canvas-fidelity U4 (BR2.4): on the muted block of 14 px of the artboard.
          261216-web-canvas-fidelity U4 (BR4.6): the notice of the canvas (CanvasNotice) with the plain shield of the
          board (Shield, not ShieldCheck) and the weight of the text. */}
      <CanvasNotice icon={Shield} data-testid="real-activation-consent-notice">
        <p>{copy.consentNotLogin}</p>
      </CanvasNotice>
      <SolAmountInput
        id="real-activation-cap"
        label={copy.capLabel}
        value={cap}
        onChange={setCap}
        error={capError}
        testId="real-activation-cap"
        className="max-w-80"
      />
      {problem && !confirming && (
        <p
          role="alert"
          className={noticeClasses('destructive')}
          data-testid="real-activation-problem"
        >
          {problem}
        </p>
      )}
      {/* 261213-canvas-fidelity U4 (BR2.4; founder Q9): "Assinar na carteira" as the primary pill of 48 px and, after it
          in the order of the HTML, "Cancelar": a plain link to "/" that calls nothing (no challenge, no activation, no
          wallet). It is not drawn while the confirmation is open. */}
      <p className={cn(actionsClasses, 'my-0 gap-3')}>
        <button
          ref={opener}
          type="button"
          className={cn(canvasButtonVariants({ variant: 'primary' }), 'h-12 px-6')}
          disabled={!parsed.ok}
          onClick={() => setConfirming(true)}
          data-testid="real-activation-sign"
        >
          {copy.sign}
        </button>{' '}
        {!confirming && (
          <Link
            href="/"
            className={cn(canvasButtonVariants({ variant: 'secondary' }), 'h-12')}
            data-testid="real-activation-cancel"
          >
            {text.cancel}
          </Link>
        )}
      </p>
      {confirming && parsed.ok && (
        <MoneyConfirmDialog
          title={copy.confirmTitle}
          amount={formatSolAmount(parsed.lamports)}
          effect={copy.confirmEffect(formatSolAmount(parsed.lamports))}
          action={{ ...activate, sending: activate.sending || signing }}
          onConfirm={() => void confirm()}
          onClose={() => {
            activate.reset();
            setProblem(null);
            setConfirming(false);
          }}
          returnFocusTo={opener.current}
          notice={problem}
          onRetry={() => void activate.retry().then(finished)}
          testId="real-activation-confirm"
        />
      )}
    </CardSection>
  );
}

/** Step 3 (S7): the address of the bot wallet with "Copiar" and the way to the deposit. */
function DoneStep({ wallet }: { wallet: BotWallet }) {
  const [copied, setCopied] = useState<string | null>(null);
  async function copyAddress() {
    try {
      await navigator.clipboard.writeText(wallet.address);
      setCopied(text.copied);
    } catch {
      setCopied(text.copyFailed);
    }
  }
  return (
    // 261216-web-canvas-fidelity U4 (BR4.6; D4-5): the compact card of the canvas with the DASHED border of the canvas
    // (border-btn-border), radius 20 and 24 px, shown only after the activation and without the overline of the board.
    <CanvasCard
      as="section"
      data-slot="card"
      aria-labelledby="real-done-title"
      className="gap-2.5 border-dashed border-btn-border"
      data-testid="real-activation-done"
    >
      <h2 id="real-done-title" className={doneTitleClasses}>
        {copy.doneTitle}
      </h2>
      {/* 261210-restyle-v2 U3 (W16 WebRealAtivacao; BR2.1): the label, then the address in JetBrains Mono on the muted
          surface, wrapping inside the card, with "Copiar" next to it (below it at 360 px).
          261213-canvas-fidelity U4 (BR2.5; deviation no. 37): the label without the colon, the whole address in
          JetBrains Mono of 14 px on a muted block of 12 px.
          261216-web-canvas-fidelity U4 (BR4.6; D4-5): the label in 13 px, the block of radius 12 with 10 by 12 px, the
          whole address and "Copiar" (secondary). */}
      <div className="grid gap-2">
        <p className={realNoteClasses}>{copy.address}</p>
        <p className={cn(actionsClasses, 'my-0 gap-2.5')}>
          <span
            className={cn(
              realValueClasses,
              'min-w-0 flex-[1_1_13rem] rounded-md bg-muted px-3 py-2.5 text-sm break-all',
            )}
            data-testid="real-activation-address"
          >
            {wallet.address}
          </span>{' '}
          <button
            type="button"
            className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            onClick={() => void copyAddress()}
            data-testid="real-activation-copy"
          >
            {text.copy}
          </button>
        </p>
      </div>
      {copied && (
        <p role="status" className="my-0">
          {copied}
        </p>
      )}
      <p className="my-0 text-text-secondary">{copy.next}</p>
      <Link
        href="/real/deposito-saque"
        className={cn(canvasButtonVariants({ variant: 'primary' }), 'self-start')}
        data-testid="real-activation-deposit-link"
      >
        {copy.goDeposit}
      </Link>
    </CanvasCard>
  );
}
