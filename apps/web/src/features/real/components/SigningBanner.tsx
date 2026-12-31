'use client';

import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { buttonVariants } from '@/components/ui/button';
import type { GuestApi } from '@/lib/api/guest-api';
import { watchWallets, type WalletPort } from '@/features/auth/wallets';
import {
  clockSkewMs,
  formatCountdown,
  milestoneCrossed,
  remainingSeconds,
  TICK_MS,
} from '@/lib/time/countdown';
import type { Mode } from '@/features/real/api';
import { useSigningSession, type Proposal } from '@/features/real/hooks/useSigningSession';
import { formatSolAmount, formatToken } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { RealBadge } from '@/features/real/components/RealBadge';
import { SigningDialog, type SigningOutcome } from '@/features/real/components/SigningDialog';

/** The first compatible wallet of the browser (the same discovery as the login). */
export function firstWallet(): Promise<WalletPort | null> {
  return new Promise((resolve) => {
    const stop = watchWallets((wallets) => resolve(wallets[0] ?? null));
    stop();
  });
}

/** BR3.3: how long an outcome ("A proposta expirou. Nada foi enviado.") stays before the banner leaves. */
export const OUTCOME_MS = 5_000;

const OUTCOME_TEXT: Record<SigningOutcome, string> = {
  accepted: text.signing.accepted,
  expired: text.signing.expired,
  refused: text.signing.refused,
  rejectFailed: text.signing.rejectFailed,
  notWaiting: text.signing.notWaiting,
  mismatch: text.errors.SIGNED_MESSAGE_MISMATCH,
  policyRefused: text.errors.SIGNING_POLICY_REFUSED,
  walletCannotSign: text.signing.walletCannotSign,
  noWallet: text.signing.noWallet,
};

function summary(proposal: Proposal): string | null {
  const display = proposal.session?.display;
  if (!display) {
    return null;
  }
  const side = text.signing.sides[display.side] ?? display.side;
  const amount =
    display.side === 'BUY'
      ? formatSolAmount(display.input.baseUnits)
      : formatToken(display.input.baseUnits, display.input.decimals);
  return `${side} · ${amount}`;
}

/**
 * 261229-cadastro-usuario U5: the countdown, the announcements, the dialog and the outcomes of ONE proposal, taken out of
 * SigningBanner unchanged, so the sale of who can only leave (SaleToSignProvider) uses the same ones.
 */
export function useSignature({
  proposal,
  onFinished,
  pickWallet,
}: {
  proposal: Proposal | null;
  onFinished: (result: SigningOutcome) => void;
  pickWallet: () => Promise<WalletPort | null>;
}) {
  const [now, setNow] = useState(() => Date.now());
  const [outcome, setOutcome] = useState<SigningOutcome | null>(null);
  const [dialog, setDialog] = useState<{ wallet: WalletPort; opener: HTMLElement | null } | null>(
    null,
  );
  const [opening, setOpening] = useState(false);
  const [announced, setAnnounced] = useState('');
  const lastSeconds = useRef<number | null>(null);
  const waiting = useRef(proposal);
  waiting.current = proposal;
  const outcomeTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  const skew = proposal?.session
    ? clockSkewMs(proposal.session.serverTime, proposal.receivedAtMs)
    : 0;
  const seconds = proposal ? remainingSeconds(proposal.deadline, now, skew) : null;

  const finish = useCallback(
    (result: SigningOutcome) => {
      setDialog(null);
      onFinished(result);
      setOutcome(result);
      if (outcomeTimer.current !== null) {
        clearTimeout(outcomeTimer.current);
      }
      outcomeTimer.current = setTimeout(() => {
        outcomeTimer.current = null;
        setOutcome(null);
      }, OUTCOME_MS);
    },
    [onFinished],
  );

  useEffect(
    () => () => {
      if (outcomeTimer.current !== null) {
        clearTimeout(outcomeTimer.current);
      }
    },
    [],
  );

  // The countdown ticks only while a proposal waits.
  useEffect(() => {
    if (!proposal) {
      lastSeconds.current = null;
      setAnnounced('');
      // The proposal left with its dialog open (session over, another standing): it is not busy any more, and the
      // dialog must not open by itself over the next one.
      setDialog(null);
      return undefined;
    }
    setNow(Date.now());
    const tick = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(tick);
  }, [proposal]);

  useEffect(() => {
    if (seconds === null) {
      return;
    }
    const mark = milestoneCrossed(lastSeconds.current, seconds);
    lastSeconds.current = seconds;
    if (mark !== null) {
      setAnnounced(text.signing.milestone(mark));
    }
    if (seconds === 0) {
      finish('expired');
    }
  }, [seconds, finish]);

  async function openDialog(opener: HTMLElement | null) {
    const asked = proposal?.realOrderId;
    setOpening(true);
    const wallet = await pickWallet();
    setOpening(false);
    if (waiting.current?.realOrderId !== asked) {
      // It ended while the wallet was being found: its dialog must not open over the next proposal.
      return;
    }
    if (!wallet) {
      setOutcome('noWallet');
      return;
    }
    if (!wallet.canSignTransaction) {
      setOutcome('walletCannotSign');
      return;
    }
    setOutcome(null);
    setDialog({ wallet, opener });
  }

  return {
    seconds,
    outcome,
    announced,
    dialog,
    /** The person is on the way to the dialog, or in it: the proposal must not be swapped. */
    busy: opening || dialog !== null,
    openDialog,
    closeDialog: () => setDialog(null),
    finish,
  };
}

