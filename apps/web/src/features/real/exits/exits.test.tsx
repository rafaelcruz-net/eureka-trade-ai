import { act, fireEvent, render, screen } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import type { AccountStanding, GuestApi, RealConditional } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { Providers } from '@/features/auth/test-support';
import { useSession } from '@/features/auth/SessionProvider';
import { ExitActions } from '@/features/real/exits/ExitActions';
import { SaleBanner, SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import {
  MINT,
  orderDto,
  realApi,
  sessionDto,
  signingWallet,
  walletDto,
} from '@/features/real/test-support';

/**
 * 261229-cadastro-usuario U5, Step 7, written right after the code (F5, F7; SD-5, PD-2, PD-3; NFR5.3, NFR5.4, NFR7.3,
 * NFR7.4; US3.2, US3.3): the list of the exits and the search of the sale waiting for the signature.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/cadastro',
}));

const NOW = new Date('2026-11-16T12:00:00Z');
const OLD_SALE = '0dde0000-0000-4000-8000-0000000000c1';
const NEW_SALE = '0dde0000-0000-4000-8000-0000000000c2';
const TOKEN = { mint: MINT, baseUnits: '16260000000', decimals: 6 };

const sale = (realOrderId: string, createdAt: string) =>
  orderDto({ realOrderId, side: 'SELL', createdAt, input: TOKEN });
const purchase = (index: number) =>
  orderDto({
    realOrderId: `0dde0000-0000-4000-8000-0000000000${(index + 16).toString(16)}`,
    createdAt: '2026-11-16T11:59:59Z',
  });

function saleSession(seconds = 8, serverNow = NOW) {
  const base = sessionDto();
  return {
    ...base,
    serverTime: serverNow.toISOString(),
    deadline: new Date(serverNow.getTime() + seconds * 1_000).toISOString(),
    display: { ...base.display, side: 'SELL' as const, input: TOKEN },
  };
}

const conditional = (state: string) => ({ conditionalOrderId: state, state }) as RealConditional;

function SignOut() {
  const { signOut, refreshStanding } = useSession();
  return (
    <>
      <button onClick={() => void signOut()}>sair</button>
      <button onClick={() => void refreshStanding()}>reler</button>
    </>
  );
}

async function advance(ms: number) {
  await act(async () => void (await jest.advanceTimersByTimeAsync(ms)));
}

async function mount(
  overrides: Partial<GuestApi> = {},
  standing: AccountStanding = { state: 'REGISTRATION_REFUSED', refusalReason: 'NOT_ACCEPTED' },
) {
  const api = realApi({ getAccountStanding: jest.fn(async () => standing), ...overrides });
  const wallet = signingWallet();
  const view = render(
    <Providers api={api} readStanding>
      <SaleToSignProvider pickWallet={async () => wallet}>
        <SaleBanner />
        <ExitActions />
        <SignOut />
      </SaleToSignProvider>
    </Providers>,
  );
  await advance(0);
  await advance(0);
  return { ...view, api, wallet };
}

/** A page of waiting orders that a test can change between two looks. */
function waiting(...orders: ReturnType<typeof orderDto>[]) {
  const list = { current: orders };
  return {
    list,
    listRealOrders: jest.fn(async () => ({
      items: list.current,
      total: list.current.length,
    })) as unknown as GuestApi['listRealOrders'],
  };
}

function setVisibility(state: DocumentVisibilityState) {
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => state });
  act(() => void document.dispatchEvent(new Event('visibilitychange')));
}

const banner = () => screen.queryByTestId('real-signing-banner');
const item = (id: string) => screen.queryByTestId(`exit-${id}`);

beforeEach(() => {
  jest.useFakeTimers({ now: NOW });
  tokenStore.set('token-1');
});

afterEach(() => {
  setVisibility('visible');
  jest.useRealTimers();
  tokenStore.clear();
});

