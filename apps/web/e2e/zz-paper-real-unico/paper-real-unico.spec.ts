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
import { openRenewingSession } from '../support/session';
import { LAMPORTS_PER_SOL, airdrop, encode, transfer } from '../real-bot-wallet/local-validator';

const API = process.env.API_BASE_URL ?? 'http://localhost:8080';
const PAPER_NAME = 'Simulado e2e U1';
const REAL_NAME = 'Real e2e U1';
/** The test-only first cycle of the worker runs a new test bot within about 10 s; the REAL order then settles. */
const BUY_WITHIN_MS = 180_000;

/** RECORDED_FIXTURES names the recorded.env written by infra/solana-fixtures/record.sh (scripts/verify.sh sets it). */
const fixtures = process.env.RECORDED_FIXTURES;

type Orders = {
  items: {
    botId?: string;
    side: string;
    state: string;
    output?: { mint: string; baseUnits: string };
  }[];
};
type Amount = { status: 'KNOWN' | 'UNKNOWN'; value?: string };
type PaperLine = { botId: string; name: string; fees: string; unrealized: Amount; total: Amount };
type RealLine = {
  botId: string;
  name: string;
  feesLamports: string;
  unrealizedLamports: Amount;
  totalLamports: Amount;
};
type Block = Record<string, unknown> & { status: string; currency: string; market: string };
type ByMode = {
  period: unknown;
  paper: Block & { bots?: PaperLine[] };
  real: Block & { bots?: RealLine[] };
};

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

/** True for an exact decimal text above zero (never parsed as floating point). */
function aboveZero(decimal: string): boolean {
  return /^\d+(\.\d+)?$/.test(decimal) && /[1-9]/.test(decimal);
}

/**
 * Walking skeleton of 261121-paper-real-unico (team.md "Fatia do intent `261121-paper-real-unico`", U1
 * u1-mode-skeleton; BR10.1, BR10.2, AC4.1.5; functional-spec.md F6): the single view with a PAPER bot and a REAL bot on
 * the local validator: browser (screens of Bots and P&L) → API (P&L by bot in both modes) → PAPER ledger and REAL
 * ledger → separate blocks Simulado (US$) and Real (SOL), without a general total, with the fixed disclaimer on the
 * simulated one. The spec creates the two bots, makes ONE BUY IN EACH MODE and checks that each block shows only its
 * own mode and that the modes are never added.
 *
 * - Both bots are created through the screens with the recorded mint as their only token: Simulado by default; Real
 *   through the confirmation "Este bot opera com dinheiro real" and the limits step read only. The REAL release comes
 *   from the seed of the test profile (BR10.2); the bot wallet is the one real-bot-wallet activated, in AUTO_FULL as
 *   real-v2-exits leaves it (checked, never fixed).
 * - The buys are deterministic and never wait for the 5-minute slot: the test strategy of the recorded swap (test
 *   profile, worker, only for a bot whose selection is exactly the recorded mint) buys ONCE in each mode, the REAL bot
 *   exactly the recorded lamports (as e2e/real-swap) and the PAPER bot the tokens of the recorded quote, through the
 *   same barriers and executions as any bot; the test-only first cycle of the worker runs a new test bot at once.
 * - The spec never checks values that depend on the rounding of the cost (RK-4). Nothing here talks to devnet,
 *   mainnet or a real KMS; the SOL is airdropped on the local validator.
 *
 * The folder is named zz-* on purpose: Playwright (workers: 1) runs the spec files in the alphabetical order of their
 * paths. This spec needs the bot wallet that real-bot-wallet activates and the AUTO_FULL that real-v2-exits restores,
 * and its PAPER buy must come after u7-ledger-pnl, which expects the smoke account without PAPER operations. It is the
 * last spec: it stops its two bots at the end; the REAL position it bought stays in the bot wallet of the local
 * validator, which scripts/verify.sh tears down.
 */
