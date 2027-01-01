import { act, fireEvent, render, screen } from '@testing-library/react';
import type { AccountStanding, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { Providers } from '@/features/auth/test-support';
import { ExitOrders } from '@/features/real/exits/ExitOrders';
import { ExitWithdraw } from '@/features/real/exits/ExitWithdraw';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import {
  MAIN_ADDRESS,
  MINT,
  orderDto,
  problem,
  realApi,
  walletDto,
  withdrawalDto,
} from '@/features/real/test-support';

/**
 * 261229-cadastro-usuario U5, Step 10, written right after the screens (F7; PD-4; NFR5.3, NFR5.6; US3.2, US3.3): the
 * withdrawal and the orders of who can only leave, screens 20 and 21.
 */
const replace = jest.fn();
const router = { replace, push: replace };
let params = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => params,
  usePathname: () => '/real/ordens',
}));

const PENDING: AccountStanding = { state: 'REGISTRATION_PENDING', refusalReason: null };
const BLOCKED: AccountStanding = { state: 'BLOCKED', refusalReason: null };

function exit(id: string, state: string) {
  return {
    conditionalOrderId: id,
    positionMint: MINT,
    kind: 'OCO' as const,
    stopPriceUsd: '0.00008',
    takeProfitPriceUsd: '0.00015',
    amountBaseUnits: '5000',
    state,
    needsUserCancellation: false,
    createdAt: '2026-11-17T12:00:00Z',
  } as never;
}

async function advance(ms: number) {
  await act(async () => void (await jest.advanceTimersByTimeAsync(ms)));
}

async function mount(
  shown: React.ReactNode,
  overrides: Partial<GuestApi> = {},
  standing: AccountStanding = PENDING,
) {
  const api = realApi({
    getAccountStanding: jest.fn(async () => standing),
    ...overrides,
  });
  render(
    <Providers api={api} readStanding>
      <SaleToSignProvider>{shown}</SaleToSignProvider>
    </Providers>,
  );
  await advance(0);
  await advance(0);
  return api;
}