describe('ExitActions: what the person can still do', () => {
  it('has the two fixed items from the start, before the wallet answers', async () => {
    await mount({ getBotWallet: jest.fn(() => new Promise<never>(() => undefined)) });

    expect(item('bots')).toBeInTheDocument();
    expect(item('requests')).toBeInTheDocument();
    expect(item('withdraw')).toBeNull();
    expect(item('no-wallet')).toBeNull();
  });

  it('with a wallet, offers the withdrawal and "Vender tudo e sacar", each to its screen', async () => {
    const { api } = await mount();

    expect(screen.getByTestId('exit-withdraw-link')).toHaveAttribute(
      'href',
      '/real/deposito-saque',
    );
    expect(screen.getByTestId('exit-liquidate-link')).toHaveAttribute(
      'href',
      '/real/deposito-saque',
    );
    expect(item('sale')).toBeNull();
    expect(item('cancel')).toBeNull();
    expect(item('orders')).toBeNull();
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
  });

  it('says "sem saldo" only when the API answered that there is no wallet, and looks for nothing', async () => {
    const { api } = await mount({
      getBotWallet: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
    });

    expect(item('no-wallet')).toHaveTextContent('Você não tem saldo no REAL');
    expect(item('withdraw')).toBeNull();
    expect(api.listRealOrders).not.toHaveBeenCalled();
    expect(api.listRealConditionals).not.toHaveBeenCalled();
  });

  it('a failed wallet keeps the withdrawal, still looks for a sale, and reads again when asked', async () => {
    const getBotWallet = jest
      .fn<Promise<ReturnType<typeof walletDto>>, []>()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(walletDto());
    const { api } = await mount({ getBotWallet });

    expect(screen.getByTestId('exit-wallet-failed')).toHaveAttribute('role', 'status');
    expect(item('withdraw')).toBeInTheDocument();
    expect(item('liquidate')).toBeNull();
    expect(item('no-wallet')).toBeNull();
    expect(api.listRealOrders).toHaveBeenCalled();

    fireEvent.click(screen.getByTestId('exit-wallet-retry'));
    await advance(0);
    expect(screen.queryByTestId('exit-wallet-failed')).toBeNull();
    expect(item('liquidate')).toBeInTheDocument();
  });

  it.each(['OPEN', 'PENDING_SIGNATURE'])(
    'offers to cancel an automatic exit in %s, also behind a page of ended ones',
    async (state) => {
      const listRealConditionals = jest
        .fn()
        .mockResolvedValueOnce({ items: [conditional('FILLED')], nextCursor: 'c2', total: 2 })
        .mockResolvedValueOnce({ items: [conditional(state)], total: 2 });
      await mount({ listRealConditionals });

      expect(screen.getByTestId('exit-cancel-link')).toHaveAttribute(
        'href',
        '/real/ordens?aba=condicionais',
      );
    },
  );

  it('a failed search is one item that leads to the orders, never "none"', async () => {
    const listRealConditionals = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({ items: [conditional('OPEN')], total: 1 });
    await mount({ listRealConditionals });

    expect(screen.getByTestId('exit-orders-link')).toHaveAttribute('href', '/real/ordens');
    expect(item('cancel')).toBeNull();

    fireEvent.click(screen.getByTestId('exit-orders-retry'));
    await advance(0);
    expect(item('orders')).toBeNull();
    expect(item('cancel')).toBeInTheDocument();
  });
});

