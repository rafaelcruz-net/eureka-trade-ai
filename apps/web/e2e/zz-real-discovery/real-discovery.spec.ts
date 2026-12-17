import { randomUUID } from 'node:crypto';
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

/**
 * The slots of the worker run at minute 1 of every 5 (slot-cron '0 1/5 * * * *'); a bot started just after one waits
 * for the next. Six and a half minutes cover the worst case and the refresh of the resolved model (60 s).
 */
const FIRST_CYCLE_WITHIN_MS = 390_000;

/** A name of its own per run: the smoke account keeps its bots between runs. */
const RUN = Date.now().toString(36);

type DefaultFilter = { rules: { field: string; operator: string; value: string }[] };
type ScannerPage = { items: { mint: string }[] };

/** How far the page scrolls sideways; 0 or less means it does not (project.md "Code Style"). */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/**
 * 261201-bot-delete-discovery U3, Step 19 (US4.1, US4.2; M3, M4; BR1.1, BR2.2, BR3.1, BR3.5): on the local validator,
 * the person creates a REAL bot in "Descoberta automática" through the confirmation M3: without the box the button does
 * not send, with it the bot is validated. The most liquid token that passes the default filter is blocked through the
 * route of the administrator (the screen of the administrator calls the same route), the bot starts, and its first
 * cycle never shows the blocked token in "Tokens do último ciclo". The confirmation and the bot screen do not scroll
 * sideways at 360 px. The bot is stopped and the token unblocked at the end.
 *
 * Needs the bot wallet and the release of the specs before it (real-bot-wallet, real-v2-exits) and the administrator
 * of scripts/verify.sh (SMOKE_ADMIN_WALLET_FILE). The folder is named zz-* (project.md "Testing Posture"); the project
 * owner adds it to scripts/verify.sh after e2e/zz-bot-deletion. Wallets and keys are generated in test code; nothing
 * here talks to devnet, mainnet or a real KMS.
 */
