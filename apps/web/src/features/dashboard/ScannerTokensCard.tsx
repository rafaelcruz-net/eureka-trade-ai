'use client';

import { useCallback, useEffect, useState } from 'react';
import type { ScannerRow } from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { CardError } from '@/features/dashboard/CardError';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { DASHBOARD_CARD_CLASSES } from '@/features/dashboard/layout';
import { dashboardMessages } from '@/features/dashboard/messages';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { formatDecimal } from '@/lib/format/format';
import { Badge } from '@/components/ui/badge';
import { CardSection } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { TableScroll } from '@/components/TableScroll';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';

const text = dashboardMessages.scanner;

type CardView = { kind: 'loading' } | { kind: 'ready'; items: ScannerRow[] } | { kind: 'error' };

/** The neutral badge of a missing value, with the status UNKNOWN; never zero. */
function Unknown({ testId }: { testId?: string }) {
  return (
    <span className="inline-flex" data-testid={testId} data-status="UNKNOWN">
      <Badge variant="neutral">
        <span aria-hidden="true">?</span> {text.unknown}
      </Badge>
    </span>
  );
}

/**
 * 261213-canvas-fidelity U2 (BR5.3, BR5.8; board "Main"): the card "Do scanner" - the first 4 tokens of the list in its
 * default order, each with symbol, source, price and 24 h change, all from the same answer (`ScannerRow.price` and
 * `ScannerRow.change24h`; the route of the trend is never read). One unconditional read when the dashboard opens, shared
 * with the fallback of the sources, never repeated by a clock; a missing field shows "desconhecido" in its own cell and
 * the rest of the card goes on; a failure (a 429 included) shows the CardError with "Tentar de novo", which repeats
 * only this read, and the rest of the dashboard goes on. The lines are text, without links.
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
    <CardSection
      aria-labelledby="dashboard-scanner-title"
      aria-busy={view.kind === 'loading'}
      className={DASHBOARD_CARD_CLASSES}
      data-testid="dashboard-scanner-card"
    >
      <h2 id="dashboard-scanner-title" className="m-0 text-lg leading-7 font-bold">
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
        <TableScroll label={text.title} testId="dashboard-scanner-scroll">
          <Table className="text-sm" data-testid="dashboard-scanner-table">
            <TableHeader>
              <TableRow>
                <TableHead scope="col">{text.columns.token}</TableHead>
                <TableHead scope="col">{text.columns.source}</TableHead>
                <TableHead scope="col" className="text-right">
                  {text.columns.price}
                </TableHead>
                <TableHead scope="col" className="text-right">
                  {text.columns.change}
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {view.items.map((row) => (
                <TableRow
                  key={`${row.chain}:${row.mint}`}
                  data-testid={`dashboard-scanner-row-${row.mint}`}
                >
                  <th scope="row" className="px-3 py-2 text-left align-middle font-semibold">
                    {row.symbol}
                  </th>
                  <TableCell data-testid={`dashboard-scanner-source-${row.mint}`}>
                    {row.price.status === 'KNOWN' ? row.price.source.name : <Unknown />}
                  </TableCell>
                  <TableCell className="text-right tabular-nums">
                    {row.price.status === 'KNOWN' ? (
                      <span data-testid={`dashboard-scanner-price-${row.mint}`} data-status="KNOWN">
                        {formatDecimal(row.price.value)}
                      </span>
                    ) : (
                      <Unknown testId={`dashboard-scanner-price-${row.mint}`} />
                    )}
                  </TableCell>
                  <TableCell className="text-right">
                    <Change24hCell
                      change={row.change24h}
                      testId={`dashboard-scanner-change-${row.mint}`}
                    />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableScroll>
      )}
    </CardSection>
  );
}
