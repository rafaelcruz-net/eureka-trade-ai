import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { expect, test, type APIRequestContext, type Page } from '@playwright/test';
import {
  installTestWallet,
  loadSmokeWallet,
  signWith,
  type SmokeWallet,
} from '../support/test-wallet';
import {
  LOGIN_WINDOW_MS,
  postWithinLoginLimit,
  signInWithinLoginLimit,
} from '../support/login-limit';
import { encode } from '../real-bot-wallet/local-validator';

const API = process.env.API_BASE_URL ?? 'http://localhost:8080';
/** The job of the closing runs every 5 s; the sale is quoted, signed in AUTO_FULL, sent and confirmed. */
const SOLD_WITHIN_MS = 180_000;

/** RECORDED_FIXTURES names the recorded.env written by infra/solana-fixtures/record.sh (scripts/verify.sh sets it). */
const fixtures = process.env.RECORDED_FIXTURES;

type Orders = { items: { botId?: string; side: string; state: string }[] };
type RealLine = {
  botId: string;
  deletedAt?: string | null;
  linkable: boolean;
  feesLamports: string;
};
type ByMode = { paper: { bots?: { botId: string }[] }; real: { bots?: RealLine[] } };

function recorded(): Record<string, string> {
  const values: Record<string, string> = {};
  for (const line of readFileSync(fixtures ?? '', 'utf8').split('\n')) {
    const [key, value] = line.split('=');
    if (key && value) {
      values[key.trim()] = value.trim();
    }
  }
  return values;
}

/** How far the page scrolls sideways; 0 or less means it does not (project.md "Code Style"). */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/**
 * 261201-bot-delete-discovery U4, Step 21 (US2.3, US4.3; M5, M6 REAL; BR1.1 to BR1.9, BR4.1, BR4.5, BR5.1, BR5.2): on
 * the local validator, with the close requests on through the REAL overlay (MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED):
 *
 * 1. a stopped REAL bot holds the recorded mint through its own confirmed buy: the bot zz-paper-real-unico leaves (see
 *    holdersOfTheRecordedSale for why a buy of this spec could not be sold on the local validator);
 * 2. its deletion is refused with "Este bot ainda tem tokens" and "Encerrar posições" opens the closing (M6), which sells
 *    the token of the bot and shows "Vendida";
 * 3. "Excluir bot" deletes it (MARKED);
 * 4. the P&L REAL keeps its line with "Excluído", in SOL, never in the PAPER block;
 * 5. at 360 px the closing and the bot screen do not scroll sideways.
 *
 * Needs the bot wallet of real-bot-wallet in AUTO_FULL (real-v2-exits) and the stopped REAL bot of zz-paper-real-unico,
 * which runs before it (alphabetical order). The folder is named zz-* (project.md "Testing
 * Posture"): it operates on the smoke account; the project owner adds it to scripts/verify.sh after
 * e2e/zz-real-discovery. Wallets and keys are generated in test code; nothing here talks to devnet, mainnet or a KMS.
 */
