import { createApiClient } from '@/lib/api/client';
import { guestApi, type BotSummary } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { createDashboardLoader } from '@/features/dashboard/dashboard-loader';
import { keepLastOrder } from '@/features/dashboard/envelopes';
import {
  activeBotsOf,
  ALL_STATES,
  dashboardReducer,
  initialDashboardState,
  INITIAL_MODE_CARDS,
  modeCardsReducer,
  sourceNotices,
  type BotLists,
  type DashboardAction,
  type DashboardState,
  type ModeCardsAction,
} from '@/features/dashboard/dashboard-reducer';
import { PAPER_BLOCK, REAL_BLOCK } from '@/features/pnl/fixtures';
import { msUntilNextUtcMidnight, utcDayPeriod } from '@/features/dashboard/period';
import {
  BOT_A,
  BOT_B,
  BOT_C,
  botPage,
  botSummary,
  settle,
  sourceStatus,
  START,
} from '@/features/dashboard/test-support';

/**
 * Passo 7 of U9 (BR1.2 to BR1.5, BR2.1, BR2.3, BR3.1 to BR3.4, BR4.1, BR8.1; NFR3.3, NFR3.4, NFR5.1): the state of
 * the dashboard and the order and concurrency of its calls. The calls go through the REAL typed client of the app
 * over a fake fetch that records every request, so the test sees exactly what leaves the browser.
 */
function lists(bots: BotSummary[]): BotLists {
  const result = {} as BotLists;
  for (const state of ALL_STATES) {
    result[state] = bots.filter((bot) => bot.state === state);
  }
  return result;
}

function reduce(actions: DashboardAction[], from: DashboardState = initialDashboardState(START)) {
  return actions.reduce(dashboardReducer, from);
}

const AT = START.toISOString();

type Handler = (
  url: URL,
  init: RequestInit,
) => { status: number; body?: unknown } | Promise<{ status: number; body?: unknown }>;

/** The REST side: a router over a recording fetch, answering JSON built from the generated types. */
function restApi(handler: Handler) {
  const requests: Array<{ url: string; init: RequestInit }> = [];
  const fetchImpl = jest.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    requests.push({ url: String(input), init });
    const answer = await handler(new URL(String(input)), init);
    return {
      status: answer.status,
      ok: answer.status >= 200 && answer.status < 300,
      headers: { get: () => null },
      json: async () => answer.body,
    } as unknown as Response;
  });
  const api = guestApi(
    createApiClient({
      baseUrl: 'http://api.test',
      fetchImpl: fetchImpl as unknown as typeof fetch,
      maxRetries: 0,
    }),
  );
  return { api, requests };
}

function loaderOver(handler: Handler) {
  const { api, requests } = restApi(handler);
  const actions: DashboardAction[] = [];
  const onUnauthenticated = jest.fn();
  const loader = createDashboardLoader({
    api,
    dispatch: (action) => actions.push(action),
    now: () => START,
    onUnauthenticated,
  });
  return { loader, actions, requests, onUnauthenticated };
}

function botsBy(state: string | null, all: BotSummary[]) {
  return all.filter((bot) => bot.state === state);
}

beforeEach(() => tokenStore.set('token-one'));
afterEach(() => tokenStore.clear());