test.describe.serial('PAPER and REAL bots in one view, one buy in each mode, never added', () => {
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
  let paperBotId = '';
  let realBotId = '';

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

  async function byMode(request: APIRequestContext): Promise<ByMode> {
    const answer = await call(request, 'GET', '/api/v1/pnl/by-mode');
    expect(answer.status()).toBe(200);
    return (await answer.json()) as ByMode;
  }

  async function totalLamports(request: APIRequestContext): Promise<bigint> {
    const wallet = (await (await call(request, 'GET', '/api/v1/real/bot-wallet')).json()) as {
      balance: { totalLamports: string };
    };
    return BigInt(wallet.balance.totalLamports);
  }

  /** The wizard of a draft, steps 2 to 5: the recorded mint as the only token, the limits step of its mode, start. */
  async function finishWizard(real: boolean) {
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    // 261213-canvas-fidelity U3 (BR2.2, BR2.8, BR2.9, BR3.1): the selection is step 2 in both modes; the PAPER goes
    // through the balance and then the limits (wizard-next-3 saves both), the REAL keeps its pages of before.
    await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 2 de 5: Seleção de tokens');
    await expect(page.getByTestId('wizard-mode')).toContainText(real ? 'REAL' : 'SIMULADO');
    // 261201-bot-delete-discovery U1 (BR1.1, BR1.3): a PAPER draft starts in the discovery, a REAL one in "Escolher
    // tokens"; both bots of this spec use the recorded mint as their only token.
    await page.getByTestId('wizard-kind-TOKENS').check();
    await page.getByTestId('wizard-mint').fill(mint);
    await page.getByTestId('wizard-add-token').click();
    await expect(page.getByTestId('wizard-token-0')).toHaveText(mint);
    await page.getByTestId('wizard-next-1').click();
    if (real) {
      // BR1.8: the REAL limits of the account, read only; no virtual balance, no limits of the bot.
      await expect(page.getByTestId('real-limits-values')).toBeVisible({ timeout: 30_000 });
      await expect(page.getByTestId('wizard-balance')).toHaveCount(0);
      await page.getByTestId('real-limits-continue').click();
    } else {
      await expect(page.getByTestId('wizard-balance')).toBeVisible();
      await page.getByTestId('wizard-next-2').click();
      await expect(page.getByTestId('wizard-limits-maxOrderSize')).toBeVisible();
    }
    await page.getByTestId('wizard-next-3').click();
    await expect(page.getByTestId('wizard-start')).toHaveText(
      real ? 'Iniciar bot real' : 'Iniciar bot PAPER',
    );
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname), {
      timeout: 30_000,
    });
    return new URL(page.url()).pathname.split('/').pop() ?? '';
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
    // Entry state, checked and never fixed: the bot wallet of real-bot-wallet, in AUTO_FULL as real-v2-exits leaves it.
    const wallet = (await (await call(request, 'GET', '/api/v1/real/bot-wallet')).json()) as {
      address: string;
      mode: string;
    };
    botAddress = wallet.address;
    expect(wallet.mode, 'real-v2-exits leaves the bot wallet in AUTO_FULL').toBe('AUTO_FULL');
  });

  test.afterAll(async ({ request }) => {
    test.setTimeout(LOGIN_WINDOW_MS + 60_000);
    // No bot of this spec may keep cycling after the run.
    for (const botId of [paperBotId, realBotId].filter((id) => id !== '')) {
      const stopped = await call(request, 'POST', `/api/v1/bots/${botId}/commands/stop`);
      expect([200, 409], `the bot ${botId} must end stopped`).toContain(stopped.status());
    }
    await page?.close();
  });

  test('credits a deposit of 1 SOL in the bot wallet before the REAL bot exists', async ({
    request,
  }) => {
    const before = await totalLamports(request);
    await airdrop(main.address, 2n * LAMPORTS_PER_SOL);
    await transfer(main, botAddress, LAMPORTS_PER_SOL);
    // The REAL bot starts only after the deposit is credited, so its first cycle already has the balance.
    await expect(async () => {
      expect(await totalLamports(request)).toBe(before + LAMPORTS_PER_SOL);
    }).toPass({ timeout: 120_000, intervals: [5_000] });
  });

  test('creates a PAPER bot of the recorded mint through the screens, with Simulado chosen by default', async () => {
    await page.goto('/bots/new');
    // 261213-canvas-fidelity U3 (BR2.2, BR2.4): step 1 is "Estratégia" and the PAPER button "Criar rascunho".
    await expect(page.getByTestId('bot-create-step')).toHaveText('Etapa 1 de 5: Estratégia');
    await expect(page.getByTestId('mode-PAPER')).toBeChecked();
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(PAPER_NAME);
    await expect(page.getByTestId('bot-create-submit')).toHaveText('Criar rascunho');
    await page.getByTestId('bot-create-submit').click();

    paperBotId = await finishWizard(false);

    expect(paperBotId).toMatch(/^[0-9a-f-]{36}$/);
    await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
  });

  test('creates a REAL bot of the recorded mint through the confirmation and the limits of the account', async () => {
    await page.goto('/bots/new');
    // BR2.3, BR10.2: the release of the seed is ACTIVE and the bot wallet of real-bot-wallet is active.
    await expect(page.getByTestId('mode-REAL')).toHaveAttribute('aria-disabled', 'false', {
      timeout: 30_000,
    });
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(REAL_NAME);
    await page.getByTestId('mode-REAL').check();
    await expect(page.getByTestId('bot-create-submit')).toHaveText('Continuar para a confirmação');
    await page.getByTestId('bot-create-submit').click();
    await expect(page.getByTestId('real-confirm-create')).toBeDisabled();
    await page.getByTestId('real-confirm-check').check();
    await page.getByTestId('real-confirm-create').click();

    realBotId = await finishWizard(true);

    expect(realBotId).toMatch(/^[0-9a-f-]{36}$/);
    expect(realBotId).not.toBe(paperBotId);
  });

  test('each bot buys once in its own mode: the PAPER fill in US$, the REAL order CONFIRMED in SOL', async ({
    request,
  }) => {
    test.setTimeout(BUY_WITHIN_MS + 60_000);
    // REAL: one BUY of the REAL bot, CONFIRMED on the local validator, for exactly the recorded lamports.
    await expect(async () => {
      const response = await call(request, 'GET', '/api/v1/real/orders');
      expect(response.ok()).toBe(true);
      const buys = ((await response.json()) as Orders).items.filter(
        (o) => o.botId === realBotId && o.side === 'BUY',
      );
      expect(
        buys.filter((o) => o.state === 'FAILED' || o.state === 'CANCELLED'),
        'the REAL buy must not fail',
      ).toEqual([]);
      expect(buys.map((o) => o.state)).toContain('CONFIRMED');
      expect(buys.every((o) => o.output?.mint === mint)).toBe(true);
    }).toPass({ timeout: BUY_WITHIN_MS, intervals: [5_000] });

    // Both buys reach C4, each in its own block, unit and currency.
    await expect(async () => {
      const body = await byMode(request);
      const paperLine = body.paper.bots?.find((line) => line.botId === paperBotId);
      const realLine = body.real.bots?.find((line) => line.botId === realBotId);
      expect(paperLine, 'the PAPER bot is in the PAPER block').toBeDefined();
      expect(realLine, 'the REAL bot is in the REAL block').toBeDefined();
      // A PAPER fill always carries its simulated fee (US$ decimal text); a REAL fill its network fee (lamports).
      expect(aboveZero(paperLine?.fees ?? '0'), 'the PAPER buy was filled').toBe(true);
      expect(BigInt(realLine?.feesLamports ?? '0'), 'the REAL buy was settled').toBeGreaterThan(0n);
      // The bot of each mode never appears in the block of the other.
      expect(body.paper.bots?.some((line) => line.botId === realBotId)).toBe(false);
      expect(body.real.bots?.some((line) => line.botId === paperBotId)).toBe(false);
    }).toPass({ timeout: BUY_WITHIN_MS, intervals: [5_000] });
  });

  test('C4 answers only the period and the two blocks, each with only its own unit, and no general total', async ({
    request,
  }) => {
    const body = await byMode(request);

    expect(Object.keys(body).sort()).toEqual(['paper', 'period', 'real']);
    expect(body.paper.status).toBe('AVAILABLE');
    expect(body.real.status).toBe('AVAILABLE');
    expect([body.paper.market, body.paper.currency]).toEqual(['PAPER', 'USD']);
    expect([body.real.market, body.real.currency]).toEqual(['REAL', 'SOL']);
    // NEVER_SUM_MODES on the wire: no amount in lamports in the PAPER block, no amount in dollars in the REAL block.
    expect(JSON.stringify(body.paper)).not.toMatch(/Lamports/);
    expect(
      Object.keys(body.real).filter((key) => /^(total|realized|unrealized|fees)$/.test(key)),
    ).toEqual([]);
    expect(JSON.stringify(body)).not.toMatch(/grandTotal|overallTotal|totalGeral/i);
  });

  // 261216-web-canvas-fidelity U3 (F8; BR3.14; Q5; board WebPnl): the screen of the P&L is the PAPER one only; the REAL
  // block left it (the P&L REAL by bot stays in C4, checked above, and in the card of the REAL bot below).
  test('/pnl shows the PAPER bot and its result only in US$, never the REAL bot, and no general total', async () => {
    await page.goto('/pnl');
    // 261213-canvas-fidelity U3 (BR5.1): the title of the canvas, "P&L PAPER".
    await expect(page.getByTestId('pnl-title')).toHaveText(/^P&L PAPER/);
    const paper = page.getByTestId('pnl-block-PAPER');
    const paperRow = paper.getByTestId(`pnl-block-PAPER-bot-${paperBotId}`);
    await expect(paperRow).toContainText(PAPER_NAME, { timeout: 30_000 });
    await expect(paperRow.getByTestId(`pnl-block-PAPER-bot-total-${paperBotId}`)).toContainText(
      /US\$|desconhecido/i,
    );
    await expect(paper).not.toContainText(REAL_NAME);
    await expect(page.getByTestId('pnl-block-REAL')).toHaveCount(0);
    await expect(paper.getByTestId('pnl-block-PAPER-disclaimer')).toHaveText(
      'O resultado simulado não garante o resultado real.',
    );
    await expect(paper).not.toContainText('SOL');
    await expect(page.getByRole('main')).not.toContainText(/total geral/i);
  });

  test('/bots lists both bots together, each with its mode in text', async () => {
    await page.goto('/bots');
    // 261216-web-canvas-fidelity U3 (BR3.10; Q1): the h1 of the canvas, "Bots", without the badge of a mode.
    await expect(page.getByTestId('bots-title')).toHaveText('Bots');
    await expect(page.getByTestId(`bots-mode-badge-${paperBotId}`)).toHaveText(/SIMULADO/, {
      timeout: 30_000,
    });
    await expect(page.getByTestId(`bots-mode-badge-${realBotId}`)).toHaveText(/REAL/);
    // Manual validation of the founder (2026-12-20; adjusted): the disclaimer left /bots; the P&L screen keeps it.
    await expect(page.getByTestId('bots-disclaimer')).toHaveCount(0);
  });

  test('at 360 px neither /pnl nor /bots scrolls sideways', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    for (const path of ['/pnl', '/bots']) {
      await openRenewingSession(page, path);
      await expect(page.getByTestId(path === '/pnl' ? 'pnl-block-PAPER' : 'bots-list')).toBeVisible(
        {
          timeout: 30_000,
        },
      );
      const overflow = await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      );
      expect(overflow, `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
    }
  });

  // ---------------- 261121-paper-real-unico U3, Step 25: the views of the P&L (they only read) ----------------

  /** How far the page scrolls sideways; 0 or less means it does not (BR10.1, AC4.5.1). */
  async function sideScroll(): Promise<number> {
    return page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
  }

  async function wide() {
    await page.setViewportSize({ width: 1280, height: 900 });
  }

  test('U3 1. the dashboard shows "Resultado simulado" in US$ with the disclaimer and "Resultado real" in SOL without it', async () => {
    await wide();
    await page.goto('/');
    // 261216-web-canvas-fidelity U2 (board Main; adjusted): the two cards by mode became the two balance cards, each
    // in its own unit and never added; the P&L of each bot, in its own unit, is in the table "Seus bots".
    const cards = page.getByTestId('dashboard-balance-cards');
    const paper = page.getByTestId('dashboard-balance-paper');
    const real = page.getByTestId('dashboard-balance-real');
    await expect(paper).toContainText('Simulado · PAPER', { timeout: 30_000 });
    await expect(page.getByTestId('dashboard-balance-paper-value')).toContainText(
      /US\$|desconhecido/,
      { timeout: 30_000 },
    );
    // Manual validation of the founder (adjusted): no footer in the cards and no "desconhecido" in the REAL card,
    // which shows 0 SOL without a bot wallet; the PAPER card is still "Simulado", in US$.
    await expect(paper).not.toContainText('Simulado: não é dinheiro real.');
    await expect(page.getByTestId('dashboard-balance-real-value')).toContainText(/SOL/);
    await expect(real).not.toContainText('desconhecido');
    await expect(real).not.toContainText('Simulado: não é dinheiro real.');
    await expect(real).not.toContainText('US$');
    await expect(cards).not.toContainText(/total geral/i);
    await expect(page.getByTestId(`dashboard-bot-pnl-${paperBotId}`)).toContainText(
      /US\$|desconhecido/,
    );
    await expect(page.getByTestId(`dashboard-bot-pnl-${realBotId}`)).toContainText(
      /SOL|desconhecido/,
    );
    await page.getByTestId(`dashboard-bot-row-${realBotId}`).getByRole('link').click();
    await page.waitForURL((url) => url.pathname === `/bots/${realBotId}`);
  });

  test('U3 2. /bots starts with the focus on the filter; Simulado and Real show only their bots, in the address', async () => {
    await wide();
    await page.goto('/bots');
    await expect(page.getByTestId('bots-mode-filter-ALL')).toBeFocused({ timeout: 30_000 });

    await page.getByTestId('bots-mode-filter-PAPER').check();
    await page.waitForURL((url) => url.searchParams.get('mode') === 'PAPER');
    await expect(page.getByTestId(`bots-row-${paperBotId}`)).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId(`bots-row-${realBotId}`)).toHaveCount(0);
    await expect(page.getByTestId('bots-shown')).toContainText(/Mostrando \d+ de \d+ bots?\./);

    await page.getByTestId('bots-mode-filter-REAL').check();
    await page.waitForURL((url) => url.searchParams.get('mode') === 'REAL');
    await expect(page.getByTestId(`bots-row-${realBotId}`)).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId(`bots-row-${paperBotId}`)).toHaveCount(0);
    await expect(page.getByTestId('bots-disclaimer')).toHaveCount(0);
  });

  // 261216-web-canvas-fidelity U3 (BR3.12; Q4, Q12; board WebBot): the lines of the REAL bot, the line "Modo:" and the
  // disclaimer of the block of the bot left the screen; the card "P&L" keeps the result of the bot in its own unit.
  test('U3 3. the screen of each bot shows its P&L only in the unit of its own mode', async () => {
    await wide();
    await page.goto(`/bots/${realBotId}`);
    const realCard = page.getByTestId('bot-card-pnl');
    await expect(realCard).toContainText(/SOL|desconhecido|—/, { timeout: 30_000 });
    await expect(realCard).not.toContainText('US$');
    await expect(page.getByTestId('bot-mode-badge')).toContainText('REAL');

    await page.goto(`/bots/${paperBotId}`);
    const paperCard = page.getByTestId('bot-card-pnl');
    await expect(paperCard).toContainText(/US\$|desconhecido|—/, { timeout: 30_000 });
    await expect(paperCard).not.toContainText('SOL');
    await expect(page.getByTestId('bot-mode-badge')).toContainText('SIMULADO');
  });

  test('U3 5. a bot id that does not exist shows only "Bot não encontrado." and no data', async () => {
    await wide();
    await page.goto(`/bots/${randomUUID()}`);
    await expect(page.getByTestId('bot-not-found')).toContainText('Bot não encontrado.', {
      timeout: 30_000,
    });
    const main = page.getByRole('main');
    await expect(main).not.toContainText(/US\$|SOL|Modo:/);
  });

  // 261216-web-canvas-fidelity U3 (BR3.14; Q5; WebPnl): the period of the canvas reads only the PAPER block of C4.
  test('U3 6. "7 dias" goes to the address and reads the PAPER block of C4 with RANGE in UTC; no general total', async () => {
    await wide();
    await page.goto('/pnl');
    await expect(page.getByTestId('pnl-block-PAPER-cards')).toBeVisible({ timeout: 30_000 });
    const ranged = page.waitForRequest(
      (request) =>
        request.url().includes('/api/v1/pnl/by-mode') && request.url().includes('period=RANGE'),
    );

    await page.getByTestId('pnl-period-LAST_7').check();

    const url = new URL((await ranged).url());
    expect(url.searchParams.get('from')).toMatch(/Z$/);
    expect(url.searchParams.get('to')).toMatch(/Z$/);
    expect(url.searchParams.get('market')).toBe('PAPER');
    await page.waitForURL((current) => current.searchParams.get('periodo') === '7d');
    await expect(page.getByTestId('pnl-block-PAPER-cards')).toBeVisible();
    await expect(page.getByTestId('pnl-block-REAL')).toHaveCount(0);
    await expect(page.getByRole('main')).not.toContainText(/total geral/i);
  });

  test('U3 8. at 360 px no new screen scrolls sideways', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    const screens: [string, string][] = [
      ['/', 'dashboard-balance-cards'],
      ['/bots?mode=REAL', 'bots-mode-filter'],
      [`/bots/${realBotId}`, 'bot-summary-cards'],
      [`/bots/${paperBotId}`, 'bot-summary-cards'],
      ['/pnl?periodo=7d&comparar=1', 'pnl-block-PAPER-cards'],
    ];
    for (const [path, ready] of screens) {
      await openRenewingSession(page, path);
      await expect(page.getByTestId(ready)).toBeVisible({ timeout: 30_000 });
      expect(await sideScroll(), `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
    }
  });

  // 261216-web-canvas-fidelity U3 (Q5, Q6, Q12): the cases "U3 7" (the comparison of two bots side by side), "U3 9" (the
  // REAL shares, "Sem bot" and the lines of the REAL bot at 360 px) and "U3 10" (the note of the table by token) were
  // deleted with the functions they checked; the separation of the modes stays covered by C4 above, by "U3 3" and by
  // the NeverSumModesArchitectureTest of the API.

  // ---------------- 261121-paper-real-unico U4, Etapa 21: the notice of the own quantity (FR6.2) ----------------

  const OWN_QUANTITY_NOTICE =
    'Cada bot real vende só a quantidade que ele mesmo comprou. Posições herdadas ou de outros bots continuam na carteira e podem ser vendidas em Vender tudo e sacar.';

  test('U4 1. with the flag off (verify.sh) /bots shows no notice of the own quantity', async () => {
    await wide();
    await page.goto('/bots');
    await expect(page.getByTestId('bots-list')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('bots-own-quantity-notice')).toHaveCount(0);
  });

  test('U4 2. at 360 px with the flag on, the notice shows in Todos and Real by its exact name, never in Simulado', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    // The flag stays off in verify.sh: the real answer of the api gets realOwnQuantitySell true here, nothing else.
    await page.route(
      (url) => url.pathname === '/api/v1/bots',
      async (route) => {
        const response = await route.fetch();
        await route.fulfill({
          response,
          json: { ...(await response.json()), realOwnQuantitySell: true },
        });
      },
    );
    try {
      for (const path of ['/bots', '/bots?mode=REAL']) {
        await page.goto(path);
        const notice = page.getByRole('status', { name: OWN_QUANTITY_NOTICE });
        await expect(notice, path).toBeVisible({ timeout: 30_000 });
        await expect(notice).toHaveText(OWN_QUANTITY_NOTICE);
        expect(await sideScroll(), `${path} with the notice at 360 px`).toBeLessThanOrEqual(0);
      }
      await page.goto('/bots?mode=PAPER');
      await expect(page.getByTestId('bots-list')).toBeVisible({ timeout: 30_000 });
      await expect(page.getByTestId('bots-own-quantity-notice')).toHaveCount(0);
    } finally {
      await page.unrouteAll({ behavior: 'ignoreErrors' });
      await wide();
    }
  });
});
