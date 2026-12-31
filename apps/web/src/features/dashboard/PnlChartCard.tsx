'use client';

import { useCallback, useEffect, useId, useRef, useState } from 'react';
import { LineChart } from '@/components/charts/LineChart';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { SegmentedControl } from '@/components/ui/canvas/segmented-control';
import { ApiError, RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { PnlHistoryPeriod } from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { CardError } from '@/features/dashboard/CardError';
import { INITIAL_DASHBOARD_PERIOD, useDashboard } from '@/features/dashboard/DashboardProvider';
import { DASHBOARD_CHART_CARD_CLASSES } from '@/features/dashboard/layout';
import { dashboardMessages } from '@/features/dashboard/messages';
import {
  nextRefreshDelay,
  pnlChartView,
  type PnlChartView,
} from '@/features/dashboard/pnl-chart-view';
import type { TimerHandle } from '@/features/dashboard/concurrency';

const text = dashboardMessages.chart;
const PERIODS = [
  { value: '1D', label: '1D' },
  { value: '7D', label: '7D' },
  { value: '30D', label: '30D' },
] as const satisfies readonly { value: PnlHistoryPeriod; label: string }[];

type CardView = { kind: 'loading' } | { kind: 'error' } | { kind: 'loaded'; view: PnlChartView };

/** The period the chart opens on (BR5.6; BR2.14 of 261216-web-canvas-fidelity U2: shared with the balance cards). */
export const INITIAL_PERIOD: PnlHistoryPeriod = INITIAL_DASHBOARD_PERIOD;

/**
 * 261211-canvas-charts U1, DashboardPnlChart (F3; BR5.1 to BR5.5, BR5.8, BR5.9; NFR1.5, NFR7.10, NFR9.4): the card of
 * the chart of the P&L PAPER on the dashboard. It opens on 7D (261213-canvas-fidelity U2; it opened on 1D); a change of period reads the new period and drops the
 * answer of an older read (an id per read, and the old request is cancelled). With the screen open it reads again at
 * the first instant after each hh:20 UTC plus a random delay of 0 to 60 s, with one timer cleared on unmount. A failure
 * stays inside the card (CardError with "Tentar de novo") and never takes the dashboard down. PAPER only; the values
 * come as exact decimals and are only drawn. `now`, `random`, `setTimer` and `clearTimer` are injectable for the tests.
 *
 * 261216-web-canvas-fidelity U2 (BR2.14; board Main): the card of the canvas at the whole width of the main (manual
 * validation of the founder; the board has it at flex `999 1 480px` beside "Do scanner"), the h2 of 17 px 700
 * without a description, the segmented control 1D/7D/30D at its right, the chart 220 px tall from 768 px and 160 px
 * below. The period is the one of the dashboard (DashboardProvider), so the line "P&L do período" of the two balance
 * cards follows the same choice.
 */
export function PnlChartCard({
  now = () => Date.now(),
  random = Math.random,
  setTimer = (run, ms) => setTimeout(run, ms),
  clearTimer = (handle) => clearTimeout(handle),
}: {
  now?: () => number;
  random?: () => number;
  setTimer?: (run: () => void, ms: number) => TimerHandle;
  clearTimer?: (handle: TimerHandle) => void;
} = {}) {
  const api = useApi();
  const { status, expire } = useSession();
  const { timeZone, period, setPeriod } = useDashboard();
  const titleId = useId();
  // 261213-canvas-fidelity U2 (BR5.6; Q5): the chart opens on 7D, as the board "Main"; 1D and 30D a click away.
  const [card, setCard] = useState<CardView>({ kind: 'loading' });
  const requestId = useRef(0);
  const controller = useRef<AbortController | null>(null);
  const timer = useRef<TimerHandle | null>(null);
  const deps = useRef({ now, random, setTimer, clearTimer });
  deps.current = { now, random, setTimer, clearTimer };

  const cancelTimer = useCallback(() => {
    if (timer.current !== null) {
      deps.current.clearTimer(timer.current);
      timer.current = null;
    }
  }, []);

  const load = useCallback(
    async (chosen: PnlHistoryPeriod) => {
      requestId.current += 1;
      const id = requestId.current;
      controller.current?.abort();
      const current = new AbortController();
      controller.current = current;
      cancelTimer();
      setCard({ kind: 'loading' });
      const schedule = () => {
        if (id !== requestId.current) {
          return;
        }
        timer.current = deps.current.setTimer(
          () => {
            timer.current = null;
            void load(chosen);
          },
          nextRefreshDelay(deps.current.now(), deps.current.random),
        );
      };
      try {
        const answer = await api.getPaperPnlHistory({ period: chosen }, { signal: current.signal });
        if (id !== requestId.current) {
          return;
        }
        setCard({ kind: 'loaded', view: pnlChartView(answer, timeZone) });
        schedule();
      } catch (failure) {
        if (failure instanceof RequestCancelled || id !== requestId.current) {
          return;
        }
        if (failure instanceof ApiError && failure.status === 401) {
          expire();
          return;
        }
        setCard({ kind: 'error' });
      }
    },
    [api, cancelTimer, expire, timeZone],
  );

  // 261229-cadastro-usuario U5 (F1 item 2): nothing is read while the session is still being checked.
  const checking = status === 'checking';
  useEffect(() => {
    if (!checking) {
      void load(period);
    }
  }, [checking, load, period]);

  useEffect(
    () => () => {
      requestId.current += 1;
      controller.current?.abort();
      cancelTimer();
    },
    [cancelTimer],
  );

  return (
    <CanvasCard
      as="section"
      aria-labelledby={titleId}
      data-testid="dashboard-pnl-chart"
      className={DASHBOARD_CHART_CARD_CLASSES}
    >
      <div className="flex flex-wrap items-center gap-3">
        <h2 id={titleId} className={canvasCardTitleClasses}>
          {text.title}
        </h2>
        <SegmentedControl
          label={text.period}
          options={PERIODS}
          value={period}
          onChange={setPeriod}
          className="ml-auto"
        />
      </div>
      {/* Manual validation of the founder (2026-12-20): no legend over the chart; the dashed bridge marks the hours
          without data and the accessible name says "com horas sem dado". */}
      {card.kind === 'loading' ? (
        <LineChart
          state="loading"
          points={[]}
          label={text.loading}
          zeroLine
          tickFormat="hour"
          emptyText={text.loading}
          size="main"
        />
      ) : card.kind === 'error' ? (
        <LineChart
          state="error"
          points={[]}
          label={text.error}
          zeroLine
          tickFormat="hour"
          emptyText={text.error}
          size="main"
          errorSlot={
            <CardError card="chart" message={text.error} onRetry={() => void load(period)} />
          }
        />
      ) : (
        <LineChart
          state={card.view.state}
          points={card.view.points}
          historySince={card.view.historySince}
          label={card.view.label}
          zeroLine
          tickFormat={card.view.tickFormat}
          tickStep={card.view.tickStep}
          emptyText={card.view.emptyText ?? text.loading}
          timeZone={timeZone}
          size="main"
        />
      )}
    </CanvasCard>
  );
}