describe('dashboard reducer', () => {
  it('is empty with no bot in use, with and without a draft to continue', () => {
    const withoutDrafts = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([botSummary({ state: 'STOPPED' })]),
        activeLimit: 3,
        at: AT,
      },
    ]);
    const withDrafts = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([
          botSummary({ botId: BOT_B, state: 'VALIDATED' }),
          botSummary({ botId: BOT_C, state: 'DRAFT', name: 'Mais recente' }),
          botSummary({ botId: BOT_A, state: 'DRAFT', name: 'Antigo' }),
        ]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    expect(withoutDrafts.bots).toMatchObject({
      status: 'EMPTY',
      draftCount: 0,
      stoppedCount: 1,
      draftToContinueId: null,
    });
    // BR1.3: the first item of state=DRAFT in the order of the route (last change first).
    expect(withDrafts.bots).toMatchObject({
      status: 'EMPTY',
      draftCount: 3,
      draftToContinueId: BOT_C,
    });
  });

  it('continues a VALIDATED bot only when there is no DRAFT', () => {
    const state = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([botSummary({ botId: BOT_B, state: 'VALIDATED' })]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    expect(state.bots.draftToContinueId).toBe(BOT_B);
  });

  it('takes the counts only from the full load and orders active, paused and closing by name', () => {
    const state = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([
          botSummary({ botId: BOT_A, name: 'Zeta', state: 'ACTIVE' }),
          botSummary({
            botId: BOT_B,
            name: 'Beta',
            state: 'PAUSED',
            pauseReasons: ['DAILY_LOSS', 'SYSTEM'],
          }),
          botSummary({ botId: BOT_C, name: 'Alfa', state: 'ACTIVE' }),
          botSummary({ botId: 'closing', name: 'Aaa', state: 'CLOSING_PENDING' }),
        ]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    expect(state.bots.inUse.map((bot) => bot.name)).toEqual(['Alfa', 'Zeta', 'Beta', 'Aaa']);
    expect(state.bots).toMatchObject({
      status: 'READY',
      activeCount: 2,
      pausedCount: 1,
      activeLimit: 3,
    });
    expect(state.channel.lastSuccessAt).toBe(AT);
  });

  it('a truncated bot.state updates the bots shown and never the counts', () => {
    const loaded = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([botSummary({ botId: BOT_A, state: 'ACTIVE' })]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    const next = reduce(
      [
        {
          type: 'BOT_STATE_EVENT',
          data: {
            items: [
              botSummary({
                botId: BOT_A,
                state: 'PAUSED',
                pauseReasons: ['SYSTEM'],
                updatedAt: '2026-10-28T11:59:00Z',
              }),
              botSummary({ botId: 'not-shown', state: 'ACTIVE' }),
            ],
            activeCount: 7,
          },
        },
      ],
      loaded,
    );

    expect(next.bots.inUse).toHaveLength(1);
    expect(next.bots.inUse[0]?.state).toBe('PAUSED');
    expect(next.bots.activeCount).toBe(1);
    expect(next.bots.pausedCount).toBe(0);
  });

  it('a bot.state that arrives before the REST answer waits and wins when it is newer', () => {
    const state = reduce([
      {
        type: 'BOT_STATE_EVENT',
        data: {
          items: [
            botSummary({
              state: 'PAUSED',
              pauseReasons: ['PERSON'],
              updatedAt: '2026-10-28T11:58:00Z',
            }),
          ],
          activeCount: 0,
        },
      },
      {
        type: 'BOTS_LOADED',
        lists: lists([botSummary({ state: 'ACTIVE', updatedAt: '2026-10-28T11:00:00Z' })]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    expect(state.bots.inUse[0]?.state).toBe('PAUSED');
    expect(state.bots.queued).toEqual([]);
  });

  // 261216-web-canvas-fidelity U2 (C1, BR2.4; Q2, decision of the founder): the slice of the last order of every bot
  // ("Última operação") left the dashboard with its two cases; each bot of the list carries its `lastOrder`, which a
  // live event (that never brings it) keeps, while a summary that brings its own wins.
  it('a bot.state without lastOrder keeps the last order the list read', () => {
    const last = { kind: 'AT' as const, at: '2026-10-28T11:30:00Z' };
    const state = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([botSummary({ state: 'ACTIVE', lastOrder: last })]),
        activeLimit: 3,
        at: AT,
      },
      {
        type: 'BOT_STATE_EVENT',
        data: {
          items: [
            botSummary({
              state: 'PAUSED',
              pauseReasons: ['PERSON'],
              updatedAt: '2026-10-28T11:59:00Z',
            }),
          ],
          activeCount: 0,
        },
      },
    ]);

    expect(state.bots.inUse[0]?.state).toBe('PAUSED');
    expect(state.bots.inUse[0]?.lastOrder).toEqual(last);
  });

  it('a summary that brings its own lastOrder replaces the one shown, and none stays none', () => {
    const shown = botSummary({ lastOrder: { kind: 'NONE' } });
    const incoming = botSummary({ lastOrder: { kind: 'UNKNOWN' } });

    expect(keepLastOrder(incoming, shown).lastOrder).toEqual({ kind: 'UNKNOWN' });
    expect(keepLastOrder(botSummary(), botSummary()).lastOrder).toBeUndefined();
  });

  it('counts the active bots of each mode for the balance cards, never adding the two', () => {
    const state = reduce([
      {
        type: 'BOTS_LOADED',
        lists: lists([
          botSummary({ botId: BOT_A, state: 'ACTIVE', market: 'PAPER', mode: 'PAPER' }),
          botSummary({ botId: BOT_B, state: 'ACTIVE', market: 'REAL', mode: 'REAL' }),
          botSummary({ botId: BOT_C, state: 'PAUSED', market: 'REAL', mode: 'REAL' }),
        ]),
        activeLimit: 3,
        at: AT,
      },
    ]);

    expect(activeBotsOf(state.bots, 'PAPER')).toBe(1);
    expect(activeBotsOf(state.bots, 'REAL')).toBe(1);
  });

  it('a failed new read keeps the values already shown', () => {
    // 261121-paper-real-unico U3 (BR7.1): the P&L of the UTC day left the dashboard; the cards by mode keep their
    // values in their own slice (see "cards by mode" below). 261216-web-canvas-fidelity U2 (adjusted): the
    // reconciliation left the dashboard too.
    const state = reduce([
      { type: 'SOURCES_LOADED', items: [sourceStatus()], at: AT },
      { type: 'SOURCES_FAILED' },
    ]);
    const neverLoaded = reduce([{ type: 'SOURCES_FAILED' }, { type: 'BOTS_FAILED' }]);

    expect(state.sources.status).toBe('READY');
    expect(neverLoaded.sources.status).toBe('ERROR');
    expect(neverLoaded.bots.status).toBe('ERROR');
    expect(state).not.toHaveProperty('pnl');
    expect(state).not.toHaveProperty('lastTrade');
    expect(state).not.toHaveProperty('reconciliation');
  });
});

/** 261121-paper-real-unico U3, Step 23 (BR7.2, BR7.5; NFR1.14): the slice of the two cards by mode. */
describe('cards by mode', () => {
  const PAPER_READY = { kind: 'ready' as const, block: PAPER_BLOCK };
  const REAL_READY = { kind: 'ready' as const, block: REAL_BLOCK };

  function cards(actions: ModeCardsAction[]) {
    return actions.reduce(modeCardsReducer, INITIAL_MODE_CARDS);
  }

  it('the first load fills both cards and is never announced', () => {
    const state = cards([
      { type: 'MODE_CARDS_REQUESTED', requestId: 1 },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 1,
        load: PAPER_READY,
        at: 0,
        initial: true,
      },
      {
        type: 'MODE_CARD_LOADED',
        market: 'REAL',
        requestId: 1,
        load: REAL_READY,
        at: 0,
        initial: true,
      },
    ]);

    expect(state.PAPER.load).toEqual(PAPER_READY);
    expect(state.REAL.load).toEqual(REAL_READY);
    expect(state.PAPER.announce).toBe(false);
    expect(state.PAPER.lastAnnouncedAt).toBeNull();
  });

  it('a reading by event is announced at most once every 30 s, and never changes the other card', () => {
    const state = cards([
      { type: 'MODE_CARDS_REQUESTED', requestId: 1 },
      {
        type: 'MODE_CARD_LOADED',
        market: 'REAL',
        requestId: 1,
        load: REAL_READY,
        at: 0,
        initial: true,
      },
      { type: 'MODE_CARD_REQUESTED', market: 'PAPER', requestId: 2, showLoading: false },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 2,
        load: PAPER_READY,
        at: 1_000,
        initial: false,
      },
    ]);
    expect(state.PAPER.announce).toBe(true);
    expect(state.PAPER.lastAnnouncedAt).toBe(1_000);
    expect(state.REAL.announce).toBe(false);

    const again = [
      { type: 'MODE_CARD_REQUESTED', market: 'PAPER', requestId: 3, showLoading: false },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 3,
        load: PAPER_READY,
        at: 20_000,
        initial: false,
      },
    ].reduce((current, action) => modeCardsReducer(current, action as ModeCardsAction), state);
    expect(again.PAPER.announce).toBe(false);
    expect(again.PAPER.lastAnnouncedAt).toBe(1_000);

    const later = [
      { type: 'MODE_CARD_REQUESTED', market: 'PAPER', requestId: 4, showLoading: false },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 4,
        load: PAPER_READY,
        at: 31_000,
        initial: false,
      },
    ].reduce((current, action) => modeCardsReducer(current, action as ModeCardsAction), again);
    expect(later.PAPER.announce).toBe(true);
  });

  it('an older answer of a card is ignored; a failed reading by event keeps the values shown', () => {
    const loaded = cards([
      { type: 'MODE_CARDS_REQUESTED', requestId: 1 },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 1,
        load: PAPER_READY,
        at: 0,
        initial: true,
      },
      { type: 'MODE_CARD_REQUESTED', market: 'PAPER', requestId: 2, showLoading: false },
      {
        type: 'MODE_CARD_LOADED',
        market: 'PAPER',
        requestId: 1,
        load: { kind: 'error', code: 'old' },
        at: 5,
        initial: false,
      },
      { type: 'MODE_CARD_FAILED', market: 'PAPER', requestId: 2, code: 'c', background: true },
    ]);
    expect(loaded.PAPER.load).toEqual(PAPER_READY);

    const retried = modeCardsReducer(loaded, {
      type: 'MODE_CARD_REQUESTED',
      market: 'PAPER',
      requestId: 3,
      showLoading: true,
    });
    expect(retried.PAPER.load).toEqual({ kind: 'loading' });
    expect(
      modeCardsReducer(retried, {
        type: 'MODE_CARD_FAILED',
        market: 'PAPER',
        requestId: 3,
        code: 'c',
      }).PAPER.load,
    ).toEqual({ kind: 'error', code: 'c' });
  });

  it('keeps the reason of an empty REAL from C2', () => {
    const state = cards([
      {
        type: 'REAL_ELIGIBILITY_LOADED',
        realUnavailable: { kind: 'reason', reason: 'WALLET_INACTIVE' },
      },
    ]);

    expect(state.REAL.realUnavailable).toEqual({ kind: 'reason', reason: 'WALLET_INACTIVE' });
    expect(INITIAL_MODE_CARDS.REAL.realUnavailable).toEqual({ kind: 'unknown' });
  });
});