export type Signature = ReturnType<typeof useSignature>;

/** The dialog of the proposal, while it is open. */
export function SignatureDialog({
  api,
  proposal,
  signature,
}: {
  api: GuestApi;
  proposal: Proposal | null;
  signature: Signature;
}) {
  const { dialog, seconds } = signature;
  if (!dialog || !proposal || seconds === null) {
    return null;
  }
  return (
    <SigningDialog
      api={api}
      proposal={proposal}
      seconds={seconds}
      wallet={dialog.wallet}
      returnFocusTo={dialog.opener}
      onClose={signature.closeDialog}
      onOutcome={signature.finish}
    />
  );
}

/**
 * 261113-trading-real-bot U6 (BR3.2 to BR3.6; R4; interaction-spec.md SigningBanner; U6-NFR3.1, U6-NFR3.2, U6-NFR6.3): the
 * banner "Ordem para assinar" on every screen, only in the SIGNED mode while a proposal waits. It counts down on the
 * clock of the server (the difference of clocks by `serverTime` is discounted) every 250 ms, and its live region speaks
 * only at 10 s and 5 s. At zero it says "A proposta expirou. Nada foi enviado." for 5 s and leaves. "Ver" opens the
 * signing dialog, unless the wallet does not sign transactions (BR3.6).
 */
export function SigningBanner({
  mode,
  pickWallet = firstWallet,
}: {
  mode: Mode | null;
  pickWallet?: () => Promise<WalletPort | null>;
}) {
  const { proposal, clear, api } = useSigningSession(mode);
  const signature = useSignature({ proposal, onFinished: clear, pickWallet });
  return (
    <SigningBannerView proposal={proposal} signature={signature}>
      <SignatureDialog api={api} proposal={proposal} signature={signature} />
    </SigningBannerView>
  );
}

/** The band of the proposal and the text of how it ended; nothing without both. */
export function SigningBannerView({
  proposal,
  signature,
  children,
}: {
  proposal: Proposal | null;
  signature: Signature;
  children?: ReactNode;
}) {
  const { seconds, outcome, announced, openDialog } = signature;
  if (!proposal && !outcome) {
    return null;
  }

  return (
    // 261206-frontend-redesign U3 (BR3.3): the band of the theme with the amber line below it; it wraps at 360 px.
    <div
      className="flex flex-wrap items-center gap-2 border-b-2 border-real bg-popover px-4 py-2 text-sm text-popover-foreground md:px-6"
      data-testid="real-signing-region"
    >
      {proposal && seconds !== null && (
        <div
          role="region"
          aria-label={text.signing.bannerTitle}
          className="flex min-w-0 flex-wrap items-center gap-2"
          data-testid="real-signing-banner"
        >
          <RealBadge testId="real-signing-badge" />{' '}
          <span>
            {summary(proposal)
              ? text.signing.banner(summary(proposal) as string)
              : text.signing.bannerShort}
          </span>{' '}
          <span className="font-mono tabular-nums" data-testid="real-signing-countdown">
            {formatCountdown(seconds)}
          </span>{' '}
          <button
            type="button"
            className={buttonVariants({ size: 'sm' })}
            onClick={(event) => void openDialog(event.currentTarget)}
            data-testid="real-signing-view"
          >
            {text.signing.view}
          </button>
        </div>
      )}
      <p aria-live="polite" className="sr-only" data-testid="real-signing-live">
        {announced}
      </p>
      {outcome && (
        <p role="status" className="my-0" data-testid="real-signing-outcome">
          {OUTCOME_TEXT[outcome]}
        </p>
      )}
      {children}
    </div>
  );
}