test.describe
  .serial('a REAL bot in the automatic discovery, accepted and without the blocked tokens', () => {
  test.setTimeout(FIRST_CYCLE_WITHIN_MS + 180_000);

  let main: SmokeWallet;
  let admin: SmokeWallet;
  let page: Page;
  let guestToken = '';
  let adminToken = '';
  let botId = '';
  let blockedMint = '';

  async function signIn(request: APIRequestContext, wallet: SmokeWallet, prefix: string) {
    const challenge = await postWithinLoginLimit(request, `${API}${prefix}/challenge`, {
      walletAddress: wallet.address,
    });
    expect(challenge.ok(), `challenge of ${prefix}`).toBe(true);
    const { message } = (await challenge.json()) as { message: string };
    const verify = await postWithinLoginLimit(request, `${API}${prefix}/verify`, {
      walletAddress: wallet.address,
      message,
      signature: encode(signWith(wallet, message)),
      provider: 'PHANTOM',
    });
    expect(verify.ok(), `verify of ${prefix}`).toBe(true);
    return ((await verify.json()) as { accessToken: string }).accessToken;
  }

  async function guest(request: APIRequestContext, method: 'GET' | 'POST', path: string) {
    return request.fetch(`${API}${path}`, {
      method,
      headers: {
        Authorization: `Bearer ${guestToken}`,
        ...(method === 'POST' ? { 'Idempotency-Key': randomUUID() } : {}),
      },
    });
  }

  async function adminCall(
    request: APIRequestContext,
    method: 'POST' | 'DELETE',
    path: string,
    data?: object,
  ) {
    return request.fetch(`${API}/api/v1/admin/real${path}`, {
      method,
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'Content-Type': 'application/json',
        'Idempotency-Key': randomUUID(),
      },
      data,
    });
  }

  /** The most liquid token of the scanner that passes the five rules of the default filter in force. */
  async function mostLiquidCandidate(request: APIRequestContext): Promise<string> {
    const filter = (await (
      await guest(request, 'GET', '/api/v1/discovery/default-filter')
    ).json()) as DefaultFilter;
    const value = (field: string) => filter.rules.find((rule) => rule.field === field)?.value ?? '';
    const query = new URLSearchParams({
      sort: 'LIQUIDITY',
      order: 'DESC',
      limit: '1',
      minLiquidity: value('LIQUIDITY'),
      minVolume24h: value('VOLUME_24H'),
      minHolders: String(Math.ceil(Number(value('HOLDERS')))),
      maxRiskScore: String(Math.floor(Number(value('RISK_SCORE')))),
    });
    const scanner = (await (
      await guest(request, 'GET', `/api/v1/scanner/tokens?${query.toString()}`)
    ).json()) as ScannerPage;
    return scanner.items[0]?.mint ?? '';
  }

  test.beforeAll(async ({ browser, request }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 4 + 120_000);
    const adminFile = process.env.SMOKE_ADMIN_WALLET_FILE;
    if (!adminFile) {
      throw new Error('the REAL discovery spec needs SMOKE_ADMIN_WALLET_FILE (scripts/verify.sh)');
    }
    main = loadSmokeWallet();
    admin = loadSmokeWallet(adminFile);
    guestToken = await signIn(request, main, '/api/v1/auth');
    adminToken = await signIn(request, admin, '/api/v1/admin/auth');
    page = await browser.newPage();
    await installTestWallet(page, main);
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async ({ request }) => {
    // No bot of this spec keeps cycling, and the block list returns to what it was.
    if (botId !== '') {
      const stopped = await guest(request, 'POST', `/api/v1/bots/${botId}/commands/stop`);
      expect([200, 409], `the bot ${botId} must end stopped`).toContain(stopped.status());
    }
    if (blockedMint !== '') {
      const unblocked = await adminCall(request, 'DELETE', `/token-blocks/${blockedMint}`);
      expect(unblocked.ok(), 'the token of this spec is unblocked').toBe(true);
    }
    await page?.close();
  });

  test('creates a REAL bot in the discovery only after the box of the confirmation (M3)', async () => {
    await page.goto('/bots/new');
    await expect(page.getByTestId('mode-REAL')).toHaveAttribute('aria-disabled', 'false', {
      timeout: 30_000,
    });
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(`Descoberta real e2e ${RUN}`);
    await page.getByTestId('mode-REAL').check();
    await page.getByTestId('bot-create-submit').click();
    await page.getByTestId('real-confirm-check').check();
    await page.getByTestId('real-confirm-create').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    botId = new URL(page.url()).pathname.split('/').pop() ?? '';

    // BR1.7: a REAL draft keeps the discovery; step 1 saves it without the acceptance.
    await expect(page.getByTestId('wizard-kind-DISCOVERY')).toBeChecked();
    await expect(page.getByTestId('wizard-filter-version')).toContainText('Filtro padrão (versão');
    await page.getByTestId('wizard-next-1').click();
    await expect(page.getByTestId('real-limits-values')).toBeVisible({ timeout: 30_000 });
    await page.getByTestId('real-limits-continue').click();

    // BR3.1: the warning and the box unchecked; without it the button does not send.
    await expect(page.getByTestId('wizard-real-warning')).toContainText(
      'Este bot escolhe sozinho os tokens que compra',
    );
    const box = page.getByRole('checkbox', {
      name: 'Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL',
    });
    await expect(box).not.toBeChecked();
    await expect(page.getByTestId('wizard-next-3')).toBeDisabled();

    // BR3.5: the confirmation does not scroll sideways at 360 px.
    await page.setViewportSize({ width: 360, height: 800 });
    expect(
      await sideScroll(page),
      'the confirmation scrolls sideways at 360 px',
    ).toBeLessThanOrEqual(0);
    await page.setViewportSize({ width: 1280, height: 900 });

    await box.check();
    await page.getByTestId('wizard-next-3').click();
    await expect(page.getByTestId('wizard-start')).toHaveText('Iniciar bot real');
  });

  test('blocks the most liquid candidate through the route of the administrator', async ({
    request,
  }) => {
    blockedMint = await mostLiquidCandidate(request);
    expect(blockedMint, 'a token of the simulated market passes the default filter').toMatch(
      /^[1-9A-HJ-NP-Za-km-z]{32,44}$/,
    );
    const blocked = await adminCall(request, 'POST', '/token-blocks', {
      mint: blockedMint,
      reason: `e2e U3 ${RUN}`,
    });
    expect(blocked.ok(), 'the token is blocked for every REAL bot').toBe(true);
  });

  test('starts the bot and its last cycle never shows the blocked token (BR2.2)', async () => {
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname), {
      timeout: 30_000,
    });
    // 261216-web-canvas-fidelity U3 (BR3.12; Q4; WebBot): "Filtro padrão, versão N" on the screen of the bot.
    await expect(page.getByTestId('bot-filter-default-version')).toContainText(
      'Filtro padrão, versão',
    );

    await expect(async () => {
      await page.reload();
      await expect(page.getByTestId('bot-last-cycle-at')).toBeVisible({ timeout: 10_000 });
    }).toPass({ timeout: FIRST_CYCLE_WITHIN_MS, intervals: [15_000] });

    const rows = page.getByTestId('bot-last-cycle-row');
    expect(await rows.count(), 'at most 10 tokens per cycle (BR2.8)').toBeLessThanOrEqual(10);
    // Each row names its mint in the title of its header and in the test ids of its cells.
    await expect(page.locator(`th[title="${blockedMint}"]`)).toHaveCount(0);
    await expect(page.locator(`[data-testid^="bot-last-cycle-${blockedMint}-"]`)).toHaveCount(0);
  });

  test('at 360 px the bot screen does not scroll sideways (BR3.5)', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    await page.reload();
    await expect(page.getByTestId('bot-last-cycle')).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), 'the bot screen scrolls sideways at 360 px').toBeLessThanOrEqual(
      0,
    );
  });

  test('stops its bot at the end', async () => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await page.getByTestId('bot-stop').click();
    await expect(page.getByTestId('bot-stop-dialog')).toBeVisible();
    await page.getByTestId('bot-stop-confirm').click();
    await expect(page.getByTestId('bot-state')).toHaveText(/Encerrado|Encerramento pendente/);
  });
});
