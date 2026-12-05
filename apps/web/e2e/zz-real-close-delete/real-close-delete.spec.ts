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
import { LAMPORTS_PER_SOL, airdrop, encode, transfer } from '../real-bot-wallet/local-validator';

const API = process.env.API_BASE_URL ?? 'http://localhost:8080';
/** The test-only first cycle of the worker runs a new test bot within about 10 s; the REAL order then settles. */
const BUY_WITHIN_MS = 180_000;
/** The job of the closing runs every 5 s; the sale is quoted, signed in AUTO_FULL, sent and confirmed. */
const SOLD_WITHIN_MS = 180_000;
/** A name of its own per run: the smoke account keeps its bots between runs. */
const RUN = Date.now().toString(36);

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
 * 1. a REAL bot of the recorded mint buys once (the test strategy of the recorded swap) and is stopped;
 * 2. its deletion is refused with "Este bot ainda tem tokens" and "Encerrar posições" opens the closing (M6), which sells
 *    the token of the bot and shows "Vendida";
 * 3. "Excluir bot" deletes it (MARKED);
 * 4. the P&L REAL keeps its line with "Excluído", in SOL, never in the PAPER block;
 * 5. at 360 px the closing and the bot screen do not scroll sideways.
 *
 * Needs the bot wallet of real-bot-wallet in AUTO_FULL (real-v2-exits). The folder is named zz-* (project.md "Testing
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
  let botAddress = '';
  let botId = '';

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

  async function totalLamports(request: APIRequestContext): Promise<bigint> {
    const wallet = (await (await call(request, 'GET', '/api/v1/real/bot-wallet')).json()) as {
      balance: { totalLamports: string };
    };
    return BigInt(wallet.balance.totalLamports);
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
      address: string;
      mode: string;
    };
    botAddress = wallet.address;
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
   * The test strategy of the recorded swap holds (never buys) while the bot wallet has a position in the recorded mint,
   * and zz-paper-real-unico leaves one: its REAL bot bought the mint and was only stopped. So, before this spec creates
   * its bot, every stopped REAL bot of the smoke account that still holds the mint closes it through the close request
   * (the route this Unit adds), and the request must end COMPLETED. Without this the new bot only HOLDs and never buys
   * (red ci 47468060403).
   */
  async function emptyTheRecordedMint(request: APIRequestContext) {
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
        if (positions.some((p) => p.mint === mint && p.availableBaseUnits !== '0')) {
          holders.push(bot.botId);
        }
      }
      cursor = listing.nextCursor;
    } while (cursor);

    for (const holder of holders) {
      const created = await call(request, 'POST', `/api/v1/bots/${holder}/position-close-requests`);
      expect(created.status(), `the close request of the bot ${holder}`).toBe(202);
      const { requestId } = (await created.json()) as { requestId: string };
      await expect(async () => {
        const read = await call(
          request,
          'GET',
          `/api/v1/bots/${holder}/position-close-requests/${requestId}`,
        );
        expect(((await read.json()) as { status: string }).status).toBe('COMPLETED');
      }).toPass({ timeout: SOLD_WITHIN_MS, intervals: [5_000] });
    }
  }

  test('a REAL bot of the recorded mint buys once and is stopped', async ({ request }) => {
    test.setTimeout(SOLD_WITHIN_MS + BUY_WITHIN_MS + 120_000);
    await emptyTheRecordedMint(request);
    const before = await totalLamports(request);
    await airdrop(main.address, 2n * LAMPORTS_PER_SOL);
    await transfer(main, botAddress, LAMPORTS_PER_SOL);
    await expect(async () => {
      expect(await totalLamports(request)).toBe(before + LAMPORTS_PER_SOL);
    }).toPass({ timeout: 120_000, intervals: [5_000] });

    await page.goto('/bots/new');
    await expect(page.getByTestId('mode-REAL')).toHaveAttribute('aria-disabled', 'false', {
      timeout: 30_000,
    });
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(`Encerrar real e2e ${RUN}`);
    await page.getByTestId('mode-REAL').check();
    await page.getByTestId('bot-create-submit').click();
    await page.getByTestId('real-confirm-check').check();
    await page.getByTestId('real-confirm-create').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    await page.getByTestId('wizard-kind-TOKENS').check();
    await page.getByTestId('wizard-mint').fill(mint);
    await page.getByTestId('wizard-add-token').click();
    await page.getByTestId('wizard-next-1').click();
    await expect(page.getByTestId('real-limits-values')).toBeVisible({ timeout: 30_000 });
    await page.getByTestId('real-limits-continue').click();
    await page.getByTestId('wizard-next-3').click();
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname), {
      timeout: 30_000,
    });
    botId = new URL(page.url()).pathname.split('/').pop() ?? '';

    await expect(async () => {
      const response = await call(request, 'GET', '/api/v1/real/orders');
      const buys = ((await response.json()) as Orders).items.filter(
        (o) => o.botId === botId && o.side === 'BUY',
      );
      expect(buys.map((o) => o.state)).toContain('CONFIRMED');
    }).toPass({ timeout: BUY_WITHIN_MS, intervals: [5_000] });

    await page.reload();
    await page.getByTestId('bot-stop').click();
    await page.getByTestId('bot-stop-confirm').click();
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
    await expect(page.getByTestId('real-close-preview-quantity').first()).toContainText(
      'unidades base',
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

    await page.goto('/pnl');
    await expect(
      page.locator('[data-deleted="true"]', { hasText: `Encerrar real e2e ${RUN}` }),
    ).toContainText('Excluído', { timeout: 30_000 });
    await page.setViewportSize({ width: 360, height: 800 });
    expect(await sideScroll(page), '/pnl scrolls sideways at 360 px').toBeLessThanOrEqual(0);
  });
});
