import type { ReactNode } from 'react';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { ApiError } from '@/lib/api/client';
import type {
  Account,
  CurrentLegalDocuments,
  GuestApi,
  GuestSession,
  InviteLookup,
  ScannerPage,
  TermsStatus,
} from '@/lib/api/guest-api';
import { CURRENT } from '@/features/legal/fixtures';
import { SessionProvider } from '@/features/auth/SessionProvider';
import type { WalletPort } from '@/features/auth/wallets';

export const SESSION: GuestSession = {
  accessToken: 'access-token-value',
  accessTokenExpiresAt: '2026-10-28T12:15:00Z',
  sessionExpiresAt: '2026-10-29T00:00:00Z',
  role: 'BETA_USER',
};

/** U3: a pending invitation as C3 answers it (plain-text terms in paragraphs). */
export const INVITE: InviteLookup = {
  status: 'PENDING',
  expiresAt: '2026-10-29T12:00:00Z',
  termsVersion: 'v1',
  termsText: 'Versão provisória, pendente de revisão jurídica.\n\nPrimeiro parágrafo dos termos.',
  riskNoticeText: 'Tokens de memes são voláteis.\n\nO modo REAL está indisponível no beta.',
  // 261229-cadastro-usuario U1: the registration is off by default, as in the API.
  registrationRequired: false,
};

/** U3: the Account screen as C3 answers it. */
export const ACCOUNT: Account = {
  walletAddressMasked: 'TestW…1111',
  provider: 'SOLFLARE',
  sessionExpiresAt: '2026-10-29T00:00:00Z',
  createdAt: '2026-10-12T14:30:00Z',
  acceptedTerms: {
    version: 'v1',
    acceptedAt: '2026-10-28T12:00:00Z',
    termsText: 'Texto dos termos v1.\n\nSegundo parágrafo.',
    riskNoticeText: 'Texto do aviso de risco v1.',
  },
  realMode: 'UNAVAILABLE',
  // u3-reacceptance (L2): up to date with the current version.
  terms: {
    acceptedVersion: 'v1',
    currentVersion: 'v1',
    acceptedAt: '2026-10-28T12:00:00Z',
    upToDate: true,
  },
};

/** u3-reacceptance: the current legal documents (L1) of the API double, the fictitious v2 of the legal fixtures. */
export const LEGAL_CURRENT: CurrentLegalDocuments = CURRENT;

/** u3-reacceptance (L2): the answer of an acceptance of the current version. */
export const TERMS_UP_TO_DATE: TermsStatus = {
  acceptedVersion: 'v2',
  currentVersion: 'v2',
  acceptedAt: '2026-10-28T12:00:00Z',
  upToDate: true,
};

