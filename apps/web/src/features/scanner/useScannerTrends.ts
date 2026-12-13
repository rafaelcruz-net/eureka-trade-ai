'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import type { ScannerRow, TokenTrend } from '@/lib/api/guest-api';
import { useApi } from '@/lib/api/ApiProvider';
import { rowKey } from '@/features/scanner/ScannerTable';
import type { TrendCellState } from '@/features/scanner/TrendCell';

/** BR4.2: the trend of the visible page is read again every 5 minutes. */
export const TREND_REFRESH_MS = 5 * 60_000;

export type ScannerTrendsState = {
  state: TrendCellState | 'idle';
  trends: ReadonlyMap<string, TokenTrend>;
  asOf?: string;
  /** "Tentar de novo": repeats only the read of the trend (BR4.3). */
  retry: () => void;
};

/**
 * 261211-canvas-charts U2 (C3; BR4.2, BR4.3; NFR1.9, NFR1.11, NFR1.13): the trend of the tokens of the visible page,
 * read AFTER the list arrives and never blocking it.
 *
 * - `pageKey` names the page, the filters and the order: a change of any of them, or a change of the visible tokens,
 *   reads again; the quiet refresh of the list every 15 s keeps the same rows and does not.
 * - A timer of 5 minutes reads again; it restarts with every new page.
 * - Each read has its own number and an AbortController: the answer of a read that is not the last one is discarded.
 * - A failure (an error, a 429, a 503) changes only the trend: `error`, without any automatic retry; `retry` repeats it.
 * - A 401 calls `onUnauthenticated`, like the list.
 */
export function useScannerTrends(
  rows: ReadonlyArray<ScannerRow>,
  pageKey: string,
  {
    enabled,
    onUnauthenticated,
    refreshMs = TREND_REFRESH_MS,
  }: { enabled: boolean; onUnauthenticated?: () => void; refreshMs?: number },
): ScannerTrendsState {
  const api = useApi();
  const tokens = useMemo(() => rows.map((row) => ({ chain: row.chain, mint: row.mint })), [rows]);
  const tokensKey = useMemo(() => tokens.map(rowKey).join(','), [tokens]);
  const [state, setState] = useState<TrendCellState | 'idle'>('idle');
  const [trends, setTrends] = useState<ReadonlyMap<string, TokenTrend>>(new Map());
  const [asOf, setAsOf] = useState<string | undefined>(undefined);
  const sequence = useRef(0);
  const inFlight = useRef<AbortController | null>(null);
  const latest = useRef(tokens);
  latest.current = tokens;
  // Kept in a ref so a new function of the caller never restarts the reads.
  const unauthenticated = useRef(onUnauthenticated);
  unauthenticated.current = onUnauthenticated;

  const read = useCallback(async () => {
    const asked = latest.current;
    if (asked.length === 0) {
      return;
    }
    const number = ++sequence.current;
    inFlight.current?.abort();
    const controller = new AbortController();
    inFlight.current = controller;
    setState('loading');
    try {
      const answer = await api.getScannerTrends(asked, { signal: controller.signal });
      if (number !== sequence.current) {
        return;
      }
      setTrends(new Map(answer.items.map((item) => [rowKey(item), item])));
      setAsOf(answer.asOf);
      setState('ready');
    } catch (failure) {
      if (number !== sequence.current) {
        return;
      }
      if (failure instanceof ApiError && failure.status === 401) {
        unauthenticated.current?.();
        return;
      }
      setState('error');
    }
  }, [api]);

  useEffect(() => {
    if (!enabled || tokensKey === '') {
      return undefined;
    }
    void read();
    const timer = setInterval(() => void read(), refreshMs);
    return () => clearInterval(timer);
    // The read depends only on the page and its tokens, never on the 15 s refresh of the values.
  }, [enabled, pageKey, tokensKey, refreshMs, read]);

  useEffect(
    () => () => {
      sequence.current++;
      inFlight.current?.abort();
    },
    [],
  );

  const retry = useCallback(() => void read(), [read]);
  return { state, trends, asOf, retry };
}
