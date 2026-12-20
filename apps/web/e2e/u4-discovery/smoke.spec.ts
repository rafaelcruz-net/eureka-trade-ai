import { expect, test, type Locator, type Page } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { connectAndReachScanner } from './sign-in';

/** 261211-canvas-charts U3 (BR5.8, NFR11.1): every CSP violation of the page, the DOM event and the console errors. */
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
        `event: ${event.violatedDirective} ${event.blockedURI}`,
      );
    });
  });
  return violations;
}

/**
 * 261211-canvas-charts U3 (BR6.2; AC3.1.1, AC3.1.5): the chart of a window is never in error: a line named with the
 * token and the window, or "Ainda não há histórico". The values, the gaps and the reasons are checked by the Jest and
 * the tests written before the code, never here (the database starts empty).
 */
async function expectChartWithoutError(chart: Locator, symbol: string, windowName: string) {
  const line = chart.getByTestId('line-chart');
  const token = symbol.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const name = new RegExp(`${token}.*${windowName}`);
  // One poll over the state and its matching content, so a state still left from the previous window right after
  // the click never picks the branch alone (the next poll sees the new window's answer).
  await expect
    .poll(
      async () => {
        const state = await line.getAttribute('data-state');
        if (state === 'empty') {
          return (await line.textContent())?.includes('Ainda não há histórico') ? 'ok' : state;
        }
        if (state === 'ready' || state === 'partial' || state === 'gap') {
          const img = chart.getByRole('img');
          if ((await img.count()) !== 1) return state;
          const label = await img.getAttribute('aria-label');
          return label !== null && name.test(label) ? 'ok' : label;
        }
        return state;
      },
      { timeout: 15_000 },
    )
    .toBe('ok');
  await expect(chart.getByTestId('token-price-chart-error')).toHaveCount(0);
}

/**
 * U4 smoke (US2.2, US3.1, NFR11.1): sign in, open the scanner, apply a filter, see the counter of tokens left out by
 * an unknown field, open the assessment panel with the keyboard, see the indicator or its unavailability with the
 * reason, close it with Esc and get the focus back on the same row. Simulated sources only (C-06).
 */
test('U4: filter, assessment panel and Esc back to the row', async ({ page }) => {
  const wallet = loadSmokeWallet();
  await installTestWallet(page, wallet);
  const violations = await watchViolations(page);

  await page.goto('/entrar?origem=/scanner');
  await connectAndReachScanner(page);
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  // Manual validation of the founder (2026-12-20; adjusted): no notice of the simulated source at the top; each row
  // names its simulated source.
  await expect(page.getByTestId('scanner-source')).toHaveCount(0);
  await expect(page.locator('[data-testid^="scanner-row-source-"]').first()).toContainText(
    'simulada',
  );

  // 261216-web-canvas-fidelity U2 (board Scanner; adjusted): the board draws only the search and "Liquidez mínima";
  // "Mais filtros", the holders filter and the counter of the tokens left out by an unknown field left the screen. The
  // rule "a token with an unknown field is never chosen" stays covered by the backend tests of the discovery.
  await page.getByTestId('scanner-filter-minLiquidity').fill('1');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page).toHaveURL(/minLiquidity=1/);
  await expect(page.getByTestId('scanner-more-filters')).toHaveCount(0);
  await expect(page.getByTestId('scanner-excluded')).toHaveCount(0);
  await expect(page.getByTestId('scanner-table')).toBeVisible();

  const firstRow = page.locator('[data-testid^="scanner-row-select-"]').first();
  const rowTestId = (await firstRow.getAttribute('data-testid')) ?? '';
  await firstRow.focus();
  await page.keyboard.press('Enter');

  const panel = page.getByTestId('assessment-panel');
  await expect(panel).toBeVisible();
  await expect(panel.getByTestId('assessment-detail')).toBeVisible();
  // 261216-web-canvas-fidelity U2 (board Scanner; adjusted): the block of the indicator, its factors and the risk
  // left the detail; it shows the fields of the board, the source with its time and "Criar bot com este token".
  await expect(panel.getByTestId('assessment-fields')).toBeVisible();
  await expect(panel.getByTestId('assessment-source-time')).not.toBeEmpty();
  await expect(panel.getByTestId('assessment-score')).toHaveCount(0);
  await expect(panel.getByTestId('assessment-create-bot')).toBeVisible();

  // 261211-canvas-charts U3 (BR6.2): the top with the price and the 24 h change before the chart, the group
  // "Intervalo" with 1h, 4h and 1D and aria-pressed, the chart in 1h and in 1D never in error, its accessible name with
  // the token and the window, and no CSP violation with the panel open.
  // 261213-canvas-fidelity U2 (BR4.1): the h2 of the fixed detail is the symbol itself.
  const symbol = ((await panel.locator('#assessment-title').textContent()) ?? '').trim();
  const summary = panel.getByTestId('token-price-summary');
  const chart = panel.getByTestId('token-price-chart');
  await expect(summary).toBeVisible();
  await expect(summary.getByTestId('token-price-summary-price')).toBeVisible();
  await expect(summary.getByTestId('token-price-summary-change')).toBeVisible();
  await expect(chart).toBeVisible();
  const summaryBox = await summary.boundingBox();
  const chartBox = await chart.boundingBox();
  expect(summaryBox && chartBox && summaryBox.y < chartBox.y).toBe(true);
  const group = chart.getByRole('group', { name: 'Intervalo' });
  await expect(group.getByRole('button')).toHaveText(['1h', '4h', '1D']);
  await expect(group.getByRole('button', { name: '1h' })).toHaveAttribute('aria-pressed', 'true');
  await expect(chart).toHaveAttribute('data-window', '1h');
  await expectChartWithoutError(chart, symbol, '1 hora');

  await group.getByRole('button', { name: '1D' }).click();
  await expect(group.getByRole('button', { name: '1D' })).toHaveAttribute('aria-pressed', 'true');
  await expect(group.getByRole('button', { name: '1h' })).toHaveAttribute('aria-pressed', 'false');
  await expect(chart).toHaveAttribute('data-window', '1D');
  await expectChartWithoutError(chart, symbol, '1 dia');
  expect(violations, 'CSP violations with the detail open').toEqual([]);

  // 261213-canvas-fidelity U2 (BR4.7; table BR6.1): the detail is always present; Esc clears the choice.
  await page.keyboard.press('Escape');
  await expect(panel.getByTestId('assessment-detail')).toBeHidden();
  await expect(panel.getByTestId('assessment-empty')).toBeVisible();
  await expect(page.getByTestId(rowTestId)).toBeFocused();
});
