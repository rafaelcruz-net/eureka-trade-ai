'use client';

import {
  useCallback,
  useEffect,
  useId,
  useReducer,
  useRef,
  useState,
  type ReactNode,
  type Ref,
} from 'react';
import { ApiError, RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  PaperEquity,
  PaperModeBlock,
  PnlHistoryPeriod,
  RealEligibility,
  RealModeBlock,
} from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { modeStepMessages } from '@/features/bots/mode-messages';
import { CardError } from '@/features/dashboard/CardError';
import {
  windowedRefresh,
  type TimerHandle,
  type WindowedRefreshOptions,
} from '@/features/dashboard/concurrency';
import {
  activeBotsOf,
  INITIAL_MODE_CARDS,
  modeCardsReducer,
} from '@/features/dashboard/dashboard-reducer';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { DASHBOARD_BALANCES_CLASSES } from '@/features/dashboard/layout';
import { dashboardMessages } from '@/features/dashboard/messages';
import { failureCode, paperLoad, realLoad } from '@/features/pnl/by-mode';
import {
  formatSol,
  formatSolAmount,
  formatUsd,
  formatUsdAmount,
  solSign,
  usdSign,
  type MoneySign,
} from '@/features/pnl/money-format';
import type { BlockLoad } from '@/features/pnl/PnlModeBlock';
import { Badge } from '@/components/ui/badge';
import { CanvasCard } from '@/components/ui/canvas/card';
import { cn } from '@/lib/utils';

const text = dashboardMessages.balances;
export const BALANCE_WINDOW_MS = 30_000;

type Market = 'PAPER' | 'REAL';

/** The balance of the REAL card: the total of the bot wallet, or why it is unknown (never 0 SOL). */
export type WalletLoad =
  | { kind: 'loading' }
  | { kind: 'ready'; totalLamports: string }
  | { kind: 'unknown'; reason: string }
  | { kind: 'error'; code: string };

const DAY_MS = 24 * 60 * 60_000;
const PERIOD_DAYS: Record<PnlHistoryPeriod, number> = { '1D': 1, '7D': 7, '30D': 30 };

/** BR2.14: the window of the period of the chart, ending now, in UTC (C4 RANGE). */
export function periodRange(period: PnlHistoryPeriod, now: Date): { from: string; to: string } {
  return {
    from: new Date(now.getTime() - PERIOD_DAYS[period] * DAY_MS).toISOString(),
    to: now.toISOString(),
  };
}

/** The arrow and the color of a result: ▲ gain, ▼ loss, nothing on zero; color is never the only signal. */
function trend(sign: MoneySign): { arrow: string; className: string } {
  if (sign === 'gain') {
    return { arrow: '▲ ', className: 'text-gain' };
  }
  if (sign === 'loss') {
    return { arrow: '▼ ', className: 'text-loss' };
  }
  return { arrow: '', className: 'text-text-secondary' };
}

function realUnknownReason(eligibility: RealEligibility | null): string | null {
  if (eligibility === null) {
    return text.realUnknown;
  }
  if (eligibility.available) {
    return null;
  }
  return (eligibility.reason && modeStepMessages.reasons[eligibility.reason]) ?? text.realUnknown;
}

/**
 * 261216-web-canvas-fidelity U2 (F2, F2a, F3; US2.1; BR2.5 to BR2.7, BR2.14; board Main): the two balance cards of the
 * dashboard, side by side and never added.
 *
 * - "Simulado · PAPER": the PAPER equity of the person (`GET /api/v1/pnl/paper/equity`), "desconhecido" with its reason
 *   when it cannot be trusted, never zero;
 * - "Real · carteira do bot": the total balance of the bot wallet (`GET /api/v1/real/bot-wallet`); without the REAL for
 *   the person or without a wallet, "desconhecido" with the reason of the catalog, never 0 SOL; a failure shows its
 *   error with "Tentar de novo";
 * - below each value, "P&L do período" of its mode, by C4 with the period RANGE of the selector of the chart (7D at the
 *   opening; a change of period cancels the read before it and reloads only this line), and "N bots ativos" of its
 *   mode from the list of the bots.
 *
 * An event of a mode (`pnl.updated` for the PAPER; a final REAL order or a conditional for the REAL) reads that card
 * again, at most once per window of 30 s. The component writes values ready from the server; nothing is added.
 * `setTimer` and `clearTimer` are injectable for the tests.
 */