beforeEach(() => {
  jest.useFakeTimers();
  replace.mockReset();
  params = new URLSearchParams();
  tokenStore.set('token-1');
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('screen 20: the withdrawal', () => {
  it.each<[string, AccountStanding, Parameters<typeof walletDto>[0]]>([
    ['pending', PENDING, {}],
    ['refused', { state: 'REGISTRATION_REFUSED', refusalReason: 'UNDERAGE' }, {}],
    ['blocked', BLOCKED, {}],
    ['pending, with the kill switch on', PENDING, { pausedReason: 'KILL_SWITCH' }],
  ])(
    'withdraws to the main wallet with the account %s, without reading the release',
    async (_name, standing, wallet) => {
      const api = await mount(
        <ExitWithdraw newKey={() => 'key-1'} />,
        {
          getBotWallet: jest.fn(async () => walletDto(wallet)),
          getRealRelease: jest.fn(async () => {
            throw problem(403, 'REAL_DISABLED');
          }),
          requestRealWithdrawal: jest.fn(async () => withdrawalDto()),
        },
        standing,
      );

      expect(screen.queryByTestId('real-deposit')).toBeNull();
      expect(screen.getByTestId('real-withdraw-destination')).toHaveTextContent('Main…1111');
      fireEvent.click(screen.getByTestId('real-withdraw-all'));
      expect(screen.getByTestId('real-withdraw-confirm')).toHaveTextContent('Main…1111');
      fireEvent.click(screen.getByTestId('real-withdraw-confirm-submit'));
      await advance(0);

      expect(api.requestRealWithdrawal).toHaveBeenCalledWith({ amount: { all: true } }, 'key-1');
      expect(JSON.stringify(api.requestRealWithdrawal.mock.calls)).not.toContain(MAIN_ADDRESS);
      expect(api.getRealRelease).not.toHaveBeenCalled();
      expect(api.getRealPnl).not.toHaveBeenCalled();
    },
  );

  it('what "Vender tudo e sacar" could not sell comes from the positions', async () => {
    const listRealWithdrawals = jest
      .fn()
      .mockResolvedValueOnce({ items: [], total: 0 })
      .mockResolvedValue({ items: [withdrawalDto({ kind: 'TOTAL' })], total: 1 });
    const api = await mount(<ExitWithdraw newKey={() => 'key-1'} />, {
      startRealLiquidation: jest.fn(async () => ({}) as never),
      listRealWithdrawals,
      listRealPositions: jest.fn(async () => ({
        items: [{ mint: MINT, quantity: '1200.5', symbol: null }],
      })),
    });

    fireEvent.click(screen.getByTestId('real-sell-all'));
    fireEvent.click(screen.getByTestId('real-withdraw-confirm-submit'));
    await advance(0);
    await advance(3_000);

    expect(screen.getByTestId('real-sell-all-partial')).toHaveTextContent('Test…1111: 1.200,5');
    expect(api.getRealPnl).not.toHaveBeenCalled();
  });

  it('an unreadable wallet offers "Tentar de novo" and stays on the screen', async () => {
    const getBotWallet = jest.fn(async () => {
      throw problem(503, 'SERVICE_UNAVAILABLE');
    });
    await mount(<ExitWithdraw />, { getBotWallet });
    expect(screen.getByTestId('real-wallet-error')).toBeInTheDocument();
    expect(screen.getByTestId('exit-nav-withdraw-link')).toBeInTheDocument();
    expect(replace).not.toHaveBeenCalled();
  });

  it.each<[string, React.ReactNode, AccountStanding, string]>([
    ['withdrawal', <ExitWithdraw key="w" />, PENDING, '/cadastro'],
    ['orders', <ExitOrders key="o" />, PENDING, '/cadastro'],
    ['withdrawal', <ExitWithdraw key="bw" />, BLOCKED, '/conta-bloqueada'],
    ['orders', <ExitOrders key="bo" />, BLOCKED, '/conta-bloqueada'],
  ])(
    'without a bot wallet the %s goes back to the list of the standing',
    async (_name, shown, standing, home) => {
      await mount(
        shown,
        {
          getBotWallet: jest.fn(async () => {
            throw problem(404, 'NOT_FOUND');
          }),
        },
        standing,
      );

      expect(replace.mock.calls).toEqual([[home]]);
    },
  );
});

describe('screen 21: the orders and the automatic exits', () => {
  it('opens on the orders of today, without the fiscal export', async () => {
    params = new URLSearchParams('aba=outra');
    const api = await mount(<ExitOrders timeZone="UTC" />, {
      listRealOrders: jest.fn(async () => ({ items: [orderDto()], total: 1 })),
    });

    expect(screen.getByTestId('real-orders-tab-orders')).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByTestId('real-orders-table')).toBeInTheDocument();
    expect(screen.queryByText(/exporta/i)).toBeNull();
    expect(api.getRealRelease).not.toHaveBeenCalled();
  });

  it('"Ver saídas" opens on "Condicionais", even with the wallet unreadable', async () => {
    params = new URLSearchParams('aba=condicionais');
    await mount(<ExitOrders timeZone="UTC" />, {
      getBotWallet: jest.fn(async () => {
        throw problem(503, 'SERVICE_UNAVAILABLE');
      }),
      listRealConditionals: jest.fn(async () => ({ items: [exit('a', 'OPEN')], total: 1 })),
    });

    expect(screen.getByTestId('real-orders-tab-conditionals')).toHaveAttribute(
      'aria-selected',
      'true',
    );
    expect(screen.getByTestId('real-exits-cancel-a')).toBeInTheDocument();
    expect(replace).not.toHaveBeenCalled();
  });

  it('after "Cancelar saída" the list is read until the exit ends, and then no more', async () => {
    params = new URLSearchParams('aba=condicionais');
    const states = ['OPEN', 'CANCELLING', 'CANCELLED'];
    const listRealConditionals = jest.fn(async () => ({
      items: [exit('a', states.length > 1 ? (states.shift() as string) : 'CANCELLED')],
      total: 1,
    }));
    await mount(<ExitOrders timeZone="UTC" newKey={() => 'key-1'} />, {
      listRealConditionals,
      cancelRealConditional: jest.fn(async () => exit('a', 'CANCELLING')),
    });

    fireEvent.click(screen.getByTestId('real-exits-cancel-a'));
    fireEvent.click(screen.getByTestId('real-exits-cancel-confirm-submit'));
    await advance(0);
    expect(screen.getByTestId('real-exits-state-a')).toHaveTextContent('Cancelando');
    await advance(3_000);
    expect(screen.getByTestId('real-exits-state-a')).toHaveTextContent('Cancelando');
    await advance(3_000);
    expect(screen.getByTestId('real-exits-state-a')).toHaveTextContent('Cancelada');

    const reads = listRealConditionals.mock.calls.length;
    await advance(60_000);
    expect(listRealConditionals).toHaveBeenCalledTimes(reads);
  });

  it('after 2 minutes it says so, stops reading and offers "Atualizar"', async () => {
    params = new URLSearchParams('aba=condicionais');
    const listRealConditionals = jest.fn(async () => ({
      items: [exit('a', 'CANCELLING')],
      total: 1,
    }));
    await mount(<ExitOrders timeZone="UTC" />, { listRealConditionals });

    await advance(121_000);
    expect(screen.getByTestId('real-exits-still-cancelling')).toHaveTextContent(
      'A saída ainda está sendo cancelada.',
    );
    const reads = listRealConditionals.mock.calls.length;
    expect(reads).toBeLessThanOrEqual(41);
    await advance(60_000);
    expect(listRealConditionals).toHaveBeenCalledTimes(reads);

    fireEvent.click(screen.getByTestId('real-exits-refresh'));
    await advance(0);
    expect(listRealConditionals).toHaveBeenCalledTimes(reads + 1);
    expect(screen.queryByTestId('real-exits-still-cancelling')).toBeNull();
  });
});
