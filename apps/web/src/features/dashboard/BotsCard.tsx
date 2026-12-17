'use client';

import Link from 'next/link';
import { forwardRef, useCallback, useEffect, useReducer, useRef } from 'react';
import { Inbox } from 'lucide-react';
import { ApiError, RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import { useSession } from '@/features/auth/SessionProvider';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { BotRow } from '@/features/dashboard/BotRow';
import { CardError } from '@/features/dashboard/CardError';
import {
  windowedRefresh,
  type TimerHandle,
  type WindowedRefreshOptions,
} from '@/features/dashboard/concurrency';
import { INITIAL_MODE_CARDS, modeCardsReducer } from '@/features/dashboard/dashboard-reducer';
import { dashboardMessages } from '@/features/dashboard/messages';
import { DASHBOARD_CARD_CLASSES } from '@/features/dashboard/layout';
import { failureCode, paperLoad, realLoad } from '@/features/pnl/by-mode';
import { TableScroll } from '@/components/TableScroll';
import { canvasButtonVariants, canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { Skeleton } from '@/components/ui/skeleton';
import { cn } from '@/lib/utils';

const text = dashboardMessages.bots;
export const BOTS_PNL_WINDOW_MS = 30_000;

/**
 * 261216-web-canvas-fidelity U2 (F3; US2.1, US2.2; BR2.8, BR2.9; Q2 of the functional design; board Main): the card
 * "Seus bots" - the h2, "Novo bot" (the pill of the canvas) and the table of the bots in use of the two modes (Nome,
 * Modo, Estado with its dot, P&L since the start in the mode and the unit of each bot, Última ordem as relative time)
 * inside a region that scrolls on its own at 360 px. The P&L of each bot comes from C4 with the period ALL (one read
 * for the two modes, read again by an event of its mode at most once per window of 30 s); a bot that is not in the
 * answer of its mode, or a block that failed, is "desconhecido". "Pausar" (the pause stays in the screen of the bot),
 * the counts "Ativos: N de 3", the line "Última operação", the drafts and the stopped bots left the dashboard (decision
 * of the founder). Its own loading, error with "Tentar de novo" and empty state stay; the modes are never added.
 */
export const BotsCard = forwardRef<
  HTMLHeadingElement,
  {
    setTimer?: (run: () => void, ms: number) => TimerHandle;
    clearTimer?: (handle: TimerHandle) => void;
  }
>(function BotsCard({ setTimer, clearTimer }, title) {
  const api = useApi();
  const { status, expire } = useSession();
  const { state, loader, now, timeZone, subscribeModeCards } = useDashboard();
  const [pnl, dispatch] = useReducer(modeCardsReducer, INITIAL_MODE_CARDS);
  const controller = useRef<AbortController | null>(null);
  const requestIds = useRef(0);
  const clock = useRef(now);
  clock.current = now;
  const bots = state.bots;
  const zone = timeZone ?? Intl.DateTimeFormat().resolvedOptions().timeZone;

  /** C4 with the period ALL: the P&L of every bot since the start, each block in its own mode. */
  const loadPnl = useCallback(async () => {
    controller.current?.abort();
    const current = new AbortController();
    controller.current = current;
    requestIds.current += 1;
    const requestId = requestIds.current;
    dispatch({ type: 'MODE_CARDS_REQUESTED', requestId });
    try {
      const answer = await api.getPnlByMode(
        { period: { kind: 'ALL' } },
        { signal: current.signal },
      );
      const at = clock.current().getTime();
      const paper = paperLoad(answer.paper);
      const real = realLoad(answer.real);
      if (paper) {
        dispatch({
          type: 'MODE_CARD_LOADED',
          market: 'PAPER',
          requestId,
          load: paper,
          at,
          initial: true,
        });
      }
      if (real) {
        dispatch({
          type: 'MODE_CARD_LOADED',
          market: 'REAL',
          requestId,
          load: real,
          at,
          initial: true,
        });
      }
    } catch (failure) {
      if (failure instanceof RequestCancelled) {
        return;
      }
      if (failure instanceof ApiError && failure.status === 401) {
        expire();
        return;
      }
      const code = failureCode(failure);
      dispatch({ type: 'MODE_CARD_FAILED', market: 'PAPER', requestId, code });
      dispatch({ type: 'MODE_CARD_FAILED', market: 'REAL', requestId, code });
    }
  }, [api, expire]);

  useEffect(() => {
    if (status === 'authenticated') {
      void loadPnl();
    }
    return () => controller.current?.abort();
  }, [status, loadPnl]);

  useEffect(() => {
    const options: WindowedRefreshOptions = {
      windowMs: BOTS_PNL_WINDOW_MS,
      now: () => clock.current().getTime(),
      ...(setTimer ? { setTimer } : {}),
      ...(clearTimer ? { clearTimer } : {}),
    };
    const refresh = windowedRefresh(() => void loadPnl(), options);
    const stop = subscribeModeCards(() => refresh.trigger());
    return () => {
      stop();
      refresh.dispose();
    };
  }, [clearTimer, loadPnl, setTimer, subscribeModeCards]);

  return (
    <CanvasCard
      as="section"
      aria-labelledby="dashboard-bots-title"
      aria-busy={bots.status === 'LOADING'}
      className={DASHBOARD_CARD_CLASSES}
      data-testid="dashboard-bots-card"
    >
      <div className="flex flex-wrap items-center gap-3">
        <h2
          id="dashboard-bots-title"
          ref={title}
          tabIndex={-1}
          className={cn(
            canvasCardTitleClasses,
            'outline-none focus-visible:ring-2 focus-visible:ring-ring',
          )}
        >
          {text.title}
        </h2>
        <Link
          href="/bots/new"
          className={cn(
            canvasButtonVariants({ variant: 'primary', size: 'sm' }),
            'ml-auto px-[18px]',
          )}
          data-testid="dashboard-new-bot-link"
        >
          {text.newBot}
        </Link>
      </div>
      {bots.status === 'LOADING' && (
        <div className="grid gap-2">
          <p role="status" className="m-0 text-sm" data-testid="dashboard-bots-loading">
            {text.loading}
          </p>
          <Skeleton className="h-4 w-3/4" />
          <Skeleton className="h-4 w-1/2" />
        </div>
      )}
      {bots.status === 'ERROR' && (
        <CardError card="bots" message={text.error} onRetry={() => void loader.reloadBots(true)} />
      )}
      {bots.status === 'EMPTY' && <BotsEmptyState />}
      {bots.status === 'READY' && (
        <TableScroll
          label={text.region}
          testId="dashboard-bots-table-scroll"
          className="rounded-none border-0"
        >
          <table
            className="w-full min-w-[640px] border-collapse text-sm"
            data-testid="dashboard-bots-table"
          >
            <thead>
              <tr className="text-left text-xs font-semibold tracking-[0.04em] text-muted-foreground uppercase">
                <th scope="col" className="px-3 py-2.5 font-semibold">
                  {text.columns.name}
                </th>
                <th scope="col" className="px-3 py-2.5 font-semibold">
                  {text.columns.mode}
                </th>
                <th scope="col" className="px-3 py-2.5 font-semibold">
                  {text.columns.state}
                </th>
                <th scope="col" className="px-3 py-2.5 text-right font-semibold">
                  {text.columns.pnl}
                </th>
                <th scope="col" className="px-3 py-2.5 text-right font-semibold">
                  {text.columns.lastOrder}
                </th>
              </tr>
            </thead>
            <tbody>
              {bots.inUse.map((bot) => (
                <BotRow
                  key={bot.botId}
                  bot={bot}
                  pnl={bot.market === 'REAL' ? pnl.REAL.load : pnl.PAPER.load}
                  now={clock.current()}
                  timeZone={zone}
                />
              ))}
            </tbody>
          </table>
        </TableScroll>
      )}
    </CanvasCard>
  );
});

/** No bot in use (BR1.3, AC5.3.1): "Abrir scanner" and "Criar bot PAPER". */
function BotsEmptyState() {
  return (
    <div className="grid gap-2 text-sm" data-testid="dashboard-bots-empty">
      <p className="m-0 flex items-center gap-2">
        <Inbox aria-hidden="true" className="size-4 text-muted-foreground" />
        {text.empty}
      </p>
      <p className="m-0">
        <Link
          href="/scanner"
          className={canvasTextLinkClasses}
          data-testid="dashboard-open-scanner-link"
        >
          {text.openScanner}
        </Link>{' '}
        ·{' '}
        <Link
          href="/bots/new"
          className={canvasTextLinkClasses}
          data-testid="dashboard-create-bot-link"
        >
          {text.createBot}
        </Link>
      </p>
    </div>
  );
}