describe('sources and the UTC day', () => {
  it('marks a source late by status and by age above 5 minutes on the app clock', () => {
    const now = '2026-10-28T12:00:00Z';
    const notices = sourceNotices(
      [
        sourceStatus({
          source: { sourceId: 'a', name: 'A', simulated: true },
          lastUpdatedAt: '2026-10-28T11:56:00Z',
        }),
        sourceStatus({
          source: { sourceId: 'b', name: 'B', simulated: true },
          lastUpdatedAt: '2026-10-28T11:54:00Z',
        }),
        sourceStatus({ source: { sourceId: 'c', name: 'C', simulated: true }, status: 'DEGRADED' }),
        sourceStatus({ source: { sourceId: 'd', name: 'D', simulated: true }, status: 'FAILED' }),
        sourceStatus({
          source: { sourceId: 'e', name: 'E', simulated: true },
          status: 'PENDING',
          lastUpdatedAt: undefined,
        }),
      ],
      now,
    );

    expect(notices).toEqual([
      { kind: 'stale', name: 'B', lastUpdatedAt: '2026-10-28T11:54:00Z' },
      { kind: 'stale', name: 'C', lastUpdatedAt: '2026-10-28T11:59:30Z' },
      { kind: 'failed', name: 'D', lastUpdatedAt: '2026-10-28T11:59:30Z' },
      { kind: 'never', name: 'E' },
    ]);
  });

  it('the period is 00:00 UTC of the current day to now, and the next midnight is counted on the UTC clock', () => {
    const late = new Date('2026-10-28T23:59:00Z');

    expect(utcDayPeriod(late)).toEqual({
      from: '2026-10-28T00:00:00.000Z',
      to: '2026-10-28T23:59:00.000Z',
    });
    expect(msUntilNextUtcMidnight(late)).toBe(60_000);
    expect(msUntilNextUtcMidnight(new Date('2026-10-29T00:00:00Z'))).toBe(86_400_000);
    expect(utcDayPeriod(new Date('2026-10-29T00:00:01Z')).from).toBe('2026-10-29T00:00:00.000Z');
  });
});

