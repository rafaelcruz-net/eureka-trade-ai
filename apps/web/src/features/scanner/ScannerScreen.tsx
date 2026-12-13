'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { ScannerFilters, ScannerPage, ScannerRow, SourceStatus } from '@/lib/api/guest-api';
import { formatClock, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { AppShell } from '@/components/shell/AppShell';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { AssessmentPanel } from '@/features/scanner/AssessmentPanel';
import { DataSourceNotice } from '@/features/scanner/DataSourceNotice';
import {
  fromSearchParams,
  hasActiveFilters,
  toSearchParams,
  type FilterState,
} from '@/features/scanner/filters';
import { ScannerFiltersForm } from '@/features/scanner/ScannerFiltersForm';
import { rowKey, ScannerTable } from '@/features/scanner/ScannerTable';
import { useScannerTrends } from '@/features/scanner/useScannerTrends';
import { CircleAlert, Inbox, SearchX, TriangleAlert } from 'lucide-react';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';

export const PAGE_SIZE = 50;

/** A neutral note with the unknown mark ("?") on the side (BR1.17). */
const noteClasses =
  'm-0 rounded-lg border border-l-4 border-border border-l-unknown bg-card px-4 py-2 text-sm';
const text = messages.scanner;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'invalid' }
  | { kind: 'allFailed'; sources: SourceStatus[] }
  | { kind: 'ready'; page: ScannerPage };

type FieldErrors = Partial<Record<keyof ScannerFilters, string>>;

/**
 * S3 Scanner (US2.2, US2.3, US2.4, US3.1, US3.2). Filters live in the address; loading only in the list area; error,
 * partial data, every source failed, waiting for the first collection, empty with filters and empty without them are
 * distinct states, always with text besides color. Values refresh every 15 s on the same page without moving the
 * focus or the selection; new tokens never jump into the list: they wait for "Atualizar lista" (BR2.6), announced
 * politely with the update time (CT-UX-8). A row opens the assessment panel next to the list (BR5.3).
 */
