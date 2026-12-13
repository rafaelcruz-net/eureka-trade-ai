import { act, renderHook, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import { ApiError } from '@/lib/api/client';
import type { ScannerRow, ScannerTrends } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { MINT_A, MINT_B, row } from '@/features/scanner/fixtures';
import { TREND_REFRESH_MS, useScannerTrends } from '@/features/scanner/useScannerTrends';

/** 261211-canvas-charts U2, Step 14 (C3; BR4.2, BR4.3; NFR1.9, NFR1.11, NFR1.13): the read of the trend of the page. */
function answer(
  rows: ReadonlyArray<{ chain: string; mint: string }>,
  asOf = '2026-12-13T12:30:00Z',
): ScannerTrends {
  return {
    asOf,
    items: rows.map((token) => ({
      chain: token.chain,
      mint: token.mint,
      direction: 'UP' as const,
      points: [{ at: '2026-12-13T12:10:00Z', price: '1.00' }],
    })),
  };
}

function setup(getScannerTrends: jest.Mock, initial: { rows: ScannerRow[]; pageKey: string }) {
  const api = fakeApi({ getScannerTrends });
  const wrapper = ({ children }: { children: ReactNode }) => (
    <Providers api={api}>{children}</Providers>
  );
  const onUnauthenticated = jest.fn();
  const hook = renderHook(
    ({ rows, pageKey }: { rows: ScannerRow[]; pageKey: string }) =>
      useScannerTrends(rows, pageKey, { enabled: rows.length > 0, onUnauthenticated }),
    { wrapper, initialProps: initial },
  );
  return { ...hook, onUnauthenticated };
}

describe('useScannerTrends', () => {
  afterEach(() => jest.useRealTimers());

  it('reads the trend of the visible tokens once and keeps it by chain:mint', async () => {
    const read = jest.fn(async (tokens: Array<{ chain: string; mint: string }>) => answer(tokens));
    const { result } = setup(read, { rows: [row(MINT_A), row(MINT_B)], pageKey: 'p0' });

    expect(result.current.state).toBe('loading');
    await waitFor(() => expect(result.current.state).toBe('ready'));
    expect(read).toHaveBeenCalledTimes(1);
    expect(read.mock.calls[0]?.[0]).toEqual([
      { chain: 'solana', mint: MINT_A },
      { chain: 'solana', mint: MINT_B },
    ]);
    expect(result.current.trends.get(`solana:${MINT_A}`)?.direction).toBe('UP');
    expect(result.current.asOf).toBe('2026-12-13T12:30:00Z');
  });

  it('reads again on a new page, filter or order, and not when the same rows come back refreshed', async () => {
    const read = jest.fn(async (tokens: Array<{ chain: string; mint: string }>) => answer(tokens));
    const { result, rerender } = setup(read, { rows: [row(MINT_A)], pageKey: 'p0' });
    await waitFor(() => expect(result.current.state).toBe('ready'));

    // The quiet refresh of 15 s: new row objects, the same tokens and the same page.
    rerender({ rows: [row(MINT_A, { symbol: 'NEW' })], pageKey: 'p0' });
    expect(read).toHaveBeenCalledTimes(1);

    rerender({ rows: [row(MINT_A)], pageKey: 'p1' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    rerender({ rows: [row(MINT_B)], pageKey: 'p1' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(3));
  });

  it('reads again every 5 minutes', async () => {
    jest.useFakeTimers();
    const read = jest.fn(async (tokens: Array<{ chain: string; mint: string }>) => answer(tokens));
    const { result } = setup(read, { rows: [row(MINT_A)], pageKey: 'p0' });
    await waitFor(() => expect(result.current.state).toBe('ready'));
    expect(read).toHaveBeenCalledTimes(1);

    // waitFor moves the fake clock a few milliseconds, so the checks sit in the middle of each period.
    await act(async () => {
      jest.advanceTimersByTime(TREND_REFRESH_MS / 2);
    });
    expect(read).toHaveBeenCalledTimes(1);
    await act(async () => {
      jest.advanceTimersByTime(TREND_REFRESH_MS);
    });
    expect(read).toHaveBeenCalledTimes(2);
  });

  it('discards the answer of a read that is not the last one', async () => {
    const resolvers: Array<(value: ScannerTrends) => void> = [];
    const read = jest.fn(
      () =>
        new Promise<ScannerTrends>((resolve) => {
          resolvers.push(resolve);
        }),
    );
    const { result, rerender } = setup(read, { rows: [row(MINT_A)], pageKey: 'p0' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(1));
    rerender({ rows: [row(MINT_B)], pageKey: 'p1' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));

    await act(async () => {
      resolvers[1]?.(answer([{ chain: 'solana', mint: MINT_B }], 'late-b'));
    });
    await act(async () => {
      resolvers[0]?.(answer([{ chain: 'solana', mint: MINT_A }], 'old-a'));
    });

    expect(result.current.asOf).toBe('late-b');
    expect(result.current.trends.has(`solana:${MINT_A}`)).toBe(false);
  });

  it('turns a failure into error without retrying by itself, and retry repeats only the trend', async () => {
    const read = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockImplementation(async (tokens: Array<{ chain: string; mint: string }>) => answer(tokens));
    const { result } = setup(read, { rows: [row(MINT_A)], pageKey: 'p0' });

    await waitFor(() => expect(result.current.state).toBe('error'));
    expect(read).toHaveBeenCalledTimes(1);

    await act(async () => result.current.retry());
    await waitFor(() => expect(result.current.state).toBe('ready'));
    expect(read).toHaveBeenCalledTimes(2);
  });

  it('hands a 401 to the session and reads nothing without rows', async () => {
    const read = jest.fn(async () => {
      throw new ApiError(401, 'UNAUTHENTICATED');
    });
    const { onUnauthenticated } = setup(read, { rows: [row(MINT_A)], pageKey: 'p0' });
    await waitFor(() => expect(onUnauthenticated).toHaveBeenCalledTimes(1));

    const empty = jest.fn();
    const { result } = setup(empty, { rows: [], pageKey: 'p0' });
    expect(result.current.state).toBe('idle');
    expect(empty).not.toHaveBeenCalled();
  });
});
