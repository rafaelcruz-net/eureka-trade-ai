import { tokenStore } from '@/lib/auth/token-store';
import type { components } from '@/lib/api/schema';

export type Problem = components['schemas']['Problem'];

export type FieldError = { field: string; message: string };
export type SourceStatusProblem = components['schemas']['SourceStatus'];

/**
 * An API failure: HTTP status plus the RFC 7807 code and reason when the server sent them, the refused fields of a
 * 400 and, for 503 SOURCE_UNAVAILABLE, the state of each market source.
 */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly reason?: string,
    readonly correlationId?: string,
    readonly fields: FieldError[] = [],
    readonly sources: SourceStatusProblem[] = [],
    /** Seconds of the Retry-After header of a 429 (U3 invitation lookup), when the server sent one. */
    readonly retryAfterSeconds?: number,
    /**
     * u3-reacceptance (NFR1.1): the effective current version of the terms, sent with TERMS_REACCEPTANCE_REQUIRED and
     * TERMS_VERSION_OUTDATED.
     */
    readonly currentVersion?: string,
    /**
     * 261113-trading-real-bot U6 (BR8.8, U6-NFR5.1): the `detail` of the ProblemDetail, shown as text when a code has
     * no text of its own (never a stack trace).
     */
    readonly detail?: string,
    /**
     * 261201-bot-delete-discovery U2 (C2): the extensions of a refused deletion of a bot (BOT_DELETE_NOT_ALLOWED,
     * REAL_DELETE_NOT_AVAILABLE): the state of the bot and its open PAPER positions.
     */
    readonly deletion?: { state?: string; openPositions?: number },
    /**
     * 261201-bot-delete-discovery U4 (C4, review iteration 1): the close request already open, sent with
     * CLOSE_REQUEST_ALREADY_OPEN, so the screen follows it.
     */
    readonly closeRequestId?: string,
  ) {
    super(`${status} ${code}`);
    this.name = 'ApiError';
  }
}

export interface RequestOptions {
  /**
   * U5 adds PUT for the steps of the bot wizard (C4 {@code PUT /bots/{botId}/draft}); 261113-trading-real-bot U6 adds
   * PATCH for the REAL preferences; the U7 adds DELETE for the cancellation of a conditional exit.
   */
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  /** Adds a fresh Idempotency-Key (UUID); such requests may be retried. */
  idempotent?: boolean;
  /**
   * U8 (BR6.4, NFR10.5): a FIXED Idempotency-Key chosen by the screen (the feedback dialog generates it when it opens
   * and reuses it on every new attempt). Such requests may be retried like the idempotent ones.
   */
  idempotencyKey?: string;
  /** Sends the HttpOnly refresh cookie (only verify, refresh and logout need it). */
  credentials?: boolean;
  /** Adds the in-memory Bearer token. */
  authenticated?: boolean;
  /**
   * u3-reacceptance: revalidates with the server instead of reusing a cached answer (the legal documents are cached
   * for 300 s; after a 409 the screen needs the new version at once).
   */
  revalidate?: boolean;
  /**
   * 261229-cadastro-usuario U1 (SD-8): the request and its answer never enter the cache of the browser (the data of
   * the registration).
   */
  noStore?: boolean;
  /**
   * 261113-trading-real-bot U7 (BR8.4): `blob` reads the body as a file (the fiscal CSV); the default is JSON. The file
   * stays in memory only until the browser saves it; nothing is kept by the app.
   */
  responseType?: 'json' | 'blob';
  /**
   * 261121-paper-real-unico U3 (NFR1.8, NFR4.11): a signal of the screen. When it aborts, the request stops at once
   * with {@link RequestCancelled}, never repeated and never waiting for the backoff.
   */
  signal?: AbortSignal;
  /**
   * 261121-paper-real-unico U3 (NFR4.10, alignment A8): `false` turns off the automatic repetition; a 503 or a timeout
   * become an error at the first attempt (the screen offers its own "Tentar de novo"). Default `true`.
   */
  retry?: boolean;
  /**
   * 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): the version of the resource the screen saw, sent as `If-Match`; a
   * newer version on the server answers 409 BOT_CONFLICT and nothing is written.
   */
  ifMatch?: string;
  /**
   * 261229-cadastro-usuario U5 (PD-1; NFR7.2): the time limit of this call, in milliseconds. Without it the call keeps
   * the limit of the client (10 s).
   */
  timeoutMs?: number;
}

