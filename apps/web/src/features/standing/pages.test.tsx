import { act, cleanup, fireEvent, screen } from '@testing-library/react';
import { readdirSync, readFileSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import type { ComponentType, ReactNode } from 'react';
import { tokenStore } from '@/lib/auth/token-store';
import { detail, MINT, summary } from '@/features/bots/fixtures';
import {
  ORDER_ID,
  orderDto,
  sessionDto,
  signingWallet,
  walletDto,
} from '@/features/real/test-support';
import { resetSessionReal } from '@/features/real/session-real';
import {
  mountPage,
  openRoutes,
  recordingFetch,
  standingAnswer,
  STANDINGS,
  type Answers,
  type Call,
} from '@/features/standing/test-support';

/**
 * 261229-cadastro-usuario U5, Step 5, written before the code (SD-3, SD-6; NFR3.3, NFR4.3, NFR4.4, NFR5.2): which screen
 * opens in each address, for the seven standings. The pages of `src/app` themselves are mounted, over a fake `fetch`.
 */
const BOT = '0b8f7a52-6a1c-4f0e-9a0c-3d1f5b2c7e10';
const replace = jest.fn();
const router = { replace, push: replace, refresh: jest.fn(), back: jest.fn() };
const HOME_OF = {
  pending: '/cadastro',
  refused: '/cadastro',
  blocked: '/conta-bloqueada',
} as const;
const noParams = new URLSearchParams();
const params = { botId: BOT };
let pathname = '/';

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => noParams,
  usePathname: () => pathname,
  useParams: () => params,
  redirect: jest.fn(),
}));

const APP = join(process.cwd(), 'src/app');

/** Open to everyone, in any standing (F1 item 6). */
const PUBLIC_PAGES = [
  '/convite',
  '/convite/[codigo]',
  '/entrar',
  '/novo-aceite',
  '/privacidade',
  '/termos',
];
/** Answers with a redirect of the server to another page of this table. */
const SERVER_REDIRECTS = ['/real/carteira'];
/** The addresses with a screen of their own for who can only leave, and what identifies that screen. */
const EXIT_SCREENS: Record<string, string> = {
  '/bots': 'exit-bots-title',
  '/bots/[botId]': 'exit-bot-title',
  '/conta': 'exit-account-title',
  '/real/deposito-saque': 'exit-withdraw-title',
  '/real/ordens': 'exit-orders-title',
};
/** The addresses where who can only leave goes to the registration. */
const TO_REGISTRATION = [
  '/',
  '/bots/new',
  '/bots/new/[botId]',
  '/pnl',
  '/real',
  '/real/ativacao',
  '/real/modo',
  '/scanner',
];

function pages(directory = APP): string[] {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name);
    if (entry.isDirectory()) {
      return pages(path);
    }
    if (entry.name !== 'page.tsx') {
      return [];
    }
    return [`/${relative(APP, directory).split(sep).join('/')}`];
  });
}

function pageOf(address: string): ReactNode {
  // One page per case, chosen by the table.
  const { default: Page } = jest.requireActual<{ default: ComponentType }>(
    `../../app${address === '/' ? '' : address}/page.tsx`,
  );
  return <Page />;
}

/** An account with money: a wallet that signs each order, a stopped REAL bot with a position and an open exit. */
const WITH_WALLET: Answers = {
  'GET real/bot-wallet': { status: 200, body: walletDto() },
  'GET real/bot-wallet/withdrawals': { status: 200, body: { items: [], total: 0 } },
  'GET real/orders': { status: 200, body: { items: [], total: 0 } },
  'GET real/conditional-orders': { status: 200, body: { items: [], total: 0 } },
  'GET real/positions': { status: 200, body: { items: [] } },
  'GET bots': {
    status: 200,
    body: { items: [summary({ botId: BOT, state: 'STOPPED', market: 'REAL' })], nextCursor: null },
  },
  [`GET bots/${BOT}`]: {
    status: 200,
    body: detail({ botId: BOT, state: 'STOPPED', market: 'REAL' }),
  },
  [`GET bots/${BOT}/positions`]: {
    status: 200,
    body: { mode: 'REAL', items: [{ mint: MINT, quantity: '1.5', symbol: null }] },
  },
  'GET privacy/requests': { status: 200, body: [] },
};

