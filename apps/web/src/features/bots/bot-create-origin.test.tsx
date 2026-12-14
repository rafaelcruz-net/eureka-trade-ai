import { render, waitFor } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { safeOrigin } from '@/features/auth/origin';
import { BotCreate, botCreateOrigin } from '@/features/bots/BotCreate';

const replace = jest.fn();
let search = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => search,
  useParams: () => ({}),
}));

const MINT = 'TestMintSearch111111111111111111111111111111';

beforeEach(() => {
  replace.mockReset();
  tokenStore.clear();
  search = new URLSearchParams();
});

/**
 * 261213-canvas-fidelity U2 (C6; BR4.5, NFR15.4; founder decision Q7): "Criar bot PAPER com este token" opens
 * /bots/new?chain=..&mint=..; without a session, or with an expired one, the entry receives that origin with only chain
 * and mint, and the return after the sign in keeps them.
 */
describe('the origin of /bots/new', () => {
  it('keeps only chain and mint, encoded, and nothing else of the address', () => {
    expect(botCreateOrigin(new URLSearchParams())).toBe('/bots/new');
    expect(botCreateOrigin(null)).toBe('/bots/new');
    expect(
      botCreateOrigin(
        new URLSearchParams({ chain: 'solana', mint: MINT, other: 'x', origem: '/admin' }),
      ),
    ).toBe(`/bots/new?chain=solana&mint=${MINT}`);
    expect(botCreateOrigin(new URLSearchParams({ mint: 'a&b=c' }))).toBe(
      '/bots/new?mint=a%26b%3Dc',
    );
  });

  it('the origin with the token is a valid return, and its value is the one received', () => {
    const origin = botCreateOrigin(new URLSearchParams({ chain: 'solana', mint: MINT }));

    expect(safeOrigin(origin)).toBe(origin);
    expect(safeOrigin(encodeURIComponent(origin))).toBe('/');
  });

  it('without a session the entry receives the origin with the query', async () => {
    search = new URLSearchParams({ chain: 'solana', mint: MINT });
    render(
      <Providers api={fakeApi()}>
        <BotCreate timeZone="UTC" />
      </Providers>,
    );

    await waitFor(() =>
      expect(replace).toHaveBeenCalledWith(
        `/entrar?${new URLSearchParams({ origem: `/bots/new?chain=solana&mint=${MINT}` }).toString()}`,
      ),
    );
  });

  it('with an expired session the entry receives the origin with the query and the notice', async () => {
    search = new URLSearchParams({ chain: 'solana', mint: MINT });
    tokenStore.set('access-token-value');
    render(
      <Providers
        api={fakeApi({
          listStrategyTemplates: jest.fn().mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED')),
          getRealEligibility: jest.fn(async () => ({ available: true })),
        })}
      >
        <BotCreate timeZone="UTC" />
      </Providers>,
    );

    await waitFor(() =>
      expect(replace).toHaveBeenCalledWith(
        `/entrar?${new URLSearchParams({
          origem: `/bots/new?chain=solana&mint=${MINT}`,
          expirada: '1',
        }).toString()}`,
      ),
    );
  });
});
