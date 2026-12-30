import { expect, test, type Page } from '@playwright/test';
import { signInWithinLoginLimit } from '../support/login-limit';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { holdersUnknownOnList, onScannerPages } from '../support/scanner-pages';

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
 *
 * 261216-web-canvas-fidelity U1 (BR1.8, BR1.11; Q4 of the practices): the entry carries "MemeTrade Analytics" and the
 * line of the acceptance with its two links (the checks that required their absence now require them); the scanner
 * has no badge and no "Sair", so the sign-out goes through the dashboard. Four cases at the end check the base of the
 * canvas in both themes. No new folder; scripts/verify.sh does not change.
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

/**
 * 261216-web-canvas-fidelity U1 (BR1.8; artboard Entrar): the panel carries "MemeTrade Analytics" and the card the
 * line "Ao entrar, você aceita os Termos de uso e a Política de privacidade." with its two links (the sentence was
 * absent before; the check now requires it).
 */
async function checkEntryPanel(page: Page): Promise<void> {
  const hero = page.getByRole('region', { name: 'Sobre o MemeTrade' });
  await expect(hero).toBeVisible();
  await expect(hero).toContainText('Memecoins analisadas com fonte, horário e cobertura.');
  // The two pills of the board left by founder decision (2026-12-29).
  await expect(hero).not.toContainText('Beta por convite');
  await expect(hero.getByTestId('login-brand')).toHaveText(/MemeTrade Analytics$/);
  await expect(page.getByRole('heading', { level: 1, name: 'Entrar' })).toBeVisible();
  await expect(page.getByTestId('login-connect-phantom')).toBeVisible();
  const acceptance = page.getByTestId('login-acceptance');
  await expect(acceptance).toHaveText(
    'Ao entrar, você aceita os Termos de uso e a Política de privacidade.',
  );
  await expect(acceptance.getByRole('link', { name: 'Termos de uso' })).toHaveAttribute(
    'href',
    '/termos',
  );
  await expect(acceptance.getByRole('link', { name: 'Política de privacidade' })).toHaveAttribute(
    'href',
    '/privacidade',
  );
}

/**
 * The frame and the scanner, with a token whose holders are UNKNOWN in the detail ("desconhecido"). Returns the mint
 * of that token. With `knownMint` (the second theme) the row is found by the exact mint, one row and one detail: the
 * scanner routes share 60 requests a minute per person (`SCANNER_RATE_LIMIT_PER_MINUTE`), and choosing the BONK rows
 * one by one again in the second theme went over them (CI run 50084044105: the 61st request in 60 s got a 429 and the
 * list showed "Não foi possível carregar a lista").
 */
async function checkFrameAndScanner(page: Page, knownMint?: string): Promise<string> {
  const header = page.getByRole('banner');
  const title = header.locator('h1#scanner-title');
  await expect(title).toContainText('Scanner');
  // 261216-web-canvas-fidelity U1 (BR1.11; board Scanner, decision of the founder): the scanner has no badge in the
  // h1, and its top bar has no "Enviar feedback" and no "Sair".
  await expect(
    title.locator(
      '[data-testid="app-simulated-badge"], [data-testid="app-mode-tags"], [data-testid="app-real-badge"]',
    ),
  ).toHaveCount(0);
  await expect(header.getByTestId('app-feedback-button')).toHaveCount(0);
  await expect(header.getByTestId('app-sign-out-button')).toHaveCount(0);
  await expect(header.getByTestId('theme-toggle')).toBeVisible();
  await expect(page.getByRole('main').locator('h1')).toHaveCount(0);
  await expect(page.getByTestId('app-logo')).toHaveText(/MemeTrade$/);
  await expect(page.getByTestId('app-logo')).not.toContainText('Analytics');

  await expect(page.getByTestId('scanner-table')).toBeVisible();
  // 261213-canvas-fidelity U2 (BR3.1, BR4.2; table BR6.1): Holders is in the token detail now; the row whose holders
  // the list says are UNKNOWN is opened, one detail only, and the detail must show it.
  const holdersUnknown = holdersUnknownOnList(page);
  // 261216-web-canvas-fidelity U2 (BR2.10, BR2.11): the scanner opens on Volume 24h with one page only, so the rows are
  // narrowed by the search first: the simulated token #0, without holders, is a "BONK".
  const search = page.getByTestId('scanner-filter-search');
  await search.fill(knownMint ?? 'BONK');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  const missing = page.getByTestId('assessment-panel').getByTestId('assessment-holders');
  const rowButtons = page.locator('[data-testid^="scanner-row-select-"]');
  if (knownMint) {
    await expect(rowButtons).toHaveCount(1);
    await expect(page.getByTestId(`scanner-row-select-${knownMint}`)).toBeVisible();
  }
  let mint = '';
  // 261216-web-canvas-fidelity (manual validation; adjusted): 10 tokens a page, so the rows of every page are tried.
  const seen = await onScannerPages(page, async () => {
    mint = (await holdersUnknown.open()) ?? '';
    return mint !== '';
  });
  expect(seen, 'a token with holders unknown in the detail').toBe(true);
  expect(mint, 'the mint of the token with holders unknown').toBeTruthy();
  await expect(missing).toHaveAttribute('data-status', 'UNKNOWN');
  await expect(missing).toContainText('desconhecido');
  await expect(missing).not.toContainText('unknown');
  await page.keyboard.press('Escape');
  await search.fill('');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  return mint;
}

