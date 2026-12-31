'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { OctagonX } from 'lucide-react';
import type { GuestApi } from '@/lib/api/guest-api';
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
import {
  realCall,
  toWithdrawal,
  type BotWallet,
  type RealReads,
  type Withdrawal,
} from '@/features/real/api';
import { useMoneyAction } from '@/features/real/hooks/useMoneyAction';
import { useTracking, type Tracking } from '@/features/real/hooks/useTracking';
import { formatSolAmount, parseSol } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { PauseBanner } from '@/features/real/components/PauseBanner';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { SolAmountInput } from '@/features/real/components/SolAmountInput';

const copy = text.depositWithdraw;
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

/** A position "Vender tudo e sacar" could not sell, with its quantity already in text. */
export interface Remaining {
  mint: string;
  amount: string;
}

type Pending = { kind: 'amount'; lamports: bigint } | { kind: 'all' } | { kind: 'sellAll' };
type LiquidationProgress = { done: boolean; remaining: Remaining[] };

/** The kill switch or the pause of the REAL, in text; the withdrawal below stays shown and enabled with either. */
export function WithdrawPauseNotice({ reason }: { reason: string }) {
  return reason === 'KILL_SWITCH' ? (
    <CanvasNotice variant="warning" icon={OctagonX} role="status" data-testid="real-kill-switch">
      <p>{copy.killSwitch}</p>
    </CanvasNotice>
  ) : (
    <PauseBanner reason={reason} />
  );
}

/**
 * The card "Sacar" of `/real/deposito-saque` (261113-trading-real-bot U6; BR1.4, BR6), taken out of the screen by
 * 261229-cadastro-usuario U5 with nothing changed in what it shows or sends. Who uses it says where the positions left
 * after "Vender tudo e sacar" come from (`readRemaining`): the P&L, or the positions for who can only leave.
 */
export function WithdrawCard({
  wallet,
  api,
  reads,
  reloadWallet,
  readRemaining,
  newKey,
}: {
  wallet: BotWallet;
  api: GuestApi;
  reads: Pick<RealReads, 'withdrawal' | 'withdrawals'>;
  reloadWallet: () => void;
  readRemaining: () => Promise<Remaining[]>;
  newKey?: () => string;
}) {
  const [amount, setAmount] = useState('');
  const [touched, setTouched] = useState(false);
  const [pending, setPending] = useState<Pending | null>(null);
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
      return { done: true, remaining: await readRemaining() };
    }, [reads, readRemaining]),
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

  function open(next: Pending, event: React.MouseEvent<HTMLElement>) {
    opener.current = event.currentTarget;
    setPending(next);
  }

  const action = pending?.kind === 'sellAll' ? liquidate : withdraw;
  return (
    <>
      <CardSection
        aria-labelledby="real-withdraw-heading"
        className={cn(realPanelClasses, 'gap-3.5 @container')}
        data-testid="real-withdraw"
      >
        <h2 id="real-withdraw-heading" className={realLargeTitleClasses}>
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
        <p className={realNoteClasses} data-testid="real-withdraw-always">
          {copy.alwaysAvailable}
        </p>
      </CardSection>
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
              {abbreviateMint(position.mint)}: {position.amount}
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
