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
import { ScannerFiltersForm, SEARCH_FIELD_ID } from '@/features/scanner/ScannerFiltersForm';
import { rowKey, ScannerTable } from '@/features/scanner/ScannerTable';
import { useScannerTrends } from '@/features/scanner/useScannerTrends';
import { CircleAlert, Inbox, SearchX, TriangleAlert } from 'lucide-react';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { Skeleton } from '@/components/ui/skeleton';

/**
 * 261216-web-canvas-fidelity, manual validation of the founder (2026-12-20): the list shows 10 tokens a page, with the
 * pages below the table, so the detail fits below the list as in the board.
 */
export const PAGE_SIZE = 10;

/** Q1 of the NFR design: without a Retry-After, a 429 suspends the quiet refresh for 60 s. */
export const RATE_LIMIT_FALLBACK_S = 60;

const text = messages.scanner;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'invalid' }
  | { kind: 'allFailed'; sources: SourceStatus[] }
  | { kind: 'ready'; page: ScannerPage };

type FieldErrors = Partial<Record<keyof ScannerFilters, string>>;

/**
 * 261213-canvas-fidelity U2 (BR2.4 to BR2.7, BR3.1, BR4.1, BR4.7; NFR8.14): the token search lives only in the state
 * of this screen, never in the address nor in the history: the address keeps the filter and the order, and a `search`
 * that comes with it is ignored and dropped by a `router.replace`. Only the answer of the latest request changes the
 * screen; a 429 suspends the quiet refresh until its Retry-After. The token detail is always present after the table;
 * Esc clears the choice and gives the focus back to the row.
 *
 * S3 Scanner (US2.2, US2.3, US2.4, US3.1, US3.2). Loading only in the list area; error, every source failed, waiting
 * for the first collection, empty with a filter and empty without it are distinct states, always with text besides
 * color. Values refresh every 15 s without moving the focus or the selection; new tokens never jump into the list: they
 * wait for "Atualizar lista" (BR2.6), announced politely with the update time (CT-UX-8).
 *
 * 261216-web-canvas-fidelity U2 (F4; BR2.10 to BR2.13; Q3 and Q6 of the functional design, decision of the founder;
 * board Scanner): the screen of the board - the time of the update beside the h1 (the area of metadata of the top
 * bar); the main column (999 1 600px, 20 px between its blocks) with the single notice of the sources, the filters, the
 * card "Tokens" and the note of the unknown outside the card; the detail beside it (1 1 320px), never fixed while
 * scrolling; 28 px above, 32 px on the sides and 48 px below, without a maximum width. The list shows the first page of
 * the API: "Mais filtros", the direction, the pages, "Exibindo x–y de z", the notices of a failed source, of the tokens
 * left out and of the partial data left the screen.
 *
 * Manual validation of the founder (2026-12-20): the list comes back to pages of 10 tokens, by the cursor of the API
 * ("Exibindo x–y de z", "Página anterior" and "Próxima página" below the table); a new filter, order or search goes
 * back to the first page, and the quiet refresh reads the page on screen. The detail of the token sits below the list,
 * at the whole width, closer to the board.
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
  const [searchTerm, setSearchTerm] = useState('');
  const [searchError, setSearchError] = useState<string | undefined>(undefined);
  const [formKey, setFormKey] = useState(0);
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [serverErrors, setServerErrors] = useState<FieldErrors>({});
  const [selected, setSelected] = useState<string | null>(null);
  const [panel, setPanel] = useState<ScannerRow | null>(null);
  const [extraPending, setExtraPending] = useState(0);
  const [updatedAt, setUpdatedAt] = useState<Date | null>(null);
  const [knownSources, setKnownSources] = useState<SourceStatus[]>([]);
  const [cursors, setCursors] = useState<Array<string | null>>([null]);
  const current = cursors[cursors.length - 1] ?? null;
  const pageIndex = cursors.length - 1;
  const loaded = useRef<ScannerPage | null>(null);
  const focusAfterClose = useRef<string | null>(null);
  const focusSearch = useRef(false);
  const requests = useRef(0);
  const limitedUntil = useRef(0);

  // NFR8.14: a `search` that came with the address (an old link, typed) is ignored and leaves it at once.
  const initialSearchInAddress = useRef(searchParams?.has('search') ?? false);
  useEffect(() => {
    if (initialSearchInAddress.current) {
      initialSearchInAddress.current = false;
      const kept = toSearchParams(query);
      router.replace(kept ? `/scanner?${kept}` : '/scanner');
    }
  }, [query, router]);

  const fetchPage = useCallback(
    async (quiet: boolean) => {
      if (quiet && Date.now() < limitedUntil.current) {
        return;
      }
      const request = ++requests.current;
      if (!quiet) {
        setLoad({ kind: 'loading' });
      }
      try {
        const page = await api.listTokens({
          cursor: current,
          limit: PAGE_SIZE,
          sort: query.sort,
          filters: query.filters,
          ...(searchTerm ? { search: searchTerm } : {}),
        });
        if (request !== requests.current) {
          return;
        }
        setKnownSources(page.sources);
        setUpdatedAt(new Date());
        const previous = loaded.current;
        if (quiet && previous) {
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
        setSearchError(undefined);
        if (page.items.length === 0 && searchTerm) {
          // BR2.6: a search without a result leaves the detail without a choice.
          setSelected(null);
          setPanel(null);
        }
        setLoad({ kind: 'ready', page });
      } catch (failure) {
        if (request !== requests.current) {
          return;
        }
        if (failure instanceof ApiError && failure.status === 429) {
          limitedUntil.current =
            Date.now() + (failure.retryAfterSeconds ?? RATE_LIMIT_FALLBACK_S) * 1000;
        }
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
            if (field.field === 'search') {
              // BR2.7: the format of the catalog under the field, never the text of the server.
              setSearchError(text.filters.invalidSearch);
            } else {
              errors[field.field as keyof ScannerFilters] = text.filters.rejected;
            }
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
    [api, current, expire, query, searchTerm],
  );

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchPage(false);
    }
  }, [status, fetchPage]);

  useEffect(() => {
    if (status !== 'authenticated') {
      return undefined;
    }
    const timer = setInterval(() => void fetchPage(true), refreshMs);
    return () => clearInterval(timer);
  }, [status, refreshMs, fetchPage]);

  useEffect(() => {
    if (focusSearch.current) {
      focusSearch.current = false;
      document.getElementById(SEARCH_FIELD_ID)?.focus();
    }
  }, [formKey]);

  useEffect(() => {
    if (panel === null && focusAfterClose.current) {
      const mint = focusAfterClose.current;
      focusAfterClose.current = null;
      document.querySelector<HTMLElement>(`[data-testid="scanner-row-select-${mint}"]`)?.focus();
    }
  }, [panel]);

  const apply = (next: FilterState, term: string = searchTerm) => {
    setQuery(next);
    setSearchTerm(term);
    setCursors([null]);
    setServerErrors({});
    setSearchError(undefined);
    loaded.current = null;
    // NFR8.14: the address takes only the filter and the order; never the term.
    const address = toSearchParams(next);
    router.replace(address ? `/scanner?${address}` : '/scanner');
  };

  const clearFilters = () => {
    apply({ filters: {}, sort: query.sort });
    setFormKey((key) => key + 1);
  };

  /** BR2.6: "Limpar busca" empties the field, reads the list without search and puts the focus in the field. */
  const clearSearch = () => {
    apply(query, '');
    focusSearch.current = true;
    setFormKey((key) => key + 1);
  };

  const refreshList = () => {
    loaded.current = null;
    setExtraPending(0);
    if (cursors.length === 1) {
      void fetchPage(false);
    } else {
      setCursors([null]);
    }
  };

  /** A change of page reads the new page; the read before it is dropped by the id of the requests. */
  const goTo = (next: Array<string | null>) => {
    loaded.current = null;
    setExtraPending(0);
    setCursors(next);
  };

  const page = load.kind === 'ready' ? load.page : null;
  const rows = page?.items ?? [];
  const select = (key: string) => {
    setSelected(key);
    setPanel(rows.find((row) => rowKey(row) === key) ?? null);
  };
  // BR4.7: Esc clears the choice; the row loses aria-selected and gets the focus back.
  const closePanel = useCallback(() => {
    setSelected(null);
    setPanel((open) => {
      focusAfterClose.current = open?.mint ?? null;
      return null;
    });
  }, []);

  // 261211-canvas-charts U2 (BR4.2, BR4.3): the trend of the visible rows, read after the list and never blocking it;
  // a new filter or order reads it again, the quiet refresh of 15 s does not.
  const trend = useScannerTrends(rows, `${JSON.stringify(query)}|${searchTerm}|${current ?? ''}`, {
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
  const pending = (page?.pendingNewTokens ?? 0) + extraPending;
  const sourceNames = useMemo(() => sources.map((s) => s.source.name).join(', '), [sources]);
  const lastUpdate = (source: SourceStatus) =>
    source.lastUpdatedAt ? formatInstant(source.lastUpdatedAt, timeZone) : text.neverUpdated;
  const testData =
    page?.dataSource?.kind === 'SIMULATED' || sources.some((s) => s.source.simulated);

  return (
    // 261213-canvas-fidelity U1 (BR2.1, BR2.7): the h1 "Scanner" is drawn by the frame; the content has no h1.
    <AppShell
      current="scanner"
      titleId="scanner-title"
      title={text.title}
      // 261216-web-canvas-fidelity U1 (BR1.11; board Scanner, decision of the founder): no badge, and the top bar has
      // only "Tema escuro" and the wallet.
      badge="none"
      actions="compact"
      // 261216-web-canvas-fidelity U2 (BR2.13): the time of the update beside the h1, a polite live region.
      meta={
        <>
          {updatedAt ? text.updatedAt(formatClock(updatedAt, timeZone)) : ''}
          {pending > 0 ? ` · ${text.pendingNew(pending)}` : ''}
        </>
      }
      metaTestId="scanner-updated"
      className="scanner-layout mx-0 grid max-w-none grid-cols-1 gap-5 pt-7 pb-12 md:pt-7 md:pb-12"
    >
      <div className="scanner-main flex min-w-0 flex-col gap-5">
        {sources.length > 0 && !testData && (
          // BR2.12: the single notice of the sources of the board, its first sentence in bold. Manual validation of the
          // founder (2026-12-20): no notice for a simulated source; each row still names its source and its time.
          <CanvasNotice
            variant="warning"
            icon={TriangleAlert}
            role="status"
            data-testid="scanner-source"
          >
            <strong className="font-semibold">{text.sourcesLead(sourceNames)}</strong>
          </CanvasNotice>
        )}
        {/* 261113-trading-real-bot U2 (BR1.8): the attribution the real provider requires stays, with its link; the
            simulated source is already told by the notice above. */}
        {page?.dataSource?.kind !== 'SIMULATED' && (
          <DataSourceNotice dataSource={page?.dataSource} testIdPrefix="scanner" />
        )}

        <ScannerFiltersForm
          key={formKey}
          state={query}
          search={searchTerm}
          serverErrors={serverErrors}
          searchError={searchError}
          onApply={apply}
        />

        {pending > 0 && (
          <p
            className="m-0 flex flex-wrap items-center gap-2 text-sm"
            data-testid="scanner-pending-new"
          >
            {text.pendingNew(pending)} —{' '}
            <CanvasButton
              type="button"
              size="sm"
              data-testid="scanner-refresh-list"
              onClick={refreshList}
            >
              {text.refreshList}
            </CanvasButton>
          </p>
        )}

        <CanvasCard
          as="section"
          aria-labelledby="scanner-tokens-heading"
          aria-busy={load.kind === 'loading'}
          className="gap-3 px-2 pt-2 pb-1 md:px-2 md:pt-2 md:pb-1"
          data-testid="scanner-region"
        >
          <h2 id="scanner-tokens-heading" className={`${canvasCardTitleClasses} mx-4 mt-3 mb-1`}>
            {text.tokensHeading}
          </h2>
          {load.kind === 'loading' && (
            <div className="grid gap-2 px-4 pb-3">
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
                <CanvasButton
                  type="button"
                  size="sm"
                  data-testid="scanner-retry-button"
                  onClick={() => void fetchPage(false)}
                >
                  {text.retry}
                </CanvasButton>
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
                <CanvasButton
                  type="button"
                  size="sm"
                  data-testid="scanner-retry-button"
                  onClick={() => void fetchPage(false)}
                >
                  {text.retry}
                </CanvasButton>
              </AlertDescription>
            </Alert>
          )}
          {waiting && (
            <p className="m-0 px-4 pb-3 text-sm" data-testid="scanner-waiting">
              {text.waitingFirstCollection}
            </p>
          )}
          {page && !waiting && rows.length === 0 && searchTerm && (
            // BR2.6: the same text for the start of a symbol and for a mint; the term is shown as text.
            <div
              className="grid justify-items-start gap-2 px-4 pb-3 text-sm"
              data-testid="scanner-search-empty"
            >
              <p className="m-0 flex items-center gap-2">
                <SearchX aria-hidden="true" className="size-4 text-muted-foreground" />
                {text.searchEmpty(searchTerm)}
              </p>
              <CanvasButton
                type="button"
                variant="secondary"
                size="sm"
                data-testid="scanner-search-clear"
                onClick={clearSearch}
              >
                {text.clearSearch}
              </CanvasButton>
            </div>
          )}
          {page && !waiting && rows.length === 0 && !filtering && !searchTerm && (
            <p
              className="m-0 flex items-center gap-2 px-4 pb-3 text-sm"
              data-testid="scanner-empty"
            >
              <Inbox aria-hidden="true" className="size-4 text-muted-foreground" />
              {text.empty}
            </p>
          )}
          {page && !waiting && rows.length === 0 && filtering && !searchTerm && (
            <div
              className="grid justify-items-start gap-2 px-4 pb-3 text-sm"
              data-testid="scanner-empty-filtered"
            >
              <p className="m-0 flex items-center gap-2">
                <SearchX aria-hidden="true" className="size-4 text-muted-foreground" />
                {text.emptyFiltered}
              </p>
              <CanvasButton
                type="button"
                variant="secondary"
                size="sm"
                data-testid="scanner-clear-filters"
                onClick={clearFilters}
              >
                {text.clearFilters}
              </CanvasButton>
            </div>
          )}
          {page && rows.length > 0 && (
            <>
              {trend.state === 'error' && (
                <CanvasNotice
                  variant="warning"
                  icon={TriangleAlert}
                  role="status"
                  className="mx-2"
                  data-testid="scanner-trend-error"
                >
                  <span className="inline-flex flex-wrap items-center gap-3">
                    <span>{text.trendErrorTitle}</span>
                    <CanvasButton
                      type="button"
                      size="sm"
                      variant="secondary"
                      data-testid="scanner-trend-retry"
                      onClick={trend.retry}
                    >
                      {text.trendRetry}
                    </CanvasButton>
                  </span>
                </CanvasNotice>
              )}
              <ScannerTable
                rows={rows}
                selected={selected}
                onSelect={select}
                timeZone={timeZone}
                trend={trend}
              />
              {page && (pageIndex > 0 || page.nextCursor) ? (
                <nav
                  aria-label={text.pagination}
                  className="flex flex-wrap items-center gap-3 border-t border-divider px-4 pt-3 pb-3 text-sm text-muted-foreground"
                  data-testid="scanner-pagination"
                >
                  <span data-testid="scanner-showing">
                    {text.showing(
                      pageIndex * PAGE_SIZE + 1,
                      pageIndex * PAGE_SIZE + rows.length,
                      page.total,
                    )}
                  </span>
                  <span className="ml-auto flex flex-wrap gap-2">
                    {pageIndex > 0 ? (
                      <CanvasButton
                        type="button"
                        variant="secondary"
                        size="sm"
                        data-testid="scanner-previous-page"
                        onClick={() => goTo(cursors.slice(0, -1))}
                      >
                        {text.previousPage}
                      </CanvasButton>
                    ) : null}
                    {page.nextCursor ? (
                      <CanvasButton
                        type="button"
                        variant="secondary"
                        size="sm"
                        data-testid="scanner-next-page"
                        onClick={() => goTo([...cursors, page.nextCursor ?? null])}
                      >
                        {text.nextPage}
                      </CanvasButton>
                    ) : null}
                  </span>
                </nav>
              ) : null}
            </>
          )}
        </CanvasCard>
        {page && rows.length > 0 && (
          <p className="m-0 text-support text-muted-foreground" data-testid="scanner-unknown-note">
            {text.unknownNote}
          </p>
        )}
      </div>
      {/* 261213-canvas-fidelity U2 (BR4.1): the detail is always present, right after the table in the DOM; below the
          list at the whole width since the manual validation of the founder (2026-12-20). */}
      <AssessmentPanel
        token={panel ? { chain: panel.chain, mint: panel.mint, symbol: panel.symbol } : null}
        timeZone={timeZone}
        // 261211-canvas-charts U3 (BR5.2): the current line of the token in the list loaded, refreshed every 15 s;
        // absent when the token left it.
        row={panel ? rows.find((row) => rowKey(row) === rowKey(panel)) : undefined}
        onClose={closePanel}
        onUnauthenticated={expire}
      />
    </AppShell>
  );
}
