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
/**
 * 261216-web-canvas-fidelity U3 (BR3.17; WebConvite): the states of error, of limit and of the wallet missing in the
 * notice of the canvas (the text says the state; the roles of today stay on the elements).
 */
const ALERT_NOTICE = cn(canvasNoticeVariants({ variant: 'warning' }), 'flex-col items-start');
const INFO_NOTICE = cn(canvasNoticeVariants({ variant: 'default' }), 'flex-col');

/** 261210-restyle-v2 U2 (W10, W11): the title of the central card, as the one of the sign-in (bold, 28 px). */
const CENTRAL_TITLE_CLASSES = 'text-[1.75rem] leading-9 font-bold tracking-tight';

export const PHANTOM_DOWNLOAD = 'https://phantom.app/download';
export const SOLFLARE_DOWNLOAD = 'https://solflare.com/download';

type Load =
  | { kind: 'loading' }
  | { kind: 'missing' }
  | { kind: 'notFound' }
  | { kind: 'rateLimited'; seconds?: number }
  | { kind: 'error' }
  | { kind: 'invalid'; status: string }
  | { kind: 'ready'; invite: InviteLookup };

/** u3-reacceptance (BR3.8): the documents of the effective current version (L1), loaded with the invitation. */
type Legal =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; documents: CurrentLegalDocuments };

type Flow =
  | { kind: 'idle' }
  | { kind: 'signing' }
  | { kind: 'rejected'; key: string }
  | { kind: 'linked' };

/**
 * Entry with an invitation (US1.1; BR3.1, BR6.1, BR6.2; F4, F5). Shows the terms and the risk notice, keeps the two
 * marks in the browser session, and only then lets the person connect Phantom or Solflare; the account is created by
 * the verification with the code and the accepted version. Loading, technical error and every refusal are distinct
 * states, always in text. No field ever asks for a secret phrase or a private key; the code is never logged.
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

  useEffect(() => walletSource(setWallets), [walletSource]);
  useEffect(() => heading.current?.focus(), []);

  const fetchInvite = useCallback(async () => {
    if (!code) {
      return;
    }
    setLoad({ kind: 'loading' });
    try {
      const invite = await api.lookupInvite(code);
      if (invite.status !== 'PENDING') {
        setLoad({ kind: 'invalid', status: invite.status });
        return;
      }
      setAcceptance(readAcceptance(invite.termsVersion));
      setLoad({ kind: 'ready', invite });
    } catch (failure) {
      setLoad(loadFailure(failure));
    }
  }, [api, code]);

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

  async function connect(wallet: WalletPort) {
    if (load.kind !== 'ready' || !code) {
      return;
    }
    setFlow({ kind: 'signing' });
    try {
      const opened = await signInWithInvite(wallet, api, {
        code,
        termsVersion: load.invite.termsVersion,
      });
      clearAcceptance();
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
    if (failure instanceof ApiError && failure.code === 'INVITE_NOT_FOUND') {
      setFlow({ kind: 'idle' });
      setLoad({ kind: 'notFound' });
      return;
    }
    if (
      failure instanceof ApiError &&
      failure.code === 'INVITE_INVALID' &&
      failure.reason !== 'TENANT_INACTIVE'
    ) {
      setFlow({ kind: 'idle' });
      setLoad({ kind: 'invalid', status: failure.reason ?? 'USED' });
      return;
    }
    if (failure instanceof ApiError && failure.code === 'TERMS_NOT_ACCEPTED') {
      clearAcceptance();
      setFlow({ kind: 'idle' });
      setTermsChanged(true);
      await fetchInvite();
      return;
    }
    setFlow({ kind: 'rejected', key: rejectionKey(failure) });
  }

  function submitCode(event: FormEvent) {
    event.preventDefault();
    const value = typed.trim();
    if (value) {
      router.push(`/convite/${encodeURIComponent(value)}`);
    }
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
        className="mx-auto flex w-full max-w-[30rem] flex-1 flex-col justify-center px-4 py-10"
      >
        <CanvasCard size="large" className="w-full p-6 md:p-9 [&_p]:my-0">
          <h1
            id="invite-title"
            ref={heading}
            tabIndex={-1}
            className={cn(pageTitleClasses, CENTRAL_TITLE_CLASSES)}
          >
            {text.title}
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
            <div role="alert" className={ALERT_NOTICE} data-testid="invite-status">
              <p>{text.status[load.status] ?? text.status.USED}</p>
              <p>{text.askAnother}</p>
            </div>
          )}
          {load.kind === 'ready' && (
            <ReadyInvite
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
}) {
  const documentsReady = legal.kind === 'ready';
  // BR3.8: connecting needs both marks AND the documents loaded.
  const accepted = acceptance.terms && acceptance.risk && documentsReady;
  const busy = flow.kind === 'signing';
  return (
    <>
      {/* 261213-canvas-fidelity U3 (BR7.1, BR7.3): the h2 of the canvas opens the part of the documents. */}
      <h2 className={sectionTitleClasses} data-testid="invite-invited">
        {text.invited}
      </h2>
      <p className={mutedText} data-testid="invite-valid-until">
        {text.validUntil(formatInstant(invite.expiresAt, timeZone))}
      </p>
      {termsChanged && (
        <p role="alert" className={ALERT_NOTICE} data-testid="invite-terms-changed">
          {text.termsChanged}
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
        help={text.acceptancesKept}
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
          <p className={mutedText}>{text.installHelp}</p>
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
        </p>
      )}
      {flow.kind === 'linked' && (
        <div role="alert" className={ALERT_NOTICE} data-testid="invite-wallet-linked">
          <p>{text.walletLinked}</p>
          <a href="/entrar" className={textLinkClasses} data-testid="invite-go-to-entry">
            {text.goToEntry}
          </a>
        </div>
      )}
      {flow.kind === 'rejected' && (
        <div role="alert" className={ALERT_NOTICE} data-testid="invite-rejected">
          <h2 className={sectionTitleClasses}>{text.rejectedTitle}</h2>
          <p data-testid="invite-rejected-reason">
            {text.rejected[flow.key] ?? text.rejected.GENERIC}
          </p>
          <p className={mutedText}>{text.tryAgainHelp}</p>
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
    </>
  );
}