/** API double typed with the generated contract types. */
export function fakeApi(overrides: Partial<GuestApi> = {}): jest.Mocked<GuestApi> {
  const empty: ScannerPage = {
    items: [],
    nextCursor: null,
    total: 0,
    sources: [],
    excludedByUnknown: 0,
    pendingNewTokens: 0,
    dataSource: { kind: 'SIMULATED' },
  };
  return {
    requestChallenge: jest.fn(async (walletAddress: string) => ({
      message: `localhost:3000 pede que você entre com a sua conta Solana\n${walletAddress}`,
      nonce: 'nonce-123',
      domain: 'localhost:3000',
      chain: 'solana:mainnet',
      issuedAt: '2026-10-28T12:00:00Z',
      expiresAt: '2026-10-28T12:05:00Z',
    })),
    verifyLogin: jest.fn(async () => SESSION),
    checkRegistration: jest.fn(async () => undefined),
    // 261229-cadastro-usuario U5 (C2, C4): an active account without open positions unless a test says otherwise.
    setStandingRefusalHandler: jest.fn(() => () => undefined),
    notifyStandingRefusal: jest.fn(() => undefined),
    getAccountStanding: jest.fn(async () => ({ state: 'ACTIVE' as const, refusalReason: null })),
    completeRegistration: jest.fn(async () => undefined),
    // 261229-cadastro-usuario U6 (C3): the registration is turned off unless a test says otherwise.
    getRegistration: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    changeRegistration: jest.fn(async () => undefined),
    listBotPositions: jest.fn(async () => ({ mode: 'PAPER' as const, items: [] })),
    listRealPositions: jest.fn(async () => ({ items: [] })),
    refreshSession: jest.fn(async () => {
      throw new Error('no session');
    }),
    logout: jest.fn(async () => undefined),
    listTokens: jest.fn(async () => empty),
    // 261211-canvas-charts U2 (C3): no sample for any token unless a test says so.
    getScannerTrends: jest.fn(async (tokens: ReadonlyArray<{ chain: string; mint: string }>) => ({
      asOf: '2026-10-28T12:00:00Z',
      items: tokens.map((token) => ({
        chain: token.chain,
        mint: token.mint,
        direction: 'INSUFFICIENT' as const,
        points: [],
      })),
    })),
    // 261211-canvas-charts U3 (C4): a token without history in every window unless a test says otherwise.
    getTokenPriceHistory: jest.fn(async (request: { window: '1h' | '4h' | '1D' }) => {
      const count = request.window === '1h' ? 12 : request.window === '4h' ? 48 : 24;
      const step = request.window === '1D' ? 3_600_000 : 300_000;
      const end = Date.parse('2026-10-28T11:55:00Z');
      return {
        window: request.window,
        bucket: request.window === '1D' ? ('PT1H' as const) : ('PT5M' as const),
        direction: 'INSUFFICIENT' as const,
        points: Array.from({ length: count }, (_, index) => ({
          at: new Date(end - (count - 1 - index) * step).toISOString(),
          value: { status: 'UNKNOWN' as const, reason: 'BEFORE_HISTORY' as const },
        })),
      };
    }),
    getAssessment: jest.fn(async () => {
      throw new Error('no assessment configured');
    }),
    lookupInvite: jest.fn(async () => INVITE),
    getAccount: jest.fn(async () => ACCOUNT),
    // U7 (C5): an account without operations unless a test says otherwise.
    getPnl: jest.fn(async () => ({
      from: '2026-10-22T03:00:00Z',
      to: '2026-10-29T03:00:00Z',
      realized: '0.000000',
      unrealized: { status: 'KNOWN' as const, value: '0.000000' },
      fees: '0.000000',
      partial: false,
      empty: true,
      unrealizedAsOf: '2026-10-28T12:00:00Z',
      byToken: [],
    })),
    listLedger: jest.fn(async () => ({ items: [], nextCursor: null, total: 0 })),
    listBotTrades: jest.fn(async () => ({ items: [], nextCursor: null, total: 0 })),
    getDayUsage: jest.fn(async () => ({
      exposure: '0.000000',
      dayLoss: '0.000000',
      utcDay: '2026-10-28',
    })),
    getReconciliation: jest.fn(async () => ({
      status: 'RECONCILED' as const,
      divergenceCount: 0,
      divergences: [],
    })),
    runReconciliation: jest.fn(async () => ({
      status: 'RECONCILED' as const,
      trigger: 'ON_DEMAND' as const,
      checkedAt: '2026-10-28T12:00:00Z',
      divergenceCount: 0,
      divergences: [],
    })),
    // U6 (C21) and U5 (C4): no rejection, no bot, no decision unless a test says otherwise.
    listBotRejections: jest.fn(async () => {
      throw new Error('no rejections configured');
    }),
    listStrategyTemplates: jest.fn(async () => []),
    listBots: jest.fn(async () => ({
      items: [],
      nextCursor: null,
      activeCount: 0,
      activeLimit: 3,
    })),
    getBot: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    createBot: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    saveBotDraft: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    runBotCommand: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    changeBotLimits: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    // 261201-bot-delete-discovery U1 (C1): the default filter v1, no cycle yet, and no selection change configured.
    getDefaultFilter: jest.fn(async () => ({
      version: 1,
      riskWeightSetVersion: 1,
      rules: [
        { field: 'LIQUIDITY' as const, operator: 'GTE' as const, value: '50000' },
        { field: 'VOLUME_24H' as const, operator: 'GTE' as const, value: '100000' },
        { field: 'HOLDERS' as const, operator: 'GTE' as const, value: '200' },
        { field: 'AGE_MINUTES' as const, operator: 'GTE' as const, value: '60' },
        { field: 'RISK_SCORE' as const, operator: 'LTE' as const, value: '69' },
      ],
    })),
    getBotLastCycle: jest.fn(async () => ({
      filterKind: 'DEFAULT' as const,
      filterVersion: null,
      cycleAt: null,
      outcome: null,
      tokens: [],
    })),
    changeBotSelection: jest.fn(async () => {
      throw new Error('no bot configured');
    }),
    // 261201-bot-delete-discovery U2 (C2): no deletion unless a test configures one.
    deleteBot: jest.fn(async () => {
      throw new Error('no deletion configured');
    }),
    undoBotDeletion: jest.fn(async () => {
      throw new Error('no undo configured');
    }),
    // 261201-bot-delete-discovery U4 (C4): no close request unless a test configures one.
    requestPositionClose: jest.fn(async () => {
      throw new Error('no close request configured');
    }),
    getPositionCloseRequest: jest.fn(async () => {
      throw new Error('no close request configured');
    }),
    // Review iteration 1 (F6 item 1): no open position unless a test configures some.
    previewPositionClose: jest.fn(async () => ({ positions: [] })),
    listBotDecisions: jest.fn(async () => ({ items: [], nextCursor: null })),
    // 261121-paper-real-unico U1 (C2, C3, C4): the REAL is off and the two blocks are empty unless a test says
    // otherwise.
    getRealEligibility: jest.fn(async () => ({
      available: false,
      reason: 'REAL_DISABLED' as const,
    })),
    getRealAccountLimits: jest.fn(async () => {
      throw new ApiError(409, 'REAL_NOT_ELIGIBLE');
    }),
    // 261211-canvas-charts U1 (C1): an account that never had a PAPER bot and has no snapshot, unless a test says so.
    getPaperPnlHistory: jest.fn(async ({ period }: { period: '1D' | '7D' | '30D' }) => ({
      period,
      bucket: period === '30D' ? ('PT4H' as const) : ('PT1H' as const),
      currency: 'USD' as const,
      hasPaperBot: false,
      points: [],
    })),
    // 261216-web-canvas-fidelity U2 (BR2.5): a person without an open PAPER account, unless a test says otherwise.
    getPaperEquity: jest.fn(async () => ({
      kind: 'AT' as const,
      currency: 'USD' as const,
      amount: '0.000000',
    })),
    getPnlByMode: jest.fn(async () => ({
      period: { kind: 'ALL' as const },
      paper: {
        status: 'AVAILABLE' as const,
        market: 'PAPER' as const,
        currency: 'USD' as const,
        disclaimer: 'O resultado simulado não garante o resultado real.',
        empty: true,
        total: { status: 'KNOWN' as const, value: '0.000000' },
        realized: '0.000000',
        unrealized: { status: 'KNOWN' as const, value: '0.000000' },
        unrealizedAsOf: '2026-10-28T12:00:00Z',
        fees: '0.000000',
        bots: [],
      },
      real: {
        status: 'AVAILABLE' as const,
        market: 'REAL' as const,
        currency: 'SOL' as const,
        empty: true,
        totalLamports: { status: 'KNOWN' as const, value: '0' },
        realizedLamports: '0',
        unrealizedLamports: { status: 'KNOWN' as const, value: '0' },
        unrealizedAsOf: '2026-10-28T12:00:00Z',
        feesLamports: '0',
        bots: [],
        unowned: null,
      },
    })),
    // 261121-paper-real-unico U3 (C5, C6): no line and no comparison unless a test says otherwise.
    listBotPnlLines: jest.fn(async () => ({
      currency: 'SOL' as const,
      items: [],
      nextCursor: null,
    })),
    comparePnl: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND', 'PAPER_BOT');
    }),
    // 261113-trading-real-bot U1: no bot wallet unless a test says otherwise.
    getBotWallet: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    requestRealChallenge: jest.fn(async () => {
      throw new ApiError(403, 'REAL_DISABLED');
    }),
    activateBotWallet: jest.fn(async () => {
      throw new ApiError(403, 'REAL_DISABLED');
    }),
    requestRealWithdrawal: jest.fn(async () => {
      throw new ApiError(409, 'BOT_WALLET_NOT_ACTIVE');
    }),
    // U8 (C6): a comment is accepted unless a test says otherwise.
    sendFeedback: jest.fn(async () => ({
      feedbackId: '00000000-0000-4000-8000-00000000f00d',
      createdAt: '2026-10-28T12:00:00Z',
    })),
    // u3-reacceptance (L1, L2, L3): the current documents load and the acceptance is recorded unless a test says
    // otherwise; the handler of the lock is a no-op double.
    getCurrentLegalDocuments: jest.fn(async () => LEGAL_CURRENT),
    acceptTerms: jest.fn(async () => TERMS_UP_TO_DATE),
    // u4-data-requests (P1): no request unless a test says otherwise.
    listDataRequests: jest.fn(async () => []),
    createDataRequest: jest.fn(async () => {
      throw new Error('no data request configured');
    }),
    getDataRequest: jest.fn(async () => {
      throw new Error('no data request configured');
    }),
    setTermsReacceptanceHandler: jest.fn(() => () => undefined),
    notifyTermsReacceptance: jest.fn(),
    // 261113-trading-real-bot U6: the REAL is off unless a test says otherwise (the menu item and the banner hide).
    getRealRelease: jest.fn(async () => {
      throw new ApiError(403, 'REAL_DISABLED');
    }),
    getRealPnl: jest.fn(async () => {
      throw new ApiError(403, 'REAL_DISABLED');
    }),
    listRealOrders: jest.fn(async () => ({ items: [], total: 0 })),
    listRealConditionals: jest.fn(async () => ({ items: [], total: 0 })),
    getRealSigningSession: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    submitRealSignedTransaction: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    rejectRealSigning: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    changeRealMode: jest.fn(async () => {
      throw new ApiError(403, 'REAL_DISABLED');
    }),
    changeRealPreferences: jest.fn(async () => {
      throw new ApiError(409, 'BOT_WALLET_NOT_ACTIVE');
    }),
    startRealLiquidation: jest.fn(async () => {
      throw new ApiError(409, 'BOT_WALLET_NOT_ACTIVE');
    }),
    getRealWithdrawal: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    listRealWithdrawals: jest.fn(async () => ({ items: [], total: 0 })),
    ...overrides,
  } as jest.Mocked<GuestApi>;
}

/** Wallet double: never holds a real key; signatures are fixed bytes. */
export function fakeWallet(overrides: Partial<WalletPort> = {}): WalletPort {
  return {
    name: 'Phantom',
    provider: 'PHANTOM',
    connect: jest.fn(async () => ({ address: 'TestWa11et1111111111111111111111111111111111' })),
    signMessage: jest.fn(async () => new Uint8Array([1, 2, 3])),
    // 261113-trading-real-bot U6: a wallet of the login only; the signing tests give their own signTransaction.
    canSignTransaction: false,
    signTransaction: jest.fn(async () => {
      throw new Error('this test wallet does not sign transactions');
    }),
    ...overrides,
  };
}

export function Providers({
  api,
  readStanding = false,
  children,
}: {
  api: GuestApi;
  /** 261229-cadastro-usuario U5: reads the standing of the account, as the root layout does. */
  readStanding?: boolean;
  children: ReactNode;
}) {
  return (
    <ApiProvider apiOrigin="http://api" api={api}>
      <SessionProvider readStanding={readStanding}>{children}</SessionProvider>
    </ApiProvider>
  );
}