const originalFetch = global.fetch;

async function visit(
  address: string,
  standing: keyof typeof STANDINGS,
  answers: Answers = {},
): Promise<Call[]> {
  pathname = address.replace('[botId]', BOT);
  const { impl, calls } = recordingFetch({
    ...answers,
    'GET account-standing': standingAnswer(STANDINGS[standing]),
  });
  global.fetch = impl;
  await mountPage(pageOf(address), undefined, async () => signingWallet());
  return calls;
}

const routes = (calls: Call[]) => calls.map((call) => `${call.method} ${call.path}`);

beforeEach(() => {
  jest.useFakeTimers();
  jest.spyOn(console, 'warn').mockImplementation(() => undefined);
  replace.mockReset();
  resetSessionReal();
  tokenStore.set('token-1');
});

afterEach(() => {
  cleanup();
  jest.useRealTimers();
  jest.restoreAllMocks();
  tokenStore.clear();
  global.fetch = originalFetch;
});

describe('the screen of each address', () => {
  it('every page of the app chooses by the standing, or is in the list of the public ones', () => {
    const known = [
      ...PUBLIC_PAGES,
      ...SERVER_REDIRECTS,
      ...Object.keys(EXIT_SCREENS),
      ...TO_REGISTRATION,
      '/cadastro',
      '/conta-bloqueada',
    ];
    expect(pages().sort()).toEqual(known.sort());

    for (const address of pages()) {
      const source = readFileSync(join(APP, address, 'page.tsx'), 'utf8');
      const chooses = source.includes('<StandingSwitch');
      const isOpen = PUBLIC_PAGES.includes(address) || SERVER_REDIRECTS.includes(address);
      expect({ address, chooses }).toEqual({ address, chooses: !isOpen });
    }
  });

  const TODAY = [...TO_REGISTRATION, ...Object.keys(EXIT_SCREENS)];

  it.each(TODAY)('%s waits for the standing without asking for anything else', async (address) => {
    const calls = await visit(address, 'reading');

    expect(routes(calls)).toEqual(['GET account-standing']);
    expect(replace).not.toHaveBeenCalledWith('/cadastro');
  });

  it.each(TODAY)('%s opens the screen of today with the app complete', async (address) => {
    for (const standing of ['active', 'acceptance', 'unread'] as const) {
      await visit(address, standing);
      expect(screen.getByTestId('app-shell')).toBeInTheDocument();
      expect(screen.queryByTestId('exit-shell')).not.toBeInTheDocument();
      expect(replace).not.toHaveBeenCalledWith('/cadastro');
      cleanup();
    }
  });

  it.each(TO_REGISTRATION)(
    '%s goes to the page that says why when the person can only leave',
    async (address) => {
      for (const standing of ['pending', 'refused', 'blocked'] as const) {
        replace.mockReset();
        const calls = await visit(address, standing);
        expect(replace.mock.calls).toEqual([[HOME_OF[standing]]]);
        expect(screen.queryByTestId('app-shell')).not.toBeInTheDocument();
        expect(routes(calls)).toEqual(['GET account-standing']);
        cleanup();
      }
    },
  );

  it.each(Object.entries(EXIT_SCREENS))(
    '%s opens its own screen when the person can only leave',
    async (address, titleId) => {
      for (const standing of ['pending', 'refused', 'blocked'] as const) {
        await visit(address, standing, WITH_WALLET);
        expect(screen.getByTestId('exit-shell')).toBeInTheDocument();
        expect(screen.getByRole('heading', { level: 1 })).toHaveAttribute('id', titleId);
        expect(screen.queryByTestId('app-shell')).not.toBeInTheDocument();
        expect(replace).not.toHaveBeenCalled();
        cleanup();
      }
    },
  );

  it.each(['/cadastro', '/conta-bloqueada'])(
    '%s goes to the dashboard with the app complete, and opens only for who belongs there',
    async (address) => {
      for (const standing of ['active', 'acceptance', 'unread'] as const) {
        replace.mockReset();
        await visit(address, standing);
        expect(replace.mock.calls).toEqual([['/']]);
        cleanup();
      }
      replace.mockReset();
      await visit(address, 'reading');
      expect(replace).not.toHaveBeenCalled();
      cleanup();
      for (const standing of ['pending', 'refused', 'blocked'] as const) {
        replace.mockReset();
        await visit(address, standing);
        if (HOME_OF[standing] === address) {
          expect(replace).not.toHaveBeenCalled();
          expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
        } else {
          expect(replace.mock.calls).toEqual([[HOME_OF[standing]]]);
          expect(screen.queryByRole('heading')).not.toBeInTheDocument();
        }
        cleanup();
      }
    },
  );

  it('/cadastro sends a person without a session to the entry', async () => {
    tokenStore.clear();
    await visit('/cadastro', 'pending');

    expect(replace.mock.calls).toEqual([['/entrar?origem=%2Fcadastro']]);
  });

  it('/conta-bloqueada sends a person without a session to the entry', async () => {
    tokenStore.clear();
    await visit('/conta-bloqueada', 'blocked');

    expect(replace.mock.calls).toEqual([['/entrar?origem=%2Fconta-bloqueada']]);
  });
});

