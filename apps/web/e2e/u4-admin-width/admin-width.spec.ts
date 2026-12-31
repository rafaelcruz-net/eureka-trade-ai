import { expect, test, type Locator, type Page } from '@playwright/test';
import { ADMIN_RENEWAL, openRenewingSession } from '../support/session';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261206-frontend-redesign U4 (nfr-design/security-design.md section 1; BR4.7, BR4.17; NFR6.3; AC4.1.3, AC5.1.3,
 * AC5.1.6): the eighteen screens of the administrator app with the new look at 360 px (the last one, A18, is the waitlist
 * of 261221-site-comercial U3, AC4.1.5). The administrator enters with
 * the throw-away wallet of scripts/verify.sh (as e2e/u8-admin-feedback); for each screen the spec waits for a
 * data-testid of the screen READY (never the loading state), then checks that the page does not scroll sideways; every
 * CSP violation the browser reports fails the test that saw it; and the menu opens the navigation in its side panel and
 * gives the focus back to its button when it closes. The admin CSP accepts inline style (R-07) and ESLint already
 * refuses `style` in the code, so the spec does not look for `style=` attributes.
 *
 * Navigation: each screen is opened by its address (openRenewingSession) and the session comes back through the refresh cookie, one renewal
 * per screen (about 18 in the spec). The admin renewal (/api/v1/admin/auth/refresh) has no rate limit: the admin limiter
 * of the API counts only the challenge and the verification, so that is safe here.
 *
 * Order dependency: Playwright runs the files in alphabetical order (workers: 1, fullyParallel: false), whatever their
 * position in the line of scripts/verify.sh. This folder runs after e2e/data-requests and the e2e/real-* specs, which
 * leave the data subject request and the REAL user that the detail screens A9 and A11 open. If a list is empty anyway,
 * the case fails with "sem item para medir" instead of skipping in silence.
 *
 * It only reads: nothing is sent and no account changes, so the folder has no `zz-` prefix. The owner adds it to
 * scripts/verify.sh right after e2e/u8-admin-feedback.
 */

const NARROW = { width: 360, height: 800 };

/** How far the page scrolls sideways; 0 or less means it does not. */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** Every CSP violation of the page: the DOM event and the console errors of the browser (as e2e/csp-radix). */
async function watchViolations(page: Page): Promise<string[]> {
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      violations.push(`console: ${message.text()}`);
    }
  });
  await page.exposeFunction('__reportU4CspViolation', (text: string) => violations.push(text));
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (event) => {
      (window as unknown as { __reportU4CspViolation: (t: string) => void }).__reportU4CspViolation(
        `event: ${event.violatedDirective} ${event.blockedURI} ${event.sourceFile}:${event.lineNumber}`,
      );
    });
  });
  return violations;
}

/**
 * Preconditions set by scripts/verify.sh, as e2e/u8-admin-feedback: the key file of the throw-away administrator wallet
 * and the URL of the administrator app. Without them the spec fails with a clear message instead of skipping.
 */
function preconditions(): { adminWalletFile: string; adminBaseUrl: string } {
  const adminWalletFile = process.env.SMOKE_ADMIN_WALLET_FILE;
  const adminBaseUrl = process.env.ADMIN_BASE_URL;
  if (!adminWalletFile || !adminBaseUrl) {
    throw new Error(
      'The U4 width spec needs SMOKE_ADMIN_WALLET_FILE and ADMIN_BASE_URL (set by scripts/verify.sh).',
    );
  }
  return { adminWalletFile, adminBaseUrl };
}