test.describe.serial('a stopped REAL bot closes its positions and is deleted', () => {
  test.skip(
    !fixtures,
    'pending recording: run infra/solana-fixtures/record.sh and set RECORDED_FIXTURES',
  );
  test.setTimeout(240_000);

  let main: SmokeWallet;
  let page: Page;
  let accessToken = '';
  let mint = '';
  let botId = '';
  let botName = '';

  async function call(request: APIRequestContext, method: 'GET' | 'POST', path: string) {
    return request.fetch(`${API}${path}`, {
      method,
      headers: {
        Authorization: `Bearer ${accessToken}`,
        ...(method === 'POST' ? { 'Idempotency-Key': randomUUID() } : {}),
      },
    });
  }

  async function signInApi(request: APIRequestContext) {
    const challenge = await postWithinLoginLimit(request, `${API}/api/v1/auth/challenge`, {
      walletAddress: main.address,
    });
    expect(challenge.ok()).toBe(true);
    const { message } = (await challenge.json()) as { message: string };
    const verify = await postWithinLoginLimit(request, `${API}/api/v1/auth/verify`, {
      walletAddress: main.address,
      message,
      signature: encode(signWith(main, message)),
      provider: 'PHANTOM',
    });
    expect(verify.ok()).toBe(true);
    accessToken = ((await verify.json()) as { accessToken: string }).accessToken;
  }

  test.beforeAll(async ({ browser, request }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 3 + 60_000);
    mint = recorded().RECORDED_MINT ?? '';
    expect(mint).toMatch(/^[1-9A-HJ-NP-Za-km-z]{32,44}$/);
    main = loadSmokeWallet();
    page = await browser.newPage();
    await installTestWallet(page, main);
    await signInWithinLoginLimit(page);
    await signInApi(request);
    const wallet = (await (await call(request, 'GET', '/api/v1/real/bot-wallet')).json()) as {
      mode: string;
    };
    expect(wallet.mode, 'real-v2-exits leaves the bot wallet in AUTO_FULL').toBe('AUTO_FULL');
  });

  test.afterAll(async ({ request }) => {
    // No bot of this spec keeps cycling: it ends deleted, or stopped when a step failed before.
    if (botId !== '') {
      const stopped = await call(request, 'POST', `/api/v1/bots/${botId}/commands/stop`);
      expect([200, 404, 409], `the bot ${botId} must end stopped or deleted`).toContain(
        stopped.status(),
      );
    }
    await page?.close();
  });

  /**
   * The stopped REAL bots of the smoke account whose preview lists the recorded mint with exactly the units of the
   * recorded sale (RECORDED_SELL_UNITS), newest first in the order of the list.
   *
   * Why this spec adopts the bot zz-paper-real-unico leaves instead of buying with a bot of its own (red ci 47468060403
   * and 47472856368): the jupiter-stub serves ONE recorded sale, of exactly RECORDED_SELL_UNITS, and the client refuses a
   * quote for any other amount (UPSTREAM_UNAVAILABLE). Every buy on the local validator moves the cloned pool: the
   * buy of real-swap and the buy of zz-paper-real-unico deliver exactly RECORDED_SELL_UNITS, but a third buy delivered
   * one base unit less (35.728.671), so its sale could never be quoted. The position of zz-paper-real-unico is the last
   * one that can be sold, and it is a stopped REAL bot holding the token: exactly what M5 and M6 need.
   */
  async function holdersOfTheRecordedSale(request: APIRequestContext): Promise<string[]> {
    const sellUnits = recorded().RECORDED_SELL_UNITS ?? '';
    const holders: string[] = [];
    let cursor: string | null = null;
    do {
      const path: string = `/api/v1/bots?market=REAL&state=STOPPED&limit=100${
        cursor ? `&cursor=${encodeURIComponent(cursor)}` : ''
      }`;
      const listing = (await (await call(request, 'GET', path)).json()) as {
        items: { botId: string }[];
        nextCursor: string | null;
      };
      for (const bot of listing.items) {
        const preview = await call(
          request,
          'GET',
          `/api/v1/bots/${bot.botId}/position-close-requests/preview`,
        );
        expect(preview.status(), `the preview of the stopped REAL bot ${bot.botId}`).toBe(200);
        const { positions } = (await preview.json()) as {
          positions: { mint: string; availableBaseUnits: string }[];
        };
        if (positions.some((p) => p.mint === mint && p.availableBaseUnits === sellUnits)) {
          holders.push(bot.botId);
        }
      }
      cursor = listing.nextCursor;
    } while (cursor);
    return holders;
  }

  test('a stopped REAL bot holds the recorded mint, bought by the bot itself (zz-paper-real-unico)', async ({
    request,
  }) => {
    const holders = await holdersOfTheRecordedSale(request);
    expect(
      holders.length,
      'zz-paper-real-unico leaves its stopped REAL bot holding exactly RECORDED_SELL_UNITS of the recorded mint',
    ).toBeGreaterThan(0);
    botId = holders[0] ?? '';
    const bot = (await (await call(request, 'GET', `/api/v1/bots/${botId}`)).json()) as {
      name: string;
      market: string;
      state: string;
    };
    expect(bot.market).toBe('REAL');
    expect(bot.state).toBe('STOPPED');
    botName = bot.name;
    // The position is the bot's own: its confirmed BUY of the recorded mint.
    const orders = (await (await call(request, 'GET', '/api/v1/real/orders')).json()) as Orders;
    expect(
      orders.items.filter((o) => o.botId === botId && o.side === 'BUY').map((o) => o.state),
    ).toContain('CONFIRMED');

    await page.goto(`/bots/${botId}`);
    await expect(page.getByTestId('bot-state')).toHaveText('Encerrado', { timeout: 30_000 });
  });

  test('the deletion is refused with the tokens of the bot and "Encerrar posições" sells them (M5, M6)', async () => {
    test.setTimeout(SOLD_WITHIN_MS + 60_000);
    await page.getByTestId('bot-delete').click();
    await page.getByTestId('bot-delete-confirm').click();
    await expect(page.getByTestId('bot-delete-refused')).toHaveText(
      'Este bot ainda tem tokens. Encerre as posições antes de excluir.',
    );
    await page.getByTestId('bot-delete-close-positions').click();

    await expect(page.getByTestId('real-close-warning')).toContainText(
      'As vendas saem da carteira do bot e o SOL fica nela.',
    );
    // F6 item 1: each token of the bot with the quantity of the bot available now, before the request.
    const units = (recorded().RECORDED_SELL_UNITS ?? '').replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    await expect(page.getByTestId('real-close-preview-quantity').first()).toHaveText(
      `${units} unidades base`,
    );
    await page.getByTestId('real-close-request').click();
    await expect(page.getByTestId('real-close-position-status')).toHaveText('Vendida', {
      timeout: SOLD_WITHIN_MS,
    });
    await expect(page.getByTestId('real-close-status')).toContainText(
      'Todas as posições foram vendidas.',
    );

    // At 360 px the table scrolls inside its region and the page never sideways.
    await page.setViewportSize({ width: 360, height: 800 });
    await expect(page.getByTestId('real-close-table')).toHaveAttribute('role', 'region');
    expect(await sideScroll(page), 'the closing scrolls sideways at 360 px').toBeLessThanOrEqual(0);
    await page.setViewportSize({ width: 1280, height: 900 });
  });

  test('"Excluir bot" deletes the bot (MARKED)', async () => {
    await page.getByTestId('real-close-delete').click();
    await expect(page.getByTestId('bot-delete-body')).toContainText('(Real)');
    await page.getByTestId('bot-delete-confirm').click();
    await page.waitForURL((url) => url.pathname === '/bots', { timeout: 30_000 });
  });

  test('the P&L REAL keeps the deleted bot with "Excluído", in SOL and never in the PAPER block', async ({
    request,
  }) => {
    const body = (await (await call(request, 'GET', '/api/v1/pnl/by-mode')).json()) as ByMode;
    const line = body.real.bots?.find((bot) => bot.botId === botId);
    expect(line, 'the deleted REAL bot keeps its line').toBeDefined();
    expect(line?.deletedAt, 'the line says when it was deleted').toBeTruthy();
    expect(line?.linkable).toBe(false);
    expect(BigInt(line?.feesLamports ?? '0'), 'in lamports (SOL)').toBeGreaterThan(0n);
    expect(body.paper.bots?.some((bot) => bot.botId === botId) ?? false).toBe(false);

    // 261216-web-canvas-fidelity U3 (BR3.14; Q5; WebPnl): the screen of the P&L is the PAPER one only, so the deleted
    // REAL bot keeps its line in the REAL block of C4 (above) and never shows on it.
    await page.goto('/pnl');
    await expect(page.getByTestId('pnl-block-PAPER-cards')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('pnl-block-PAPER')).not.toContainText(botName);
    await expect(page.getByTestId('pnl-block-REAL')).toHaveCount(0);
    await page.setViewportSize({ width: 360, height: 800 });
    expect(await sideScroll(page), '/pnl scrolls sideways at 360 px').toBeLessThanOrEqual(0);
  });
});
