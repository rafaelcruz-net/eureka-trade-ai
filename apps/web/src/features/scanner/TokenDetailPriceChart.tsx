'use client';

import { useState } from 'react';
import { LineChart } from '@/components/charts/LineChart';
import { SegmentedControl } from '@/components/ui/canvas/segmented-control';
import type { PriceHistoryWindow } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  notFoundView,
  PRICE_NARROW_TICKS,
  PRICE_TICK_STEP,
  PRICE_WINDOWS,
  priceChartView,
} from '@/features/scanner/price-chart-view';
import { useTokenPriceHistory } from '@/features/scanner/useTokenPriceHistory';

const text = messages.scanner.priceChart;

/**
 * 261211-canvas-charts U3 (C4, C7; BR5.1 to BR5.8; NFR1.12, NFR9, NFR11.1): the price chart of the token detail, below
 * the top. It opens in 1h; the buttons 1h, 4h and 1D are the group "Intervalo" (the SegmentedControl of the canvas
 * since 261216-web-canvas-fidelity U2, below the chart, `aria-pressed`). The chart is the {@link LineChart} in the size of the
 * detail, with one of the six states of BR5.3; the failure stays inside the chart (the error badge, the sentence and
 * "Tentar de novo", which repeats only the chart) and never takes the panel down. No text of its own, no `style`, no
 * focusable element inside the SVG. A new token mounts a new chart (key in the panel), so it starts again in 1h.
 */
export function TokenDetailPriceChart({
  chain,
  mint,
  symbol,
  timeZone,
  onUnauthenticated,
}: {
  chain: string;
  mint: string;
  symbol: string;
  timeZone?: string;
  onUnauthenticated: () => void;
}) {
  const [chosen, setChosen] = useState<PriceHistoryWindow>('1h');
  const { load, retry } = useTokenPriceHistory(chain, mint, chosen, { onUnauthenticated });
  const view =
    load.kind === 'ready'
      ? priceChartView(load.answer, symbol, timeZone)
      : load.kind === 'notFound'
        ? notFoundView(chosen, symbol)
        : null;
  const common = {
    zeroLine: false,
    tickFormat: 'hour' as const,
    tickStep: PRICE_TICK_STEP[chosen],
    narrowTicks: PRICE_NARROW_TICKS,
    // 261216-web-canvas-fidelity U2 (board Scanner): the chart of the detail is 150 px tall.
    size: 'token' as const,
    timeZone,
  };
  // 261216-web-canvas-fidelity U2 (BR2.11; board Scanner): the group "Intervalo" below the chart, in the segmented
  // control of the canvas; the board's "5m" has no window in the API and stays out.
  const intervals = (
    <SegmentedControl
      label={text.group}
      options={PRICE_WINDOWS.map((value) => ({ value, label: value }))}
      value={chosen}
      onChange={(value) => setChosen(value as PriceHistoryWindow)}
      className="self-start"
    />
  );
  return (
    <section className="grid min-w-0 gap-4" data-testid="token-price-chart" data-window={chosen}>
      {view?.gapLegend ? (
        <p
          className="m-0 flex items-center gap-2 text-xs text-muted-foreground"
          data-testid="token-price-chart-gap-legend"
        >
          <Badge variant="neutral">{messages.scanner.unknown}</Badge>
          <span>{view.gapLegend}</span>
        </p>
      ) : null}
      {view?.state === 'partial' ? (
        <p className="m-0 flex items-center gap-2 text-xs text-muted-foreground">
          <Badge variant="neutral">{messages.scanner.unknown}</Badge>
        </p>
      ) : null}
      {load.kind === 'loading' ? (
        <LineChart
          {...common}
          state="loading"
          points={[]}
          label={text.loading}
          emptyText={text.loading}
        />
      ) : load.kind === 'error' ? (
        <LineChart
          {...common}
          state="error"
          points={[]}
          label={text.error}
          emptyText={text.error}
          errorSlot={
            <div
              role="alert"
              className="grid h-36 content-center justify-items-start gap-2 rounded-md border border-border px-4"
              data-testid="token-price-chart-error"
            >
              <p className="m-0 flex flex-wrap items-center gap-2 text-sm">
                <Badge variant="error">{text.error}</Badge>
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="token-price-chart-retry"
                onClick={retry}
              >
                {text.retry}
              </Button>
            </div>
          }
        />
      ) : view ? (
        <LineChart
          {...common}
          state={view.state}
          points={view.points}
          historySince={view.historySince}
          label={view.label}
          emptyText={view.emptyText}
        />
      ) : null}
      {intervals}
    </section>
  );
}