export function ScannerScreen({
  refreshMs = 15_000,
  timeZone,
}: {
  refreshMs?: number;
  timeZone?: string;
}) {
  const status = useRequireSession('/scanner');
  const api = useApi();
  const router = useRouter();
  const searchParams = useSearchParams();
  const { expire } = useSession();
  const [query, setQuery] = useState<FilterState>(() =>
    fromSearchParams(new URLSearchParams(searchParams?.toString())),
  );
  const [formKey, setFormKey] = useState(0);
  const [cursors, setCursors] = useState<Array<string | null>>([null]);
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [serverErrors, setServerErrors] = useState<FieldErrors>({});
  const [selected, setSelected] = useState<string | null>(null);
  const [panel, setPanel] = useState<ScannerRow | null>(null);
  const [extraPending, setExtraPending] = useState(0);
  const [updatedAt, setUpdatedAt] = useState<Date | null>(null);
  const [knownSources, setKnownSources] = useState<SourceStatus[]>([]);
  const current = cursors[cursors.length - 1] ?? null;
  const pageIndex = cursors.length - 1;
  const loaded = useRef<ScannerPage | null>(null);
  const focusAfterClose = useRef<string | null>(null);

  const fetchPage = useCallback(
    async (cursor: string | null, quiet: boolean) => {
      if (!quiet) {
        setLoad({ kind: 'loading' });
      }
      try {
        const page = await api.listTokens({
          cursor,
          limit: PAGE_SIZE,
          sort: query.sort,
          order: query.order,
          filters: query.filters,
        });
        setKnownSources(page.sources);
        setUpdatedAt(new Date());
        const previous = loaded.current;
        if (quiet && previous && cursor === null) {
          const fresh = new Map(page.items.map((item) => [rowKey(item), item]));
          const kept = previous.items.map((item) => fresh.get(rowKey(item)) ?? item);
          const shown = new Set(kept.map(rowKey));
          setExtraPending(page.items.filter((item) => !shown.has(rowKey(item))).length);
          const merged = {
            ...page,
            items: kept,
            nextCursor: previous.nextCursor,
            total: previous.total,
          };
          loaded.current = merged;
          setLoad({ kind: 'ready', page: merged });
          return;
        }
        loaded.current = page;
        setExtraPending(0);
        setServerErrors({});
        setLoad({ kind: 'ready', page });
      } catch (failure) {
        if (failure instanceof ApiError && failure.status === 401) {
          expire();
          return;
        }
        if (failure instanceof ApiError && failure.code === 'SOURCE_UNAVAILABLE') {
          loaded.current = null;
          setLoad({ kind: 'allFailed', sources: failure.sources });
          return;
        }
        if (failure instanceof ApiError && failure.status === 400 && failure.fields.length > 0) {
          const errors: FieldErrors = {};
          failure.fields.forEach((field) => {
            errors[field.field as keyof ScannerFilters] = text.filters.rejected;
          });
          setServerErrors(errors);
          setLoad({ kind: 'invalid' });
          return;
        }
        if (!quiet || !loaded.current) {
          setLoad({ kind: 'error' });
        }
      }
    },
    [api, expire, query],
  );

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchPage(current, false);
    }
  }, [status, current, fetchPage]);

  useEffect(() => {
    if (status !== 'authenticated') {
      return undefined;
    }
    const timer = setInterval(() => void fetchPage(current, true), refreshMs);
    return () => clearInterval(timer);
  }, [status, current, refreshMs, fetchPage]);

  useEffect(() => {
    if (panel === null && focusAfterClose.current) {
      const mint = focusAfterClose.current;
      focusAfterClose.current = null;
      document.querySelector<HTMLElement>(`[data-testid="scanner-row-select-${mint}"]`)?.focus();
    }
  }, [panel]);

  const apply = (next: FilterState) => {
    setQuery(next);
    setCursors([null]);
    setServerErrors({});
    loaded.current = null;
    const search = toSearchParams(next);
    router.replace(search ? `/scanner?${search}` : '/scanner');
  };

  const clearFilters = () => {
    apply({ filters: {}, sort: query.sort, order: query.order });
    setFormKey((key) => key + 1);
  };

  const refreshList = () => {
    loaded.current = null;
    setExtraPending(0);
    if (cursors.length === 1) {
      void fetchPage(null, false);
    } else {
      setCursors([null]);
    }
  };

  const page = load.kind === 'ready' ? load.page : null;
  const rows = page?.items ?? [];
  const select = (key: string) => {
    setSelected(key);
    setPanel(rows.find((row) => rowKey(row) === key) ?? null);
  };
  const closePanel = useCallback(() => {
    setPanel((open) => {
      focusAfterClose.current = open?.mint ?? null;
      return null;
    });
  }, []);

  // 261211-canvas-charts U2 (BR4.2, BR4.3): the trend of the visible page, read after the list and never blocking it;
  // a new page, filter or order reads it again, the quiet refresh of 15 s does not.
  const trend = useScannerTrends(rows, `${current ?? ''}|${JSON.stringify(query)}`, {
    enabled: status === 'authenticated' && rows.length > 0,
    onUnauthenticated: expire,
  });

  const sources = page?.sources ?? (load.kind === 'allFailed' ? load.sources : knownSources);
  const filtering = hasActiveFilters(query.filters);
  const waiting =
    page !== null &&
    rows.length === 0 &&
    page.sources.length > 0 &&
    !page.sources.some((s) => s.status === 'OK' || s.status === 'DEGRADED') &&
    page.sources.some((s) => s.status === 'PENDING');
  const failedSources = sources.filter((s) => s.status === 'FAILED');
  const partial = rows.filter((row) => row.coverage.informed < row.coverage.total).length;
  const pending = (page?.pendingNewTokens ?? 0) + extraPending;
  const from = pageIndex * PAGE_SIZE + 1;
  const sourceNames = useMemo(() => sources.map((s) => s.source.name).join(', '), [sources]);
  const lastUpdate = (source: SourceStatus) =>
    source.lastUpdatedAt ? formatInstant(source.lastUpdatedAt, timeZone) : text.neverUpdated;

  return (
    // 261206-frontend-redesign U1 (W3; BR1.15 to BR1.18, BR1.23): the same states, texts, roles and test ids with the
    // new look; the list and the assessment panel sit side by side from 1280 px and stack below it.
    <AppShell
      current="scanner"
      titleId="scanner-title"
      className="scanner-layout flex flex-col items-start gap-6 xl:flex-row"
    >
      {/* 261210-restyle-v2 U1 (W3; BR6.1): the title of the canvas (24 px, bold); the same structure and order. */}
      <div className="scanner-main grid w-full min-w-0 flex-1 gap-4">
        <h1 id="scanner-title" className="m-0 text-2xl leading-8 font-bold tracking-tight">
          {text.title}
        </h1>

        {sources.length > 0 && (
          <p className="m-0 text-sm text-muted-foreground" data-testid="scanner-source">
            {text.sources(sourceNames)}
            {sources.some((s) => s.source.simulated) && <strong> — {text.simulated}</strong>}
          </p>
        )}
        <DataSourceNotice dataSource={page?.dataSource} testIdPrefix="scanner" />
        {load.kind !== 'allFailed' && failedSources.length > 0 && (
          <Alert role="status" variant="warning" data-testid="scanner-source-failed">
            <TriangleAlert aria-hidden="true" />
            <AlertDescription className="text-foreground">
              <p className="m-0">⚠ {text.sourcesFailed}</p>
              <ul className="m-0 list-disc pl-5">
                {failedSources.map((source) => (
                  <li key={source.source.sourceId}>
                    {text.sourceLine(
                      source.source.name,
                      text.sourceStatus.FAILED as string,
                      lastUpdate(source),
                    )}
                  </li>
                ))}
              </ul>
            </AlertDescription>
          </Alert>
        )}
        <div
          aria-live="polite"
          className="text-sm text-muted-foreground tabular-nums"
          data-testid="scanner-updated"
        >
          {updatedAt ? text.updatedAt(formatClock(updatedAt, timeZone)) : ''}
          {pending > 0 ? ` · ${text.pendingNew(pending)}` : ''}
        </div>

        <ScannerFiltersForm
          key={formKey}
          state={query}
          sources={knownSources}
          serverErrors={serverErrors}
          onApply={apply}
        />

        {pending > 0 && (
          <p
            className="m-0 flex flex-wrap items-center gap-2 text-sm"
            data-testid="scanner-pending-new"
          >
            {text.pendingNew(pending)} —{' '}
            <Button
              type="button"
              size="sm"
              data-testid="scanner-refresh-list"
              onClick={refreshList}
            >
              {text.refreshList}
            </Button>
          </p>
        )}

        <section
          aria-label={text.regionLabel}
          aria-busy={load.kind === 'loading'}
          className="grid min-w-0 gap-3"
          data-testid="scanner-region"
        >
          {load.kind === 'loading' && (
            <div className="grid gap-2">
              <p role="status" className="m-0 text-sm" data-testid="scanner-loading">
                {text.loading}
              </p>
              <Skeleton className="h-9 w-full" />
              <Skeleton className="h-9 w-full" />
              <Skeleton className="h-9 w-2/3" />
            </div>
          )}
          {(load.kind === 'error' || load.kind === 'invalid') && (
            <Alert role="alert" variant="destructive" data-testid="scanner-error">
              <CircleAlert aria-hidden="true" />
              <AlertTitle>
                <h2 className="m-0 text-base font-semibold">{text.errorTitle}</h2>
              </AlertTitle>
              <AlertDescription className="text-foreground">
                <p className="m-0">
                  {load.kind === 'invalid' ? text.filters.rejected : text.errorBody}
                </p>
                <Button
                  type="button"
                  size="sm"
                  data-testid="scanner-retry-button"
                  onClick={() => void fetchPage(current, false)}
                >
                  {text.retry}
                </Button>
              </AlertDescription>
            </Alert>
          )}
          {load.kind === 'allFailed' && (
            <Alert role="alert" variant="destructive" data-testid="scanner-all-failed">
              <CircleAlert aria-hidden="true" />
              <AlertTitle>
                <h2 className="m-0 text-base font-semibold">{text.allSourcesFailedTitle}</h2>
              </AlertTitle>
              <AlertDescription className="text-foreground">
                <p className="m-0">{text.allSourcesFailedBody}</p>
                <ul className="m-0 list-disc pl-5">
                  {load.sources.map((source) => (
                    <li key={source.source.sourceId}>
                      {text.sourceLine(
                        source.source.name,
                        text.sourceStatus[source.status] ?? source.status,
                        lastUpdate(source),
                      )}
                    </li>
                  ))}
                </ul>
                <Button
                  type="button"
                  size="sm"
                  data-testid="scanner-retry-button"
                  onClick={() => void fetchPage(current, false)}
                >
                  {text.retry}
                </Button>
              </AlertDescription>
            </Alert>
          )}
          {filtering && page && page.excludedByUnknown > 0 && (
            <p className={noteClasses} data-testid="scanner-excluded">
              ? {text.excludedByUnknown(page.excludedByUnknown)}
            </p>
          )}
          {waiting && (
            <p className="m-0 text-sm" data-testid="scanner-waiting">
              {text.waitingFirstCollection}
            </p>
          )}
          {page && !waiting && rows.length === 0 && !filtering && (
            <p className="m-0 flex items-center gap-2 text-sm" data-testid="scanner-empty">
              <Inbox aria-hidden="true" className="size-4 text-muted-foreground" />
              {text.empty}
            </p>
          )}
          {page && !waiting && rows.length === 0 && filtering && (
            <div
              className="grid justify-items-start gap-2 text-sm"
              data-testid="scanner-empty-filtered"
            >
              <p className="m-0 flex items-center gap-2">
                <SearchX aria-hidden="true" className="size-4 text-muted-foreground" />
                {text.emptyFiltered}
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="scanner-clear-filters"
                onClick={clearFilters}
              >
                {text.clearFilters}
              </Button>
            </div>
          )}
          {page && rows.length > 0 && (
            <>
              {partial > 0 && (
                <p className={noteClasses} data-testid="scanner-partial">
                  ? {text.partial(partial)}
                </p>
              )}
              <p
                className="m-0 text-sm text-muted-foreground tabular-nums"
                data-testid="scanner-showing"
              >
                {text.showing(from, from + rows.length - 1, page.total)}
              </p>
              {trend.state === 'error' && (
                <Alert role="status" variant="warning" data-testid="scanner-trend-error">
                  <TriangleAlert aria-hidden="true" />
                  <AlertDescription className="flex flex-wrap items-center gap-2 text-foreground">
                    <p className="m-0">{text.trendErrorTitle}</p>
                    <Button
                      type="button"
                      size="sm"
                      variant="outline"
                      data-testid="scanner-trend-retry"
                      onClick={trend.retry}
                    >
                      {text.trendRetry}
                    </Button>
                  </AlertDescription>
                </Alert>
              )}
              <ScannerTable
                rows={rows}
                selected={selected}
                onSelect={select}
                timeZone={timeZone}
                trend={trend}
              />
            </>
          )}
        </section>

        <nav aria-label="Paginação" className="pagination flex flex-wrap gap-2">
          {pageIndex > 0 && (
            <>
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="scanner-first-page"
                onClick={() => setCursors([null])}
              >
                {text.firstPage}
              </Button>{' '}
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="scanner-previous-page"
                onClick={() => setCursors((stack) => stack.slice(0, -1))}
              >
                {text.previousPage}
              </Button>{' '}
            </>
          )}
          {page?.nextCursor && (
            <Button
              type="button"
              size="sm"
              data-testid="scanner-next-page"
              onClick={() => setCursors((stack) => [...stack, page.nextCursor ?? null])}
            >
              {text.nextPage}
            </Button>
          )}
        </nav>
      </div>
      {panel && (
        <AssessmentPanel
          key={rowKey(panel)}
          chain={panel.chain}
          mint={panel.mint}
          symbol={panel.symbol}
          timeZone={timeZone}
          // 261211-canvas-charts U3 (BR5.2): the current line of the token in the list loaded, refreshed every 15 s;
          // absent when the token left it.
          row={rows.find((row) => rowKey(row) === rowKey(panel))}
          onClose={closePanel}
          onUnauthenticated={expire}
        />
      )}
    </AppShell>
  );
}
