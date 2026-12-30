import { expect, test, type Page, type Response } from '@playwright/test';
import { signInWithinLoginLimit } from '../support/login-limit';
import { openRenewingSession } from '../support/session';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261206-frontend-redesign U1 (BR1.19, BR1.20, BR1.22, BR1.23; NFR3.6, NFR6.1, NFR7.1, NFR7.2; AC1.5.1, AC5.1.3,
 * AC5.1.6, AC5.1.7): the strict CSP of the app (style-src 'self' 'nonce-…') holds with the new look. The Radix
 * components in use that inject a <style> (the scroll lock of the Dialog and of the Sheet) must carry the nonce of the
 * request, or the browser blocks it silently; this spec opens them and fails on ANY CSP violation. It only reads: it
 * signs in with the smoke account and changes nothing in it, so the folder has no `zz-` prefix. The Unit that adds
 * the first Radix Select or Tooltip extends this same spec to open it. The owner adds it to scripts/verify.sh.
 */

const NARROW = { width: 390, height: 844 };
const WIDE = { width: 1440, height: 900 };

/** The nonce the server put in the CSP of a document response. */
function nonceOf(response: Response | null): string {
  const csp = response?.headers()['content-security-policy'] ?? '';
  const nonce = /style-src [^;]*'nonce-([^']+)'/.exec(csp)?.[1];
  expect(nonce, 'the document carries a style-src nonce').toBeTruthy();
  return nonce as string;
}

/** Every CSP violation of the page: the DOM event and the console errors of the browser. */
async function watchViolations(page: Page): Promise<string[]> {
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      violations.push(`console: ${message.text()}`);
    }
  });
  await page.exposeFunction('__reportCspViolation', (text: string) => violations.push(text));
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (event) => {
      (window as unknown as { __reportCspViolation: (t: string) => void }).__reportCspViolation(
        `event: ${event.violatedDirective} ${event.blockedURI} ${event.sourceFile}:${event.lineNumber}`,
      );
    });
  });
  return violations;
}

/** The nonces of the <style> elements added to the document while something opened (the scroll lock). */
async function injectedStyleNonces(page: Page): Promise<string[]> {
  return page.evaluate(() =>
    Array.from(document.querySelectorAll('style')).map((style) => style.nonce ?? ''),
  );
}

test.describe.configure({ mode: 'serial' });

