'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { OctagonX, TriangleAlert } from 'lucide-react';
import { abbreviateMint } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { CardSection } from '@/components/ui/card';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { actionsClasses, noticeClasses } from '@/components/screen-classes';
import {
  realInsetClasses,
  realInsetLabelClasses,
  realInsetValueClasses,
  realLargeTitleClasses,
  realNoteClasses,
  realPanelClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';
import { useLiveChannel } from '@/features/live/LiveChannelProvider';
import {
  realCall,
  toRealError,
  toWithdrawal,
  type BotWallet,
  type Position,
  type RealReads,
  type Withdrawal,
} from '@/features/real/api';
import { useMoneyAction } from '@/features/real/hooks/useMoneyAction';
import { useTracking, type Tracking } from '@/features/real/hooks/useTracking';
import { formatSolAmount, formatToken, parseSol } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { PauseBanner } from '@/features/real/components/PauseBanner';
import { RealArea } from '@/features/real/components/RealArea';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { SolAmountInput } from '@/features/real/components/SolAmountInput';

const copy = text.depositWithdraw;
/** The h2 of the cards Depositar and Sacar, in the size of WebRealSaque (22 px, 700). */
const cardTitleClasses = realLargeTitleClasses;
/** 261213-canvas-fidelity U4 (BR3.2, BR3.3): the notes of the cards, in 13 px in the muted color. */
const cardNoteClasses = realNoteClasses;
/**
 * 261216-web-canvas-fidelity U4 (BR4.7; R-02 of the second review of the NFR design): the blocks of the withdrawal,
 * one column until the card "Sacar" is 384 px wide inside (container query `@sm`, at least ~162 px of text per block)
 * and two from it (WebRealSaque), 12 px of padding; the value never breaks in the middle.
 */
const withdrawBlockClasses = cn(realInsetClasses, 'p-3');
const FINAL_WITHDRAWAL = ['CONFIRMED', 'FAILED'];
/** BR6.4: with these pauses the server names the maximum it returns now ("Disponível para saque agora"). */
const LIMITED_PAUSES = ['DIVERGENCE', 'RESTORE', 'RESTORE_CHECK_PENDING'];

/** BR6.5, U6-NFR1.8: the main wallet, abbreviated: 4 first and 4 last characters. */
export function abbreviateAddress(address: string): string {
  return address.length <= 10 ? address : `${address.slice(0, 4)}…${address.slice(-4)}`;
}

/**
 * 261113-trading-real-bot U6, R6 `/real/deposito-saque` (US2.2, US5.1, US5.2; BR1.4, BR6; S21 to S25, S42, S44;
 * U6-NFR4.4): the deposit address with "Copiar", and the withdrawal ALWAYS visible and enabled: with the kill switch, a
 * pause, the REAL off, no release, a divergence and without the new acceptance of the terms. It reads only the bot
 * wallet and the withdrawals, through the API without the handler of the reacceptance lock; nothing else can take it
 * down. The destination is always the registered main wallet, abbreviated, without any field to edit it.
 */
export function DepositWithdrawScreen({ newKey }: { newKey?: () => string }) {
  return (
    <RealArea
      origin="/real/deposito-saque"
      title={copy.title}
      titleId="real-deposit-title"
      withdrawal
    >
      {({ wallet, api, reads, reloadWallet }) => (
        <DepositWithdraw
          wallet={wallet}
          api={api}
          reads={reads}
          reloadWallet={reloadWallet}
          newKey={newKey}
        />
      )}
    </RealArea>
  );
}

type Pending = { kind: 'amount'; lamports: bigint } | { kind: 'all' } | { kind: 'sellAll' };
type LiquidationProgress = { done: boolean; remaining: Position[] };

function DepositWithdraw({
  wallet,
  api,
  reads,
  reloadWallet,
  newKey,
}: {
  wallet: BotWallet;
  api: GuestApi;
  reads: RealReads;
  reloadWallet: () => void;
  newKey?: () => string;
}) {
  const { markTermsPending } = useLiveChannel();
  const [termsPending, setTermsPending] = useState(false);
  const [amount, setAmount] = useState('');
  const [touched, setTouched] = useState(false);
  const [pending, setPending] = useState<Pending | null>(null);
  const [copied, setCopied] = useState<string | null>(null);
  const [withdrawalId, setWithdrawalId] = useState<string | null>(null);
  // null when the withdrawals before the liquidation could not be read: an older TOTAL withdrawal would then look new,
  // so the tracking never calls the liquidation done and ends with the "still processing" text.
  const knownWithdrawals = useRef<Set<string> | null>(new Set());
  const opener = useRef<HTMLElement | null>(null);
  const main = abbreviateAddress(wallet.mainWalletAddress);
  const free = wallet.balance?.free;
  const parsed = parseSol(amount, { positive: true, max: free });
  const amountError = touched && !parsed.ok ? (copy.invalid[parsed.reason] ?? null) : null;
  const limited = LIMITED_PAUSES.includes(wallet.pausedReason);

  // BR1.4, S42: a read that needs the new acceptance tells whether the band "Aceite os termos novos" shows; nothing
  // here depends on it, and its 403 never sends anyone to the new acceptance (the API without the handler).
  useEffect(() => {
    let active = true;
    api.getRealRelease().catch((failure: unknown) => {
      if (active && toRealError(failure).code === 'TERMS_REACCEPTANCE_REQUIRED') {
        setTermsPending(true);
        markTermsPending();
      }
    });
    return () => {
      active = false;
    };
  }, [api, markTermsPending]);

  const withdraw = useMoneyAction(
    (body: { amount: { lamports: string } | { all: true } }, key: string) =>
      realCall(() => api.requestRealWithdrawal(body, key)).then(toWithdrawal),
    { newKey },
  );
  const liquidate = useMoneyAction(
    (_body: { liquidation: true }, key: string) => realCall(() => api.startRealLiquidation(key)),
    { newKey },
  );

  const withdrawalTracking = useTracking<Withdrawal>(
    useCallback(() => reads.withdrawal(withdrawalId ?? ''), [reads, withdrawalId]),
    (current) => FINAL_WITHDRAWAL.includes(current.state),
  );
  const liquidationTracking = useTracking<LiquidationProgress>(
    useCallback(async () => {
      // There is no read of a liquidation: it ends when its withdrawal of everything free appears (LiquidationJob);
      // the positions left then say whether it was PARTIAL.
      const known = knownWithdrawals.current;
      if (known === null) {
        return { done: false, remaining: [] };
      }
      const withdrawals = await reads.withdrawals();
      const fresh = withdrawals.some((item) => item.kind === 'TOTAL' && !known.has(item.id));
      if (!fresh) {
        return { done: false, remaining: [] };
      }
      const pnl = await reads.pnl();
      return { done: true, remaining: pnl.positions };
    }, [reads]),
    (progress) => progress.done,
  );

  const trackingDone =
    withdrawalTracking.tracking.kind === 'done' || liquidationTracking.tracking.kind === 'done';
  useEffect(() => {
    if (trackingDone) {
      reloadWallet();
    }
  }, [trackingDone, reloadWallet]);

  async function confirm() {
    if (!pending) {
      return;
    }
    if (pending.kind === 'sellAll') {
      knownWithdrawals.current = await reads
        .withdrawals()
        .then((items) => new Set(items.map((item) => item.id)))
        .catch(() => null);
      if (await liquidate.submit({ liquidation: true })) {
        setPending(null);
        liquidationTracking.start();
      }
      return;
    }
    const body =
      pending.kind === 'all'
        ? { amount: { all: true as const } }
        : { amount: { lamports: pending.lamports.toString() } };
    const result = await withdraw.submit(body);
    if (result) {
      setPending(null);
      setAmount('');
      setTouched(false);
      setWithdrawalId(result.id);
    }
  }

  // The tracking starts once the id of the new withdrawal is known.
  const startWithdrawalTracking = withdrawalTracking.start;
  useEffect(() => {
    if (withdrawalId) {
      startWithdrawalTracking();
    }
  }, [withdrawalId, startWithdrawalTracking]);

  async function copyAddress() {
    try {
      await navigator.clipboard.writeText(wallet.address);
      setCopied(text.copied);
    } catch {
      setCopied(text.copyFailed);
    }
  }

  function open(next: Pending, event: React.MouseEvent<HTMLElement>) {
    opener.current = event.currentTarget;
    setPending(next);
  }

  const action = pending?.kind === 'sellAll' ? liquidate : withdraw;
  return (
    <>
      {/* 261206-frontend-redesign U3 (BR3.3, BR3.4): the inline notices keep their <p role="status"> with the look of
          the Alert, an icon and the text; the withdrawal below stays shown and enabled with the kill switch on. */}
      {/* 261216-web-canvas-fidelity U4 (BR4.12; NFR3.5): the warning notice of the canvas, the icon (aria-hidden) next
          to the text; the "⛔" written in text became the icon OctagonX. The role and the data-testid stay. */}
      {termsPending && (
        <CanvasNotice
          variant="warning"
          icon={TriangleAlert}
          role="status"
          data-testid="real-terms-pending"
        >
          <p>{copy.termsPending}</p>
        </CanvasNotice>
      )}
      {wallet.pausedReason === 'KILL_SWITCH' ? (
        <CanvasNotice
          variant="warning"
          icon={OctagonX}
          role="status"
          data-testid="real-kill-switch"
        >
          <p>{copy.killSwitch}</p>
        </CanvasNotice>
      ) : (
        <PauseBanner reason={wallet.pausedReason} />
      )}
      {/* 261210-restyle-v2 U3 (W18 WebRealSaque; BR2.1, BR4.1): the cards Depositar and Sacar side by side when they
          fit, one below the other at 360 px; only their look changed, never when the withdrawal shows or is enabled.
          261213-canvas-fidelity U4 (BR3.1 to BR3.4): the cards of the artboard (base of 340 px, padding of 28 px, h2 of
          22 px); the sentence of the deposit (Q11), the destination with the short address in JetBrains Mono, and the
          note "O saque … fica disponível a qualquer momento" (Q12) OUTSIDE any branch of the three buttons.
          261216-web-canvas-fidelity U4 (BR4.1, BR4.2, BR4.7; D4-6, D4-7, D4-14): only classes and components of
          presentation changed: the large cards of the canvas, the whole address of the deposit on a block of radius 12
          with "Copiar" secondary, the blocks of the withdrawal in two columns only when the card is wide enough, the field
          in the width of the card, "Sacar" the PRIMARY pill (the color of the board, never the variant money) and "Sacar
          tudo" and "Vender tudo e sacar" secondary. No `disabled`, no condition, the same reads, body and destination. */}
      <div className="grid grid-cols-[repeat(auto-fit,minmax(min(100%,21.25rem),1fr))] items-start gap-5">
        <CardSection
          aria-labelledby="real-deposit-heading"
          className={cn(realPanelClasses, 'gap-3.5')}
          data-testid="real-deposit"
        >
          <h2 id="real-deposit-heading" className={cardTitleClasses}>
            {copy.depositTitle}
          </h2>
          <p className="my-0 text-text-secondary">{copy.depositIntro}</p>
          <p className={cn(actionsClasses, 'my-0 gap-2.5')}>
            <span
              className={cn(
                realValueClasses,
                'min-w-0 flex-[1_1_12.5rem] rounded-md bg-muted px-3.5 py-3 text-sm break-all',
              )}
              data-testid="real-deposit-address"
            >
              {wallet.address}
            </span>{' '}
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary' })}
              onClick={() => void copyAddress()}
              data-testid="real-deposit-copy"
            >
              {text.copy}
            </button>
          </p>
          {copied && (
            <p role="status" className="my-0">
              {copied}
            </p>
          )}
          <p className={cardNoteClasses}>{copy.depositNote}</p>
        </CardSection>
        <CardSection
          aria-labelledby="real-withdraw-heading"
          className={cn(realPanelClasses, 'gap-3.5 @container')}
          data-testid="real-withdraw"
        >
          <h2 id="real-withdraw-heading" className={cardTitleClasses}>
            {copy.withdrawTitle}
          </h2>
          <p className="my-0 text-text-secondary" data-testid="real-withdraw-destination">
            {copy.withdrawToBefore}
            <span className={realValueClasses}>{main}</span>
            {copy.withdrawToAfter}
          </p>
          <dl
            className="my-0 grid grid-cols-1 gap-3 @sm:grid-cols-2"
            data-testid="real-withdraw-blocks"
          >
            <div className={withdrawBlockClasses}>
              <dt className={realInsetLabelClasses}>
                {limited ? copy.availableNow : copy.available}
              </dt>
              <dd className={realInsetValueClasses} data-testid="real-withdraw-available">
                {free === undefined ? text.noData : formatSolAmount(free)}
              </dd>
            </div>
            <div className={withdrawBlockClasses}>
              <dt className={realInsetLabelClasses}>{copy.reserved}</dt>
              <dd className={realInsetValueClasses} data-testid="real-withdraw-reserved">
                {wallet.balance ? formatSolAmount(wallet.balance.reserved) : text.noData}
              </dd>
            </div>
          </dl>
          <SolAmountInput
            id="real-withdraw-amount"
            label={copy.amountLabel}
            value={amount}
            onChange={setAmount}
            error={amountError}
            testId="real-withdraw-amount"
          />
          <p className={cn(actionsClasses, 'my-0 gap-2.5')}>
            {/* 261216-web-canvas-fidelity U4 (U6-NFR6.6; spec real-ui case 6): the pill of the canvas sets
                `outline-none` (outline-style: none in Tailwind 4); "Sacar" keeps the outline of the visible focus of
                the base (globals.css) on :focus-visible, next to the ring of the canvas. */}
            <button
              type="button"
              className={cn(
                canvasButtonVariants({ variant: 'primary' }),
                'px-[1.375rem] focus-visible:outline-solid',
              )}
              onClick={(event) => {
                setTouched(true);
                if (parsed.ok) {
                  open({ kind: 'amount', lamports: parsed.lamports }, event);
                }
              }}
              data-testid="real-withdraw-submit"
            >
              {copy.withdraw}
            </button>{' '}
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary' })}
              onClick={(event) => open({ kind: 'all' }, event)}
              data-testid="real-withdraw-all"
            >
              {copy.withdrawAll}
            </button>{' '}
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary' })}
              onClick={(event) => open({ kind: 'sellAll' }, event)}
              data-testid="real-sell-all"
            >
              {copy.sellAll}
            </button>
          </p>
          <Progress
            withdrawal={withdrawalTracking.tracking}
            liquidation={liquidationTracking.tracking}
          />
          {!pending && withdraw.state.kind === 'error' && (
            <RealErrorNotice error={withdraw.state.error} testId="real-withdraw-error" />
          )}
          {!pending && liquidate.state.kind === 'error' && (
            <RealErrorNotice error={liquidate.state.error} testId="real-sell-all-error" />
          )}
          <p className={cardNoteClasses} data-testid="real-withdraw-always">
            {copy.alwaysAvailable}
          </p>
        </CardSection>
      </div>
      {pending && (
        <MoneyConfirmDialog
          title={pending.kind === 'sellAll' ? copy.confirmSellAllTitle : copy.confirmWithdrawTitle}
          amount={pending.kind === 'amount' ? formatSolAmount(pending.lamports) : undefined}
          destination={main}
          effect={
            pending.kind === 'sellAll'
              ? copy.confirmSellAll(main)
              : pending.kind === 'all'
                ? copy.confirmWithdrawAll(main)
                : copy.confirmWithdraw(formatSolAmount(pending.lamports), main)
          }
          action={action}
          onConfirm={() => void confirm()}
          onRetry={() => void confirm()}
          onClose={() => {
            action.reset();
            setPending(null);
          }}
          returnFocusTo={opener.current}
          testId="real-withdraw-confirm"
        />
      )}
    </>
  );
}

function Progress({
  withdrawal,
  liquidation,
}: {
  withdrawal: Tracking<Withdrawal>;
  liquidation: Tracking<LiquidationProgress>;
}) {
  if (liquidation.kind === 'tracking') {
    return (
      <p role="status" className="my-0" data-testid="real-sell-all-progress">
        {copy.trackingLiquidation}
      </p>
    );
  }
  if (liquidation.kind === 'timeout' || withdrawal.kind === 'timeout') {
    return (
      <p role="status" className="my-0" data-testid="real-tracking-timeout">
        {copy.stillProcessing}
      </p>
    );
  }
  if (liquidation.kind === 'done') {
    const { remaining } = liquidation.latest;
    if (remaining.length === 0) {
      return (
        <p role="status" className="my-0" data-testid="real-sell-all-done">
          {copy.liquidationDone}
        </p>
      );
    }
    return (
      <div role="status" className={noticeClasses('warning')} data-testid="real-sell-all-partial">
        <p>{copy.liquidationPartial}</p>
        <ul className="my-0 list-disc pl-5 tabular-nums">
          {remaining.map((position) => (
            <li key={position.mint}>
              {abbreviateMint(position.mint)}: {formatToken(position.baseUnits, undefined)}
            </li>
          ))}
        </ul>
      </div>
    );
  }
  const latest =
    withdrawal.kind === 'tracking' || withdrawal.kind === 'done' ? withdrawal.latest : null;
  if (withdrawal.kind === 'idle') {
    return null;
  }
  const state = latest?.state ?? 'REQUESTED';
  return (
    <p role="status" className="my-0" data-testid="real-withdraw-state">
      {copy.tracking(copy.withdrawalStates[state] ?? state)}
    </p>
  );
}
