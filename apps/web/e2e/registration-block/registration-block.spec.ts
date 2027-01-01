import { expect, test, type Page } from '@playwright/test';
import { expectNothingKept, recordCsp, sideScroll, tabTo } from '../support/browser-checks';
import { insertGuest, setting, tablesWith, withDatabase } from '../support/guest-account';
import {
  adminSignInWithinLoginLimit,
  LOGIN_WINDOW_MS,
  signInWithinLoginLimit,
} from '../support/login-limit';
import { ADMIN_RENEWAL, openRenewingSession } from '../support/session';
import { generateTestWallet, installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261229-cadastro-usuario U7, Step 13 (US6.1 to US6.3; NFR2.2, NFR9.2, NFR9.4, NFR11.4): the block of an account through
 * the whole slice: the administrator blocks with the session of the person open, the person sees the page of the block,
 * cannot create a bot and keeps the ways out; the administrator unblocks, and the bot waits to be resumed.
 *
 * The account is born here by SQL, as in e2e/registration-care, with a PAPER bot created through the app and no bot
 * wallet: this spec runs before the ones of the REAL, which count on the validator as the smoke left it. The account of
 * the smoke is never touched. It needs SMOKE_BLOCK_REASON (scripts/verify.sh, which looks for it in the logs afterwards).
 *
 * Two logins only, one per app; at the end it waits until both are out of the window of the limit per IP.
 */

// The same options as e2e/registration-care, whose group this spec joins: no trace, screenshot or video.
test.use({ trace: 'off', screenshot: 'off', video: 'off' });

const DARK = /(^|\s)dark(\s|$)/;
const BOT_NAME = 'Bot da conta bloqueada';

test.describe.serial('the block of an account', () => {
  test.setTimeout(180_000);

  let page: Page;
  let admin: Page;
  let userId = '';
  let botId = '';
  let walletAddress = '';
  let lastLogin = 0;
  let violations: string[] = [];
  let adminViolations: string[] = [];

  const reason = () => setting('SMOKE_BLOCK_REASON');

  async function botsOfThePerson(): Promise<number> {
    return withDatabase(async (client) => {
      const answer = await client.query<{ total: number }>(
        'select count(*)::int as total from bot where owner_user_id = $1',
        [userId],
      );
      return answer.rows[0]!.total;
    });
  }

  /** The list of users with only this person on the screen. */
  async function findThePerson() {
    await openRenewingSession(admin, '/usuarios', ADMIN_RENEWAL);
    await admin.getByTestId('users-term').fill(walletAddress);
    await admin.getByTestId('users-search').click();
    await expect(admin.getByTestId(`users-row-${userId}`)).toBeVisible({ timeout: 30_000 });
  }

  /** With the keyboard only (NFR9.1): the button of the row, the reason, where the focus starts, and the confirmation. */
  async function change(action: 'block' | 'unblock', after: 'block' | 'unblock') {
    await tabTo(admin, admin.getByTestId(`users-${action}-${userId}`));
    await admin.keyboard.press('Enter');
    await expect(admin.getByTestId('block-reason')).toBeFocused();
    await admin.keyboard.type(reason());
    await tabTo(admin, admin.getByTestId('block-confirm'));
    await admin.keyboard.press('Enter');
    await expect(admin.getByTestId('block-dialog')).toHaveCount(0, { timeout: 30_000 });
    await expect(admin.getByTestId(`users-${after}-${userId}`)).toBeFocused({ timeout: 30_000 });
  }

  test.beforeAll(async ({ browser }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 6 + 240_000);
    reason();
    const wallet = generateTestWallet();
    walletAddress = wallet.address;
    userId = await insertGuest(wallet, 'Registration block e2e tenant');
    page = await browser.newPage();
    violations = await recordCsp(page);
    await installTestWallet(page, wallet);
    await signInWithinLoginLimit(page);

    admin = await browser.newPage({
      baseURL: setting('ADMIN_BASE_URL'),
      locale: 'pt-BR',
      timezoneId: 'America/Sao_Paulo',
    });
    adminViolations = await recordCsp(admin);
    await installTestWallet(admin, loadSmokeWallet(setting('SMOKE_ADMIN_WALLET_FILE')));
    await adminSignInWithinLoginLimit(admin);
    lastLogin = Date.now();

    // An active PAPER bot whose own filter no simulated token passes, so it never buys.
    await openRenewingSession(page, '/bots/new');
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(BOT_NAME);
    await page.getByTestId('bot-create-submit').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    await page.getByTestId('wizard-kind-CUSTOM_RULES').check();
    await page.getByTestId('wizard-add-rule').click();
    await page.getByTestId('wizard-rule-0-value').fill('999999999');
    await page.getByTestId('wizard-next-1').click();
    await page.getByTestId('wizard-next-2').click();
    await page.getByTestId('wizard-next-3').click();
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname));
    await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
    botId = new URL(page.url()).pathname.split('/').pop() ?? '';
  });

  test.afterAll(async () => {
    test.setTimeout(LOGIN_WINDOW_MS + 60_000);
    await page?.close();
    await admin?.close();
    const wait = lastLogin + LOGIN_WINDOW_MS - Date.now();
    if (lastLogin > 0 && wait > 0) {
      await new Promise((resolve) => setTimeout(resolve, wait));
    }
  });

  test('registration-block: a block with the session open takes the person to the page of the block', async () => {
    // "Conta" asks nothing again by itself, so it stays as it is until the person acts.
    await openRenewingSession(page, '/conta');
    await expect(page.getByTestId('registration-data')).toBeVisible({ timeout: 30_000 });

    await findThePerson();
    await change('block', 'unblock');
    await expect(admin.getByTestId('users-notice')).toHaveText('Conta bloqueada.');
    await expect(admin.getByTestId(`users-row-${userId}`)).toContainText('Bloqueada');
    expect(await tablesWith(reason()), 'where the reason is').toEqual(['account_block']);

    // The page that was open learns it at its next request. The scanner has no screen for who can only leave, so it goes
    // to the page of the block; the list of the bots would stay, as the list of the ways out (red ci 53148317408).
    await page.getByTestId('app-primary-nav').getByRole('link', { name: 'Scanner' }).click();
    await page.waitForURL((url) => url.pathname === '/conta-bloqueada', { timeout: 30_000 });
    await expect(
      page.getByRole('heading', { level: 1, name: 'Sua conta está bloqueada' }),
    ).toBeFocused();
    await expect(page.getByTestId('registration-form')).toHaveCount(0);
    await expect(page.locator('body')).not.toContainText(reason());
  });

  test('registration-block: the person creates no bot and still opens every way out', async () => {
    const before = await botsOfThePerson();
    await openRenewingSession(page, '/bots/new');
    await page.waitForURL((url) => url.pathname === '/conta-bloqueada', { timeout: 30_000 });
    expect(await botsOfThePerson()).toBe(before);

    const answer = await openRenewingSession(page, '/conta-bloqueada');
    expect(answer?.headers()['cache-control']).toContain('no-store');
    // Without a bot wallet there is nothing to withdraw, and the page says so.
    await expect(page.getByTestId('exit-no-wallet')).toBeVisible({ timeout: 30_000 });
    await page.getByTestId('exit-bots-link').click();
    await expect(page.getByTestId('exit-only-notice')).toContainText('Conta bloqueada: só saídas');
    await page.getByTestId(`exit-bot-link-${botId}`).click();
    await expect(page.getByTestId('exit-bot-stop')).toBeVisible({ timeout: 30_000 });

    await openRenewingSession(page, '/conta');
    await expect(page.getByTestId('data-requests-section')).toBeVisible({ timeout: 30_000 });
    // The account of who can only leave: the requests and the documents, without the band (board ContaSoPedidos).
    await expect(page.getByTestId('exit-documents')).toBeVisible();
    await expect(page.getByTestId('registration-data')).toHaveCount(0);
  });

  test('registration-block: the screens fit in 360 px in the two themes, without a CSP violation', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    await admin.setViewportSize({ width: 360, height: 800 });
    async function fits(of: Page, what: string) {
      expect(await sideScroll(of), `${what} scrolls to the side`).toBeLessThanOrEqual(0);
      await expect(of.getByRole('heading', { level: 1, includeHidden: true })).toHaveCount(1);
    }
    await openRenewingSession(page, '/conta-bloqueada');
    await expect(page.getByTestId('exit-actions')).toBeVisible({ timeout: 30_000 });
    await findThePerson();
    for (const theme of ['light', 'dark']) {
      for (const app of [page, admin]) {
        if (theme === 'dark') {
          await app.getByTestId('theme-toggle').click();
          await expect(app.locator('html')).toHaveClass(DARK);
        } else {
          await expect(app.locator('html')).not.toHaveClass(DARK);
        }
      }
      await fits(page, `the page of the block in ${theme}`);
      await fits(admin, `the users in ${theme}`);
      await admin.getByTestId(`users-unblock-${userId}`).click();
      await expect(admin.getByTestId('block-reason')).toBeFocused();
      await fits(admin, `the unblock in ${theme}`);
      await admin.keyboard.press('Escape');
      await expect(admin.getByTestId('block-dialog')).toHaveCount(0);
    }
    await page.setViewportSize({ width: 1440, height: 900 });
    await admin.setViewportSize({ width: 1440, height: 900 });
  });

  test('registration-block: after the unblock the bot waits until the person resumes it', async () => {
    await findThePerson();
    await change('unblock', 'block');
    await expect(admin.getByTestId('users-notice')).toContainText('Conta desbloqueada.');
    await expect(admin.getByTestId(`users-row-${userId}`)).toContainText('Ativa');
    expect(await tablesWith(reason()), 'where the reason is').toEqual(['admin_action_reason']);

    await openRenewingSession(page, '/conta-bloqueada');
    await page.waitForURL((url) => url.pathname === '/', { timeout: 30_000 });
    await openRenewingSession(page, `/bots/${botId}`);
    await expect(page.getByTestId('bot-state')).toHaveText('Pausado', { timeout: 30_000 });
    await page.getByTestId('bot-resume').click();
    await expect(page.getByTestId('bot-state')).toHaveText('Ativo', { timeout: 30_000 });
    // It is left paused, so it takes no part in what the next specs look at.
    await page.getByTestId('bot-pause').click();
    await expect(page.getByTestId('bot-state')).toHaveText('Pausado', { timeout: 30_000 });

    await expectNothingKept(page, { reason: reason() });
    await expectNothingKept(admin, { reason: reason(), wallet: walletAddress });
    expect(violations).toEqual([]);
    expect(adminViolations).toEqual([]);
  });
});
