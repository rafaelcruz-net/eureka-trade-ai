import { act, render, screen } from '@testing-library/react';
import { useEffect } from 'react';
import { ApiProvider, useApi, useQuietApi } from '@/lib/api/ApiProvider';
import type { AccountStanding, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { SessionProvider, useSession } from '@/features/auth/SessionProvider';
import { createStreamClient } from '@/features/dashboard/stream-client';
import { fakeChannel, fakeFetch, response } from '@/features/dashboard/test-support';
import { LiveChannelProvider, useLiveChannel } from '@/features/live/LiveChannelProvider';

/**
 * 261229-cadastro-usuario U5, Step 4, written before the code (F9; SD-2; NFR5.5): a call refused because of the standing
 * of the account asks for ONE new reading of the standing, whatever the screen and whichever of the two API instances
 * made the call; the live channel treats the refusal as its end. Real API client over a fake `fetch`.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const ACTIVE: AccountStanding = { state: 'ACTIVE', refusalReason: null };
const PENDING: AccountStanding = { state: 'REGISTRATION_PENDING', refusalReason: null };
const CODES = ['REGISTRATION_REQUIRED', 'REGISTRATION_REFUSED', 'ACCOUNT_BLOCKED'] as const;

let standing: AccountStanding;
let refusal: string;
let readings: number;
let main: GuestApi;
let quiet: GuestApi;
let session: ReturnType<typeof useSession>;

function json(status: number, body: unknown): Response {
  return {
    ok: status < 400,
    status,
    headers: new Headers({ 'Content-Type': 'application/json' }),
    json: async () => body,
  } as unknown as Response;
}

function Probe() {
  main = useApi();
  quiet = useQuietApi();
  session = useSession();
  return <p data-testid="standing">{session.standing?.kind ?? 'none'}</p>;
}

function Demand() {
  const { acquire, status } = useLiveChannel();
  useEffect(() => acquire(), [acquire]);
  return <p data-testid="channel">{status.state}</p>;
}

const tick = (ms = 0) => act(async () => void (await jest.advanceTimersByTimeAsync(ms)));

async function open(channel?: typeof fetch) {
  render(
    <ApiProvider apiOrigin="http://api">
      <SessionProvider readStanding>
        <LiveChannelProvider fetchImpl={channel}>
          <Probe />
          {channel && <Demand />}
        </LiveChannelProvider>
      </SessionProvider>
    </ApiProvider>,
  );
  await tick();
}

const refused = (call: Promise<unknown>) =>
  call.then(
    () => 'answered',
    () => 'refused',
  );

const originalFetch = global.fetch;

beforeEach(() => {
  jest.useFakeTimers();
  tokenStore.set('token-1');
  standing = ACTIVE;
  refusal = 'REGISTRATION_REQUIRED';
  readings = 0;
  global.fetch = jest.fn(async (input: RequestInfo | URL) => {
    const url = String(input);
    if (url.endsWith('/account-standing')) {
      readings += 1;
      return json(200, standing);
    }
    if (url.endsWith('/auth/logout')) {
      return json(204, undefined);
    }
    return json(403, { code: refusal });
  }) as unknown as typeof fetch;
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
  global.fetch = originalFetch;
});

describe('a call refused because of the standing', () => {
  it.each(CODES)('%s asks for one new reading, for several calls together', async (code) => {
    refusal = code;
    await open();
    standing = PENDING;

    const results = await act(async () =>
      Promise.all([
        refused(main.getAccount()),
        refused(main.listStrategyTemplates()),
        refused(main.getDefaultFilter()),
      ]),
    );
    await tick();

    expect(results).toEqual(['refused', 'refused', 'refused']);
    expect(readings).toBe(2);
    expect(screen.getByTestId('standing')).toHaveTextContent('pending');
  });

  it.each(CODES)(
    '%s of a signature, through the API without handlers, asks for it too',
    async (code) => {
      refusal = code;
      await open();
      standing = PENDING;

      await act(async () =>
        refused(quiet.submitRealSignedTransaction('o1', { signedTransactionBase64: 'AA==' }, 'k')),
      );
      await tick();

      expect(readings).toBe(2);
      expect(screen.getByTestId('standing')).toHaveTextContent('pending');
    },
  );

  it('is ignored in the 5 seconds after a new reading that says active, and counts again later', async () => {
    await open();
    await act(async () => refused(main.getAccount()));
    await tick();
    expect(readings).toBe(2);

    await tick(4_999);
    await act(async () => refused(main.getAccount()));
    await tick();
    expect(readings).toBe(2);

    await tick(1);
    await act(async () => refused(main.getAccount()));
    await tick();
    expect(readings).toBe(3);
  });

  it('an API that answers in two ways never makes the app go back and forth', async () => {
    await open();
    const seen = new Set<string>();

    // 60 s of refused calls, one per second, with the standing always active.
    for (let second = 0; second < 60; second += 1) {
      await act(async () => refused(main.getAccount()));
      await tick(1_000);
      seen.add(screen.getByTestId('standing').textContent ?? '');
    }

    expect([...seen]).toEqual(['active']);
    expect(readings).toBeLessThanOrEqual(1 + 12);
  });

  it('any other 403 asks for nothing', async () => {
    refusal = 'FORBIDDEN_ROLE';
    await open();

    await act(async () => refused(main.getAccount()));
    await tick();

    expect(readings).toBe(1);
  });

  it('after signing out a late refusal reads nothing', async () => {
    await open();
    await act(async () => session.signOut());

    await act(async () => refused(main.getAccount()));
    await tick();

    expect(readings).toBe(1);
    expect(screen.getByTestId('standing')).toHaveTextContent('none');
  });
});

describe('the live channel and the standing', () => {
  function refusedOpening(code: string): Response {
    const answer = response(403, {}, null) as unknown as { json: () => Promise<unknown> };
    answer.json = async () => ({ code });
    return answer as unknown as Response;
  }

  it.each(CODES)('%s at the opening ends the channel, without another attempt', async (code) => {
    const onStandingRefusal = jest.fn();
    const onStatus = jest.fn();
    const net = fakeFetch();
    net.respond(refusedOpening(code));
    const channel = createStreamClient({
      url: 'http://api/stream',
      getToken: () => 'token-1',
      renew: async () => true,
      onEvent: jest.fn(),
      onStatus,
      onSessionExpired: jest.fn(),
      onStandingRefusal,
      fetchImpl: net.impl,
    });

    channel.start();
    await jest.advanceTimersByTimeAsync(120_000);

    expect(net.requests).toHaveLength(1);
    expect(onStandingRefusal).toHaveBeenCalledTimes(1);
    expect(onStatus).toHaveBeenLastCalledWith({ state: 'CLOSED', outdated: false });
  });

  it('a refused opening asks for the new reading of the standing', async () => {
    const net = fakeFetch();
    net.respond(refusedOpening('REGISTRATION_REQUIRED'));
    tokenStore.set('token-1');
    const opening = open(net.impl);
    standing = ACTIVE;
    await opening;
    await tick();

    expect(readings).toBe(2);
    expect(net.requests).toHaveLength(1);
  });

  it('never opens for a person who can only leave, and closes when the standing changes', async () => {
    const channel = fakeChannel();
    const net = fakeFetch();
    net.respond(channel.response);
    await open(net.impl);
    expect(screen.getByTestId('channel')).toHaveTextContent('OPEN');

    standing = PENDING;
    await act(async () => void (await session.refreshStanding()));
    await tick(120_000);

    expect(screen.getByTestId('channel')).toHaveTextContent('CLOSED');
    expect(net.requests).toHaveLength(1);
  });
});
