'use client';

import { useState } from 'react';
import { LineChart } from '@/components/charts/LineChart';
import { PeriodToggle } from '@/components/charts/PeriodToggle';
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
 * the top and above the assessment. It opens in 1h; the buttons 1h, 4h and 1D are the group "Intervalo"
 * ({@link PeriodToggle}, `aria-pressed`, 44 by 44 px). The chart is the {@link LineChart} of the U1 in the size of the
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
    size: 'detail' as const,
    timeZone,
  };
  return (
    <section className="grid min-w-0 gap-2" data-testid="token-price-chart" data-window={chosen}>
      <PeriodToggle
        groupLabel={text.group}
        options={PRICE_WINDOWS}
        value={chosen}
        onChange={(value) => setChosen(value as PriceHistoryWindow)}
      />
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
    </section>
  );
}
