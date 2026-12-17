import { ApiError } from '@/lib/api/client';
import type { BotSummary, GuestApi, ScannerPage } from '@/lib/api/guest-api';
import { singleFlight } from '@/features/dashboard/concurrency';
import {
  ALL_STATES,
  type BotLists,
  type BotState,
  type DashboardAction,
} from '@/features/dashboard/dashboard-reducer';

/**
 * The calls of the dashboard, outside React so their order and concurrency are tested alone (performance-design.md,
 * NFR3.1, NFR3.3, NFR3.4; BR1.5, BR8.1). Every call uses the typed REST client of the app (same renewal on 401 and the
 * same ProblemDetail handling) and only ids that came back from the API itself: no tenant or person id ever leaves the
 * dashboard (BR8.1, NFR5.1).
 *
 * - Bots: the full load by state (`GET /bots?state=…&limit=100` for each of the six states, in parallel, following
 *   `nextCursor` to `null`), one at a time with at most one more after it (BR1.5). 261216-web-canvas-fidelity U2
 *   (BR2.1 to BR2.4; NFR4.3): each bot of the list brings its `lastOrder`; the read of the last order bot by bot
 *   (`GET /bots/{botId}/trades?limit=1`) and the reconciliation left the dashboard.
 * - Sources: the fallback `GET /scanner/tokens?limit=1` when no `data.status` arrives in 5 s (F1 step 3).
 */
export const PAGE_LIMIT = 100;
/** 261213-canvas-fidelity U2 (BR5.3, BR5.8): the card "Do scanner" shows the first 4 tokens of the list. */
export const SCANNER_CARD_LIMIT = 4;

/** The answer of the read of the card "Do scanner" (BR5.8). */
export type ScannerCardOutcome =
  | { kind: 'page'; page: ScannerPage }
  | { kind: 'failed'; failure: unknown }
  | { kind: 'unauthenticated' };

export interface LoaderOptions {
  api: GuestApi;
  dispatch: (action: DashboardAction) => void;
  now: () => Date;
  /** An authenticated call answered 401 even after the renewal: the session-expired flow of U3. */
  onUnauthenticated: () => void;
}

export type DashboardLoader = ReturnType<typeof createDashboardLoader>;

export function createDashboardLoader(options: LoaderOptions) {
  const { api, dispatch, now } = options;
  let showBotsLoading = true;
  /** BR5.8: the read of the card "Do scanner" in flight, or its answer; null while none started. */
  let scannerCard:
    | { done: false; read: Promise<ScannerCardOutcome> }
    | { done: true; outcome: ScannerCardOutcome }
    | null = null;

  function isUnauthenticated(failure: unknown): boolean {
    if (failure instanceof ApiError && failure.status === 401) {
      options.onUnauthenticated();
      return true;
    }
    return false;
  }

  async function listState(state: BotState): Promise<{ items: BotSummary[]; activeLimit: number }> {
    const items: BotSummary[] = [];
    let cursor: string | null = null;
    let activeLimit = 3;
    do {
      const page = await api.listBots({ state, cursor, limit: PAGE_LIMIT });
      items.push(...page.items);
      activeLimit = page.activeLimit;
      cursor = page.nextCursor;
    } while (cursor);
    return { items, activeLimit };
  }

  async function loadBots(): Promise<void> {
    if (showBotsLoading) {
      dispatch({ type: 'BOTS_LOADING' });
      showBotsLoading = false;
    }
    let lists: BotLists;
    let activeLimit = 3;
    try {
      const results = await Promise.all(ALL_STATES.map((state) => listState(state)));
      lists = {} as BotLists;
      ALL_STATES.forEach((state, index) => {
        const result = results[index] as { items: BotSummary[]; activeLimit: number };
        lists[state] = result.items;
        activeLimit = result.activeLimit;
      });
    } catch (failure) {
      if (!isUnauthenticated(failure)) {
        dispatch({ type: 'BOTS_FAILED' });
      }
      return;
    }
    dispatch({ type: 'BOTS_LOADED', lists, activeLimit, at: now().toISOString() });
  }

  const bots = singleFlight(loadBots);

  return {
    /**
     * The full load of the bots card; `showLoading` only for the opening and "Tentar de novo" of the card. A
     * `trade.recorded` reads the list again too: its `lastOrder` is the last order of each bot (BR2.4).
     */
    reloadBots(showLoading = false) {
      showBotsLoading = showBotsLoading || showLoading;
      return bots.trigger();
    },
    /**
     * 261213-canvas-fidelity U2 (BR5.3, BR5.8): the unconditional read of the card "Do scanner" - the first 4 tokens of
     * the list, without filter nor search, in the default order. A read already in flight is shared (single flight);
     * "Tentar de novo" of the card reads again. Never repeated by a clock nor by the live channel.
     */
    loadScannerCard(): Promise<ScannerCardOutcome> {
      if (scannerCard && !scannerCard.done) {
        return scannerCard.read;
      }
      const read = api
        .listTokens({ cursor: null, limit: SCANNER_CARD_LIMIT })
        .then(
          (page): ScannerCardOutcome => ({ kind: 'page', page }),
          (failure: unknown): ScannerCardOutcome =>
            isUnauthenticated(failure) ? { kind: 'unauthenticated' } : { kind: 'failed', failure },
        )
        .then((outcome) => {
          scannerCard = { done: true, outcome };
          return outcome;
        });
      scannerCard = { done: false, read };
      return read;
    },
    /**
     * F1 step 3: no `data.status` within 5 s, so the sources come from the scanner list.
     *
     * 261213-canvas-fidelity U2 (BR5.8; R-05 of the NFR design): the answer of the card "Do scanner" is reused when it
     * already arrived (200, or 503 SOURCE_UNAVAILABLE); a card read still in flight is not awaited - the sources read
     * one row at once, as before, and the late answer of the card never sends the sources. After a 429 of the card no
     * second read goes to the same bucket. Without a read of the card (the loader alone), one row is read as before.
     */
    async loadSources() {
      if (scannerCard?.done) {
        const outcome = scannerCard.outcome;
        if (outcome.kind === 'page') {
          dispatch({
            type: 'SOURCES_LOADED',
            items: outcome.page.sources,
            at: now().toISOString(),
          });
          return;
        }
        if (outcome.kind === 'unauthenticated') {
          return;
        }
        if (outcome.failure instanceof ApiError && outcome.failure.code === 'SOURCE_UNAVAILABLE') {
          dispatch({
            type: 'SOURCES_LOADED',
            items: outcome.failure.sources,
            at: now().toISOString(),
          });
          return;
        }
        if (outcome.failure instanceof ApiError && outcome.failure.status === 429) {
          dispatch({ type: 'SOURCES_FAILED' });
          return;
        }
      }
      try {
        const page = await api.listTokens({ cursor: null, limit: 1 });
        dispatch({ type: 'SOURCES_LOADED', items: page.sources, at: now().toISOString() });
      } catch (failure) {
        if (failure instanceof ApiError && failure.code === 'SOURCE_UNAVAILABLE') {
          dispatch({ type: 'SOURCES_LOADED', items: failure.sources, at: now().toISOString() });
        } else if (!isUnauthenticated(failure)) {
          dispatch({ type: 'SOURCES_FAILED' });
        }
      }
    },
  };
}
