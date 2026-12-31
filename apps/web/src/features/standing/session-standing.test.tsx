import { act, render, screen } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import type { AccountStanding, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { useSession } from '@/features/auth/SessionProvider';
import { fakeApi, LEGAL_CURRENT, Providers, SESSION } from '@/features/auth/test-support';
import { ReacceptanceScreen } from '@/features/reacceptance/ReacceptanceScreen';
import type { Standing } from '@/features/standing/standing';

/**
 * 261229-cadastro-usuario U5, Step 3, written before the code (F1, F2, F8; SD-1, PD-1; NFR4.2, NFR7.1): the standing of
 * the account in the session. The API of the tests is a double and the clock is Jest's.
 */
const replace = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/',
}));

const ACTIVE: AccountStanding = { state: 'ACTIVE', refusalReason: null };
const PENDING: AccountStanding = { state: 'REGISTRATION_PENDING', refusalReason: null };

let session: ReturnType<typeof useSession>;

function Probe() {
  session = useSession();
  return (
    <p data-testid="probe">
      {session.status}/{session.standing?.kind ?? 'none'}
      {session.standing?.kind === 'refused' ? `:${session.standing.reason}` : ''}
    </p>
  );
}

/** An answer of the API that the test gives when it wants. */
function deferred<T>() {
  let resolve!: (value: T) => void;
  let reject!: (failure: unknown) => void;
  const promise = new Promise<T>((yes, no) => {
    resolve = yes;
    reject = no;
  });
  return { promise, resolve, reject };
}

const flush = () => act(async () => void (await jest.advanceTimersByTimeAsync(0)));

async function open(api: GuestApi, { readStanding = true } = {}) {
  tokenStore.set('token-1');
  const view = render(
    <Providers api={api} readStanding={readStanding}>
      <Probe />
    </Providers>,
  );
  await flush();
  return view;
}

const probe = () => screen.getByTestId('probe').textContent;