describe('the sale waiting for the signature', () => {
  it('is found behind newer purchases, and the oldest sale comes first', async () => {
    const { listRealOrders } = waiting(
      ...Array.from({ length: 5 }, (_, index) => purchase(index)),
      sale(NEW_SALE, '2026-11-16T11:59:58Z'),
      sale(OLD_SALE, '2026-11-16T11:59:55Z'),
    );
    const getRealSigningSession = jest.fn(async () => saleSession());
    await mount({ listRealOrders, getRealSigningSession });

    expect(listRealOrders).toHaveBeenCalledWith(
      { state: 'QUOTED', limit: 50 },
      { timeoutMs: 2_000, retry: false },
    );
    expect(getRealSigningSession).toHaveBeenCalledTimes(1);
    expect(getRealSigningSession).toHaveBeenCalledWith(OLD_SALE, {
      timeoutMs: 2_000,
      retry: false,
    });
    expect(banner()).toHaveTextContent('Vender');
    expect(item('sale')).toHaveTextContent('1 venda espera a sua assinatura.');
  });

  it('ignores purchases', async () => {
    const { listRealOrders } = waiting(purchase(1));
    const { api } = await mount({ listRealOrders });

    expect(banner()).toBeNull();
    expect(api.getRealSigningSession).not.toHaveBeenCalled();
  });

  it('looks again 2 s after the previous look ended, and asks for the detail once', async () => {
    let answer: (() => void) | null = null;
    const page = { items: [sale(OLD_SALE, '2026-11-16T11:59:55Z')], total: 1 };
    const listRealOrders = jest
      .fn()
      .mockResolvedValueOnce(page)
      .mockImplementationOnce(() => new Promise((resolve) => (answer = () => resolve(page))))
      .mockResolvedValue(page);
    const { api } = await mount({
      listRealOrders,
      getRealSigningSession: jest.fn(async () => saleSession(60)),
    });

    await advance(1_999);
    expect(listRealOrders).toHaveBeenCalledTimes(1);
    await advance(1);
    expect(listRealOrders).toHaveBeenCalledTimes(2);
    await advance(10_000);
    expect(listRealOrders).toHaveBeenCalledTimes(2);

    await act(async () => answer?.());
    await advance(1_999);
    expect(listRealOrders).toHaveBeenCalledTimes(2);
    await advance(1);
    expect(listRealOrders).toHaveBeenCalledTimes(3);
    expect(api.getRealSigningSession).toHaveBeenCalledTimes(1);
  });

  it('a failure keeps the sale on the screen and looks again in 1 s', async () => {
    const { listRealOrders } = waiting(sale(OLD_SALE, '2026-11-16T11:59:55Z'));
    await mount({ listRealOrders, getRealSigningSession: jest.fn(async () => saleSession(60)) });
    jest.mocked(listRealOrders).mockRejectedValueOnce(new ApiError(0, 'TIMEOUT'));

    await advance(2_000);
    expect(listRealOrders).toHaveBeenCalledTimes(2);
    expect(banner()).toBeInTheDocument();
    expect(item('orders')).toBeNull();

    await advance(1_000);
    expect(listRealOrders).toHaveBeenCalledTimes(3);
  });

  it.each([
    ['ahead', 3_600_000],
    ['behind', -3_600_000],
  ])('counts the time of the server with the clock of the browser an hour %s', async (_n, by) => {
    jest.setSystemTime(NOW.getTime() + by);
    const { listRealOrders } = waiting(sale(OLD_SALE, '2026-11-16T11:59:55Z'));
    await mount({ listRealOrders, getRealSigningSession: jest.fn(async () => saleSession(8)) });

    expect(screen.getByTestId('real-signing-countdown')).toHaveTextContent('0:08');
    await advance(3_000);
    expect(screen.getByTestId('real-signing-countdown')).toHaveTextContent('0:05');
  });

  it.each([404, 409])(
    'a detail that says %i moves to the next sale in the same look',
    async (status) => {
      const { listRealOrders } = waiting(
        sale(OLD_SALE, '2026-11-16T11:59:50Z'),
        sale(NEW_SALE, '2026-11-16T11:59:58Z'),
      );
      const getRealSigningSession = jest.fn(async (id: string) => {
        if (id === OLD_SALE) {
          throw new ApiError(status, 'ORDER_NOT_QUOTED');
        }
        return saleSession();
      });
      await mount({ listRealOrders, getRealSigningSession });

      expect(listRealOrders).toHaveBeenCalledTimes(1);
      expect(getRealSigningSession).toHaveBeenLastCalledWith(NEW_SALE, expect.anything());
      expect(banner()).toBeInTheDocument();
    },
  );

  it('a sale that expired leaves the screen and is not offered again', async () => {
    const { listRealOrders } = waiting(sale(OLD_SALE, '2026-11-16T11:59:55Z'));
    await mount({ listRealOrders, getRealSigningSession: jest.fn(async () => saleSession(3)) });

    await advance(3_250);
    expect(banner()).toBeNull();
    expect(screen.getByTestId('real-signing-outcome')).toHaveTextContent(
      'A proposta expirou. Nada foi enviado.',
    );
    await advance(6_000);
    expect(banner()).toBeNull();
  });

  it('a hidden tab stops the search, and showing it looks at once', async () => {
    const { listRealOrders } = waiting();
    await mount({ listRealOrders });
    setVisibility('hidden');

    await advance(30_000);
    expect(listRealOrders).toHaveBeenCalledTimes(1);

    setVisibility('visible');
    await advance(0);
    expect(listRealOrders).toHaveBeenCalledTimes(2);
  });

  it('opens the dialog of today; the open sale is never swapped, and a signed one is not offered again', async () => {
    const orders = waiting(sale(OLD_SALE, '2026-11-16T11:59:55Z'));
    const { api } = await mount({
      listRealOrders: orders.listRealOrders,
      getRealSigningSession: jest.fn(async () => saleSession(60)),
      submitRealSignedTransaction: jest.fn(async () => orderDto({ state: 'SIGNED', side: 'SELL' })),
    });

    fireEvent.click(screen.getByTestId('exit-sale-action'));
    await advance(0);
    expect(screen.getByTestId('real-signing-dialog')).toBeInTheDocument();
    orders.list.current = [sale(NEW_SALE, '2026-11-16T11:59:58Z')];
    await advance(10_000);
    expect(orders.listRealOrders).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByTestId('real-signing-sign'));
    await advance(0);
    expect(api.submitRealSignedTransaction).toHaveBeenCalledWith(
      OLD_SALE,
      expect.anything(),
      expect.any(String),
    );
    expect(screen.queryByTestId('real-signing-dialog')).toBeNull();

    // The API still lists the signed one for a moment: only the other is offered.
    orders.list.current = [sale(OLD_SALE, '2026-11-16T11:59:55Z')];
    await advance(4_000);
    expect(banner()).toBeNull();
  });

  it('a sale that leaves with its dialog open does not stop the search', async () => {
    const orders = waiting(sale(OLD_SALE, '2026-11-16T11:59:58Z'));
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce({ state: 'REGISTRATION_PENDING', refusalReason: null })
      .mockResolvedValue({ state: 'REGISTRATION_REFUSED', refusalReason: 'NOT_ACCEPTED' });
    await mount({
      listRealOrders: orders.listRealOrders,
      getRealSigningSession: jest.fn(async () => saleSession()),
      getAccountStanding,
    });
    fireEvent.click(screen.getByTestId('real-signing-view'));
    await advance(0);
    expect(screen.getByTestId('real-signing-dialog')).toBeInTheDocument();
    const looks = jest.mocked(orders.listRealOrders).mock.calls.length;

    fireEvent.click(screen.getByText('reler'));
    await advance(0);
    await advance(0);

    expect(jest.mocked(orders.listRealOrders).mock.calls.length).toBeGreaterThan(looks);
    expect(banner()).toBeInTheDocument();
    expect(screen.queryByTestId('real-signing-dialog')).toBeNull();
  });

  it('a refused sale is not offered again', async () => {
    const { listRealOrders } = waiting(sale(OLD_SALE, '2026-11-16T11:59:55Z'));
    await mount({
      listRealOrders,
      getRealSigningSession: jest.fn(async () => saleSession(60)),
      rejectRealSigning: jest.fn(async () => orderDto({ state: 'CANCELLED', side: 'SELL' })),
    });

    fireEvent.click(screen.getByTestId('real-signing-view'));
    await advance(0);
    fireEvent.click(screen.getByTestId('real-signing-reject'));
    await advance(4_000);

    expect(banner()).toBeNull();
    expect(item('sale')).toBeNull();
  });

  it('who does not sign each order is asked nothing, and neither is who has the app complete', async () => {
    const automatic = await mount({
      getBotWallet: jest.fn(async () => walletDto({ mode: 'AUTO_FULL' })),
    });
    await advance(10_000);
    expect(automatic.api.listRealOrders).not.toHaveBeenCalled();
    automatic.unmount();

    const complete = await mount({}, { state: 'ACTIVE', refusalReason: null });
    await advance(10_000);
    expect(complete.api.getBotWallet).not.toHaveBeenCalled();
    expect(complete.api.listRealOrders).not.toHaveBeenCalled();
  });

  it('throws away the wallet and the sale that arrive after the sign-out', async () => {
    let answerWallet: (value: ReturnType<typeof walletDto>) => void = () => undefined;
    const first = await mount({
      getBotWallet: jest.fn(
        () => new Promise<never>((resolve) => (answerWallet = resolve as never)),
      ),
    });
    fireEvent.click(screen.getByText('sair'));
    await advance(0);
    await act(async () => answerWallet(walletDto()));
    expect(item('withdraw')).toBeNull();
    first.unmount();

    tokenStore.set('token-2');
    let answerSale: (value: unknown) => void = () => undefined;
    await mount({
      listRealOrders: jest.fn(
        () => new Promise<never>((resolve) => (answerSale = resolve as never)),
      ),
      getRealSigningSession: jest.fn(async () => saleSession()),
    });
    fireEvent.click(screen.getByText('sair'));
    await advance(0);
    await act(async () =>
      answerSale({ items: [sale(OLD_SALE, '2026-11-16T11:59:55Z')], total: 1 }),
    );
    await advance(0);
    expect(banner()).toBeNull();
    expect(item('sale')).toBeNull();
  });
});