/**
 * 261213-canvas-fidelity U2 (BR2.4, BR2.6, BR4.4, BR6.2): read only - the search of the start of a symbol of the first
 * page (every row starts with it, and the address never carries `search=`), a search without a result with "Limpar
 * busca", and the address of "Criar bot PAPER com este token"; no bot is created.
 */
async function checkSearchAndCreateLink(page: Page): Promise<void> {
  const symbols = await page.locator('[data-testid^="scanner-row-select-"]').allTextContents();
  const symbol = symbols
    .map((s) => s.trim())
    .find((s) => /^[A-Za-z0-9$._-]{2,}$/.test(s) && s.toLowerCase() !== 'unknown');
  expect(symbol, 'a symbol of the first page to search for').toBeTruthy();
  const prefix = (symbol ?? '').slice(0, 2);
  const search = page.getByTestId('scanner-filter-search');
  await search.fill(prefix);
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  for (const shown of await page
    .locator('[data-testid^="scanner-row-select-"]')
    .allTextContents()) {
    expect(shown.trim().toLowerCase().startsWith(prefix.toLowerCase())).toBe(true);
  }
  expect(page.url()).not.toContain('search=');

  await search.fill('zzzzNoTokenHasThisSymbol');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-search-empty')).toContainText(
    'Nenhum token encontrado para "zzzzNoTokenHasThisSymbol".',
  );
  expect(page.url()).not.toContain('search=');
  await page.getByTestId('scanner-search-clear').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  await expect(search).toBeFocused();
  await expect(search).toHaveValue('');

  const first = page.locator('[data-testid^="scanner-row-select-"]').first();
  const mint = ((await first.getAttribute('data-testid')) ?? '').replace('scanner-row-select-', '');
  await first.click();
  const link = page.getByTestId('assessment-create-bot');
  await expect(link).toHaveText('Criar bot PAPER com este token');
  await expect(link).toHaveAttribute(
    'href',
    `/bots/new?${new URLSearchParams({ chain: 'solana', mint }).toString()}`,
  );
  await page.keyboard.press('Escape');
}