describe('the standing of the account in the session', () => {
  beforeEach(() => {
    jest.useFakeTimers();
    replace.mockReset();
    tokenStore.clear();
  });
  afterEach(() => {
    jest.useRealTimers();
    tokenStore.clear();
  });

  it.each<[string, () => Promise<AccountStanding>, string]>([
    ['ACTIVE', async () => ACTIVE, 'active'],
    ['REGISTRATION_PENDING', async () => PENDING, 'pending'],
    [
      'REGISTRATION_REFUSED by age',
      async () => ({ state: 'REGISTRATION_REFUSED', refusalReason: 'UNDERAGE' }),
      'refused:UNDERAGE',
    ],
    [
      'REGISTRATION_REFUSED with a reason the app does not know',
      async () => ({ state: 'REGISTRATION_REFUSED', refusalReason: 'NEW_REASON' as never }),
      'refused:NOT_ACCEPTED',
    ],
    ['BLOCKED', async () => ({ state: 'BLOCKED', refusalReason: null }), 'blocked'],
    [
      'the 403 of the new acceptance',
      async () => {
        throw new ApiError(403, 'TERMS_REACCEPTANCE_REQUIRED');
      },
      'acceptance',
    ],
    [
      'a 503',
      async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      },
      'unread',
    ],
  ])('%s gives its standing', async (_name, getAccountStanding, expected) => {
    await open(fakeApi({ getAccountStanding: jest.fn(getAccountStanding) }));

    expect(probe()).toBe(`authenticated/${expected}`);
  });

  it('keeps the session "checking" until the answer, for 3 seconds at most, and drops a late one', async () => {
    const answer = deferred<AccountStanding>();
    await open(fakeApi({ getAccountStanding: jest.fn(() => answer.promise) }));

    expect(probe()).toBe('checking/none');
    expect(session.signedIn).toBe(true);
    await act(async () => void (await jest.advanceTimersByTimeAsync(2_999)));
    expect(probe()).toBe('checking/none');
    await act(async () => void (await jest.advanceTimersByTimeAsync(1)));
    expect(probe()).toBe('authenticated/unread');

    await act(async () => answer.resolve(PENDING));
    expect(probe()).toBe('authenticated/unread');
  });

  it('reads once per session, even when the token is renewed', async () => {
    const api = fakeApi();
    await open(api);

    act(() => tokenStore.set('token-2'));
    await flush();

    expect(api.getAccountStanding).toHaveBeenCalledTimes(1);
  });

  it('several requests of a new reading become one, and the session never goes back to "checking"', async () => {
    const second = deferred<AccountStanding>();
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(ACTIVE)
      .mockReturnValueOnce(second.promise);
    await open(fakeApi({ getAccountStanding }));

    await act(async () => {
      void session.refreshStanding();
      void session.refreshStanding();
      void session.refreshStanding();
    });
    expect(probe()).toBe('authenticated/active');
    await act(async () => second.resolve(PENDING));

    expect(getAccountStanding).toHaveBeenCalledTimes(2);
    expect(probe()).toBe('authenticated/pending');
  });

  it('after an acceptance a new reading starts and the old one in progress is ignored', async () => {
    const old = deferred<AccountStanding>();
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(PENDING)
      .mockReturnValueOnce(old.promise)
      .mockResolvedValueOnce(ACTIVE);
    await open(fakeApi({ getAccountStanding }));

    await act(async () => {
      void session.refreshStanding();
      await session.refreshStanding({ fresh: true });
    });
    expect(probe()).toBe('authenticated/active');
    await act(async () => old.resolve(PENDING));

    expect(getAccountStanding).toHaveBeenCalledTimes(3);
    expect(probe()).toBe('authenticated/active');
  });

  it('a failed new reading keeps the last standing known', async () => {
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(PENDING)
      .mockRejectedValueOnce(new ApiError(0, 'NETWORK'));
    await open(fakeApi({ getAccountStanding }));

    let answered: Standing | null = null;
    await act(async () => {
      answered = await session.refreshStanding();
    });

    expect(answered).toEqual({ kind: 'pending' });
    expect(probe()).toBe('authenticated/pending');
  });

  it('the answer of the sending counts at once and stays when its confirmation fails', async () => {
    const confirmation = deferred<AccountStanding>();
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(PENDING)
      .mockReturnValueOnce(confirmation.promise);
    await open(fakeApi({ getAccountStanding }));

    act(() => session.reportStanding({ kind: 'active' }));
    expect(probe()).toBe('authenticated/active');
    await act(async () => confirmation.reject(new ApiError(503, 'SERVICE_UNAVAILABLE')));

    expect(getAccountStanding).toHaveBeenCalledTimes(2);
    expect(probe()).toBe('authenticated/active');
  });

  it('the API wins when the confirmation still says pending', async () => {
    const getAccountStanding = jest.fn(async () => PENDING);
    await open(fakeApi({ getAccountStanding }));

    act(() => session.reportStanding({ kind: 'active' }));
    await flush();

    expect(probe()).toBe('authenticated/pending');
  });

  it('signing out and entering with another account forgets everything, and a late answer is thrown away', async () => {
    const late = deferred<AccountStanding>();
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(PENDING)
      .mockReturnValueOnce(late.promise)
      .mockResolvedValueOnce(ACTIVE);
    await open(fakeApi({ getAccountStanding }));

    await act(async () => {
      void session.refreshStanding();
      await session.signOut();
    });
    expect(probe()).toBe('anonymous/none');
    await act(async () => late.resolve(PENDING));
    expect(probe()).toBe('anonymous/none');

    act(() => session.signIn(SESSION));
    expect(probe()).toBe('checking/none');
    await flush();
    expect(probe()).toBe('authenticated/active');
  });

  it('a 401 of the reading follows the path of the expired session of today', async () => {
    await open(
      fakeApi({
        getAccountStanding: jest.fn(async () => {
          throw new ApiError(401, 'UNAUTHENTICATED');
        }),
      }),
    );

    expect(probe()).toBe('expired/none');
    expect(tokenStore.get()).toBeNull();
  });

  it('a screen alone, without the reading turned on, counts as active and reads nothing', async () => {
    const api = fakeApi();
    await open(api, { readStanding: false });

    expect(probe()).toBe('authenticated/active');
    expect(api.getAccountStanding).not.toHaveBeenCalled();
  });
});

describe('the new acceptance waits for the standing before it leaves', () => {
  beforeEach(() => {
    jest.useFakeTimers();
    replace.mockReset();
    tokenStore.set('token-1');
  });
  afterEach(() => {
    jest.useRealTimers();
    tokenStore.clear();
  });

  async function accept(afterAcceptance: Promise<AccountStanding>) {
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockRejectedValueOnce(new ApiError(403, 'TERMS_REACCEPTANCE_REQUIRED'))
      .mockReturnValueOnce(afterAcceptance);
    render(
      <Providers api={fakeApi({ getAccountStanding })} readStanding>
        <ReacceptanceScreen returnTo="/bots" initialDocuments={LEGAL_CURRENT} newKey={() => 'k'} />
        <Probe />
      </Providers>,
    );
    await flush();
    act(() => screen.getByTestId('reacceptance-accept-terms').click());
    act(() => screen.getByTestId('reacceptance-accept-risk').click());
    await act(async () => screen.getByTestId('reacceptance-accept').click());
    await flush();
  }

  it('goes back to where the person was only after the new reading, with an active account', async () => {
    const answer = deferred<AccountStanding>();
    await accept(answer.promise);

    expect(replace).not.toHaveBeenCalled();
    await act(async () => answer.resolve(ACTIVE));
    await flush();

    expect(replace).toHaveBeenCalledWith('/bots');
  });

  it('goes back with the app complete and its notice when the new reading fails', async () => {
    await accept(Promise.reject(new ApiError(0, 'NETWORK')));

    expect(replace).toHaveBeenCalledWith('/bots');
    expect(probe()).toBe('authenticated/unread');
  });

  it('goes to the registration when it is still missing', async () => {
    await accept(Promise.resolve(PENDING));

    expect(replace).toHaveBeenCalledTimes(1);
    expect(replace).toHaveBeenCalledWith('/cadastro');
  });
});
