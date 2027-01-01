import { act, cleanup, screen } from '@testing-library/react';
import type { ComponentType } from 'react';
import { EXITS_BOT_PATH, exitsRoute, type ExitsCase } from '../../../e2e-captures/exits-answers';
import { walletDto } from '@/features/real/test-support';
import { mountPage } from '@/features/standing/test-support';
import { tokenStore } from '@/lib/auth/token-store';

/**
 * 261229-cadastro-usuario U5, Step 13 (NFR11.6): the capture suite runs only in its own workflow, at the end of the
 * intent. This checks here that the simulated answers it uses really open each of the eight screens (U7: the
 * blocked account).
 */
let params = new URLSearchParams();
const botId = EXITS_BOT_PATH.replace('/bots/', '');

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => params,
  usePathname: () => '/cadastro',
  useParams: () => ({ botId }),
  redirect: jest.fn(),
}));

const PENDING = { state: 'REGISTRATION_PENDING', refusalReason: null } as const;
const REFUSED = { state: 'REGISTRATION_REFUSED', refusalReason: 'NOT_ACCEPTED' } as const;
const BLOCKED = { state: 'BLOCKED', refusalReason: null } as const;
const originalFetch = global.fetch;

/** The handler of the captures behind the `fetch` of the test, instead of a browser. */
function answering(now: ExitsCase): typeof fetch {
  const handler = exitsRoute(now, walletDto());
  return (async (input: RequestInfo | URL, init?: RequestInit) => {
    let answer = { status: 503, body: '{}', contentType: 'application/json' };
    await handler({
      request: () => ({ url: () => String(input), method: () => init?.method ?? 'GET' }),
      continue: async () => undefined,
      abort: async () => undefined,
      fulfill: async (given: typeof answer) => {
        answer = given;
      },
    } as never);
    return {
      ok: answer.status < 400,
      status: answer.status,
      headers: new Headers({ 'content-type': answer.contentType }),
      json: async () => JSON.parse(answer.body) as unknown,
      text: async () => answer.body,
    } as Response;
  }) as typeof fetch;
}

beforeEach(() => {
  jest.useFakeTimers();
  params = new URLSearchParams();
  tokenStore.set('token-1');
});

afterEach(() => {
  cleanup();
  jest.useRealTimers();
  tokenStore.clear();
  global.fetch = originalFetch;
});

it.each<[string, string, ExitsCase, string]>([
  ['W21', '/cadastro', { standing: PENDING, wallet: false, sale: false }, 'exit-no-wallet'],
  ['W22', '/cadastro', { standing: REFUSED, wallet: true, sale: true }, 'exit-sale'],
  ['W23', '/bots', { standing: PENDING, wallet: true, sale: false }, 'exit-bots-list'],
  ['W24', '/bots/[botId]', { standing: PENDING, wallet: true, sale: false }, 'exit-bot-positions'],
  [
    'W25',
    '/real/deposito-saque',
    { standing: PENDING, wallet: true, sale: false },
    'real-withdraw',
  ],
  ['W26', '/real/ordens', { standing: PENDING, wallet: true, sale: true }, 'real-exits-list'],
  ['W27', '/conta', { standing: PENDING, wallet: true, sale: false }, 'data-requests-list'],
  [
    'W33',
    '/conta-bloqueada',
    { standing: BLOCKED, wallet: true, sale: false },
    'exit-withdraw-link',
  ],
])('the answers of %s open its screen', async (_name, address, now, ready) => {
  params = new URLSearchParams(address === '/real/ordens' ? 'aba=condicionais' : '');
  global.fetch = answering(now);
  const { default: Page } = jest.requireActual<{ default: ComponentType }>(
    `../../app${address}/page.tsx`,
  );
  await mountPage(<Page />);
  await act(async () => void (await jest.advanceTimersByTimeAsync(100)));

  expect(screen.getByTestId(ready)).toBeInTheDocument();
  expect(screen.queryAllByTestId('real-signing-banner')).toHaveLength(now.sale ? 1 : 0);
});
