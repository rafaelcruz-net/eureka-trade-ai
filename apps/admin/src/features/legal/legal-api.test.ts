import {
  clearLegalCache,
  fetchLegal,
  LEGAL_CACHE_TTL_MS,
  legalApiOrigin,
  loadLegalPage,
} from '@/features/legal/legal-api';
import { CURRENT, HISTORY, legalFetch } from '@/features/legal/fixtures';

/**
 * Passo 14 / 17 (performance-design.md, NFR7.4, NFR6.1): the server client of L1 in the administrator app keeps a
 * success for 300 s per URL, never keeps an error or a 404, and reads the API origin only on the server.
 */
const ORIGIN = 'http://api:8080';

beforeEach(() => {
  clearLegalCache();
  jest.spyOn(console, 'warn').mockImplementation(() => undefined);
});

afterEach(() => jest.restoreAllMocks());

describe('legal api of the administrator app', () => {
  it('prefers the internal origin of the containers and never reads a NEXT_PUBLIC variable', () => {
    expect(legalApiOrigin({ API_INTERNAL_ORIGIN: 'http://api:8080/' })).toBe('http://api:8080');
    expect(legalApiOrigin({ API_ORIGIN: 'http://localhost:8080' })).toBe('http://localhost:8080');
    expect(legalApiOrigin({ NEXT_PUBLIC_API_ORIGIN: 'http://public' })).toBe(
      'http://localhost:8080',
    );
  });

  it('keeps a success for 300 s and asks again after it', async () => {
    let now = 0;
    const fetchImpl = legalFetch({ '/current': { status: 200, body: CURRENT } });
    const settings = { origin: ORIGIN, fetchImpl, now: () => now };

    await fetchLegal('/current', settings);
    now += LEGAL_CACHE_TTL_MS - 1;
    await fetchLegal('/current', settings);
    expect(fetchImpl).toHaveBeenCalledTimes(1);
    now += 1;
    await fetchLegal('/current', settings);
    expect(fetchImpl).toHaveBeenCalledTimes(2);
  });

  it('never keeps an error nor a 404', async () => {
    const fetchImpl = legalFetch({ '/current': { status: 503 }, '/versions/v9': { status: 404 } });

    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'error',
    });
    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'error',
    });
    expect(await fetchLegal('/versions/v9', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'not-found',
    });
    expect(fetchImpl).toHaveBeenCalledTimes(3);
  });

  it('a network failure or a timeout is an error', async () => {
    const failing = jest.fn(async () => {
      throw new TypeError('fetch failed');
    }) as unknown as typeof fetch;
    const hanging = jest.fn(
      (_url: string | URL | Request, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () => reject(new Error('aborted')));
        }),
    ) as unknown as typeof fetch;

    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl: failing })).toEqual({
      status: 'error',
    });
    expect(
      await fetchLegal('/current', { origin: ORIGIN, fetchImpl: hanging, timeoutMs: 5 }),
    ).toEqual({ status: 'error' });
    expect(console.warn).toHaveBeenCalledWith(
      'Legal documents request failed',
      'TypeError',
      '/current',
    );
  });

  // 261221-textos-legais (decision of the founder): the page shows only the current version, without the history.
  it('loads only the current version, never the history nor another version', async () => {
    const fetchImpl = legalFetch({
      '/current': { status: 200, body: CURRENT },
      '/versions': { status: 200, body: HISTORY },
    });

    expect(await loadLegalPage({ origin: ORIGIN, fetchImpl })).toEqual({
      state: 'ready',
      document: CURRENT,
    });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
    expect(fetchImpl.mock.calls[0][0]).toBe('http://api:8080/api/v1/legal/current');
  });

  it('a failure or a 404 of the current version is an error', async () => {
    expect(
      await loadLegalPage({
        origin: ORIGIN,
        fetchImpl: legalFetch({ '/current': { status: 500 } }),
      }),
    ).toEqual({ state: 'error' });
    expect(
      await loadLegalPage({
        origin: ORIGIN,
        fetchImpl: legalFetch({ '/current': { status: 404 } }),
      }),
    ).toEqual({
      state: 'error',
    });
  });
});