/**
 * 261121-paper-real-unico U3 (NFR1.8): the screen aborted the request (a newer one replaced it, or the screen left).
 * Never shown as an error.
 */
export class RequestCancelled extends Error {
  constructor() {
    super('request cancelled');
    this.name = 'RequestCancelled';
  }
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
 * Fetch wrapper of the guest app (contract-summary.md "Repetição pelo cliente"): 10 s timeout; at most 2 retries
 * with growing backoff, only for GET or requests with an Idempotency-Key, and only on 503 or timeout.
 */
export function createApiClient(settings: ClientSettings) {
  const timeoutMs = settings.timeoutMs ?? 10_000;
  const maxRetries = settings.maxRetries ?? 2;
  const backoffMs = settings.backoffMs ?? 300;
  const doFetch = settings.fetchImpl ?? ((...args: Parameters<typeof fetch>) => fetch(...args));
  const sleep = settings.sleep ?? realSleep;
  const newId = settings.newId ?? (() => crypto.randomUUID());

  async function attempt(
    path: string,
    init: RequestInit,
    external?: AbortSignal,
    limitMs = timeoutMs,
  ): Promise<Response> {
    if (external?.aborted) {
      throw new RequestCancelled();
    }
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), limitMs);
    const cancel = () => controller.abort();
    external?.addEventListener('abort', cancel, { once: true });
    try {
      return await doFetch(`${settings.baseUrl}${path}`, { ...init, signal: controller.signal });
    } catch (failure) {
      if (external?.aborted) {
        throw new RequestCancelled();
      }
      throw failure;
    } finally {
      clearTimeout(timer);
      external?.removeEventListener('abort', cancel);
    }
  }

  async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
    const method = options.method ?? 'GET';
    const headers: Record<string, string> = {
      'X-Correlation-Id': newId(),
      Accept: options.responseType === 'blob' ? 'text/csv, application/json' : 'application/json',
    };
    if (options.body !== undefined) {
      headers['Content-Type'] = 'application/json';
    }
    if (options.idempotencyKey) {
      headers['Idempotency-Key'] = options.idempotencyKey;
    } else if (options.idempotent) {
      headers['Idempotency-Key'] = newId();
    }
    if (options.ifMatch !== undefined) {
      headers['If-Match'] = options.ifMatch;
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
      ...(options.revalidate ? { cache: 'no-cache' as RequestCache } : {}),
      ...(options.noStore ? { cache: 'no-store' as RequestCache } : {}),
    };
    const retryable =
      options.retry !== false &&
      (method === 'GET' || Boolean(options.idempotent) || Boolean(options.idempotencyKey));

    for (let tries = 0; ; tries++) {
      let response: Response;
      try {
        response = await attempt(path, init, options.signal, options.timeoutMs);
      } catch (failure) {
        if (failure instanceof RequestCancelled) {
          throw failure;
        }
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
      return parse<T>(response, options.responseType ?? 'json');
    }
  }

  return { request };
}

async function parse<T>(response: Response, responseType: 'json' | 'blob'): Promise<T> {
  if (response.ok && responseType === 'blob') {
    return (await response.blob()) as T;
  }
  if (response.ok) {
    return (response.status === 204 ? undefined : await response.json()) as T;
  }
  let problem: Partial<Problem> & {
    sources?: SourceStatusProblem[];
    state?: string;
    openPositions?: number;
    requestId?: string;
  } = {};
  try {
    problem = (await response.json()) as typeof problem;
  } catch {
    problem = {};
  }
  throw new ApiError(
    response.status,
    problem.code ?? 'HTTP_ERROR',
    problem.reason,
    problem.correlationId,
    (problem.fields ?? []).map((field) => ({
      field: field.field ?? '',
      message: field.message ?? '',
    })),
    problem.sources ?? [],
    retryAfter(response),
    problem.currentVersion,
    problem.detail,
    problem.state === undefined && problem.openPositions === undefined
      ? undefined
      : { state: problem.state, openPositions: problem.openPositions },
    typeof problem.requestId === 'string' ? problem.requestId : undefined,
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