test('the common base of the canvas, in both themes, with one sign-in and no CSP violation', async ({
  page,
}) => {
  // Up to three windows of the login limit, plus the walk through the screens.
  test.setTimeout(300_000);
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
  const holdersUnknownMint = await checkFrameAndScanner(page);
  // 261213-canvas-fidelity U2 (BR6.2): the token search and the link of the detail, read only.
  await checkSearchAndCreateLink(page);
  seen.push(...(await violationsOfThisLoad(page)));

  // 5. "Tema escuro" in the session, a reload, and the same checks in the dark theme.
  await page.getByRole('banner').getByTestId('theme-toggle').click();
  await expect(page.locator('html')).toHaveClass(DARK);
  seen.push(...(await violationsOfThisLoad(page)));
  await page.reload({ waitUntil: 'load' });
  await expect(page.locator('html')).toHaveClass(DARK);
  await checkFrameAndScanner(page, holdersUnknownMint);

  // 6. "Sair": the entry with the panel, still in the dark theme. 261216-web-canvas-fidelity U1 (BR1.11): the scanner
  // has no "Sair", so the dashboard is opened first through the menu.
  seen.push(...(await violationsOfThisLoad(page)));
  await page.getByTestId('app-nav-dashboard-link').click();
  await page.waitForURL((url) => url.pathname === '/');
  await expect(page.getByTestId('dashboard-title')).toBeVisible();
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

/**
 * 261216-web-canvas-fidelity U1 (BR1.1, BR1.2, BR1.8; NFR1.1; US1.5, US1.6; Q4 of the practices): the base of the
 * canvas in the browser, in both themes, under the strict CSP. The base rules by element are gone from globals.css:
 *
 * - the entry: the text links of the line of the acceptance are underlined, in the link color of the theme, and the
 *   page has no CSP violation;
 * - a screen with the frame (/bots): a link drawn as a button ("Criar bot") is never underlined
 *   (text-decoration-line: none), and the page has no CSP violation.
 *
 * Read only: nothing changes in the smoke account (the folder keeps no `zz-` prefix). The theme is chosen in the
 * browser before the page opens, as the "Tema escuro" button would keep it.
 */
const THEMES = ['light', 'dark'] as const;

async function chooseTheme(page: Page, theme: (typeof THEMES)[number]): Promise<void> {
  await page.addInitScript((value) => {
    try {
      window.localStorage.setItem('memetrade.theme', value);
    } catch {
      // A blocked storage keeps the light theme; the check of the class below then fails with the reason.
    }
  }, theme);
}

async function expectTheme(page: Page, theme: (typeof THEMES)[number]): Promise<void> {
  if (theme === 'dark') {
    await expect(page.locator('html')).toHaveClass(DARK);
  } else {
    await expect(page.locator('html')).not.toHaveClass(DARK);
  }
}

for (const theme of THEMES) {
  test(`the entry of the canvas in the ${theme} theme: underlined text links of the theme and no CSP violation`, async ({
    page,
  }) => {
    const consoleViolations = await recordCsp(page);
    await chooseTheme(page, theme);

    await page.goto('/entrar');
    await expectTheme(page, theme);
    await checkEntryPanel(page);
    for (const name of ['Termos de uso', 'Política de privacidade']) {
      const link = page.getByTestId('login-acceptance').getByRole('link', { name });
      await expect(link).toHaveCSS('text-decoration-line', 'underline');
      await expect(link).toHaveClass(/(^|\s)text-link(\s|$)/);
    }
    await expect(page.getByTestId('login-card')).not.toHaveAttribute('style');

    expect(await violationsOfThisLoad(page), 'CSP violations seen by the entry').toEqual([]);
    expect(consoleViolations, 'CSP errors in the console').toEqual([]);
  });
}

test.describe('the base of the canvas on a screen with the frame', () => {
  let page: Page;
  let consoleViolations: string[];

  test.beforeAll(async ({ browser }) => {
    // Up to three windows of the login limit, as the other specs that sign in once: the entries before this one spend
    // it (red ci 52650093107, after e2e/user-registration came in).
    test.setTimeout(300_000);
    page = await browser.newPage({ viewport: { width: 1440, height: 900 }, locale: 'pt-BR' });
    consoleViolations = await recordCsp(page);
    // ONE sign-in for both themes (the login is limited per minute; signInWithinLoginLimit waits out a refusal).
    await installTestWallet(page, loadSmokeWallet());
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async () => {
    await page.close();
  });

  for (const theme of THEMES) {
    test(`in the ${theme} theme a link drawn as a button is not underlined, with no CSP violation`, async () => {
      test.slow();
      await chooseTheme(page, theme);
      await page.goto('/bots');
      await expectTheme(page, theme);
      await expect(page.getByTestId('bots-title')).toBeVisible({ timeout: 30_000 });
      await expect(page.getByTestId('app-top-bar')).toBeVisible();

      const create = page
        .locator('[data-testid="bots-create"], [data-testid="bots-create-first"]')
        .first();
      await expect(create).toBeVisible({ timeout: 30_000 });
      expect(await create.evaluate((element) => element.tagName)).toBe('A');
      await expect(create).toHaveCSS('text-decoration-line', 'none');
      // The items of the menu are links too, never underlined.
      await expect(page.getByTestId('app-nav-bots-link')).toHaveCSS('text-decoration-line', 'none');

      expect(await violationsOfThisLoad(page), `CSP violations of /bots (${theme})`).toEqual([]);
      expect(consoleViolations, 'CSP errors in the console').toEqual([]);
    });
  }
});
