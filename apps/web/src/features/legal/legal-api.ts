import type { components } from '@/lib/api/schema';

/**
 * Server-side client of L1 (u1-legal-documents, performance-design.md, NFR7.4). Runs ONLY in the Next.js server: the
 * origin of the API is read from the server environment (never a NEXT_PUBLIC_* variable) and the pages are rendered
 * on the server. A successful answer is kept in memory for 300 s per URL; an error or a 404 is never kept, so a
 * failure shows "Tentar de novo" and the next try asks the API again.
 */
export type LegalDocuments = components['schemas']['LegalDocuments'];
export type LegalVersionRef = components['schemas']['LegalVersionRef'];
export type LegalText = components['schemas']['LegalText'];
export type RetentionItem = components['schemas']['RetentionItem'];
export type LegalDeployment = components['schemas']['LegalDeployment'];

export type LegalResult<T> =
  | { status: 'ok'; data: T }
  | { status: 'not-found' }
  | { status: 'error' };

export const LEGAL_CACHE_TTL_MS = 300_000;
export const LEGAL_TIMEOUT_MS = 10_000;

export interface LegalFetchSettings {
  origin?: string;
  fetchImpl?: typeof fetch;
  now?: () => number;
  timeoutMs?: number;
}

const cache = new Map<string, { expiresAt: number; data: unknown }>();

/** Drops every kept answer (tests). */
export function clearLegalCache(): void {
  cache.clear();
}

/**
 * The API origin as the app SERVER reaches it: inside the containers the service name (API_INTERNAL_ORIGIN), outside
 * them the same origin the browser uses (API_ORIGIN).
 */
export function legalApiOrigin(env: Record<string, string | undefined> = process.env): string {
  return (env.API_INTERNAL_ORIGIN || env.API_ORIGIN || 'http://localhost:8080').replace(/\/+$/, '');
}

export async function fetchLegal<T>(
  path: string,
  settings: LegalFetchSettings = {},
): Promise<LegalResult<T>> {
  const now = settings.now ?? Date.now;
  const url = `${settings.origin ?? legalApiOrigin()}/api/v1/legal${path}`;
  const kept = cache.get(url);
  if (kept && kept.expiresAt > now()) {
    return { status: 'ok', data: kept.data as T };
  }
  const doFetch = settings.fetchImpl ?? fetch;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), settings.timeoutMs ?? LEGAL_TIMEOUT_MS);
  try {
    const response = await doFetch(url, {
      headers: { Accept: 'application/json' },
      cache: 'no-store',
      signal: controller.signal,
    });
    if (response.status === 404) {
      return { status: 'not-found' };
    }
    if (!response.ok) {
      console.warn('Legal documents request failed', response.status, path);
      return { status: 'error' };
    }
    const data = (await response.json()) as T;
    cache.set(url, { expiresAt: now() + LEGAL_CACHE_TTL_MS, data });
    return { status: 'ok', data };
  } catch (failure) {
    console.warn(
      'Legal documents request failed',
      failure instanceof Error ? failure.name : 'unknown',
      path,
    );
    return { status: 'error' };
  } finally {
    clearTimeout(timer);
  }
}

/**
 * What a legal page shows: only the current version (261221-textos-legais, decision of the founder: the v4 is the
 * official version, so the pages show neither the history of versions nor an older version by `?versao=`).
 */
export type LegalPageData = { state: 'error' } | { state: 'ready'; document: LegalDocuments };

/** Loads the current version of the documents (BR1.10); a failure is an error with "Tentar de novo". */
export async function loadLegalPage(settings: LegalFetchSettings = {}): Promise<LegalPageData> {
  const current = await fetchLegal<LegalDocuments>('/current', settings);
  return current.status === 'ok' ? { state: 'ready', document: current.data } : { state: 'error' };
}
