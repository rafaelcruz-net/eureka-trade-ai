import { expect, test, type Page } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { LOGIN_WINDOW_MS, signInWithinLoginLimit } from '../support/login-limit';

/**
 * 261211-canvas-charts U1, Step 22 (BR5.1, BR5.6, BR5.8, BR6.1; NFR9.2, NFR10.1, NFR11.1, NFR12.4; US1.5; R-03, R-04,
 * R-07): the slice of the chart of the P&L PAPER, browser -> dashboard (SVG drawn by the app, strict CSP) -> route of
 * the series -> table of the snapshots, with the simulated market.
 *
 * The snapshots come from PnlSnapshotTestSeeder (test profile only): the 24 closed hours before the start of the api,
 * KNOWN and increasing, with the 12th hour UNKNOWN(PRICE_UNKNOWN). The PAPER bot of the smoke account comes from
 * zz-paper-real-unico, so this folder has the `zz-` prefix and runs after it (the owner adds it to scripts/verify.sh).
 * It only reads: it changes nothing in the smoke account.
 */

type Recorded = { cspViolations: string[] };

async function recordCspViolations(page: Page): Promise<string[]> {
  const consoleViolations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      consoleViolations.push(`console: ${message.text()}`);
    }
  });
  await page.addInitScript(() => {
    const record: Recorded = { cspViolations: [] };
    (window as unknown as { __csp: Recorded }).__csp = record;
    document.addEventListener('securitypolicyviolation', (event) => {
      record.cspViolations.push(`${event.violatedDirective} ${event.blockedURI}`);
    });
  });
  return consoleViolations;
}

async function pageViolations(page: Page): Promise<string[]> {
  return page.evaluate(
    () => (window as unknown as { __csp?: Recorded }).__csp?.cspViolations ?? [],
  );
}

test.describe.serial('the chart of the P&L PAPER on the dashboard', () => {
  let page: Page;
  let consoleViolations: string[] = [];
  const seen: string[] = [];

  test.beforeAll(async ({ browser }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 3 + 60_000);
    page = await browser.newPage();
    consoleViolations = await recordCspViolations(page);
    await installTestWallet(page, loadSmokeWallet());
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async () => {
    await page?.close();
  });

  test('the card opens on 1D with the line, the gap of the unknown hour and its legend', async () => {
    await page.goto('/');
    const card = page.getByTestId('dashboard-pnl-chart');
    await expect(card.getByRole('heading', { level: 2, name: 'P&L PAPER' })).toBeVisible();
    const group = card.getByRole('group', { name: 'Período' });
    // 261213-canvas-fidelity U2 (BR5.6; table BR6.1): the card opens on 7D now; 1D is one click away.
    await expect(group.getByRole('button', { name: '7D' })).toHaveAttribute('aria-pressed', 'true');
    await group.getByRole('button', { name: '1D' }).click();
    await expect(group.getByRole('button', { name: '1D' })).toHaveAttribute('aria-pressed', 'true');

    const chart = card.getByRole('img', { name: /^Gráfico do P&L PAPER simulado, 1 dia, / });
    await expect(chart).toBeVisible();
    await expect(chart).toHaveAccessibleName(/com horas sem dado$/);
    await expect(card.getByTestId('line-chart-line').first()).toBeVisible();
    await expect(card.getByTestId('line-chart-gap').first()).toBeAttached();
    // Manual validation of the founder (2026-12-20; adjusted): no legend over the chart; the accessible name above
    // still says "com horas sem dado".
    await expect(card.getByTestId('dashboard-pnl-chart-gap-legend')).toHaveCount(0);
    await expect(card).not.toContainText('horas sem dado no período');
    expect(await card.locator('[style]').count(), 'no style attribute in the card').toBe(0);
    seen.push(...(await pageViolations(page)));
  });

  test('the buttons switch to 7D and to 30D with aria-pressed, by click and by keyboard', async () => {
    const card = page.getByTestId('dashboard-pnl-chart');
    const group = card.getByRole('group', { name: 'Período' });

    await group.getByRole('button', { name: '7D' }).click();
    await expect(group.getByRole('button', { name: '7D' })).toHaveAttribute('aria-pressed', 'true');
    await expect(group.getByRole('button', { name: '1D' })).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    await expect(
      card.getByRole('img', { name: /^Gráfico do P&L PAPER simulado, 7 dias, / }),
    ).toBeVisible();

    await group.getByRole('button', { name: '30D' }).focus();
    await page.keyboard.press('Enter');
    await expect(group.getByRole('button', { name: '30D' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    await expect(
      card.getByRole('img', { name: /^Gráfico do P&L PAPER simulado, 30 dias, / }),
    ).toBeVisible();

    await group.getByRole('button', { name: '1D' }).focus();
    await page.keyboard.press('Space');
    await expect(group.getByRole('button', { name: '1D' })).toHaveAttribute('aria-pressed', 'true');
    seen.push(...(await pageViolations(page)));
  });

  test('at 360 px the chart fills its card and the page never scrolls sideways', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    await page.goto('/');
    const card = page.getByTestId('dashboard-pnl-chart');
    const chart = card.getByRole('img', { name: /^Gráfico do P&L PAPER simulado/ });
    await expect(chart).toBeVisible();

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow, 'the dashboard scrolls sideways at 360 px').toBeLessThanOrEqual(0);
    const chartBox = await chart.boundingBox();
    const cardBox = await card.boundingBox();
    expect(chartBox && cardBox ? chartBox.width / cardBox.width : 0).toBeGreaterThan(0.8);
    expect(chartBox?.height ?? 0).toBeCloseTo(160, -1);
    seen.push(...(await pageViolations(page)));
    await page.setViewportSize({ width: 1280, height: 900 });
  });

  test('no CSP violation on the dashboard with the chart open', async () => {
    seen.push(...(await pageViolations(page)));

    expect(seen, 'CSP violations seen by the page').toEqual([]);
    expect(consoleViolations, 'CSP errors in the console').toEqual([]);
  });
});
