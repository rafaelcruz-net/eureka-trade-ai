import { expect, test, type Page } from '@playwright/test';
import { signInWithinLoginLimit } from '../support/login-limit';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261213-canvas-fidelity U1, the walking skeleton slice (US1.5; BR7.1; NFR3.1, NFR12.6; F6 of functional-spec.md):
 * the common base of the canvas end to end, in both themes, under the strict CSP of apps/web.
 *
 * 1. Light theme: the entry shows the panel "Sobre o MemeTrade", and its two links open the public legal pages.
 * 2. ONE sign-in of the smoke account (the login is limited to 10 per minute per IP; signInWithinLoginLimit waits out
 *    a refusal, it never raises the limit).
 * 3. The h1 of the screen is in the header with the mode badge of the account inside it, and the brand of the menu is
 *    "MemeTrade".
 * 4. The scanner shows "desconhecido" for a missing field of the simulated source.
 * 5. "Tema escuro" in the session, a reload, and the same checks in the dark theme.
 * 6. "Sair" and the entry with the panel in the dark theme.
 * 7. No CSP violation from the start to the end: securitypolicyviolation events and CSP errors of the console.
 *
 * It only reads: it changes nothing in the smoke account, so the folder has no `zz-` prefix. It runs only in the CI,
 * in scripts/verify.sh, after the founder adds its line.
 */

type CspRecord = { violations: string[] };

/** Records every CSP violation of every load of the page, and the CSP errors of the console. */
async function recordCsp(page: Page): Promise<string[]> {
  const consoleViolations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      consoleViolations.push(`console: ${message.text()}`);
    }
  });
  await page.addInitScript(() => {
    const record: CspRecord = { violations: [] };
    (window as unknown as { __csp: CspRecord }).__csp = record;
    document.addEventListener('securitypolicyviolation', (event) => {
      record.violations.push(`${event.violatedDirective} ${event.blockedURI}`);
    });
  });
  return consoleViolations;
}

/** The violations seen by the page since its last load; collected before every navigation. */
async function violationsOfThisLoad(page: Page): Promise<string[]> {
  return page.evaluate(() => (window as unknown as { __csp?: CspRecord }).__csp?.violations ?? []);
}

const DARK = /(^|\s)dark(\s|$)/;

async function checkEntryPanel(page: Page): Promise<void> {
  const hero = page.getByRole('region', { name: 'Sobre o MemeTrade' });
  await expect(hero).toBeVisible();
  await expect(hero).toContainText('Memecoins analisadas com fonte, horário e cobertura.');
  await expect(hero).toContainText('Beta por convite');
  await expect(hero).toContainText('MemeTrade');
  await expect(page.getByRole('heading', { level: 1, name: 'Entrar' })).toBeVisible();
  await expect(page.getByTestId('login-connect-phantom')).toBeVisible();
  await expect(page.locator('body')).not.toContainText('Ao entrar, você aceita');
}

async function checkFrameAndScanner(page: Page): Promise<void> {
  const header = page.getByRole('banner');
  const title = header.locator('h1#scanner-title');
  await expect(title).toContainText('Scanner');
  // The single badge of the h1: "MODO PAPER (simulado)", or "PAPER" beside the REAL label with an active bot wallet.
  await expect(
    title.locator('[data-testid="app-simulated-badge"], [data-testid="app-mode-tags"]'),
  ).toHaveCount(1);
  await expect(page.getByRole('main').locator('h1')).toHaveCount(0);
  await expect(page.getByTestId('app-logo')).toHaveText(/MemeTrade$/);
  await expect(page.getByTestId('app-logo')).not.toContainText('Analytics');

  await expect(page.getByTestId('scanner-table')).toBeVisible();
  const missing = page.locator('[data-testid^="scanner-holders-"][data-status="UNKNOWN"]').first();
  await expect(missing).toContainText('desconhecido');
  await expect(missing).not.toContainText('unknown');
}

test('the common base of the canvas, in both themes, with one sign-in and no CSP violation', async ({
  page,
}) => {
  test.slow();
  const consoleViolations = await recordCsp(page);
  const seen: string[] = [];

  // 1. Light theme: the entry with the panel and the two public legal pages.
  await page.goto('/entrar');
  await expect(page.locator('html')).not.toHaveClass(DARK);
  await checkEntryPanel(page);
  await page.getByRole('link', { name: 'Termos de uso' }).click();
  await page.waitForURL((url) => url.pathname === '/termos');
  await expect(page.getByRole('heading', { level: 1, name: 'Termos de uso' })).toBeVisible();
  seen.push(...(await violationsOfThisLoad(page)));
  await page.goBack();
  await page.getByRole('link', { name: 'Política de privacidade' }).click();
  await page.waitForURL((url) => url.pathname === '/privacidade');
  await expect(
    page.getByRole('heading', { level: 1, name: 'Política de privacidade' }),
  ).toBeVisible();
  seen.push(...(await violationsOfThisLoad(page)));
  await page.goBack();
  seen.push(...(await violationsOfThisLoad(page)));

  // 2. The one sign-in of the smoke account; it lands on the scanner.
  await installTestWallet(page, loadSmokeWallet());
  await signInWithinLoginLimit(page);

  // 3 and 4. The frame and the scanner in the light theme.
  await checkFrameAndScanner(page);

  // 5. "Tema escuro" in the session, a reload, and the same checks in the dark theme.
  await page.getByRole('banner').getByTestId('theme-toggle').click();
  await expect(page.locator('html')).toHaveClass(DARK);
  seen.push(...(await violationsOfThisLoad(page)));
  await page.reload({ waitUntil: 'load' });
  await expect(page.locator('html')).toHaveClass(DARK);
  await checkFrameAndScanner(page);

  // 6. "Sair": the entry with the panel, still in the dark theme.
  seen.push(...(await violationsOfThisLoad(page)));
  await page.getByTestId('app-sign-out-button').click();
  await page.waitForURL((url) => url.pathname === '/entrar');
  await expect(page.locator('html')).toHaveClass(DARK);
  await checkEntryPanel(page);
  seen.push(...(await violationsOfThisLoad(page)));

  // 7. No CSP violation from the start to the end.
  expect(seen, 'CSP violations seen by the pages').toEqual([]);
  expect(consoleViolations, 'CSP errors in the console').toEqual([]);
});
