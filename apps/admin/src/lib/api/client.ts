import { tokenStore } from '@/lib/auth/token-store';
import type { components } from '@/lib/api/schema';

export type Problem = components['schemas']['Problem'];
export type FieldError = { field: string; message: string };

/** An API failure: HTTP status plus the RFC 7807 code, reason and fields when the server sent them. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly reason?: string,
    readonly fields: FieldError[] = [],
    readonly retryAfterSeconds?: number,
    /** 261113-trading-real-bot U6 (BR9.3, U6-NFR5.1): the `detail` of the ProblemDetail and the id for support. */
    readonly detail?: string,
    readonly correlationId?: string,
    /**
     * 261201-bot-delete-discovery U5 (BR6.2, BR6.3): the whole problem body, for the extensions a screen reads
     * (`violations`, `currentVersion`, `affected` of the default filter). Never shown as it is.
     */
    readonly problem: Record<string, unknown> = {},
  ) {
    super(`${status} ${code}`);
    this.name = 'ApiError';
  }
}

export interface RequestOptions {
  /** 261113-trading-real-bot U6: the R4 of the U5 also has DELETE (revoke, kill switch REAL off, unblock). */
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  /** A fixed Idempotency-Key chosen by the screen (generated when a dialog opens and reused on every attempt). */
  idempotencyKey?: string;
  /** Sends the HttpOnly refresh cookie: only verify, refresh and logout of the administrator entry. */
  credentials?: boolean;
  /** Adds the in-memory Bearer token. */
  authenticated?: boolean;
  /** 261221-site-comercial U3 (BR4.1): another wait for this call only; the default is the one of the client. */
  timeoutMs?: number;
  /**
   * 261221-site-comercial U3 (BR4.1): `false` makes a single attempt, for a call whose first answer carries something
   * shown only once (the code of an invitation). The default keeps the retries of today.
   */
  retry?: boolean;
}

export interface ClientSettings {
  baseUrl: string;
  timeoutMs?: number;
  maxRetries?: number;
  backoffMs?: number;
  fetchImpl?: typeof fetch;
  sleep?: (ms: number) => Promise<void>;
  newId?: () => string;
}

const realSleep = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/**
 * Fetch wrapper of the administrator app, the same rules as the guest app: 10 s timeout; at most 2 retries with growing
 * backoff, only for GET or requests with an Idempotency-Key, and only on 503 or timeout. Credentials are sent only
 * where the administrative CORS policy allows them.
 */
export function createApiClient(settings: ClientSettings) {
  const timeoutMs = settings.timeoutMs ?? 10_000;
  const maxRetries = settings.maxRetries ?? 2;
  const backoffMs = settings.backoffMs ?? 300;
  const doFetch = settings.fetchImpl ?? ((...args: Parameters<typeof fetch>) => fetch(...args));
  const sleep = settings.sleep ?? realSleep;
  const newId = settings.newId ?? (() => crypto.randomUUID());

  async function attempt(path: string, init: RequestInit, waitMs: number): Promise<Response> {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), waitMs);
    try {
      return await doFetch(`${settings.baseUrl}${path}`, { ...init, signal: controller.signal });
    } finally {
      clearTimeout(timer);
    }
  }

  async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
    const method = options.method ?? 'GET';
    const headers: Record<string, string> = {
      'X-Correlation-Id': newId(),
      Accept: 'application/json',
    };
    if (options.body !== undefined) {
      headers['Content-Type'] = 'application/json';
    }
    if (options.idempotencyKey) {
      headers['Idempotency-Key'] = options.idempotencyKey;
    }
    const token = tokenStore.get();
    if (options.authenticated && token) {
      headers.Authorization = `Bearer ${token}`;
    }
    const init: RequestInit = {
      method,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      credentials: options.credentials ? 'include' : 'omit',
    };
    const retryable =
      options.retry !== false && (method === 'GET' || Boolean(options.idempotencyKey));

    for (let tries = 0; ; tries++) {
      let response: Response;
      try {
        response = await attempt(path, init, options.timeoutMs ?? timeoutMs);
      } catch (failure) {
        const timedOut = failure instanceof Error && failure.name === 'AbortError';
        if (timedOut && retryable && tries < maxRetries) {
          await sleep(backoffMs * 2 ** tries);
          continue;
        }
        throw new ApiError(0, timedOut ? 'TIMEOUT' : 'NETWORK');
      }
      if (response.status === 503 && retryable && tries < maxRetries) {
        await sleep(backoffMs * 2 ** tries);
        continue;
      }
      return parse<T>(response);
    }
  }

  return { request, newId };
}

async function parse<T>(response: Response): Promise<T> {
  if (response.ok) {
    return (response.status === 204 ? undefined : await response.json()) as T;
  }
  let problem: Partial<Problem> = {};
  try {
    problem = (await response.json()) as Partial<Problem>;
  } catch {
    problem = {};
  }
  throw new ApiError(
    response.status,
    problem.code ?? 'HTTP_ERROR',
    problem.reason,
    (problem.fields ?? []).map((field) => ({
      field: field.field ?? '',
      message: field.message ?? '',
    })),
    retryAfter(response),
    problem.detail,
    problem.correlationId,
    problem as Record<string, unknown>,
  );
}

function retryAfter(response: Response): number | undefined {
  const value = response.headers?.get?.('Retry-After');
  if (!value || !/^\d+$/.test(value)) {
    return undefined;
  }
  return Number(value);
}

export type ApiClient = ReturnType<typeof createApiClient>;