export function DashboardBalanceCards({
  setTimer,
  clearTimer,
  titleRef,
}: {
  setTimer?: (run: () => void, ms: number) => TimerHandle;
  clearTimer?: (handle: TimerHandle) => void;
  /** The title of the first card in the reading order, focused at the opening of the dashboard. */
  titleRef?: Ref<HTMLHeadingElement>;
} = {}) {
  const api = useApi();
  const { status, expire } = useSession();
  const { state: dashboard, period, now, subscribeModeCards } = useDashboard();
  const [equity, setEquity] = useState<BlockLoad<PaperEquity>>({ kind: 'loading' });
  const [wallet, setWallet] = useState<WalletLoad>({ kind: 'loading' });
  const [periodPnl, dispatch] = useReducer(modeCardsReducer, INITIAL_MODE_CARDS);
  const slots = useRef<Partial<Record<string, AbortController>>>({});
  const requestIds = useRef(0);
  const periodRef = useRef(period);
  periodRef.current = period;
  const clock = useRef(now);
  clock.current = now;
  const paperId = useId();
  const realId = useId();

  const start = useCallback((slot: string) => {
    slots.current[slot]?.abort();
    const controller = new AbortController();
    slots.current[slot] = controller;
    requestIds.current += 1;
    return { requestId: requestIds.current, signal: controller.signal };
  }, []);

  useEffect(() => {
    const open = slots.current;
    return () => Object.values(open).forEach((controller) => controller?.abort());
  }, []);

  /** A cancelled read or an expired session is not an error of the card. */
  const ignored = useCallback(
    (failure: unknown) => {
      if (failure instanceof RequestCancelled) {
        return true;
      }
      if (failure instanceof ApiError && failure.status === 401) {
        expire();
        return true;
      }
      return false;
    },
    [expire],
  );

  const loadEquity = useCallback(
    async (showLoading: boolean) => {
      const { signal } = start('equity');
      if (showLoading) {
        setEquity({ kind: 'loading' });
      }
      try {
        setEquity({ kind: 'ready', block: await api.getPaperEquity({ signal }) });
      } catch (failure) {
        if (!ignored(failure)) {
          setEquity({ kind: 'error', code: failureCode(failure) });
        }
      }
    },
    [api, ignored, start],
  );

  const loadWallet = useCallback(
    async (showLoading: boolean) => {
      start('wallet');
      if (showLoading) {
        setWallet({ kind: 'loading' });
      }
      const eligibility = await api.getRealEligibility().catch(() => null);
      const reason = realUnknownReason(eligibility);
      if (reason !== null) {
        setWallet({ kind: 'unknown', reason });
        return;
      }
      try {
        const answer = await api.getBotWallet();
        const total = answer.balance?.totalLamports;
        setWallet(
          total === undefined
            ? { kind: 'unknown', reason: text.realNoWallet }
            : { kind: 'ready', totalLamports: total },
        );
      } catch (failure) {
        if (failure instanceof ApiError && failure.status === 404) {
          setWallet({ kind: 'unknown', reason: text.realNoWallet });
        } else if (!ignored(failure)) {
          setWallet({ kind: 'error', code: failureCode(failure) });
        }
      }
    },
    [api, ignored, start],
  );

  /** BR2.14: the P&L of the period, both modes in one read (or one mode with `market`), RANGE in UTC. */
  const loadPeriod = useCallback(
    async (market?: Market) => {
      const { requestId, signal } = start(market ? `period:${market}` : 'period');
      const markets: Market[] = market ? [market] : ['PAPER', 'REAL'];
      if (market) {
        dispatch({ type: 'MODE_CARD_REQUESTED', market, requestId, showLoading: false });
      } else {
        dispatch({ type: 'MODE_CARDS_REQUESTED', requestId });
      }
      try {
        const range = periodRange(periodRef.current, clock.current());
        const answer = await api.getPnlByMode(
          { ...(market ? { market } : {}), period: { kind: 'RANGE', ...range } },
          { signal },
        );
        const loads = { PAPER: paperLoad(answer.paper), REAL: realLoad(answer.real) };
        for (const each of markets) {
          const load = loads[each];
          if (load) {
            dispatch({
              type: 'MODE_CARD_LOADED',
              market: each,
              requestId,
              load,
              at: clock.current().getTime(),
              initial: true,
            });
          }
        }
      } catch (failure) {
        if (!ignored(failure)) {
          const code = failureCode(failure);
          for (const each of markets) {
            dispatch({ type: 'MODE_CARD_FAILED', market: each, requestId, code });
          }
        }
      }
    },
    [api, ignored, start],
  );

  useEffect(() => {
    if (status === 'authenticated') {
      void loadEquity(true);
      void loadWallet(true);
    }
  }, [status, loadEquity, loadWallet]);

  // BR2.14: the opening and every change of the period read the line "P&L do período" again (the read before is
  // cancelled by its slot).
  useEffect(() => {
    if (status === 'authenticated') {
      void loadPeriod();
    }
  }, [status, period, loadPeriod]);

  // An event of a mode reads its card again, at most once per window of 30 s.
  useEffect(() => {
    const options: WindowedRefreshOptions = {
      windowMs: BALANCE_WINDOW_MS,
      now: () => clock.current().getTime(),
      ...(setTimer ? { setTimer } : {}),
      ...(clearTimer ? { clearTimer } : {}),
    };
    const windows = {
      PAPER: windowedRefresh(() => {
        void loadEquity(false);
        void loadPeriod('PAPER');
      }, options),
      REAL: windowedRefresh(() => {
        void loadWallet(false);
        void loadPeriod('REAL');
      }, options),
    };
    const stop = subscribeModeCards((market) => windows[market].trigger());
    return () => {
      stop();
      windows.PAPER.dispose();
      windows.REAL.dispose();
    };
  }, [clearTimer, loadEquity, loadPeriod, loadWallet, setTimer, subscribeModeCards]);

  return (
    <div className={DASHBOARD_BALANCES_CLASSES} data-testid="dashboard-balance-cards">
      <BalanceCard
        market="PAPER"
        titleId={paperId}
        titleRef={titleRef}
        title={text.paperTitle}
        unit={text.usd}
        footer={text.paperFooter}
        active={activeBotsOf(dashboard.bots, 'PAPER')}
        value={<PaperValue load={equity} onRetry={() => void loadEquity(true)} />}
        period={<PeriodLine load={periodPnl.PAPER.load} market="PAPER" />}
      />
      <BalanceCard
        market="REAL"
        titleId={realId}
        title={text.realTitle}
        unit={text.sol}
        footer={text.neverAdded}
        active={activeBotsOf(dashboard.bots, 'REAL')}
        value={<RealValue load={wallet} onRetry={() => void loadWallet(true)} />}
        period={<PeriodLine load={periodPnl.REAL.load} market="REAL" />}
      />
    </div>
  );
}

