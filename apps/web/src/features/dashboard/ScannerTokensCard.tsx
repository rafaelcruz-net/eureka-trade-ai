'use client';

import { useCallback, useEffect, useState } from 'react';
import type { ScannerRow } from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { CardError } from '@/features/dashboard/CardError';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { DASHBOARD_SCANNER_CARD_CLASSES } from '@/features/dashboard/layout';
import { dashboardMessages } from '@/features/dashboard/messages';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { formatUsdPrice } from '@/features/scanner/market-format';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { TokenAvatar } from '@/components/ui/canvas/token-avatar';
import { Skeleton } from '@/components/ui/skeleton';

const text = dashboardMessages.scanner;

type CardView = { kind: 'loading' } | { kind: 'ready'; items: ScannerRow[] } | { kind: 'error' };

/** The source of the line: the one of its price, else "desconhecido". */
function sourceOf(row: ScannerRow): string {
  return row.price.status === 'KNOWN' ? row.price.source.name : text.unknown;
}

/**
 * 261213-canvas-fidelity U2 (BR5.3, BR5.8): the card "Do scanner" - the first 4 tokens of the list in its default order,
 * each with symbol, source, price and 24 h change, all from the same answer (`ScannerRow.price` and
 * `ScannerRow.change24h`; the route of the trend is never read). One unconditional read when the dashboard opens, shared
 * with the fallback of the sources, never repeated by a clock; a missing field shows "desconhecido" (the change "sem
 * dado") in its own place and the rest of the card goes on; a failure (a 429 included) shows the CardError with
 * "Tentar de novo", which repeats only this read, and the rest of the dashboard goes on. The lines are text, without
 * links.
 *
 * 261216-web-canvas-fidelity U2 (BR2.12; board Main): the list of the board, without a header - each line at least 52 px
 * with a line below: the avatar (32 px), the symbol in 600 over the source (12 px), and on the right the price in mono 13
 * ("US$ 0,004812") over the change in 12 px 600 ("▲ 12,4%"). The test ids of today stay.
 */
export function ScannerTokensCard() {
  const { loader } = useDashboard();
  const { status } = useSession();
  const [view, setView] = useState<CardView>({ kind: 'loading' });

  const read = useCallback(async () => {
    setView({ kind: 'loading' });
    const outcome = await loader.loadScannerCard();
    if (outcome.kind === 'page') {
      setView({ kind: 'ready', items: outcome.page.items.slice(0, 4) });
    } else if (outcome.kind === 'failed') {
      setView({ kind: 'error' });
    }
  }, [loader]);

  useEffect(() => {
    if (status === 'authenticated') {
      void read();
    }
  }, [status, read]);

  return (
    <CanvasCard
      as="section"
      aria-labelledby="dashboard-scanner-title"
      aria-busy={view.kind === 'loading'}
      className={`${DASHBOARD_SCANNER_CARD_CLASSES} gap-2`}
      data-testid="dashboard-scanner-card"
    >
      <h2 id="dashboard-scanner-title" className={`${canvasCardTitleClasses} mb-2`}>
        {text.title}
      </h2>
      {view.kind === 'loading' && (
        <div className="grid gap-2">
          <p role="status" className="m-0 text-sm" data-testid="dashboard-scanner-loading">
            {text.loading}
          </p>
          <Skeleton className="h-8 w-full" />
          <Skeleton className="h-8 w-2/3" />
        </div>
      )}
      {view.kind === 'error' && (
        <CardError card="scanner" message={text.error} onRetry={() => void read()} />
      )}
      {view.kind === 'ready' && view.items.length === 0 && (
        <p className="m-0 text-sm" data-testid="dashboard-scanner-empty">
          {text.empty}
        </p>
      )}
      {view.kind === 'ready' && view.items.length > 0 && (
        <ul className="m-0 list-none p-0" data-testid="dashboard-scanner-list">
          {view.items.map((row) => (
            <li
              key={`${row.chain}:${row.mint}`}
              className="flex min-h-13 items-center gap-3 border-b border-divider"
              data-testid={`dashboard-scanner-row-${row.mint}`}
            >
              <TokenAvatar symbol={row.symbol} size="sm" />
              <span className="flex min-w-0 flex-col">
                <span className="font-semibold">{row.symbol}</span>
                <span
                  className="text-xs text-muted-foreground"
                  data-testid={`dashboard-scanner-source-${row.mint}`}
                >
                  {sourceOf(row)}
                </span>
              </span>
              <span className="ml-auto flex flex-col items-end">
                {row.price.status === 'KNOWN' ? (
                  <span
                    className="font-mono text-support tabular-nums"
                    data-testid={`dashboard-scanner-price-${row.mint}`}
                    data-status="KNOWN"
                  >
                    {formatUsdPrice(row.price.value)}
                  </span>
                ) : (
                  <span
                    className="text-support text-muted-foreground"
                    data-testid={`dashboard-scanner-price-${row.mint}`}
                    data-status="UNKNOWN"
                  >
                    {text.unknown}
                  </span>
                )}
                <span className="text-xs font-semibold">
                  <Change24hCell
                    change={row.change24h}
                    testId={`dashboard-scanner-change-${row.mint}`}
                    unknownText={text.noData}
                  />
                </span>
              </span>
            </li>
          ))}
        </ul>
      )}
    </CanvasCard>
  );
}