describe('dashboard loader', () => {
  it('loads every state through every page of nextCursor with limit=100', async () => {
    const stopped = Array.from({ length: 120 }, (_, i) =>
      botSummary({ botId: `s${i}`, state: 'STOPPED' }),
    );
    const { loader, actions, requests } = loaderOver((url) => {
      if (url.pathname === '/api/v1/bots') {
        const state = url.searchParams.get('state');
        const all =
          state === 'STOPPED'
            ? stopped
            : botsBy(state, [botSummary(), botSummary({ botId: BOT_B })]);
        const start = url.searchParams.get('cursor') === 'p2' ? 100 : 0;
        return {
          status: 200,
          body: botPage(all.slice(start, start + 100), {
            nextCursor: start === 0 && all.length > 100 ? 'p2' : null,
          }),
        };
      }
      return { status: 200, body: { items: [], nextCursor: null, total: 0 } };
    });

    await loader.reloadBots(true);
    await settle(50);

    const botCalls = requests.filter((request) => request.url.includes('/api/v1/bots?'));
    expect(botCalls).toHaveLength(7);
    expect(botCalls.every((request) => request.url.includes('limit=100'))).toBe(true);
    const loaded = actions.find((action) => action.type === 'BOTS_LOADED');
    expect(loaded && loaded.type === 'BOTS_LOADED' && loaded.lists.STOPPED).toHaveLength(120);
    expect(actions[0]).toEqual({ type: 'BOTS_LOADING' });
  });

  // 261216-web-canvas-fidelity U2 (BR2.1 to BR2.4; NFR4.3; Q2, decision of the founder): the read of the last order bot
  // by bot (`trades?limit=1`, at most 3 at a time, never read again) and the reconciliation left the dashboard; their
  // cases were deleted and these check that nothing of them is read.
  it('the full load never reads the last order bot by bot: each bot brings its lastOrder', async () => {
    const bots = Array.from({ length: 8 }, (_, i) =>
      botSummary({ botId: `bot-${i}`, state: 'STOPPED', lastOrder: { kind: 'NONE' } }),
    );
    const { loader, actions, requests } = loaderOver((url) =>
      url.pathname === '/api/v1/bots'
        ? { status: 200, body: botPage(botsBy(url.searchParams.get('state'), bots)) }
        : { status: 500, body: {} },
    );

    await loader.reloadBots(true);
    await settle(30);
    await loader.reloadBots();
    await settle(30);

    expect(requests.some((request) => request.url.includes('/trades'))).toBe(false);
    const loaded = actions.find((action) => action.type === 'BOTS_LOADED');
    expect(loaded && loaded.type === 'BOTS_LOADED' && loaded.lists.STOPPED[0]?.lastOrder).toEqual({
      kind: 'NONE',
    });
  });

  it('the loader reads neither the P&L of the UTC day nor the reconciliation', () => {
    const { loader } = loaderOver(() => ({ status: 500, body: {} }));

    expect(loader).not.toHaveProperty('refreshPnl');
    expect(loader).not.toHaveProperty('refreshReconciliation');
    expect(loader).not.toHaveProperty('tradeRecorded');
  });

  it('a 401 on the bots starts the session-expired flow and never marks the card as failed', async () => {
    const { loader, actions, onUnauthenticated } = loaderOver(() => ({
      status: 401,
      body: { code: 'UNAUTHENTICATED' },
    }));

    await loader.reloadBots(true);
    await settle(30);

    expect(onUnauthenticated).toHaveBeenCalled();
    expect(actions.some((action) => action.type === 'BOTS_FAILED')).toBe(false);
  });

  it('reads the sources from the scanner list of one row, also when every source failed', async () => {
    const failedSources = [sourceStatus({ status: 'FAILED' })];
    let call = 0;
    const { loader, actions, requests } = loaderOver(() => {
      call += 1;
      return call === 1
        ? {
            status: 200,
            body: {
              items: [],
              nextCursor: null,
              total: 0,
              sources: [sourceStatus()],
              excludedByUnknown: 0,
              pendingNewTokens: 0,
              dataSource: { kind: 'SIMULATED' },
            },
          }
        : call === 2
          ? { status: 503, body: { code: 'SOURCE_UNAVAILABLE', sources: failedSources } }
          : { status: 500, body: {} };
    });

    await loader.loadSources();
    await loader.loadSources();
    await loader.loadSources();

    expect(requests[0]?.url).toBe('http://api.test/api/v1/scanner/tokens?limit=1');
    expect(actions.map((action) => action.type)).toEqual([
      'SOURCES_LOADED',
      'SOURCES_LOADED',
      'SOURCES_FAILED',
    ]);
  });

  /** 261213-canvas-fidelity U2 (BR5.8; R-05 of the NFR design): the sources reuse the read of the card "Do scanner". */
  describe('the sources and the card "Do scanner"', () => {
    const scannerPage = {
      items: [],
      nextCursor: null,
      total: 0,
      sources: [sourceStatus()],
      excludedByUnknown: 0,
      pendingNewTokens: 0,
      dataSource: { kind: 'SIMULATED' },
    };

    it('the card reads limit=4 once, and the sources reuse its 200 without a new request', async () => {
      const { loader, actions, requests } = loaderOver(() => ({ status: 200, body: scannerPage }));

      const first = loader.loadScannerCard();
      const shared = loader.loadScannerCard();
      expect(shared).toBe(first);
      expect((await first).kind).toBe('page');
      await loader.loadSources();

      expect(requests.map((request) => request.url)).toEqual([
        'http://api.test/api/v1/scanner/tokens?limit=4',
      ]);
      expect(actions.map((action) => action.type)).toEqual(['SOURCES_LOADED']);
    });

    it('a 503 SOURCE_UNAVAILABLE of the card gives the sources of the error without a new request', async () => {
      const failed = [sourceStatus({ status: 'FAILED' })];
      const { loader, actions, requests } = loaderOver(() => ({
        status: 503,
        body: { code: 'SOURCE_UNAVAILABLE', sources: failed },
      }));

      await loader.loadScannerCard();
      await loader.loadSources();

      expect(requests).toHaveLength(1);
      expect(actions).toEqual([expect.objectContaining({ type: 'SOURCES_LOADED', items: failed })]);
    });

    it('after a 429 of the card no second read goes to the same bucket', async () => {
      const { loader, actions, requests } = loaderOver(() => ({
        status: 429,
        body: { code: 'RATE_LIMITED' },
      }));

      expect((await loader.loadScannerCard()).kind).toBe('failed');
      await loader.loadSources();

      expect(requests).toHaveLength(1);
      expect(actions.map((action) => action.type)).toEqual(['SOURCES_FAILED']);
    });

    it('a 500 of the card makes the sources read one row, as before', async () => {
      let call = 0;
      const { loader, actions, requests } = loaderOver(() => {
        call += 1;
        return call === 1 ? { status: 500, body: {} } : { status: 200, body: scannerPage };
      });

      await loader.loadScannerCard();
      await loader.loadSources();

      expect(requests.map((request) => request.url)).toEqual([
        'http://api.test/api/v1/scanner/tokens?limit=4',
        'http://api.test/api/v1/scanner/tokens?limit=1',
      ]);
      expect(actions.map((action) => action.type)).toEqual(['SOURCES_LOADED']);
    });

    it('with the card still in flight at 5 s the sources read one row at once, and the late card sends nothing', async () => {
      let releaseCard: () => void = () => undefined;
      const { loader, actions, requests } = loaderOver(async (url) => {
        if (url.searchParams.get('limit') === '4') {
          await new Promise<void>((resolve) => {
            releaseCard = resolve;
          });
        }
        return { status: 200, body: scannerPage };
      });

      const card = loader.loadScannerCard();
      await loader.loadSources();
      releaseCard();
      await card;

      expect(requests.map((request) => request.url)).toContain(
        'http://api.test/api/v1/scanner/tokens?limit=1',
      );
      expect(actions.map((action) => action.type)).toEqual(['SOURCES_LOADED']);
    });
  });

  it('no request of the dashboard carries a tenant or person id', async () => {
    const { loader, requests } = loaderOver((url) => {
      if (url.pathname === '/api/v1/bots') {
        return {
          status: 200,
          body: botPage(
            botsBy(url.searchParams.get('state'), [
              botSummary(),
              botSummary({ botId: BOT_B, state: 'STOPPED' }),
            ]),
          ),
        };
      }
      return {
        status: 200,
        body: {
          items: [],
          nextCursor: null,
          total: 0,
          sources: [sourceStatus()],
          excludedByUnknown: 0,
          pendingNewTokens: 0,
          dataSource: { kind: 'SIMULATED' },
        },
      };
    });

    // 261216-web-canvas-fidelity U2 (adjusted): the reads of the loader are the bots, the card "Do scanner" and the
    // sources; the reconciliation and the last order bot by bot left it.
    await loader.reloadBots(true);
    await loader.loadScannerCard();
    await loader.loadSources();
    await settle(30);

    expect(requests.length).toBeGreaterThanOrEqual(7);
    for (const request of requests) {
      const sent = `${request.url} ${String(request.init.body ?? '')}`;
      expect(sent).not.toMatch(/tenantId|userId|tenant_id|user_id/);
      expect((request.init.headers as Record<string, string>).Authorization).toBe(
        'Bearer token-one',
      );
    }
  });
});
