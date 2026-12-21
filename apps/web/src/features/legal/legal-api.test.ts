/**
 * @jest-environment node
 */
import {
  clearLegalCache,
  fetchLegal,
  LEGAL_CACHE_TTL_MS,
  legalApiOrigin,
  loadLegalPage,
} from '@/features/legal/legal-api';
import { CURRENT, HISTORY, legalFetch } from '@/features/legal/fixtures';

/**
 * Passo 14 / 17 (performance-design.md, NFR7.4, NFR6.1): the server client of L1 keeps a success for 300 s per URL,
 * never keeps an error or a 404, reads the API origin only from the server environment, and the page loader reads
 * only the current version.
 */
const ORIGIN = 'http://api:8080';

beforeEach(() => {
  clearLegalCache();
  jest.spyOn(console, 'warn').mockImplementation(() => undefined);
});

afterEach(() => jest.restoreAllMocks());

describe('legalApiOrigin', () => {
  it('prefers the internal origin of the containers, then the browser origin, then localhost', () => {
    expect(
      legalApiOrigin({ API_INTERNAL_ORIGIN: 'http://api:8080/', API_ORIGIN: 'http://x' }),
    ).toBe('http://api:8080');
    expect(legalApiOrigin({ API_ORIGIN: 'http://localhost:8080' })).toBe('http://localhost:8080');
    expect(legalApiOrigin({})).toBe('http://localhost:8080');
    expect(legalApiOrigin({ NEXT_PUBLIC_API_ORIGIN: 'http://public' })).toBe(
      'http://localhost:8080',
    );
  });
});

describe('fetchLegal', () => {
  it('keeps a success for 300 s per URL and asks again after it', async () => {
    let now = 1_000;
    const fetchImpl = legalFetch({ '/current': { status: 200, body: CURRENT } });
    const settings = { origin: ORIGIN, fetchImpl, now: () => now };

    expect(await fetchLegal('/current', settings)).toEqual({ status: 'ok', data: CURRENT });
    now += LEGAL_CACHE_TTL_MS - 1;
    await fetchLegal('/current', settings);
    expect(fetchImpl).toHaveBeenCalledTimes(1);
    now += 1;
    await fetchLegal('/current', settings);
    expect(fetchImpl).toHaveBeenCalledTimes(2);
    expect(fetchImpl.mock.calls[0][0]).toBe('http://api:8080/api/v1/legal/current');
  });

  it('never keeps an error, so the next try asks the API again', async () => {
    const fetchImpl = legalFetch({ '/current': { status: 503 } });

    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'error',
    });
    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'error',
    });
    expect(fetchImpl).toHaveBeenCalledTimes(2);
    expect(console.warn).toHaveBeenCalledWith('Legal documents request failed', 503, '/current');
  });

  it('answers not-found for a 404 and does not keep it', async () => {
    const fetchImpl = legalFetch({ '/versions/v9': { status: 404 } });

    expect(await fetchLegal('/versions/v9', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'not-found',
    });
    await fetchLegal('/versions/v9', { origin: ORIGIN, fetchImpl });
    expect(fetchImpl).toHaveBeenCalledTimes(2);
  });

  it('turns a network failure into an error with its name only', async () => {
    const fetchImpl = jest.fn(async () => {
      throw new TypeError('fetch failed: connect ECONNREFUSED 10.0.0.1');
    }) as unknown as typeof fetch;

    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl })).toEqual({
      status: 'error',
    });
    expect(console.warn).toHaveBeenCalledWith(
      'Legal documents request failed',
      'TypeError',
      '/current',
    );
  });

  it('gives up after the timeout', async () => {
    const fetchImpl = jest.fn(
      (_url: string | URL | Request, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('aborted', 'AbortError')),
          );
        }),
    ) as unknown as typeof fetch;

    expect(await fetchLegal('/current', { origin: ORIGIN, fetchImpl, timeoutMs: 5 })).toEqual({
      status: 'error',
    });
  });
});

describe('loadLegalPage', () => {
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
