import { mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { expect, test, type Page } from '@playwright/test';

/**
 * 261221-site-comercial U1 (BR6.5, NFR2.2): four states of the page, in two themes and two widths, 4 pictures per state
 * in each engine. It fails when the page scrolls sideways. The names say what each file shows, for the table of the
 * summary of the Unit.
 */
const FOLDER = fileURLToPath(new URL('../test-results/captures/', import.meta.url));
const THEME_KEY = 'memetrade.theme';

async function answer(page: Page, status: number) {
  await page.route('**/api/v1/waitlist/requests', (route) =>
    route.fulfill({
      status: route.request().method() === 'OPTIONS' ? 204 : status,
      headers: {
        'Access-Control-Allow-Origin': 'http://localhost:3002',
        'Access-Control-Allow-Headers': 'content-type, idempotency-key',
        'Access-Control-Allow-Methods': 'POST',
      },
    }),
  );
}

async function send(page: Page, email: string) {
  await page.getByTestId('invite-email').fill(email);
  await page.getByTestId('invite-submit').click();
}

const STATES: Record<string, (page: Page) => Promise<void>> = {
  padrao: async () => undefined,
  'erro-no-campo': async (page) => {
    await send(page, 'visitante@example');
    await expect(page.getByTestId('invite-email-error')).toBeVisible();
  },
  falha: async (page) => {
    await answer(page, 503);
    await send(page, 'visitante@example.com');
    await expect(page.getByTestId('invite-failure')).toBeVisible();
  },
  recebido: async (page) => {
    await answer(page, 202);
    await send(page, 'visitante@example.com');
    await expect(page.getByTestId('invite-received')).toBeVisible();
  },
};

for (const [state, reach] of Object.entries(STATES)) {
  for (const theme of ['claro', 'escuro']) {
    for (const width of [1280, 360]) {
      test(`${state}, ${theme}, ${width} px`, async ({ page, browserName }) => {
        await page.setViewportSize({ width, height: 900 });
        await page.addInitScript(
          ([key, value]) => window.localStorage.setItem(key as string, value as string),
          [THEME_KEY, theme === 'escuro' ? 'dark' : 'light'],
        );
        await page.goto('/');
        await expect(page.getByTestId('invite-email')).toBeEnabled();
        await reach(page);
        await page.evaluate(() => document.fonts.ready);

        const extra = await page.evaluate(
          () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
        );
        expect(extra, 'the page scrolls sideways').toBeLessThanOrEqual(0);

        mkdirSync(FOLDER, { recursive: true });
        await page.screenshot({
          path: `${FOLDER}${state}-${theme}-${width}-${browserName}.png`,
          fullPage: true,
          animations: 'disabled',
        });
      });
    }
  }
}
