'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { PriceHistoryWindow, TokenPriceHistory } from '@/lib/api/guest-api';

/** BR5.4: the window chosen is read again every 5 minutes while the detail is open. */
export const PRICE_REFRESH_MS = 5 * 60_000;

export type TokenPriceHistoryLoad =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'notFound' }
  | { kind: 'ready'; answer: TokenPriceHistory };

export type TokenPriceHistoryState = {
  load: TokenPriceHistoryLoad;
  /** "Tentar de novo": repeats only the read of the window chosen, through the loading state. */
  retry: () => void;
};

/**
 * 261211-canvas-charts U3 (C4; BR5.3, BR5.4; NFR1.9, NFR1.12): the price series of one token in the window chosen in
 * the detail.
 *
 * - It reads when it mounts, when the window changes and on "Tentar de novo", always through `loading`.
 * - A single timer of 5 minutes reads again WITHOUT going back to `loading`: the chart stays until the answer, and a
 *   failure of that read goes to `error`.
 * - Each read has its own number and an AbortController: a change of window, a retry or the closing of the panel abort
 *   the read in flight, and the answer of a read that is not the last one is discarded (an aborted read is never an
 *   error).
 * - A `TOKEN_NOT_FOUND` is `notFound` (the empty state), never an error; a 401 calls `onUnauthenticated`.
 * - Closing the panel (unmount) stops the timer.
 */
export function useTokenPriceHistory(
  chain: string,
  mint: string,
  priceWindow: PriceHistoryWindow,
  {
    onUnauthenticated,
    refreshMs = PRICE_REFRESH_MS,
  }: { onUnauthenticated?: () => void; refreshMs?: number } = {},
): TokenPriceHistoryState {
  const api = useApi();
  const [load, setLoad] = useState<TokenPriceHistoryLoad>({ kind: 'loading' });
  const sequence = useRef(0);
  const inFlight = useRef<AbortController | null>(null);
  // Kept in a ref so a new function of the caller never restarts the reads.
  const unauthenticated = useRef(onUnauthenticated);
  unauthenticated.current = onUnauthenticated;

  const read = useCallback(
    async (quiet: boolean) => {
      const number = ++sequence.current;
      inFlight.current?.abort();
      const controller = new AbortController();
      inFlight.current = controller;
      if (!quiet) {
        setLoad({ kind: 'loading' });
      }
      try {
        const answer = await api.getTokenPriceHistory(
          { chain, mint, window: priceWindow },
          { signal: controller.signal },
        );
        if (number === sequence.current) {
          setLoad({ kind: 'ready', answer });
        }
      } catch (failure) {
        if (number !== sequence.current) {
          return;
        }
        if (failure instanceof ApiError && failure.status === 401) {
          unauthenticated.current?.();
          return;
        }
        setLoad(
          failure instanceof ApiError && failure.code === 'TOKEN_NOT_FOUND'
            ? { kind: 'notFound' }
            : { kind: 'error' },
        );
      }
    },
    [api, chain, mint, priceWindow],
  );

  useEffect(() => {
    // A new window (or token) reads through loading; read() aborts and discards the read before it.
    void read(false);
    const timer = setInterval(() => void read(true), refreshMs);
    return () => clearInterval(timer);
  }, [read, refreshMs]);

  useEffect(
    () => () => {
      sequence.current++;
      inFlight.current?.abort();
    },
    [],
  );

  const retry = useCallback(() => void read(false), [read]);
  return { load, retry };
}