test.describe.serial('the administrator app at 360 px (U4)', () => {
  let page: Page;
  let violations: string[];

  test.beforeAll(async ({ browser }) => {
    test.setTimeout(180_000);
    const { adminWalletFile, adminBaseUrl } = preconditions();
    page = await browser.newPage({
      baseURL: adminBaseUrl,
      viewport: NARROW,
      locale: 'pt-BR',
      timezoneId: 'America/Sao_Paulo',
    });
    violations = await watchViolations(page);
    await installTestWallet(page, loadSmokeWallet(adminWalletFile));
    await page.goto('/');
    await page.getByTestId('admin-sign-in-connect-phantom').click();
    await expect(page.getByTestId('admin-navigation')).toBeVisible({ timeout: 30_000 });
  });

  test.afterAll(async () => {
    await page.close();
  });

  test.afterEach(() => {
    // Emptied after each check, so one violation fails only the test that saw it, not every later one.
    const seen = violations.splice(0);
    expect(seen, 'CSP violations seen by the browser').toEqual([]);
  });

  /** The screen is ready when one of its data-testids is visible (the list, or its empty state). */
  function ready(...testIds: string[]): Locator {
    const [first, ...others] = testIds.map((testId) => page.getByTestId(testId));
    return others.reduce((either, next) => either.or(next), first as Locator).first();
  }

  /** Waits for the screen ready, then checks that the page does not scroll sideways at 360 px. */
  async function measure(path: string, screen: Locator): Promise<void> {
    await expect(screen, `${path} is ready`).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
  }

  async function open(path: string, ...testIds: string[]): Promise<void> {
    // The legal pages are ready before the renewal of the session ends: leaving them earlier loses the new cookie, and
    // the next screen is the entry (red ci 53018377609).
    await openRenewingSession(page, path, ADMIN_RENEWAL);
    await measure(path, ready(...testIds));
  }

  test('A1 status, A2 invitations, A3 feedback and A6 kill switch do not scroll sideways', async () => {
    await open('/', 'status-guests');
    await open('/convites', 'invites-table');
    // 261229-cadastro-usuario U2 (BR5.3, BR6.2): the list with the column of the e-mail scrolls inside its own region,
    // and the dialog with the e-mail and its error fits the width. Nothing is sent.
    await expect(page.getByRole('columnheader', { name: 'E-mail' })).toHaveCount(1);
    const region = page.getByRole('region', { name: 'Tabela de convites' });
    await expect(region).toHaveAttribute('tabindex', '0');
    expect(await region.evaluate((box) => box.clientWidth)).toBeLessThanOrEqual(NARROW.width);
    await page.getByTestId('invites-issue').click();
    await expect(page.getByLabel('E-mail da pessoa')).toBeFocused();
    await page.getByTestId('issue-invite-submit').click();
    await expect(page.getByTestId('issue-invite-error')).toBeVisible();
    expect(await sideScroll(page), 'the open dialog scrolls sideways').toBeLessThanOrEqual(0);
    await page.getByTestId('issue-invite-cancel').click();
    await expect(page.getByTestId('issue-invite-dialog')).toHaveCount(0);
    await open('/feedback', 'feedback-list', 'feedback-empty');
    await open('/kill-switch', 'kill-switch-state');
  });

  test('A18 waitlist does not scroll sideways, and its table scrolls inside its own region', async () => {
    await open('/lista-de-espera', 'waitlist-table', 'waitlist-empty');
    // The summary of the site is read apart, so the width is measured again with its table on the screen.
    await measure('/lista-de-espera', page.getByTestId('waitlist-summary-table'));
    await expect(page.getByRole('region', { name: 'Resumo do site' })).toHaveAttribute(
      'tabindex',
      '0',
    );
    const table = page.getByTestId('waitlist-table');
    if ((await table.count()) > 0) {
      const region = page.getByRole('region', { name: 'Pedidos de convite' });
      await expect(region).toHaveAttribute('tabindex', '0');
      expect(await region.evaluate((box) => box.clientWidth)).toBeLessThanOrEqual(NARROW.width);
      // A dialog with an e-mail fits the width too; nothing is sent.
      await page.locator('[data-testid^="waitlist-invite-"]').first().click();
      await expect(page.getByTestId('waitlist-invite-dialog')).toBeVisible();
      expect(await sideScroll(page), 'the open dialog scrolls sideways').toBeLessThanOrEqual(0);
      await page.getByTestId('waitlist-invite-cancel').click();
      await expect(page.getByTestId('waitlist-invite-dialog')).toHaveCount(0);
    }
  });

  test('A4 default filter and A5 goals of the beta do not scroll sideways', async () => {
    await open('/filtro-padrao', 'default-filter-form');
    await open('/metas', 'beta-goals-indicators');
  });

  test('A7 data requests, A8 new request and A9 the first request do not scroll sideways', async () => {
    await open('/pedidos/novo', 'register-form');
    await open('/pedidos', 'data-requests-table', 'data-requests-empty');

    const first = page.getByTestId('data-requests-row-open').first();
    expect(await first.count(), 'sem item para medir: /pedidos/[id]').toBeGreaterThan(0);
    await first.click();
    await page.waitForURL(/\/pedidos\/[^/]+$/, { timeout: 30_000 });
    await measure(new URL(page.url()).pathname, ready('data-request-detail'));
  });

  test('A10 to A15, the REAL section and the first REAL user, do not scroll sideways', async () => {
    await open('/real/tokens', 'admin-real-tokens-list', 'admin-real-tokens-empty');
    await open('/real/kill-switch', 'admin-real-kill-switch-state');
    await open('/real/divergencias', 'admin-real-divergences-list', 'admin-real-divergences-empty');
    await open('/real/restauracao', 'admin-real-restore-confirm');
    await open('/real', 'admin-real-users-table', 'admin-real-users-empty');

    const first = page.locator('[data-testid^="admin-real-user-detail-"]').first();
    expect(await first.count(), 'sem item para medir: /real/usuarios/[id]').toBeGreaterThan(0);
    await first.click();
    await page.waitForURL(/\/real\/usuarios\/[^/]+$/, { timeout: 30_000 });
    await measure(new URL(page.url()).pathname, ready('admin-real-detail-data'));
  });

  test('A16 terms and A17 privacy, outside the frame, do not scroll sideways', async () => {
    await open('/termos', 'legal-title', 'legal-error');
    await expect(page.getByTestId('admin-navigation')).toHaveCount(0);
    await open('/privacidade', 'legal-title', 'legal-error');
    await expect(page.getByTestId('admin-navigation')).toHaveCount(0);
  });

  test('the menu opens the navigation in its side panel and gives the focus back to its button', async () => {
    await open('/', 'status-guests');
    const button = page.getByTestId('admin-menu-button');
    await expect(button).toBeVisible();
    await button.click();

    const sheet = page.getByTestId('admin-menu-sheet');
    await expect(sheet).toBeVisible();
    await expect(sheet.getByRole('link', { name: 'Estado' })).toBeFocused();
    // The focus stays inside the panel: Shift+Tab from its first item goes to its last one, never out of it.
    await page.keyboard.press('Shift+Tab');
    expect(await sheet.evaluate((panel) => panel.contains(document.activeElement))).toBe(true);
    expect(await sideScroll(page), 'the open panel scrolls sideways at 360 px').toBeLessThanOrEqual(
      0,
    );

    await page.keyboard.press('Escape');
    await expect(sheet).toBeHidden();
    await expect(button).toBeFocused();
  });
});