describe('the calls of who can only leave', () => {
  const isOpen = openRoutes();

  it('knows the open and the closed routes of the API', () => {
    const call = (method: string, path: string): Call => ({ method, path, query: '', body: null });
    expect(isOpen(call('GET', 'real/bot-wallet'))).toBe(true);
    expect(isOpen(call('POST', 'real/liquidations'))).toBe(true);
    expect(isOpen(call('GET', `bots/${BOT}/positions`))).toBe(true);
    expect(isOpen(call('GET', 'account'))).toBe(false);
    expect(isOpen(call('GET', 'real/release'))).toBe(false);
    expect(isOpen(call('GET', 'bots/real-eligibility'))).toBe(false);
    expect(isOpen(call('POST', 'bots'))).toBe(false);
  });

  it.each(['/cadastro', ...Object.keys(EXIT_SCREENS)])(
    '%s calls only the routes the API keeps open',
    async (address) => {
      for (const answers of [{}, WITH_WALLET]) {
        const calls = await visit(address, 'pending', answers);
        await act(async () => void (await jest.advanceTimersByTimeAsync(10_000)));
        expect(calls.length).toBeGreaterThan(0);
        expect(calls.filter((call) => !isOpen(call))).toEqual([]);
        cleanup();
      }
    },
  );

  /** Clicks, one after the other, waiting for what each one asks. */
  async function press(...ids: string[]) {
    for (const id of ids) {
      fireEvent.click(screen.getByTestId(id));
      await act(async () => void (await jest.advanceTimersByTimeAsync(0)));
    }
  }
  const type = (id: string, value: string) =>
    fireEvent.change(screen.getByTestId(id), { target: { value } });

  const EXIT = '0c0e0000-0000-4000-8000-0000000000e1';
  const REQUEST = '0c1e0000-0000-4000-8000-0000000000f1';
  const saleAnswers = (): Answers => {
    const base = sessionDto();
    const input = { mint: MINT, baseUnits: '16260000000', decimals: 6 };
    const serverTime = new Date().toISOString();
    return {
      'GET real/orders': {
        status: 200,
        body: { items: [orderDto({ side: 'SELL', input })], total: 1 },
      },
      [`GET real/orders/${ORDER_ID}/signing-session`]: {
        status: 200,
        body: {
          ...base,
          serverTime,
          deadline: new Date(Date.now() + 8_000).toISOString(),
          display: { ...base.display, side: 'SELL', input },
        },
      },
    };
  };

  /** Every action of the exits mode: the page, the answers it needs, what the person does and the call it makes. */
  const ACTIONS: Array<[string, string, () => Answers, () => Promise<void>, string]> = [
    [
      'complete the registration',
      '/cadastro',
      () => ({}),
      async () => {
        type('registration-full-name', 'Pessoa de Teste');
        type('registration-email', 'pessoa@example.test');
        type('registration-country', 'PT');
        type('registration-birth-date', '17/05/1990');
        await press('registration-submit');
      },
      'POST registration',
    ],
    [
      'stop a bot',
      '/bots/[botId]',
      () => ({
        [`GET bots/${BOT}`]: { status: 200, body: detail({ botId: BOT, state: 'ACTIVE' }) },
      }),
      () => press('exit-bot-stop', 'bot-stop-confirm'),
      `POST bots/${BOT}/commands/stop`,
    ],
    [
      'sell the positions of a stopped REAL bot',
      '/bots/[botId]',
      () => ({
        [`GET bots/${BOT}/position-close-requests/preview`]: {
          status: 200,
          body: { positions: [{ mint: MINT, availableBaseUnits: '1500000' }] },
        },
      }),
      () => press('exit-bot-close-positions', 'real-close-request'),
      `POST bots/${BOT}/position-close-requests`,
    ],
    [
      'follow a sale already asked for',
      '/bots/[botId]',
      () => ({
        [`GET bots/${BOT}`]: {
          status: 200,
          body: detail({
            botId: BOT,
            state: 'STOPPED',
            market: 'REAL',
            openCloseRequestId: REQUEST,
          }),
        },
      }),
      () => press('exit-bot-close-positions'),
      `GET bots/${BOT}/position-close-requests/${REQUEST}`,
    ],
    [
      'withdraw',
      '/real/deposito-saque',
      () => ({}),
      () => press('real-withdraw-all', 'real-withdraw-confirm-submit'),
      'POST real/bot-wallet/withdrawals',
    ],
    [
      'sell everything and withdraw',
      '/real/deposito-saque',
      () => ({}),
      () => press('real-sell-all', 'real-withdraw-confirm-submit'),
      'POST real/liquidations',
    ],
    [
      'cancel an automatic exit',
      '/real/ordens',
      () => ({
        'GET real/conditional-orders': {
          status: 200,
          body: {
            items: [
              {
                conditionalOrderId: EXIT,
                positionMint: MINT,
                kind: 'OCO',
                stopPriceUsd: '0.00008',
                takeProfitPriceUsd: '0.00015',
                amountBaseUnits: '5000',
                state: 'OPEN',
                needsUserCancellation: false,
                createdAt: '2026-11-17T12:00:00Z',
              },
            ],
            total: 1,
          },
        },
      }),
      () =>
        press(
          'real-orders-tab-conditionals',
          `real-exits-cancel-${EXIT}`,
          'real-exits-cancel-confirm-submit',
        ),
      `DELETE real/conditional-orders/${EXIT}`,
    ],
    [
      'sign a sale',
      '/cadastro',
      saleAnswers,
      () => press('real-signing-view', 'real-signing-sign'),
      `POST real/orders/${ORDER_ID}/signing-session`,
    ],
    [
      'refuse a sale',
      '/cadastro',
      saleAnswers,
      () => press('real-signing-view', 'real-signing-reject'),
      `POST real/orders/${ORDER_ID}/reject`,
    ],
    [
      'ask about the data',
      '/conta',
      () => ({}),
      async () => {
        type('data-request-details', 'Quero uma cópia dos meus dados.');
        await press('data-request-submit');
      },
      'POST privacy/requests',
    ],
  ];

  it.each(ACTIONS)(
    'to %s calls only the routes the API keeps open',
    async (_name, address, answers, action, expected) => {
      const calls = await visit(address, 'pending', { ...WITH_WALLET, ...answers() });
      await action();
      await act(async () => void (await jest.advanceTimersByTimeAsync(10_000)));

      expect(routes(calls)).toContain(expected);
      expect(calls.filter((call) => !isOpen(call))).toEqual([]);
    },
  );
});