function BalanceCard({
  market,
  titleId,
  titleRef,
  title,
  unit,
  footer,
  active,
  value,
  period,
}: {
  market: Market;
  titleId: string;
  titleRef?: Ref<HTMLHeadingElement>;
  title: string;
  unit: string;
  footer: string;
  active: number;
  value: ReactNode;
  period: ReactNode;
}) {
  const testId = `dashboard-balance-${market.toLowerCase()}`;
  return (
    <CanvasCard as="section" aria-labelledby={titleId} data-testid={testId}>
      <div className="flex items-center gap-2.5">
        <h2
          id={titleId}
          ref={titleRef}
          tabIndex={titleRef ? -1 : undefined}
          className="my-0 text-base font-semibold text-text-secondary outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {title}
        </h2>
        <Badge variant={market === 'PAPER' ? 'paper' : 'real'} className="ml-auto">
          {unit}
        </Badge>
      </div>
      {value}
      <div className="flex flex-wrap gap-x-6 gap-y-1 text-sm text-muted-foreground">
        <span data-testid={`${testId}-period`}>
          {text.periodPnl} {period}
        </span>
        <span data-testid={`${testId}-active`}>{text.activeBots(active)}</span>
      </div>
      <p className="my-0 border-t border-divider pt-3 text-support text-muted-foreground">
        {footer}
      </p>
    </CanvasCard>
  );
}

