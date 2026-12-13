/**
 * @jest-environment node
 */
import { createApiClient } from '@/lib/api/client';
import { guestApi } from '@/lib/api/guest-api';

const MINT_A = 'AAAAmint11111111111111111111111111111111AAAA';
const MINT_B = 'BBBBmint22222222222222222222222222222222BBBB';

/** 261211-canvas-charts U2, Step 12 (C3; BR3.1, BR4.2): the trend of the tokens of the visible page. */
describe('guest api call of 261211-canvas-charts U2 (C3)', () => {
  it('sends the tokens as chain:mint items in one query value with the access token and nothing else', async () => {
    const calls: Array<[string, RequestInit]> = [];
    const fetchImpl = jest.fn(async (url: string, init: RequestInit) => {
      calls.push([url, init]);
      return {
        ok: true,
        status: 200,
        json: async () => ({ asOf: '2026-10-28T12:00:00Z', items: [] }),
      } as unknown as Response;
    });
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );

    const answer = await api.getScannerTrends([
      { chain: 'solana', mint: MINT_A },
      { chain: 'solana', mint: MINT_B },
    ]);

    expect(answer).toEqual({ asOf: '2026-10-28T12:00:00Z', items: [] });
    expect(calls).toHaveLength(1);
    const url = new URL(calls[0]![0]);
    expect(calls[0]![1].method).toBe('GET');
    expect(url.pathname).toBe('/api/v1/scanner/trends');
    expect(url.searchParams.get('tokens')).toBe(`solana:${MINT_A},solana:${MINT_B}`);
    expect([...url.searchParams.keys()]).toEqual(['tokens']);
    expect(calls[0]![0]).not.toMatch(/tenantId|accountId|userId/);
    expect((calls[0]![1].headers as Record<string, string>)['Idempotency-Key']).toBeUndefined();
  });

  it('keeps a page of 100 tokens within the 8 000 characters of the contract', async () => {
    const calls: string[] = [];
    const fetchImpl = jest.fn(async (url: string) => {
      calls.push(url);
      return {
        ok: true,
        status: 200,
        json: async () => ({ asOf: '2026-10-28T12:00:00Z', items: [] }),
      } as unknown as Response;
    });
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );
    const tokens = Array.from({ length: 100 }, () => ({ chain: 'solana', mint: MINT_A }));

    await api.getScannerTrends(tokens);

    const value = new URL(calls[0]!).searchParams.get('tokens') ?? '';
    expect(value.split(',')).toHaveLength(100);
    expect(value.length).toBeLessThanOrEqual(8000);
    expect(calls[0]!.length).toBeLessThan(8000);
  });

  it('passes the signal so the read of an old page is cancelled while it runs', async () => {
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

    const pending = api.getScannerTrends([{ chain: 'solana', mint: MINT_A }], {
      signal: controller.signal,
    });
    controller.abort();

    await expect(pending).rejects.toBeDefined();
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });
});
