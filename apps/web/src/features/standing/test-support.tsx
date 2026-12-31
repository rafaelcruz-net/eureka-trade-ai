import { act, render } from '@testing-library/react';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import type { ReactNode } from 'react';
import { ApiProvider } from '@/lib/api/ApiProvider';
import type { AccountStanding } from '@/lib/api/guest-api';
import type { WalletPort } from '@/features/auth/wallets';
import { SessionProvider } from '@/features/auth/SessionProvider';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';

/**
 * 261229-cadastro-usuario U5 (SD-3, SD-6): mounts a page of the app as the root layout does, with the REAL client of
 * the API over a fake `fetch` that writes down every call. Test code only.
 */
export type StandingAnswer = AccountStanding | 'never' | 'terms' | 'down';

export const STANDINGS = {
  reading: 'never',
  active: { state: 'ACTIVE', refusalReason: null },
  acceptance: 'terms',
  unread: 'down',
  pending: { state: 'REGISTRATION_PENDING', refusalReason: null },
  refused: { state: 'REGISTRATION_REFUSED', refusalReason: 'NOT_ACCEPTED' },
  blocked: { state: 'BLOCKED', refusalReason: null },
} as const satisfies Record<string, StandingAnswer>;

/** One call of the app: `GET real/bot-wallet` (the prefix `/api/v1/` and the query are left out). */
export interface Call {
  method: string;
  path: string;
  query: string;
  body: unknown;
}

export type Answer = { status: number; body?: unknown };
export type Answers = Record<string, Answer | ((call: Call) => Answer | Promise<Answer>)>;

export function reply({ status, body }: Answer): Response {
  return {
    ok: status < 400,
    status,
    headers: new Headers({ 'Content-Type': 'application/json' }),
    json: async () => body,
    blob: async () => new Blob([]),
  } as unknown as Response;
}

/** A fake `fetch` by `METHOD path`; what the test did not answer is a 404 of the API. */
export function recordingFetch(answers: Answers) {
  const calls: Call[] = [];
  const impl = jest.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = new URL(String(input), 'http://api');
    const call: Call = {
      method: init.method ?? 'GET',
      path: url.pathname.replace('/api/v1/', ''),
      query: url.search,
      body: typeof init.body === 'string' ? JSON.parse(init.body) : undefined,
    };
    calls.push(call);
    const answer = answers[`${call.method} ${call.path}`];
    if (answer === undefined) {
      return reply({ status: 404, body: { code: 'NOT_FOUND' } });
    }
    return reply(typeof answer === 'function' ? await answer(call) : answer);
  });
  return { impl: impl as unknown as typeof fetch, calls };
}

export function standingAnswer(standing: StandingAnswer): Answers[string] {
  switch (standing) {
    case 'never':
      return () => new Promise<Answer>(() => undefined);
    case 'terms':
      return { status: 403, body: { code: 'TERMS_REACCEPTANCE_REQUIRED' } };
    case 'down':
      return { status: 503, body: { code: 'SERVICE_UNAVAILABLE' } };
    default:
      return { status: 200, body: standing };
  }
}

/** Mounts the page with the providers of the root layout; the caller puts the token and the clock. */
export async function mountPage(
  page: ReactNode,
  wrap: (page: ReactNode) => ReactNode = (p) => p,
  pickWallet?: () => Promise<WalletPort | null>,
) {
  const view = render(
    <ApiProvider apiOrigin="http://api">
      <SessionProvider readStanding>
        <LiveChannelProvider>
          <SaleToSignProvider pickWallet={pickWallet}>{wrap(page)}</SaleToSignProvider>
        </LiveChannelProvider>
      </SessionProvider>
    </ApiProvider>,
  );
  await act(async () => void (await jest.advanceTimersByTimeAsync(0)));
  await act(async () => void (await jest.advanceTimersByTimeAsync(0)));
  return view;
}

const UUID = '[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}';

/** The list of the API itself (`AccountStandingRoutes.java`), so the two can never drift apart (NFR4.3). */
export function openRoutes(): (call: Call) => boolean {
  const source = readFileSync(
    join(
      process.cwd(),
      '../api/src/main/java/com/memetrade/identity/web/AccountStandingRoutes.java',
    ),
    'utf8',
  );
  const routes = [...source.matchAll(/route\("([A-Z]+)", "([^"]+)"\)/g)].map(
    ([, method, template]) => ({
      method,
      path: new RegExp(
        `^${String(template).replaceAll('{id}', UUID).replaceAll('{any}', '[^/]+')}$`,
      ),
    }),
  );
  if (routes.length < 20) {
    throw new Error('AccountStandingRoutes.java no longer has the expected shape');
  }
  return (call) =>
    (call.method === 'GET' && call.path.startsWith('legal/')) ||
    routes.some((route) => route.method === call.method && route.path.test(call.path));
}
