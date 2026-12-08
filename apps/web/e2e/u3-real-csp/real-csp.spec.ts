import { expect, test, type Page, type Response } from '@playwright/test';
import { LOGIN_WINDOW_MS, signInWithinLoginLimit } from '../support/login-limit';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261206-frontend-redesign U3 (nfr-design/security-design.md section 1; BR3.11, BR3.12, BR3.14, BR3.15; NFR3.11,
 * NFR6.4; AC5.1.3, AC5.1.6): the REAL screens with the new look, under the strict CSP, and the screens of U1 and U2
 * that the end of legacy.css also touches (the rules by element moved to the base layer).
 *
 * - Precondition: the smoke account has its bot wallet ACTIVE and the REAL released, with orders, as the e2e/real-*
 *   specs leave it (e2e/real-v2-exits ends in AUTO_FULL). With one worker Playwright runs the spec files in the
 *   alphabetical order of their paths, so `u3-` comes after `real-` and before `zz-`; the place of the line in
 *   scripts/verify.sh, right after e2e/real-v2-exits, is only organisation. The first test fails with a clear message
 *   when the precondition does not hold.
 * - For each route it waits for a data-testid of the screen READY, then checks that the page does not scroll sideways
 *   at 360 px; every CSP violation the browser reports (the DOM event and the console) fails the test that saw it.
 * - W16 /real/ativacao has no screen of its own with an active wallet: it goes to /real (BR1.2), like W17
 *   /real/carteira (BR3.5).
 * - The money dialog is opened by a change of mode on W19 (any selectable mode other than the current one; with
 *   real-v2-exits the account is in AUTO_FULL, the last mode, so it is a lower one). The ModeForm opens the same
 *   MoneyConfirmDialog for any other mode, without depending on a free balance. The spec checks the nonce of the
 *   <style> of the scroll lock, closes it with "Cancelar" and checks that the focus goes back to "Salvar modo".
 *
 * It only reads: nothing is confirmed and the mode of the account never changes, so the folder has no `zz-` prefix.
 */

const NARROW = { width: 360, height: 800 };
const WIDE = { width: 1280, height: 800 };

/** How far the page scrolls sideways; 0 or less means it does not. */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** The nonce the server put in the CSP of a document response. */
function nonceOf(response: Response | null): string {
  const csp = response?.headers()['content-security-policy'] ?? '';
  const nonce = /style-src [^;]*'nonce-([^']+)'/.exec(csp)?.[1];
  expect(nonce, 'the document carries a style-src nonce').toBeTruthy();
  return nonce as string;
}

/** Every CSP violation of the page: the DOM event and the console errors of the browser (as e2e/csp-radix). */
async function watchViolations(page: Page): Promise<string[]> {
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      violations.push(`console: ${message.text()}`);
    }
  });
  await page.exposeFunction('__reportU3CspViolation', (text: string) => violations.push(text));
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (event) => {
      (window as unknown as { __reportU3CspViolation: (t: string) => void }).__reportU3CspViolation(
        `event: ${event.violatedDirective} ${event.blockedURI} ${event.sourceFile}:${event.lineNumber}`,
      );
    });
  });
  return violations;
}