const VALUE_CLASSES = 'my-0 text-title tabular-nums';

function UnknownValue({ testId, reason }: { testId: string; reason: string }) {
  return (
    <div className="grid gap-1">
      <p
        className={cn(VALUE_CLASSES, 'text-muted-foreground')}
        data-testid={testId}
        data-status="UNKNOWN"
      >
        {dashboardMessages.unknown}
      </p>
      <p className="my-0 text-support text-muted-foreground" data-testid={`${testId}-reason`}>
        {reason}
      </p>
    </div>
  );
}

function PaperValue({ load, onRetry }: { load: BlockLoad<PaperEquity>; onRetry: () => void }) {
  const testId = 'dashboard-balance-paper-value';
  if (load.kind === 'loading') {
    return (
      <p
        className="my-0 text-sm text-muted-foreground"
        role="status"
        data-testid={`${testId}-loading`}
      >
        {text.loading}
      </p>
    );
  }
  if (load.kind === 'error') {
    return <CardError card="balance-paper" message={text.paperError} onRetry={onRetry} />;
  }
  const equity = load.block;
  if (equity.kind === 'UNKNOWN') {
    return (
      <UnknownValue
        testId={testId}
        reason={text.paperUnknown[equity.reason] ?? text.paperUnknown.READ_FAILED ?? ''}
      />
    );
  }
  return (
    <p className={VALUE_CLASSES} data-testid={testId} data-status="KNOWN">
      {formatUsdAmount(equity.amount)}
    </p>
  );
}

function RealValue({ load, onRetry }: { load: WalletLoad; onRetry: () => void }) {
  const testId = 'dashboard-balance-real-value';
  if (load.kind === 'loading') {
    return (
      <p
        className="my-0 text-sm text-muted-foreground"
        role="status"
        data-testid={`${testId}-loading`}
      >
        {text.loading}
      </p>
    );
  }
  if (load.kind === 'error') {
    return <CardError card="balance-real" message={text.realError} onRetry={onRetry} />;
  }
  if (load.kind === 'unknown') {
    return <UnknownValue testId={testId} reason={load.reason} />;
  }
  return (
    <p className={VALUE_CLASSES} data-testid={testId} data-status="KNOWN">
      {formatSolAmount(load.totalLamports)}
    </p>
  );
}

/** BR2.14: the P&L of the period of a mode, with its arrow; "desconhecido" when its block is missing or failed. */
function PeriodLine({
  load,
  market,
}: {
  load: BlockLoad<PaperModeBlock> | BlockLoad<RealModeBlock>;
  market: Market;
}) {
  if (load.kind === 'loading') {
    return <strong className="font-semibold">{dashboardMessages.loading}</strong>;
  }
  if (load.kind === 'error') {
    return <strong className="font-semibold">{dashboardMessages.unknown}</strong>;
  }
  if (market === 'PAPER') {
    const total = (load.block as PaperModeBlock).total;
    if (total.status !== 'KNOWN') {
      return <strong className="font-semibold">{dashboardMessages.unknown}</strong>;
    }
    const shown = trend(usdSign(total.value));
    return (
      <strong className={cn('font-semibold tabular-nums', shown.className)}>
        {shown.arrow}
        {formatUsd(total.value)}
      </strong>
    );
  }
  const total = (load.block as RealModeBlock).totalLamports;
  if (total.status !== 'KNOWN') {
    return <strong className="font-semibold">{dashboardMessages.unknown}</strong>;
  }
  const shown = trend(solSign(total.value));
  return (
    <strong className={cn('font-semibold tabular-nums', shown.className)}>
      {shown.arrow}
      {formatSol(total.value)}
    </strong>
  );
}
