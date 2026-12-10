import { expect, test, type Page } from '@playwright/test';

/**
 * 261210-restyle-v2 U1 (BR1.1, BR3.1 to BR3.5; NFR3.1, NFR4.1; US1.1 to US1.3; R-02): the dark theme chosen with the
 * "Tema escuro" button is applied on the FIRST paint after a reload, without a flash of the light theme, and the theme
 * script of the <head> runs under the strict CSP without any violation.
 *
 * How the first paint is measured (performance-design.md, Q2): an init script runs before any script of the page and
 * observes `document` (subtree, attribute `class`; `document.documentElement` may not exist yet at that moment). When
 * the class `dark` appears on <html>, it records whether `document.body` is still null: only the script of the <head>
 * can set it before the body is parsed; the hydration and the button run later, with the body present. Nothing depends
 * on a wait or on the speed of the hydration.
 *
 * It only reads: it opens the entry screen without a session (the button is in its header) and changes nothing in the
 * smoke account, so the folder has no `zz-` prefix. The owner adds it to scripts/verify.sh.
 */

type ThemeRecord = { darkBeforeBody: boolean; darkSeen: boolean; cspViolations: string[] };

/** Records, on every load of the page, when the class `dark` first reaches <html> and every CSP violation. */
async function recordFirstPaint(page: Page): Promise<string[]> {
  const consoleViolations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      consoleViolations.push(`console: ${message.text()}`);
    }
  });
  await page.addInitScript(() => {
    const record: ThemeRecord = { darkBeforeBody: false, darkSeen: false, cspViolations: [] };
    (window as unknown as { __theme: ThemeRecord }).__theme = record;
    document.addEventListener('securitypolicyviolation', (event) => {
      record.cspViolations.push(`${event.violatedDirective} ${event.blockedURI}`);
    });
    new MutationObserver(() => {
      const html = document.documentElement;
      if (!record.darkSeen && html !== null && html.classList.contains('dark')) {
        record.darkSeen = true;
        record.darkBeforeBody = document.body === null;
      }
    }).observe(document, { subtree: true, attributes: true, attributeFilter: ['class'] });
  });
  return consoleViolations;
}

async function themeRecord(page: Page): Promise<ThemeRecord> {
  return page.evaluate(() => (window as unknown as { __theme: ThemeRecord }).__theme);
}

test('the dark theme chosen with the button is applied on the first paint after a reload, under the CSP', async ({
  page,
}) => {
  const consoleViolations = await recordFirstPaint(page);

  // First visit: nothing stored, the light theme, the button not pressed.
  await page.goto('/entrar');
  const toggle = page.getByTestId('theme-toggle');
  await expect(toggle).toHaveAccessibleName('Tema escuro');
  await expect(toggle).toHaveAttribute('aria-pressed', 'false');
  await expect(page.locator('html')).not.toHaveClass(/(^|\s)dark(\s|$)/);
  expect((await themeRecord(page)).darkSeen).toBe(false);

  // The theme script reached the page with the nonce of the request (the browser hides the value, not the attribute).
  const scripts = await page.evaluate(() =>
    Array.from(document.head.querySelectorAll('script:not([src])')).map((script) =>
      script.hasAttribute('nonce'),
    ),
  );
  expect(scripts.length, 'the <head> carries the inline theme script').toBeGreaterThan(0);
  expect(scripts.every(Boolean), 'every inline script of the <head> has a nonce').toBe(true);

  // The button switches to dark at once and keeps the choice.
  await toggle.click();
  await expect(page.locator('html')).toHaveClass(/(^|\s)dark(\s|$)/);
  await expect(toggle).toHaveAttribute('aria-pressed', 'true');
  await expect(toggle).toBeFocused();

  // After a reload the dark theme is there before the body exists: no flash of the light theme.
  await page.reload({ waitUntil: 'load' });
  const reloaded = await themeRecord(page);
  expect(reloaded.darkSeen, 'the class dark reached <html> on the reload').toBe(true);
  expect(reloaded.darkBeforeBody, 'the class dark was set before the body was parsed').toBe(true);
  await expect(page.getByTestId('theme-toggle')).toHaveAttribute('aria-pressed', 'true');
  const scheme = await page.evaluate(() => getComputedStyle(document.documentElement).colorScheme);
  expect(scheme).toBe('dark');

  // Back to light: the next load starts light again.
  await page.getByTestId('theme-toggle').click();
  await page.reload({ waitUntil: 'load' });
  expect((await themeRecord(page)).darkSeen).toBe(false);
  await expect(page.getByTestId('theme-toggle')).toHaveAttribute('aria-pressed', 'false');

  expect(reloaded.cspViolations, 'CSP violations seen by the page').toEqual([]);
  expect((await themeRecord(page)).cspViolations, 'CSP violations seen by the page').toEqual([]);
  expect(consoleViolations, 'CSP errors in the console').toEqual([]);
});