test.describe.serial('the REAL screens of U3 under the strict CSP, at 1280 px and 360 px', () => {
  let page: Page;
  let violations: string[];

  test.beforeAll(async ({ browser }) => {
    // Up to three windows of the login limit, as the other specs that sign in once.
    test.setTimeout(300_000);
    page = await browser.newPage({ viewport: NARROW, locale: 'pt-BR' });
    violations = await watchViolations(page);
    await installTestWallet(page, loadSmokeWallet());
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async () => {
    await page.close();
    // The guest login is limited per IP and per minute, and the specs after this one (u4-discovery to u9-dashboard)
    // sign in within one minute; u9-dashboard does not wait out a refusal. Waiting one window here keeps the login of
    // this spec out of their budget (red ci 279c50b and cbb321e, smoke u9-dashboard "Muitas tentativas").
    test.setTimeout(LOGIN_WINDOW_MS + 30_000);
    await new Promise((resolve) => setTimeout(resolve, LOGIN_WINDOW_MS));
  });

  test.afterEach(() => {
    // Emptied after each check, so one violation fails only the test that saw it, not every later one.
    const seen = violations.splice(0);
    expect(seen, 'CSP violations seen by the browser').toEqual([]);
  });

  /** Opens a route, waits for its screen ready and checks the width at 360 px. */
  async function measure(path: string, ready: string): Promise<Response | null> {
    const response = await page.goto(path);
    await expect(page.getByTestId(ready).first()).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
    return response;
  }

  test('precondition: the bot wallet is active and the REAL is released (left by the e2e/real-* specs)', async () => {
    await page.goto('/real');
    await expect(
      page.getByTestId('real-overview-balance').or(page.getByTestId('real-unavailable')),
    ).toBeVisible({ timeout: 30_000 });
    await expect(
      page.getByTestId('real-unavailable'),
      'the REAL is off: run the e2e/real-* specs first (scripts/verify.sh)',
    ).toHaveCount(0);
    expect(
      new URL(page.url()).pathname,
      'without an active bot wallet /real goes to the activation',
    ).toBe('/real');
    await expect(
      page.getByTestId('real-release-status'),
      'the release of the smoke account is not in force',
    ).toHaveCount(0);
  });

  test('W15 /real, W18 /real/deposito-saque and W19 /real/modo do not scroll sideways at 360 px', async () => {
    await measure('/real', 'real-overview-balance');
    await expect(page.getByTestId('real-overview-title-badge')).toBeVisible();
    await measure('/real/deposito-saque', 'real-withdraw');
    await expect(page.getByTestId('real-withdraw-submit')).toBeEnabled();
    await measure('/real/modo', 'real-mode-selector');
  });

  test('W16 /real/ativacao and W17 /real/carteira go to /real with an active wallet', async () => {
    for (const path of ['/real/ativacao', '/real/carteira']) {
      await page.goto(path);
      await page.waitForURL((url) => url.pathname === '/real', { timeout: 30_000 });
      await expect(page.getByTestId('real-overview-balance')).toBeVisible({ timeout: 30_000 });
      expect(await sideScroll(page), `${path} → /real at 360 px`).toBeLessThanOrEqual(0);
    }
  });

  test('W20 /real/ordens shows only the cards at 360 px and only the table at 1280 px', async () => {
    await measure('/real/ordens', 'real-orders-tabs');
    const table = page.getByTestId('real-orders-table');
    const cards = page.getByTestId('real-orders-cards');
    await expect(cards, 'the smoke account has REAL orders (e2e/real-swap)').toBeVisible({
      timeout: 30_000,
    });
    await expect(table).toBeHidden();
    expect(await sideScroll(page), '/real/ordens with the cards at 360 px').toBeLessThanOrEqual(0);

    await page.setViewportSize(WIDE);
    await expect(table).toBeVisible();
    await expect(cards).toBeHidden();
    expect(await sideScroll(page), '/real/ordens with the table at 1280 px').toBeLessThanOrEqual(0);

    await page.getByTestId('real-orders-tab-orders').focus();
    await page.keyboard.press('ArrowRight');
    await expect(page.getByTestId('real-orders-tab-conditionals')).toHaveAttribute(
      'aria-selected',
      'true',
    );
    await expect(page.getByTestId('real-orders-panel-conditionals')).toBeVisible();
    await page.setViewportSize(NARROW);
  });

  test('the money dialog of W19 locks the scroll with a <style> that carries the nonce, and "Cancelar" gives the focus back', async () => {
    for (const reducedMotion of ['no-preference', 'reduce'] as const) {
      await page.emulateMedia({ reducedMotion });
      const nonce = nonceOf(await page.goto('/real/modo'));
      const selector = page.getByTestId('real-mode-selector');
      await expect(selector).toBeVisible({ timeout: 30_000 });

      // Any selectable mode other than the current one opens the same confirmation (precondition in the header).
      const other = selector.locator('input[type="radio"]:not(:checked):not(:disabled)').first();
      await expect(other, 'a selectable mode other than the current one').toHaveCount(1);
      await other.check();
      const save = page.getByTestId('real-mode-save');
      await save.click();

      const dialog = page.getByTestId('real-mode-confirm');
      await expect(dialog).toBeVisible();
      await expect(page.getByTestId('real-mode-confirm-cancel')).toBeFocused();
      const nonces = await page.evaluate(() =>
        Array.from(document.querySelectorAll('style')).map((style) => style.nonce ?? ''),
      );
      expect(nonces.length, 'the scroll lock injected a <style>').toBeGreaterThan(0);
      for (const value of nonces) {
        expect(value, 'every <style> carries the nonce of the request').toBe(nonce);
      }
      const seconds = await dialog.evaluate((element) => {
        const style = getComputedStyle(element);
        const longest = (list: string) =>
          Math.max(...list.split(',').map((part) => parseFloat(part) || 0));
        return Math.max(longest(style.animationDuration), longest(style.transitionDuration));
      });
      expect(seconds, `motion with reducedMotion=${reducedMotion}`).toBeLessThanOrEqual(
        reducedMotion === 'reduce' ? 0 : 0.2,
      );
      expect(await sideScroll(page), 'the dialog at 360 px').toBeLessThanOrEqual(0);

      await page.getByTestId('real-mode-confirm-cancel').click();
      await expect(dialog).toBeHidden();
      await expect(save).toBeFocused();
    }
    await page.emulateMedia({ reducedMotion: 'no-preference' });
  });

  test('the screens of U1 and U2 touched by the base layer do not scroll sideways at 360 px', async () => {
    await measure('/', 'dashboard-title');
    await measure('/scanner', 'scanner-filters');
    await measure('/bots', 'bots-counter');
    await measure('/conta', 'account-details');
  });
});
