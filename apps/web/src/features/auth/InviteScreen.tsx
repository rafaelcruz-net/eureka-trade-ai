'use client';

import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { useRouter } from 'next/navigation';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { CurrentLegalDocuments, InviteLookup } from '@/lib/api/guest-api';
import { formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import {
  clearAcceptance,
  readAcceptance,
  writeAcceptance,
  type Acceptance,
} from '@/features/auth/acceptance-store';
import { rejectionKey, signInWithInvite } from '@/features/auth/login-flow';
import { HOME } from '@/features/auth/origin';
import { useSession } from '@/features/auth/SessionProvider';
import { watchWallets, type WalletPort } from '@/features/auth/wallets';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import { TermsConsentBoxes } from '@/features/reacceptance/TermsConsentBoxes';
import { DpoEmail } from '@/features/legal/DeploymentFields';
import {
  NO_VALUES,
  refusedFields,
  toRegistration,
  type RegistrationErrors,
  type RegistrationInput,
  type RegistrationValues,
} from '@/features/registration/checks';
import { registrationMessages } from '@/features/registration/messages';
import { RegistrationForm } from '@/features/registration/RegistrationForm';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import {
  mutedText,
  pageTitleClasses,
  sectionTitleClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { canvasNoticeVariants } from '@/components/ui/canvas/notice';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';
import { LegalSummary } from '@/features/reacceptance/LegalSummary';

const text = messages.invite;
const legalText = reacceptanceMessages.invite;
const registrationText = registrationMessages;
/**
 * 261216-web-canvas-fidelity U3 (BR3.17; WebConvite): the states of error, of limit and of the wallet missing in the
 * notice of the canvas (the text says the state; the roles of today stay on the elements).
 */
const ALERT_NOTICE = cn(canvasNoticeVariants({ variant: 'warning' }), 'flex-col items-start');
const INFO_NOTICE = cn(canvasNoticeVariants({ variant: 'default' }), 'flex-col');

/** 261210-restyle-v2 U2 (W10, W11): the title of the central card, as the one of the sign-in (bold, 28 px). */
const CENTRAL_TITLE_CLASSES = 'text-[1.75rem] leading-9 font-bold tracking-tight';

/** A notice that takes the focus when the step changes (accessibility-checklist.md). */
const FOCUSED_NOTICE =
  'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background';

export const PHANTOM_DOWNLOAD = 'https://phantom.app/download';
export const SOLFLARE_DOWNLOAD = 'https://solflare.com/download';

type Load =
  | { kind: 'loading' }
  | { kind: 'missing' }
  | { kind: 'notFound' }
  | { kind: 'rateLimited'; seconds?: number }
  | { kind: 'error' }
  | { kind: 'invalid'; status: string; registrationRequired: boolean }
  | { kind: 'ready'; invite: InviteLookup };

/** u3-reacceptance (BR3.8): the documents of the effective current version (L1), loaded with the invitation. */
type Legal =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; documents: CurrentLegalDocuments };

type Flow =
  | { kind: 'idle' }
  | { kind: 'signing' }
  | { kind: 'rejected'; reason: string; help?: string; toEntry?: boolean }
  | { kind: 'linked' };

/**
 * 261229-cadastro-usuario U1 (functional-spec.md, states of the screen): the step of an open invitation that asks for
 * the registration. Without it the screen is always at the consent, as before.
 */
type Step = 'data' | 'checking' | 'underage' | 'consent' | 'notConcluded';

/** The notice above the button of the form: too many attempts, or a check the server did not answer. */
type FormNotice = { kind: 'limited'; seconds?: number } | { kind: 'failed' };

/**
 * Entry with an invitation (US1.1; BR3.1, BR6.1, BR6.2; F4, F5). Shows the terms and the risk notice, keeps the two
 * marks in the browser session, and only then lets the person connect Phantom or Solflare; the account is created by
 * the verification with the code and the accepted version. Loading, technical error and every refusal are distinct
 * states, always in text. No field ever asks for a secret phrase or a private key; the code is never logged.
 *
 * 261229-cadastro-usuario U1 (BR7.1 to BR7.6, SD-8; F1 to F5; boards 1 to 7 and 18): when the invitation asks for the
 * registration, the form comes first, is checked by the server, and goes with the signature. What the person typed
 * lives only in the state of this component: it stays through every error and is dropped when the account is created,
 * when the page closes and when the invitation is worth nothing.
 */
export function InviteScreen({
  code,
  walletSource = watchWallets,
  timeZone,
}: {
  code?: string;
  walletSource?: typeof watchWallets;
  timeZone?: string;
}) {
  const api = useApi();
  const session = useSession();
  const router = useRouter();
  const heading = useRef<HTMLHeadingElement>(null);
  const [load, setLoad] = useState<Load>(code ? { kind: 'loading' } : { kind: 'missing' });
  const [legal, setLegal] = useState<Legal>({ kind: 'loading' });
  const [flow, setFlow] = useState<Flow>({ kind: 'idle' });
  const [acceptance, setAcceptance] = useState<Acceptance>({ terms: false, risk: false });
  const [termsChanged, setTermsChanged] = useState(false);
  const [wallets, setWallets] = useState<WalletPort[]>([]);
  const [typed, setTyped] = useState('');
  const notice = useRef<HTMLDivElement>(null);
  const [step, setStep] = useState<Step>('data');
  const [values, setValues] = useState<RegistrationValues>(NO_VALUES);
  const [refused, setRefused] = useState<RegistrationErrors | null>(null);
  const [formNotice, setFormNotice] = useState<FormNotice | null>(null);
  /** Where the focus goes after a change of step; a new object moves it again. */
  const [focus, setFocus] = useState<{ on: 'title' | 'notice' } | null>(null);

  useEffect(() => walletSource(setWallets), [walletSource]);
  useEffect(() => heading.current?.focus(), []);
  useEffect(() => {
    if (focus) {
      (focus.on === 'title' ? heading : notice).current?.focus();
    }
  }, [focus]);

  const goTo = useCallback((next: Step) => {
    setStep(next);
    setRefused(null);
    setFormNotice(null);
    setFlow({ kind: 'idle' });
    setFocus({ on: next === 'underage' || next === 'notConcluded' ? 'notice' : 'title' });
  }, []);

  /** The invitation is worth nothing, or the registration was turned off: what was typed goes away. */
  const discardData = useCallback(() => {
    setValues(NO_VALUES);
    setStep('data');
    setRefused(null);
    setFormNotice(null);
  }, []);

  const showInvalid = useCallback(
    (status: string, registrationRequired: boolean) => {
      discardData();
      setFlow({ kind: 'idle' });
      setLoad({ kind: 'invalid', status, registrationRequired });
      if (registrationRequired) {
        setFocus({ on: 'notice' });
      }
    },
    [discardData],
  );

  const fetchInvite = useCallback(async () => {
    if (!code) {
      return;
    }
    setLoad({ kind: 'loading' });
    try {
      const invite = await api.lookupInvite(code);
      if (invite.status !== 'PENDING') {
        showInvalid(invite.status, invite.registrationRequired);
        return;
      }
      if (!invite.registrationRequired) {
        discardData();
      }
      setAcceptance(readAcceptance(invite.termsVersion));
      setLoad({ kind: 'ready', invite });
    } catch (failure) {
      setLoad(loadFailure(failure));
    }
  }, [api, code, discardData, showInvalid]);

  useEffect(() => {
    void fetchInvite();
  }, [fetchInvite]);

  /** u3-reacceptance (BR3.8): the summary of L1; until it loads, the boxes stay disabled. */
  const fetchLegal = useCallback(async () => {
    setLegal({ kind: 'loading' });
    try {
      setLegal({ kind: 'ready', documents: await api.getCurrentLegalDocuments() });
    } catch (failure) {
      console.warn(
        'Legal documents request failed',
        failure instanceof ApiError ? failure.status : 'unknown',
      );
      setLegal({ kind: 'error' });
    }
  }, [api]);

  useEffect(() => {
    if (code) {
      void fetchLegal();
    }
  }, [code, fetchLegal]);

  function mark(change: Partial<Acceptance>) {
    if (load.kind !== 'ready') {
      return;
    }
    const next = { ...acceptance, ...change };
    setAcceptance(next);
    writeAcceptance(load.invite.termsVersion, next);
  }

  const registrationRequired =
    (load.kind === 'ready' && load.invite.registrationRequired) ||
    (load.kind === 'invalid' && load.registrationRequired);

  /** F2: the check of the server before the signature; nothing is stored there. */
  async function check(registration: RegistrationInput) {
    if (!code || step === 'checking') {
      return;
    }
    setFormNotice(null);
    setStep('checking');
    try {
      await api.checkRegistration(code, registration);
      goTo('consent');
    } catch (failure) {
      if (await refuseRegistration(failure, 'check')) {
        return;
      }
      setStep('data');
      setFormNotice(
        failure instanceof ApiError && failure.status === 429
          ? { kind: 'limited', seconds: failure.retryAfterSeconds }
          : { kind: 'failed' },
      );
    }
  }

  function backToData(errors: RegistrationErrors) {
    setFlow({ kind: 'idle' });
    setFormNotice(null);
    setStep('data');
    setRefused(errors);
  }

  /** The refusals the check and the creation share; false when the failure is none of them. */
  async function refuseRegistration(
    failure: unknown,
    source: 'check' | 'creation',
  ): Promise<boolean> {
    if (!(failure instanceof ApiError)) {
      return false;
    }
    if (failure.code === 'INVITE_NOT_FOUND') {
      discardData();
      setFlow({ kind: 'idle' });
      setLoad({ kind: 'notFound' });
      return true;
    }
    if (
      failure.code === 'INVITE_INVALID' &&
      (source === 'check' || failure.reason !== 'TENANT_INACTIVE')
    ) {
      showInvalid(failure.reason ?? 'USED', registrationRequired);
      return true;
    }
    // The registration was turned on or off with the page open: the invitation says what to do now.
    const switched =
      source === 'check'
        ? failure.status === 404
        : failure.fields.some(({ field }) => field === 'registration');
    if (switched) {
      goTo('data');
      await fetchInvite();
      return true;
    }
    if (failure.code === 'UNDERAGE') {
      goTo('underage');
      return true;
    }
    if (failure.code === 'INVITE_EMAIL_MISMATCH') {
      backToData({ email: 'mismatch' });
      return true;
    }
    if (failure.code === 'REGISTRATION_NOT_ACCEPTED') {
      goTo('notConcluded');
      return true;
    }
    const errors = refusedFields(failure.fields, source);
    if (Object.keys(errors).length > 0) {
      backToData(errors);
      return true;
    }
    return false;
  }

  async function connect(wallet: WalletPort) {
    if (load.kind !== 'ready' || !code) {
      return;
    }
    setFlow({ kind: 'signing' });
    try {
      const opened = await signInWithInvite(wallet, api, {
        code,
        termsVersion: load.invite.termsVersion,
        ...(registrationRequired ? { registration: toRegistration(values) } : {}),
      });
      clearAcceptance();
      setValues(NO_VALUES);
      session.signIn(opened);
      router.replace(HOME);
    } catch (failure) {
      await handleRefusal(failure);
    }
  }

  async function handleRefusal(failure: unknown) {
    if (failure instanceof ApiError && failure.code === 'WALLET_ALREADY_LINKED') {
      setFlow({ kind: 'linked' });
      return;
    }
    if (await refuseRegistration(failure, 'creation')) {
      return;
    }
    if (failure instanceof ApiError && failure.code === 'TERMS_NOT_ACCEPTED') {
      clearAcceptance();
      setFlow({ kind: 'idle' });
      setTermsChanged(true);
      await fetchInvite();
      if (registrationRequired) {
        setFocus({ on: 'title' });
      }
      return;
    }
    setFlow({ kind: 'rejected', ...rejection(failure, registrationRequired) });
  }

  function submitCode(event: FormEvent) {
    event.preventDefault();
    const value = typed.trim();
    if (value) {
      router.push(`/convite/${encodeURIComponent(value)}`);
    }
  }

  const inRegistration = load.kind === 'ready' && registrationRequired;
  const atData = inRegistration && (step === 'data' || step === 'checking');
  const validUntil = load.kind === 'ready' ? formatInstant(load.invite.expiresAt, timeZone) : '';

  function title(): string {
    if (load.kind === 'invalid' && load.registrationRequired) {
      return registrationText.invalid.title;
    }
    if (!inRegistration) {
      return text.title;
    }
    if (atData) {
      return registrationText.dataTitle;
    }
    return step === 'underage' ? registrationText.underage.title : registrationText.consentTitle;
  }

  return (
    // 261206-frontend-redesign U2 (W10, W11; BR2.9): a centered card like the one of the sign-in, with the same texts,
    // states, roles and test ids; the code field has a visible label.
    // 261216-web-canvas-fidelity U3 (F10; BR3.17; Q10, D3-8; board WebConvite): the simple header of the canvas (the
    // brand and "Tema escuro", with its border below) and the central card of 480 px (radius 24, the shadow of the
    // card of the entry), with the same states, roles and test ids.
    <div className="flex min-h-screen flex-col">
      <SimpleHeader brand={<Logo name={text.brand} />} actions={<ThemeToggle />} />
      <main
        id="conteudo"
        aria-labelledby="invite-title"
        // 261229-cadastro-usuario U1 (design-system-mapping.md): 560 px with the registration, 480 px without it.
        className={cn(
          'mx-auto flex w-full flex-1 flex-col justify-center px-4 py-10',
          registrationRequired ? 'max-w-[35rem]' : 'max-w-[30rem]',
        )}
      >
        <CanvasCard size="large" className="w-full p-6 md:p-9 [&_p]:my-0">
          {inRegistration && step !== 'underage' && (
            <p
              className="text-support font-semibold text-muted-foreground"
              data-testid="invite-step"
            >
              {atData ? registrationText.stepOne(validUntil) : registrationText.stepTwo}
            </p>
          )}
          <h1
            id="invite-title"
            ref={heading}
            tabIndex={-1}
            className={cn(pageTitleClasses, CENTRAL_TITLE_CLASSES)}
          >
            {title()}
          </h1>
          {load.kind === 'missing' && (
            <p className={mutedText} data-testid="invite-no-code">
              {text.noCode}
            </p>
          )}
          {load.kind === 'loading' && (
            <p role="status" className="text-sm" data-testid="invite-loading">
              {text.loading}
            </p>
          )}
          {load.kind === 'missing' && (
            <form onSubmit={submitCode} data-testid="invite-code-form" className="grid gap-2">
              <Label htmlFor="invite-code">{text.codeLabel}</Label>
              <p className={mutedText} id="invite-code-help">
                {text.codeHelp}
              </p>
              <Input
                id="invite-code"
                type="text"
                autoComplete="off"
                aria-describedby="invite-code-help"
                data-testid="invite-code-input"
                value={typed}
                onChange={(event) => setTyped(event.target.value)}
              />
              <button
                type="submit"
                data-testid="invite-code-submit"
                className={cn(buttonVariants(), 'justify-self-start')}
              >
                {text.codeSubmit}
              </button>
            </form>
          )}
          {load.kind === 'notFound' && (
            <p role="alert" className={ALERT_NOTICE} data-testid="invite-not-found">
              {text.notFound}
            </p>
          )}
          {load.kind === 'rateLimited' && (
            <p role="alert" className={ALERT_NOTICE} data-testid="invite-rate-limited">
              {load.seconds ? text.rateLimited(load.seconds) : text.rateLimitedNoWait}
            </p>
          )}
          {load.kind === 'error' && (
            <div role="alert" className={ALERT_NOTICE} data-testid="invite-error">
              <h2 className={sectionTitleClasses}>{text.errorTitle}</h2>
              <p>{text.errorBody}</p>
              <button
                type="button"
                className={buttonVariants({ variant: 'outline' })}
                data-testid="invite-retry"
                onClick={() => void fetchInvite()}
              >
                {text.retry}
              </button>
            </div>
          )}
          {load.kind === 'invalid' && (
            <div
              role="alert"
              ref={notice}
              tabIndex={-1}
              className={cn(ALERT_NOTICE, FOCUSED_NOTICE)}
              data-testid="invite-status"
            >
              <InvalidInvite
                status={load.status}
                registrationRequired={load.registrationRequired}
              />
            </div>
          )}
          {atData && (
            <>
              <p className={mutedText}>{registrationText.dataIntro}</p>
              <BeforeRegistration />
              <RegistrationForm
                values={values}
                refused={refused}
                busy={step === 'checking'}
                notice={formNotice && <RegistrationNotice notice={formNotice} />}
                onChange={setValues}
                onSubmit={(registration) => void check(registration)}
              />
            </>
          )}
          {inRegistration && step === 'underage' && (
            <>
              <div
                role="alert"
                ref={notice}
                tabIndex={-1}
                className={cn(ALERT_NOTICE, FOCUSED_NOTICE)}
                data-testid="registration-underage"
              >
                <p>{registrationText.underage.body}</p>
              </div>
              <button
                type="button"
                className={cn(buttonVariants({ variant: 'outline' }), 'self-start')}
                data-testid="registration-fix-date"
                onClick={() => goTo('data')}
              >
                {registrationText.underage.fix}
              </button>
            </>
          )}
          {inRegistration && step === 'notConcluded' && (
            <>
              <div
                role="alert"
                ref={notice}
                tabIndex={-1}
                className={cn(ALERT_NOTICE, FOCUSED_NOTICE)}
                data-testid="registration-not-concluded"
              >
                <p>{registrationText.notConcluded.body}</p>
                <SupportContact legal={legal} />
              </div>
              <BackToRegistration onBack={() => goTo('data')} />
            </>
          )}
          {load.kind === 'ready' && (!registrationRequired || step === 'consent') && (
            <ReadyInvite
              onBack={registrationRequired ? () => goTo('data') : undefined}
              invite={load.invite}
              legal={legal}
              onRetryLegal={() => void fetchLegal()}
              acceptance={acceptance}
              wallets={wallets}
              flow={flow}
              termsChanged={termsChanged}
              timeZone={timeZone}
              onMark={mark}
              onConnect={(wallet) => void connect(wallet)}
              onRetry={() => setFlow({ kind: 'idle' })}
            />
          )}
          {/* BR7.3: the sentence about secrets closes the card. */}
          <p className="text-support text-muted-foreground" data-testid="invite-never-ask-secret">
            {text.neverAskSecret}
          </p>
        </CanvasCard>
      </main>
    </div>
  );
}

function loadFailure(failure: unknown): Load {
  if (failure instanceof ApiError && failure.status === 404) {
    return { kind: 'notFound' };
  }
  if (failure instanceof ApiError && failure.status === 429) {
    return { kind: 'rateLimited', seconds: failure.retryAfterSeconds };
  }
  return { kind: 'error' };
}

/** The text of a refusal that leaves the person at the wallet (board 18); without the registration, the ones of today. */
function rejection(
  failure: unknown,
  registrationRequired: boolean,
): { reason: string; help?: string; toEntry?: boolean } {
  const key = rejectionKey(failure);
  if (registrationRequired) {
    if (key === 'USER_CANCELLED') {
      return { reason: registrationText.walletRefused, help: registrationText.walletRefusedHelp };
    }
    if (failure instanceof ApiError && failure.status === 429) {
      return {
        reason: failure.retryAfterSeconds
          ? registrationText.limited(failure.retryAfterSeconds)
          : registrationText.limitedNoWait,
        help: registrationText.kept,
      };
    }
    if (failure instanceof ApiError && (failure.status === 0 || failure.status >= 500)) {
      return {
        reason: registrationText.creationFailed,
        help: registrationText.kept,
        toEntry: true,
      };
    }
  }
  return { reason: text.rejected[key] ?? (text.rejected.GENERIC as string) };
}

/**
 * Why the invitation is worth nothing. A used one with the registration on says the account may already exist, with
 * the way to the normal entry (F5); every other case keeps the texts of today.
 */
function InvalidInvite({
  status,
  registrationRequired,
}: {
  status: string;
  registrationRequired: boolean;
}) {
  if (registrationRequired && status === 'USED') {
    return (
      <>
        <p>{registrationText.invalid.used}</p>
        <a href="/entrar" className={textLinkClasses} data-testid="invite-go-to-entry">
          {registrationText.invalid.goToEntry}
        </a>
      </>
    );
  }
  const reason =
    status === 'TENANT_INACTIVE'
      ? text.rejected.TENANT_INACTIVE
      : (text.status[status] ?? (registrationRequired ? undefined : text.status.USED));
  return (
    <>
      {reason && <p>{reason}</p>}
      <p>{text.askAnother}</p>
    </>
  );
}

/** BR7.1: what the person needs and what a reload loses, before any field. */
function BeforeRegistration() {
  return (
    <section className={INFO_NOTICE} data-testid="registration-before">
      <p>
        <strong className="font-semibold">{registrationText.before.title}</strong>{' '}
        {registrationText.before.wallet}
      </p>
      <InstallLinks />
      <p>{registrationText.before.reload}</p>
    </section>
  );
}

function InstallLinks() {
  return (
    <p>
      <a
        href={PHANTOM_DOWNLOAD}
        target="_blank"
        rel="noopener noreferrer"
        className={textLinkClasses}
        data-testid="registration-install-phantom"
      >
        {text.installPhantom} <span className="sr-only">{text.newTab}</span>
      </a>
      {' · '}
      <a
        href={SOLFLARE_DOWNLOAD}
        target="_blank"
        rel="noopener noreferrer"
        className={textLinkClasses}
        data-testid="registration-install-solflare"
      >
        {text.installSolflare} <span className="sr-only">{text.newTab}</span>
      </a>
    </p>
  );
}

function RegistrationNotice({ notice }: { notice: FormNotice }) {
  if (notice.kind === 'limited') {
    return (
      <div role="alert" className={ALERT_NOTICE} data-testid="registration-limited">
        <p>
          {notice.seconds
            ? registrationText.limited(notice.seconds)
            : registrationText.limitedNoWait}
        </p>
        <p>{registrationText.kept}</p>
      </div>
    );
  }
  return (
    <div role="alert" className={ALERT_NOTICE} data-testid="registration-check-failed">
      <p className="font-semibold">{registrationText.checkFailedTitle}</p>
      <p>
        {registrationText.checkFailedBody} {registrationText.kept}
      </p>
      <button
        type="submit"
        className={buttonVariants({ variant: 'outline' })}
        data-testid="registration-check-retry"
      >
        {text.retry}
      </button>
    </div>
  );
}

/** The contact of the privacy policy; when the environment does not set it, the page of the policy has it. */
function SupportContact({ legal }: { legal: Legal }) {
  const email = legal.kind === 'ready' ? legal.documents.deployment.dpoEmail : null;
  if (email) {
    return (
      <p>
        {registrationText.notConcluded.contact}
        {': '}
        <DpoEmail email={email} testId="registration-support" />
      </p>
    );
  }
  return (
    <a
      href="/privacidade"
      target="_blank"
      rel="noopener noreferrer"
      className={textLinkClasses}
      data-testid="registration-support"
    >
      {registrationText.notConcluded.policy} <span className="sr-only">{text.newTab}</span>
    </a>
  );
}

function BackToRegistration({ onBack, disabled }: { onBack: () => void; disabled?: boolean }) {
  return (
    <button
      type="button"
      disabled={disabled}
      className={cn(buttonVariants({ variant: 'outline' }), 'self-start')}
      data-testid="registration-back"
      onClick={onBack}
    >
      {registrationText.back}
    </button>
  );
}

/**
 * u3-reacceptance (BR3.8, US2.3): the summary of the current version from L1 and its links in another tab; while it
 * loads or after a failure, the state in text and the boxes disabled.
 */
function InviteLegal({
  legal,
  termsVersion,
  onRetry,
}: {
  legal: Legal;
  termsVersion: string;
  onRetry: () => void;
}) {
  if (legal.kind === 'ready') {
    // 261213-canvas-fidelity U3 (BR7.3; deviation 29; WebConvite): the two links with the version of each (the one of
    // the policy only when the API has it), in another tab, before the texts in full and the boxes.
    const privacy = legal.documents.privacy;
    return (
      <nav aria-label={text.documentsLabel} data-testid="invite-summary">
        <ul className="my-0 grid list-none gap-1 p-0 text-sm">
          <li>
            <a
              href="/termos"
              target="_blank"
              rel="noopener noreferrer"
              className={textLinkClasses}
              data-testid="invite-terms-link"
            >
              {text.termsLink(termsVersion)} <span className="sr-only">{text.newTab}</span>
            </a>
          </li>
          <li>
            <a
              href="/privacidade"
              target="_blank"
              rel="noopener noreferrer"
              className={textLinkClasses}
              data-testid="invite-privacy-link"
            >
              {privacy ? text.privacyLink(legal.documents.version) : text.privacyLinkNoVersion}{' '}
              <span className="sr-only">{text.newTab}</span>
            </a>
          </li>
        </ul>
      </nav>
    );
  }
  return (
    <div aria-live="polite" data-testid="invite-legal-state">
      {legal.kind === 'loading' ? (
        <p className="text-sm" data-testid="invite-legal-loading">
          {legalText.loading}
        </p>
      ) : (
        <div className={ALERT_NOTICE} data-testid="invite-legal-error">
          <p>{legalText.error}</p>
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="invite-legal-retry"
            onClick={onRetry}
          >
            {legalText.retry}
          </button>
        </div>
      )}
    </div>
  );
}

function ReadyInvite({
  invite,
  legal,
  onRetryLegal,
  acceptance,
  wallets,
  flow,
  termsChanged,
  timeZone,
  onMark,
  onConnect,
  onRetry,
  onBack,
}: {
  invite: InviteLookup;
  legal: Legal;
  onRetryLegal: () => void;
  acceptance: Acceptance;
  wallets: WalletPort[];
  flow: Flow;
  termsChanged: boolean;
  timeZone?: string;
  onMark: (change: Partial<Acceptance>) => void;
  onConnect: (wallet: WalletPort) => void;
  onRetry: () => void;
  /** 261229-cadastro-usuario U1: only when the invitation asks for the registration (the step 2 of 2). */
  onBack?: () => void;
}) {
  const withRegistration = onBack !== undefined;
  const documentsReady = legal.kind === 'ready';
  // BR3.8: connecting needs both marks AND the documents loaded.
  const accepted = acceptance.terms && acceptance.risk && documentsReady;
  const busy = flow.kind === 'signing';
  return (
    <>
      {/* 261213-canvas-fidelity U3 (BR7.1, BR7.3): the h2 of the canvas opens the part of the documents. */}
      {withRegistration ? (
        <p className={mutedText} data-testid="invite-consent-intro">
          {registrationText.consentIntro}
        </p>
      ) : (
        <>
          <h2 className={sectionTitleClasses} data-testid="invite-invited">
            {text.invited}
          </h2>
          <p className={mutedText} data-testid="invite-valid-until">
            {text.validUntil(formatInstant(invite.expiresAt, timeZone))}
          </p>
        </>
      )}
      {termsChanged && (
        <p role="alert" className={ALERT_NOTICE} data-testid="invite-terms-changed">
          {withRegistration ? registrationText.termsChanged : text.termsChanged}
        </p>
      )}
      <InviteLegal legal={legal} termsVersion={invite.termsVersion} onRetry={onRetryLegal} />
      {/* 261216-web-canvas-fidelity U3 (BR3.17; Q10, D3-8): the texts in full left the invitation; the links above and
          the summary of the current version (as on the new acceptance) take their place. The acceptance and its record
          do not change. */}
      {legal.kind === 'ready' && <LegalSummary documents={legal.documents} idPrefix="invite-doc" />}
      <TermsConsentBoxes
        idPrefix="invite"
        consent={acceptance}
        disabled={!documentsReady}
        labels={{ terms: text.acceptTerms, risk: text.acceptRisk }}
        help={withRegistration ? registrationText.acceptancesKept : text.acceptancesKept}
        onChange={(next) => onMark(next)}
      />

      {wallets.length === 0 ? (
        <section role="status" className={INFO_NOTICE} data-testid="invite-no-wallet">
          <p>{text.noWallet}</p>
          <p>
            <a
              href={PHANTOM_DOWNLOAD}
              rel="noopener noreferrer"
              className={textLinkClasses}
              data-testid="invite-install-phantom"
            >
              {text.installPhantom}
            </a>
            {' · '}
            <a
              href={SOLFLARE_DOWNLOAD}
              rel="noopener noreferrer"
              className={textLinkClasses}
              data-testid="invite-install-solflare"
            >
              {text.installSolflare}
            </a>
          </p>
          <p className={mutedText}>
            {withRegistration ? registrationText.installHelp : text.installHelp}
          </p>
        </section>
      ) : !accepted ? (
        <div className="grid justify-items-start gap-2">
          <button
            type="button"
            disabled
            aria-describedby="invite-connect-reason"
            data-testid="invite-connect-disabled"
            className={buttonVariants()}
          >
            {text.connectWallet}
          </button>
          <p id="invite-connect-reason" data-testid="invite-connect-reason" className={mutedText}>
            {documentsReady ? text.connectUnavailable : reacceptanceMessages.waitDocuments}
          </p>
        </div>
      ) : (
        <ul
          aria-label={text.connectWallet}
          data-testid="invite-wallet-list"
          className="my-0 grid list-none gap-2 p-0"
        >
          {wallets.map((wallet) => (
            <li key={wallet.name}>
              <button
                className={cn(buttonVariants({ size: 'lg' }), 'w-full')}
                type="button"
                data-testid={`invite-connect-${wallet.provider.toLowerCase()}`}
                disabled={busy}
                onClick={() => onConnect(wallet)}
              >
                {text.connectWith(wallet.name)}
              </button>
            </li>
          ))}
        </ul>
      )}

      {flow.kind === 'signing' && (
        <p role="status" className="text-sm" data-testid="invite-signing">
          {text.signing}
          {withRegistration && ` ${registrationText.signingHelp}`}
        </p>
      )}
      {flow.kind === 'linked' && (
        <div role="alert" className={ALERT_NOTICE} data-testid="invite-wallet-linked">
          <p>{withRegistration ? registrationText.walletLinked : text.walletLinked}</p>
          <a href="/entrar" className={textLinkClasses} data-testid="invite-go-to-entry">
            {text.goToEntry}
          </a>
        </div>
      )}
      {flow.kind === 'rejected' && (
        <div role="alert" className={ALERT_NOTICE} data-testid="invite-rejected">
          <h2 className={sectionTitleClasses}>{text.rejectedTitle}</h2>
          <p data-testid="invite-rejected-reason">{flow.reason}</p>
          {flow.help && <p>{flow.help}</p>}
          <p className={mutedText}>{text.tryAgainHelp}</p>
          {flow.toEntry && (
            <a href="/entrar" className={textLinkClasses} data-testid="invite-go-to-entry">
              {text.goToEntry}
            </a>
          )}
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="invite-try-again"
            onClick={onRetry}
          >
            {text.retry}
          </button>
        </div>
      )}
      {onBack && <BackToRegistration onBack={onBack} disabled={busy} />}
    </>
  );
}
