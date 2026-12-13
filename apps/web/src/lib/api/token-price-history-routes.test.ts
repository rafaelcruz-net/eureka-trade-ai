/**
 * @jest-environment node
 */
import { createApiClient } from '@/lib/api/client';
import { guestApi, type TokenPriceHistory } from '@/lib/api/guest-api';

const MINT = 'AAAAmint11111111111111111111111111111111AAAA';

const SERIES: TokenPriceHistory = {
  window: '1h',
  bucket: 'PT5M',
  direction: 'UP',
  firstPointAt: '2026-10-28T11:00:00Z',
  points: [
    { at: '2026-10-28T11:00:00Z', value: { status: 'KNOWN', price: '1.0000' } },
    { at: '2026-10-28T11:05:00Z', value: { status: 'UNKNOWN', reason: 'NO_SAMPLE' } },
  ],
};

function respond(body: unknown, status = 200) {
  return {
    ok: status < 400,
    status,
    headers: new Headers({ 'content-type': 'application/problem+json' }),
    json: async () => body,
  } as unknown as Response;
}

/** 261211-canvas-charts U3, Step 12 (C4; BR4.1, BR4.3): the price series of the token detail. */
describe('guest api call of 261211-canvas-charts U3 (C4)', () => {
  it('reads the window of one token with the access token, the path encoded and no account parameter', async () => {
    const calls: Array<[string, RequestInit]> = [];
    const fetchImpl = jest.fn(async (url: string, init: RequestInit) => {
      calls.push([url, init]);
      return respond(SERIES);
    });
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );

    const answer = await api.getTokenPriceHistory({ chain: 'solana', mint: MINT, window: '1D' });

    expect(answer).toEqual(SERIES);
    const url = new URL(calls[0]![0]);
    expect(calls[0]![1].method).toBe('GET');
    expect(url.pathname).toBe(`/api/v1/tokens/solana/${MINT}/price-history`);
    expect([...url.searchParams.entries()]).toEqual([['window', '1D']]);
    expect(calls[0]![0]).not.toMatch(/tenantId|accountId|userId/);
  });

  it('keeps a strange path segment inside its own segment', async () => {
    const calls: string[] = [];
    const fetchImpl = jest.fn(async (url: string) => {
      calls.push(url);
      return respond(SERIES);
    });
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );

    await api.getTokenPriceHistory({ chain: 'sol/ana', mint: 'a?b', window: '4h' });

    expect(new URL(calls[0]!).pathname).toBe('/api/v1/tokens/sol%2Fana/a%3Fb/price-history');
  });

  it('rejects with the TOKEN_NOT_FOUND problem of a token without a record', async () => {
    const fetchImpl = jest.fn(async () =>
      respond({ code: 'TOKEN_NOT_FOUND', status: 404, correlationId: 'c-1' }, 404),
    );
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );

    await expect(
      api.getTokenPriceHistory({ chain: 'solana', mint: MINT, window: '1h' }),
    ).rejects.toMatchObject({ status: 404 });
  });

  it('passes the signal so a read of an old window is cancelled while it runs', async () => {
    const fetchImpl = jest.fn(
      (_url: string, init: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init.signal?.addEventListener('abort', () => reject(new Error('aborted')));
        }),
    );
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );
    const controller = new AbortController();

    const pending = api.getTokenPriceHistory(
      { chain: 'solana', mint: MINT, window: '1h' },
      { signal: controller.signal },
    );
    controller.abort();

    await expect(pending).rejects.toBeDefined();
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });
});
