'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { clockSkewMs, remainingMs } from '@/lib/time/countdown';
import { toOrder, toRealError, toSigningSession } from '@/features/real/api';
import type { Proposal } from '@/features/real/hooks/useSigningSession';

/** PD-3: the next look starts this long after the previous one ENDED. */
export const SALE_POLL_MS = 2_000;
/** PD-3: and this long after one that failed. */
export const SALE_RETRY_MS = 1_000;
/** PD-3: how long one reading of the search waits. */
export const SALE_TIMEOUT_MS = 2_000;
/** F7 item 3: enough waiting orders for a purchase never to hide a sale. */
const SALE_PAGE = 50;

const ONE_TRY = { timeoutMs: SALE_TIMEOUT_MS, retry: false } as const;

export type SaleSearch = 'idle' | 'searching' | 'ready' | 'failed';

/**
 * 261229-cadastro-usuario U5 (F7 item 3, F7 item 4; SD-5, PD-3; NFR5.4, NFR7.4): looks for a SALE waiting for the
 * signature while the live channel is closed.
 *
 * - One reading at a time, with the tab in sight: the next look starts 2 s after the previous one ended, 1 s after a
 *   failure. A hidden tab stops it; showing the tab looks at once.
 * - The OLDEST sale; a purchase is ignored and expires by itself.
 * - The browser never judges the deadline by its own clock: the API takes the expired sale out of the list, and the
 *   time left comes from the clock of the server in the detail of the sale, which is asked for only when the sale
 *   changes. A detail that says the sale ended moves to the next one in the same look.
 * - A sale the person already signed or refused is never offered again. While its dialog is open (`paused`) nothing is
 *   read, so an open sale is never swapped.
 * - A failure keeps what is on the screen. `scope` works as in the wallet: an answer of another account is dropped.
 */
export function useSaleSearch(
  api: GuestApi,
  options: {
    scope: string | null;
    /** The person signs each order, or the mode could not be read. */
    active: boolean;
    paused: boolean;
    onUnauthenticated: () => void;
  },
): {
  sale: Proposal | null;
  search: SaleSearch;
  end(realOrderId: string): void;
  drop(): void;
  retry(): void;
} {
  const { scope, active, paused, onUnauthenticated } = options;
  const [sale, setSale] = useState<Proposal | null>(null);
  const [search, setSearch] = useState<SaleSearch>('idle');
  const [asked, setAsked] = useState(0);
  const shown = useRef<Proposal | null>(null);
  const ended = useRef(new Set<string>());

  const show = useCallback((next: Proposal | null) => {
    shown.current = next;
    setSale(next);
  }, []);

  useEffect(() => {
    ended.current = new Set();
    show(null);
    setSearch('idle');
  }, [scope, show]);

  useEffect(() => {
    if (!active || paused || scope === null) {
      return undefined;
    }
    let stopped = false;
    let running = false;
    let timer: ReturnType<typeof setTimeout> | null = null;

    /** One look; answers whether it worked. */
    const look = async (): Promise<boolean> => {
      const page = await api.listRealOrders({ state: 'QUOTED', limit: SALE_PAGE }, ONE_TRY);
      const sales = page.items
        .map(toOrder)
        .filter((order) => order.side === 'SELL' && order.state === 'QUOTED')
        .filter((order) => !ended.current.has(order.id))
        .sort((a, b) => a.createdAt.localeCompare(b.createdAt) || a.id.localeCompare(b.id));
      if (stopped) {
        return true;
      }
      if (shown.current && !sales.some((order) => order.id === shown.current?.realOrderId)) {
        show(null);
      }
      for (const order of sales) {
        if (order.id === shown.current?.realOrderId) {
          return true;
        }
        const found = await detail(order.id);
        if (stopped) {
          return true;
        }
        if (found !== null) {
          show(found);
          return true;
        }
        ended.current.add(order.id);
      }
      return true;
    };

    /** The sale with its deadline, or null when the API says it no longer waits. */
    const detail = async (realOrderId: string): Promise<Proposal | null> => {
      try {
        const session = toSigningSession(await api.getRealSigningSession(realOrderId, ONE_TRY));
        const receivedAtMs = Date.now();
        const skew = clockSkewMs(session.serverTime, receivedAtMs);
        const over = remainingMs(session.deadline, receivedAtMs, skew) === 0;
        return session.display.side !== 'SELL' || over
          ? null
          : { realOrderId, deadline: session.deadline, session, receivedAtMs };
      } catch (failure) {
        const { status } = toRealError(failure);
        if (status === 404 || status === 409) {
          return null;
        }
        throw failure;
      }
    };

    const round = async () => {
      timer = null;
      if (running || document.visibilityState === 'hidden') {
        return;
      }
      running = true;
      let worked = true;
      try {
        await look();
      } catch (failure) {
        worked = false;
        if (!stopped && toRealError(failure).status === 401) {
          onUnauthenticated();
        }
      }
      running = false;
      if (stopped) {
        return;
      }
      setSearch(worked ? 'ready' : 'failed');
      timer = setTimeout(() => void round(), worked ? SALE_POLL_MS : SALE_RETRY_MS);
    };

    const onVisibility = () => {
      if (timer !== null) {
        clearTimeout(timer);
        timer = null;
      }
      void round();
    };

    setSearch((current) => (current === 'idle' ? 'searching' : current));
    document.addEventListener('visibilitychange', onVisibility);
    void round();
    return () => {
      stopped = true;
      document.removeEventListener('visibilitychange', onVisibility);
      if (timer !== null) {
        clearTimeout(timer);
      }
    };
  }, [api, scope, active, paused, asked, show, onUnauthenticated]);

  const end = useCallback(
    (realOrderId: string) => {
      ended.current.add(realOrderId);
      show(null);
    },
    [show],
  );
  const drop = useCallback(() => show(null), [show]);
  const retry = useCallback(() => setAsked((count) => count + 1), []);
  return { sale, search, end, drop, retry };
}
