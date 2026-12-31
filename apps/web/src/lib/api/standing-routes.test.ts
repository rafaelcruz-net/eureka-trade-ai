import { createApiClient } from '@/lib/api/client';
import { guestApi, STANDING_TIMEOUT_MS } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';

/**
 * 261229-cadastro-usuario U5, Step 2, written before the code (SD-1, PD-1; NFR6.1, NFR7.2, NFR8.1): the new calls of
 * the guest API and the timeout of one call. Real client, fake `fetch` and Jest's fake clock.
 */
const BOT = '0b8f7a52-6a1c-4f0e-9a0c-3d1f5b2c7e10';

function answer(status: number, body: unknown = {}): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    headers: { get: () => null },
    json: async () => body,
  } as unknown as Response;
}

/** A fetch that never answers: it only ends when the client gives up. */
function hangingFetch() {
  return jest.fn(
    (_url: string, init: RequestInit) =>
      new Promise<Response>((_resolve, reject) => {
        init.signal?.addEventListener('abort', () => {
          const error = new Error('aborted');
          error.name = 'AbortError';
          reject(error);
        });
      }),
  );
}

function apiWith(fetchImpl: jest.Mock) {
  const client = createApiClient({
    baseUrl: 'http://api',
    fetchImpl: fetchImpl as unknown as typeof fetch,
    sleep: async () => undefined,
  });
  return { client, api: guestApi(client) };
}

function call(fetchImpl: jest.Mock, index = 0): [string, RequestInit] {
  return fetchImpl.mock.calls[index] as unknown as [string, RequestInit];
}

const REGISTRATION = {
  fullName: 'Pessoa de Teste',
  email: 'pessoa@example.test',
  country: 'PT',
  birthDate: '1990-01-31',
};

describe('the calls of the standing and of the way out', () => {
  beforeEach(() => tokenStore.set('token'));
  afterEach(() => {
    tokenStore.clear();
    jest.useRealTimers();
  });

  it('reads the standing of the account with the token', async () => {
    const fetchImpl = jest.fn(async () =>
      answer(200, { state: 'REGISTRATION_REFUSED', refusalReason: 'UNDERAGE' }),
    );
    const { api } = apiWith(fetchImpl);

    await expect(api.getAccountStanding()).resolves.toEqual({
      state: 'REGISTRATION_REFUSED',
      refusalReason: 'UNDERAGE',
    });
    const [url, init] = call(fetchImpl);
    expect(`${init.method} ${url}`).toBe('GET http://api/api/v1/account-standing');
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer token');
  });

  it('never repeats the reading of the standing by itself', async () => {
    const fetchImpl = jest.fn(async () => answer(503, { code: 'SERVICE_UNAVAILABLE' }));
    const { api } = apiWith(fetchImpl);

    await expect(api.getAccountStanding()).rejects.toMatchObject({ status: 503 });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('gives up the reading of the standing after 3 seconds', async () => {
    jest.useFakeTimers();
    const fetchImpl = hangingFetch();
    const { api } = apiWith(fetchImpl);
    let failure: unknown = null;
    api.getAccountStanding().catch((error: unknown) => {
      failure = error;
    });

    expect(STANDING_TIMEOUT_MS).toBe(3_000);
    await jest.advanceTimersByTimeAsync(2_999);
    expect(failure).toBeNull();
    await jest.advanceTimersByTimeAsync(1);
    expect(failure).toMatchObject({ code: 'TIMEOUT' });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('an older API without the route (404) counts as an active account', async () => {
    const { api } = apiWith(jest.fn(async () => answer(404, { code: 'NOT_FOUND' })));

    await expect(api.getAccountStanding()).resolves.toEqual({
      state: 'ACTIVE',
      refusalReason: null,
    });
  });

  it('sends the registration once, with a new key each time and outside the cache', async () => {
    const fetchImpl = jest.fn(async () => answer(204));
    const { api } = apiWith(fetchImpl);

    await api.completeRegistration(REGISTRATION);
    await api.completeRegistration(REGISTRATION);

    const [url, first] = call(fetchImpl, 0);
    const [, second] = call(fetchImpl, 1);
    expect(`${first.method} ${url}`).toBe('POST http://api/api/v1/registration');
    expect(first.cache).toBe('no-store');
    expect(JSON.parse(String(first.body))).toEqual(REGISTRATION);
    const key = (init: RequestInit) => (init.headers as Record<string, string>)['Idempotency-Key'];
    expect(key(first)).toBeTruthy();
    expect(key(second)).toBeTruthy();
    expect(key(second)).not.toBe(key(first));
  });

  it('never repeats the sending of the registration by itself', async () => {
    const fetchImpl = jest.fn(async () => answer(503, { code: 'SERVICE_UNAVAILABLE' }));
    const { api } = apiWith(fetchImpl);

    await expect(api.completeRegistration(REGISTRATION)).rejects.toMatchObject({ status: 503 });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('reads the positions of one bot and the REAL positions of the person', async () => {
    const fetchImpl = jest.fn(async () => answer(200, { items: [] }));
    const { api } = apiWith(fetchImpl);

    await api.listBotPositions(BOT);
    await api.listRealPositions();

    expect(fetchImpl.mock.calls.map((_, index) => call(fetchImpl, index)[0])).toEqual([
      `http://api/api/v1/bots/${BOT}/positions`,
      'http://api/api/v1/real/positions',
    ]);
    expect(call(fetchImpl, 0)[1].method).toBe('GET');
  });

  it('a call without its own timeout keeps the 10 seconds of today', async () => {
    jest.useFakeTimers();
    const { client } = apiWith(hangingFetch());
    let failure: unknown = null;
    client.request('/x', { retry: false }).catch((error: unknown) => {
      failure = error;
    });

    await jest.advanceTimersByTimeAsync(9_999);
    expect(failure).toBeNull();
    await jest.advanceTimersByTimeAsync(1);
    expect(failure).toMatchObject({ code: 'TIMEOUT' });
  });

  it('the search of a sale to sign may give each reading 2 seconds and no repetition', async () => {
    jest.useFakeTimers();
    const fetchImpl = hangingFetch();
    const { api } = apiWith(fetchImpl);
    const failures: unknown[] = [];
    const options = { timeoutMs: 2_000, retry: false };
    api.listRealOrders({ state: 'QUOTED', limit: 50 }, options).catch((e: unknown) => {
      failures.push(e);
    });
    api.getRealSigningSession('order-1', options).catch((e: unknown) => {
      failures.push(e);
    });

    await jest.advanceTimersByTimeAsync(2_000);

    expect(failures).toHaveLength(2);
    expect(fetchImpl).toHaveBeenCalledTimes(2);
    expect(call(fetchImpl)[0]).toBe('http://api/api/v1/real/orders?state=QUOTED&limit=50');
  });
});
