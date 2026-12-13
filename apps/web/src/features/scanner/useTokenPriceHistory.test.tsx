import { act, renderHook, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import { ApiError } from '@/lib/api/client';
import type { PriceHistoryWindow, TokenPriceHistory } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { MINT_A } from '@/features/scanner/fixtures';
import { PRICE_REFRESH_MS, useTokenPriceHistory } from '@/features/scanner/useTokenPriceHistory';

/** 261211-canvas-charts U3, Step 14 (C4; BR5.3, BR5.4; NFR1.9, NFR1.12): the read of the price series of the detail. */
function answer(window: PriceHistoryWindow, price = '1.00'): TokenPriceHistory {
  return {
    window,
    bucket: window === '1D' ? 'PT1H' : 'PT5M',
    direction: 'FLAT',
    firstPointAt: '2026-12-13T12:00:00Z',
    points: [
      { at: '2026-12-13T12:00:00Z', value: { status: 'KNOWN', price } },
      { at: '2026-12-13T12:05:00Z', value: { status: 'KNOWN', price } },
    ],
  };
}

function deferred<T>() {
  let resolve: (value: T) => void = () => undefined;
  let reject: (reason: unknown) => void = () => undefined;
  const promise = new Promise<T>((onResolve, onReject) => {
    resolve = onResolve;
    reject = onReject;
  });
  return { promise, resolve, reject };
}

function setup(getTokenPriceHistory: jest.Mock, window: PriceHistoryWindow = '1h') {
  const api = fakeApi({ getTokenPriceHistory });
  const wrapper = ({ children }: { children: ReactNode }) => (
    <Providers api={api}>{children}</Providers>
  );
  const onUnauthenticated = jest.fn();
  const hook = renderHook(
    ({ priceWindow }: { priceWindow: PriceHistoryWindow }) =>
      useTokenPriceHistory('solana', MINT_A, priceWindow, { onUnauthenticated }),
    { wrapper, initialProps: { priceWindow: window } },
  );
  return { ...hook, onUnauthenticated };
}

describe('useTokenPriceHistory', () => {
  afterEach(() => jest.useRealTimers());

  it('reads the window when it mounts, through loading, with the token and a signal', async () => {
    const getTokenPriceHistory = jest.fn(async () => answer('1h'));
    const { result } = setup(getTokenPriceHistory);

    expect(result.current.load.kind).toBe('loading');
    await waitFor(() => expect(result.current.load.kind).toBe('ready'));
    expect(getTokenPriceHistory).toHaveBeenCalledWith(
      { chain: 'solana', mint: MINT_A, window: '1h' },
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
  });

  it('discards the late answer of the window before and aborts it when the window changes', async () => {
    const first = deferred<TokenPriceHistory>();
    const signals: AbortSignal[] = [];
    const getTokenPriceHistory = jest
      .fn()
      .mockImplementationOnce((_request, options: { signal: AbortSignal }) => {
        signals.push(options.signal);
        return first.promise;
      })
      .mockImplementationOnce(async () => answer('4h', '2.00'));
    const { result, rerender } = setup(getTokenPriceHistory);

    rerender({ priceWindow: '4h' });
    await waitFor(() => expect(result.current.load.kind).toBe('ready'));
    await act(async () => first.resolve(answer('1h', '9.99')));

    expect(signals[0]!.aborted).toBe(true);
    const load = result.current.load;
    expect(load.kind === 'ready' && load.answer.window).toBe('4h');
  });

  it('reads again every 5 minutes without going back to loading, and a failure of that read is an error', async () => {
    jest.useFakeTimers();
    const later = deferred<TokenPriceHistory>();
    const getTokenPriceHistory = jest
      .fn()
      .mockImplementationOnce(async () => answer('1h'))
      .mockImplementationOnce(() => later.promise)
      .mockImplementationOnce(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      });
    const { result } = setup(getTokenPriceHistory);
    await waitFor(() => expect(result.current.load.kind).toBe('ready'));

    await act(async () => {
      jest.advanceTimersByTime(PRICE_REFRESH_MS);
    });
    expect(getTokenPriceHistory).toHaveBeenCalledTimes(2);
    expect(result.current.load.kind).toBe('ready');
    await act(async () => later.resolve(answer('1h', '1.50')));
    const load = result.current.load;
    expect(load.kind === 'ready' && load.answer.points[0]!.value).toEqual({
      status: 'KNOWN',
      price: '1.50',
    });

    await act(async () => {
      jest.advanceTimersByTime(PRICE_REFRESH_MS);
    });
    await waitFor(() => expect(result.current.load.kind).toBe('error'));
  });

  it('retries through loading and turns a TOKEN_NOT_FOUND into the empty state, never an error', async () => {
    const getTokenPriceHistory = jest
      .fn()
      .mockImplementationOnce(async () => {
        throw new ApiError(500, 'INTERNAL_ERROR');
      })
      .mockImplementationOnce(async () => {
        throw new ApiError(404, 'TOKEN_NOT_FOUND');
      });
    const { result } = setup(getTokenPriceHistory);
    await waitFor(() => expect(result.current.load.kind).toBe('error'));

    act(() => result.current.retry());

    expect(result.current.load.kind).toBe('loading');
    await waitFor(() => expect(result.current.load.kind).toBe('notFound'));
  });

  it('hands a 401 to the screen and stays out of the error state', async () => {
    const getTokenPriceHistory = jest.fn(async () => {
      throw new ApiError(401, 'UNAUTHENTICATED');
    });
    const { result, onUnauthenticated } = setup(getTokenPriceHistory);

    await waitFor(() => expect(onUnauthenticated).toHaveBeenCalledTimes(1));
    expect(result.current.load.kind).toBe('loading');
  });

  it('stops the timer and aborts the read in flight when the panel closes', async () => {
    jest.useFakeTimers();
    const pending = deferred<TokenPriceHistory>();
    const signals: AbortSignal[] = [];
    const getTokenPriceHistory = jest.fn((_request, options: { signal: AbortSignal }) => {
      signals.push(options.signal);
      return pending.promise;
    });
    const { unmount } = setup(getTokenPriceHistory);

    unmount();
    await act(async () => {
      jest.advanceTimersByTime(PRICE_REFRESH_MS * 3);
    });

    expect(signals[0]!.aborted).toBe(true);
    expect(getTokenPriceHistory).toHaveBeenCalledTimes(1);
  });
});
