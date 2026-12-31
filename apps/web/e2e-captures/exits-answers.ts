import type { Route } from '@playwright/test';
import type {
  AccountStanding,
  BotDetail,
  BotPositions,
  BotSummary,
  DataRequestView,
  RealSigningSession,
} from '../src/lib/api/guest-api';

/**
 * 261229-cadastro-usuario U5, Step 13 (NFR11.6): the fixed answers of the captures of an account that can only leave.
 * They are given inside this browser only (page.route), so the account of the smoke keeps its registration. No real
 * wallet, mint, bot nor person: the addresses are made-up base58 texts and every amount is a text, as the API sends it.
 */
const BOT = '0b0e0000-0000-4000-8000-0000000000c1';
const OTHER_BOT = '0b0e0000-0000-4000-8000-0000000000c2';
const PAPER_BOT = '0b0e0000-0000-4000-8000-0000000000c3';
const SALE = '0dde0000-0000-4000-8000-0000000000c9';
const MINT = 'CaptureMint1111111111111111111111111111111';
const SOL = 'So11111111111111111111111111111111111111112';
const AT = '2026-12-28T13:15:00Z';

export const EXITS_BOT_PATH = `/bots/${BOT}`;

export interface ExitsCase {
  standing: AccountStanding;
  /** The account has a bot wallet; without it, only the simulated mode was used (board 8). */
  wallet: boolean;
  /** A sale waits for the signature (boards 9 and 21). */
  sale: boolean;
}

const LIMITS_OF_REAL = {
  draftStep: 4,
  parameters: {},
  pauseReasons: [],
  templateId: 'MOMENTUM_VOLUME',
  templateVersion: 'v1',
};

const BOTS = [
  { botId: BOT, name: 'Bot de teste A', market: 'REAL', mode: 'REAL', state: 'STOPPED' },
  { botId: OTHER_BOT, name: 'Bot de teste B', market: 'REAL', mode: 'REAL', state: 'ACTIVE' },
  { botId: PAPER_BOT, name: 'Bot de teste C', market: 'PAPER', mode: 'PAPER', state: 'ACTIVE' },
].map((bot) => ({ ...LIMITS_OF_REAL, updatedAt: AT, ...bot })) as unknown as BotSummary[];

const POSITIONS: BotPositions = {
  mode: 'REAL',
  items: [{ mint: MINT, quantity: '800', symbol: null }],
};

const REQUESTS: DataRequestView[] = [
  {
    requestId: '0da70000-0000-4000-8000-0000000000c1',
    type: 'ACCESS',
    status: 'DONE',
    receivedAt: AT,
    dueAt: '2027-01-12T13:15:00Z',
    response: 'Pedido de teste concluído.',
    refusalReason: null,
    accessSummary: null,
  },
];

function saleOrder() {
  return {
    realOrderId: SALE,
    state: 'QUOTED',
    side: 'SELL',
    operationMode: 'SIGNED',
    origin: 'BOT',
    input: { mint: MINT, baseUnits: '1200000000', decimals: 6 },
    output: { mint: SOL, baseUnits: '188000000', decimals: 9 },
    feeLamports: '5000',
    createdAt: AT,
    updatedAt: AT,
  };
}

/** The deadline moves with the clock, always 90 seconds ahead, so the notice is on the screen in every capture. */
function signingSession(): RealSigningSession {
  const now = Date.now();
  return {
    // Never signed: no capture opens the dialog.
    transactionBase64: 'AAAA',
    messageDigest: 'a'.repeat(64),
    deadline: new Date(now + 90_000).toISOString(),
    serverTime: new Date(now).toISOString(),
    display: {
      side: 'SELL',
      input: { mint: MINT, baseUnits: '1200000000', decimals: 6 },
      expectedOutput: { mint: SOL, baseUnits: '188000000', decimals: 9 },
      minOutput: { mint: SOL, baseUnits: '184240000', decimals: 9 },
      feeLamports: '5000',
      reason: 'alvo de lucro alcançado',
    },
  };
}

function automaticExit(id: string, state: string, prices: object) {
  return {
    conditionalOrderId: `0c0d0000-0000-4000-8000-0000000000c${id}`,
    positionMint: MINT,
    amountBaseUnits: '1200000000',
    needsUserCancellation: false,
    createdAt: AT,
    state,
    ...prices,
  };
}

const AUTOMATIC_EXITS = [
  automaticExit('1', 'OPEN', {
    kind: 'OCO',
    stopPriceUsd: '0.00008',
    takeProfitPriceUsd: '0.00020',
  }),
  automaticExit('2', 'CANCELLED', { kind: 'TAKE_PROFIT', takeProfitPriceUsd: '0.00031' }),
];

const page = (items: unknown[]) => ({ items, nextCursor: null, total: items.length });

/** What each open route answers; `undefined` for a route these screens must not call. */
function answerOf(path: string, search: URLSearchParams, now: ExitsCase, wallet: unknown): unknown {
  const bot = BOTS.find(({ botId }) => path.startsWith(`bots/${botId}`));
  if (bot) {
    if (path === `bots/${bot.botId}`) {
      return bot as unknown as BotDetail;
    }
    return path.endsWith('/positions')
      ? { ...POSITIONS, mode: bot.market }
      : { ...page([]), total: 12 };
  }
  switch (path) {
    case 'account-standing':
      return now.standing;
    case 'bots':
      return { ...page(BOTS), activeCount: 2, activeLimit: 3, matchingCount: 3, totalCount: 3 };
    case 'privacy/requests':
      return REQUESTS;
    case 'real/bot-wallet':
      return now.wallet ? wallet : undefined;
    case 'real/bot-wallet/withdrawals':
      return page([]);
    case 'real/positions':
      return { items: POSITIONS.items };
    case 'real/conditional-orders':
      return page(AUTOMATIC_EXITS);
    case 'real/orders':
      return page(search.get('state') !== 'QUOTED' || now.sale ? [saleOrder()] : []);
    case `real/orders/${SALE}/signing-session`:
      return signingSession();
    default:
      return undefined;
  }
}

/**
 * The handler of page.route for these captures. The renewal of the session and the legal texts go on to the server;
 * any other write is aborted, so no capture can change anything; a read without an answer here is a 404.
 */
export function exitsRoute(now: ExitsCase, wallet: unknown) {
  return async (route: Route): Promise<void> => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname.replace('/api/v1/', '');
    if (path === 'auth/refresh' || path.startsWith('legal/')) {
      await route.continue();
      return;
    }
    if (request.method() !== 'GET') {
      await route.abort();
      return;
    }
    const answer = answerOf(path, url.searchParams, now, wallet);
    await route.fulfill(
      answer === undefined
        ? {
            status: 404,
            contentType: 'application/problem+json',
            body: JSON.stringify({ type: 'about:blank', status: 404, code: 'NOT_FOUND' }),
          }
        : { status: 200, contentType: 'application/json', body: JSON.stringify(answer) },
    );
  };
}