test.describe('the strict CSP with the Radix components of U1', () => {
  let page: Page;
  let violations: string[];

  test.beforeAll(async ({ browser }) => {
    // Up to three windows of the login limit, as the other specs that sign in once.
    test.setTimeout(300_000);
    page = await browser.newPage({ viewport: WIDE, locale: 'pt-BR' });
    violations = await watchViolations(page);
    await installTestWallet(page, loadSmokeWallet());
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async () => {
    await page.close();
  });

  test.afterEach(() => {
    expect(violations, 'CSP violations seen by the browser').toEqual([]);
  });

  // 261216-web-canvas-fidelity U1 (adjusted, BR1.11; board Scanner, decision of the founder): the top bar of the scanner
  // has no "Enviar feedback" any more, so the dialog is opened from the dashboard; the check is the same.
  test('the feedback dialog (base Dialog) locks the scroll with a <style> that carries the nonce', async () => {
    const nonce = nonceOf(await openRenewingSession(page, '/'));
    await expect(page.getByTestId('dashboard-title')).toBeVisible({ timeout: 30_000 });

    await page.getByTestId('app-feedback-button').click();
    await expect(page.getByTestId('feedback-dialog')).toBeVisible();

    const nonces = await injectedStyleNonces(page);
    expect(nonces.length, 'the scroll lock injected a <style>').toBeGreaterThan(0);
    for (const value of nonces) {
      expect(value, 'every <style> carries the nonce of the request').toBe(nonce);
    }
    const locked = await page.evaluate(() => getComputedStyle(document.body).overflow);
    expect(locked, 'the <style> of the scroll lock applied').toBe('hidden');

    await page.keyboard.press('Escape');
    await expect(page.getByTestId('feedback-dialog')).toBeHidden();
    await expect(page.getByTestId('app-feedback-button')).toBeFocused();
  });

  test('at 390 px the menu opens the Sheet, whose scroll lock also carries the nonce', async () => {
    await page.setViewportSize(NARROW);
    const nonce = nonceOf(await openRenewingSession(page, '/'));
    await expect(page.getByTestId('dashboard-title')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('app-primary-nav')).toBeHidden();

    await page.getByTestId('app-menu-button').click();
    const sheet = page.getByTestId('app-menu-sheet');
    await expect(sheet).toBeVisible();
    await expect(sheet.getByRole('link').first()).toBeFocused();
    for (const value of await injectedStyleNonces(page)) {
      expect(value).toBe(nonce);
    }

    await page.keyboard.press('Escape');
    await expect(sheet).toBeHidden();
    await expect(page.getByTestId('app-menu-button')).toBeFocused();
    await page.setViewportSize(WIDE);
  });

  test('a dialog moves in at most 200 ms, and not at all with reduced motion (BR1.22)', async () => {
    for (const [reducedMotion, limit] of [
      ['no-preference', 0.2],
      ['reduce', 0],
    ] as const) {
      await page.emulateMedia({ reducedMotion });
      // 261216-web-canvas-fidelity U1 (adjusted, BR1.11): "Enviar feedback" is opened from the dashboard.
      await openRenewingSession(page, '/');
      await page.getByTestId('app-feedback-button').click();
      const dialog = page.getByTestId('feedback-dialog');
      await expect(dialog).toBeVisible();
      const seconds = await dialog.evaluate((element) => {
        const style = getComputedStyle(element);
        const longest = (list: string) =>
          Math.max(...list.split(',').map((part) => parseFloat(part) || 0));
        return Math.max(longest(style.animationDuration), longest(style.transitionDuration));
      });
      expect(seconds, `motion with reducedMotion=${reducedMotion}`).toBeLessThanOrEqual(limit);
      await page.keyboard.press('Escape');
      await expect(dialog).toBeHidden();
    }
    await page.emulateMedia({ reducedMotion: 'no-preference' });
  });

  /**
   * NFR3.4 (Q2 of the NFR design): no `style=` attribute in the HTML the server delivers for W1 to W3. Limitation: W2
   * and W3 depend on the session, which lives in the memory of the browser, so the HTML read here is the answer of
   * the server to a request with the cookies of the signed-in page (the shell before the client renders the data).
   * The client-side markup is covered by the ESLint rules (react/forbid-dom-props, react/forbid-component-props).
   */
  test('the HTML of W1 to W3 delivered by the server has no style attribute', async () => {
    for (const path of ['/entrar', '/', '/scanner']) {
      const response = await page.request.get(path);
      expect(response.status(), path).toBe(200);
      const html = await response.text();
      expect(html, `${path} delivers a style attribute`).not.toMatch(/<[^>]+\sstyle=/i);
    }
  });

  test('at 360 px W1 to W3 do not scroll sideways (BR1.23, NFR6.1)', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    for (const [path, ready] of [
      ['/', 'dashboard-title'],
      ['/scanner', 'scanner-filters'],
    ] as const) {
      await openRenewingSession(page, path);
      await expect(page.getByTestId(ready)).toBeVisible({ timeout: 30_000 });
      const overflow = await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      );
      expect(overflow, `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
    }
    // W1 without a session: a fresh context, so the entry shows its card.
    const anonymous = await page
      .context()
      .browser()
      ?.newPage({
        viewport: { width: 360, height: 800 },
      });
    if (!anonymous) {
      throw new Error('no browser to open the entry without a session');
    }
    const anonymousViolations = await watchViolations(anonymous);
    await anonymous.goto('/entrar');
    await expect(anonymous.getByRole('heading', { level: 1, name: 'Entrar' })).toBeVisible();
    const overflow = await anonymous.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow, '/entrar scrolls sideways at 360 px').toBeLessThanOrEqual(0);
    expect(anonymousViolations).toEqual([]);
    await anonymous.close();
    await page.setViewportSize(WIDE);
  });
});
