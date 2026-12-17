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
  noticeClasses,
  pageTitleClasses,
  sectionTitleClasses,
  subTitleClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';

const text = messages.invite;
const legalText = reacceptanceMessages.invite;
/** 261206-frontend-redesign U2 (W11): a block of reading text inside the card, with its paragraphs spaced. */
const READING_CLASSES =
  'grid gap-2 text-sm leading-relaxed [&_[data-testid]]:grid [&_[data-testid]]:gap-2';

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

/** Plain-text paragraphs: the terms are never rendered as HTML (tech-stack-decisions.md). */
function Paragraphs({ value, testId }: { value: string; testId: string }) {
  return (
    <div data-testid={testId}>
      {value
        .split(/\n\s*\n/)
        .map((paragraph) => paragraph.trim())
        .filter((paragraph) => paragraph.length > 0)
        .map((paragraph, index) => (
          <p key={index}>{paragraph}</p>
        ))}
    </div>
  );
}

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
    <main
      id="conteudo"
      aria-labelledby="invite-title"
      className="mx-auto flex min-h-[calc(100dvh-4rem)] w-full max-w-2xl flex-col justify-center px-4 py-10"
    >
      {/* 261210-restyle-v2 U1 (BR2.4): the header of the screens without a session, with the "Tema escuro" button
          before the h1 (the Tab order from the title is unchanged). */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        {/* 261213-canvas-fidelity U3 (BR7.1; deviation 7): the brand of the canvas, "MemeTrade". */}
        <Logo name={text.brand} />
        <ThemeToggle />
      </div>
      {/* 261210-restyle-v2 U2 (W10, W11; BR2.1, BR2.2): the central card of WebConvite (radius of 24 px, as the one of
          the sign-in), with the same texts, states, roles and test ids. */}
      <Card className="gap-5 rounded-xl p-6 md:p-9 [&_p]:my-0">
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
          <p role="alert" className={noticeClasses('destructive')} data-testid="invite-not-found">
            {text.notFound}
          </p>
        )}
        {load.kind === 'rateLimited' && (
          <p role="alert" className={noticeClasses('warning')} data-testid="invite-rate-limited">
            {load.seconds ? text.rateLimited(load.seconds) : text.rateLimitedNoWait}
          </p>
        )}
        {load.kind === 'error' && (
          <div role="alert" className={noticeClasses('destructive')} data-testid="invite-error">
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
          <div role="alert" className={noticeClasses('warning')} data-testid="invite-status">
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
        <p className={mutedText} data-testid="invite-never-ask-secret">
          {text.neverAskSecret}
        </p>
      </Card>
    </main>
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
        <div className={noticeClasses('destructive')} data-testid="invite-legal-error">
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
        <p role="alert" className={noticeClasses('warning')} data-testid="invite-terms-changed">
          {text.termsChanged}
        </p>
      )}
      <InviteLegal legal={legal} termsVersion={invite.termsVersion} onRetry={onRetryLegal} />
      <section aria-labelledby="invite-terms-heading" className={READING_CLASSES}>
        <h2 id="invite-terms-heading" className={subTitleClasses}>
          {text.termsHeading(invite.termsVersion)}
        </h2>
        <Paragraphs value={invite.termsText} testId="invite-terms" />
      </section>
      <section aria-labelledby="invite-risk-heading" className={READING_CLASSES}>
        <h2 id="invite-risk-heading" className={subTitleClasses}>
          {text.riskHeading}
        </h2>
        <Paragraphs value={invite.riskNoticeText} testId="invite-risk" />
      </section>
      <TermsConsentBoxes
        idPrefix="invite"
        consent={acceptance}
        disabled={!documentsReady}
        labels={{ terms: text.acceptTerms, risk: text.acceptRisk }}
        help={text.acceptancesKept}
        onChange={(next) => onMark(next)}
      />

      {wallets.length === 0 ? (
        <section role="status" className={noticeClasses()} data-testid="invite-no-wallet">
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
        <div role="alert" className={noticeClasses('warning')} data-testid="invite-wallet-linked">
          <p>{text.walletLinked}</p>
          <a href="/entrar" className={textLinkClasses} data-testid="invite-go-to-entry">
            {text.goToEntry}
          </a>
        </div>
      )}
      {flow.kind === 'rejected' && (
        <div role="alert" className={noticeClasses('destructive')} data-testid="invite-rejected">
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
