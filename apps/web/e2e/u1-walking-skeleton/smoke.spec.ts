import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import { waitForAuditAction } from '../support/audit-trail';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { holdersUnknownOnList, onScannerPages } from '../support/scanner-pages';

const API = process.env.API_BASE_URL ?? 'http://localhost:8080';

/**
 * F7 smoke of the walking skeleton: browser → Next.js → Spring Boot → PostgreSQL with the simulated source. Signs in
 * with the test wallet, checks source, time and unknown-vs-zero on the list, then replays the verification with the
 * same nonce and expects the refusal and its LOGIN_REJECTED audit event.
 */
test('F7: login, scanner list with source, time and unknown, and nonce replay refused', async ({
  page,
  request,
}) => {
  const wallet = loadSmokeWallet();
  await installTestWallet(page, wallet);
  const verifyBody = page.waitForRequest(
    (r) => r.url().endsWith('/api/v1/auth/verify') && r.method() === 'POST',
  );

  await page.goto('/entrar?origem=/scanner');
  await page.getByTestId('login-connect-phantom').click();
  await page.waitForURL((url) => url.pathname === '/scanner');
  const replayPayload = (await verifyBody).postData() ?? '';

  await expect(page.getByTestId('scanner-table')).toBeVisible();
  // Manual validation of the founder (2026-12-20; adjusted): no notice of the simulated source at the top; each row
  // names its simulated source.
  await expect(page.getByTestId('scanner-source')).toHaveCount(0);
  await expect(page.locator('[data-testid^="scanner-row-source-"]').first()).toContainText(
    'simulada',
  );

  const cells = page.locator('[data-testid^="scanner-"][data-status]');
  const known = page.locator('[data-status="KNOWN"]');
  expect(await cells.count()).toBeGreaterThan(0);
  for (const detail of await known.locator('[role="tooltip"]').all()) {
    await expect(detail).toContainText('Horário:');
  }
  // 261213-canvas-fidelity U1 (BR3.3): the screen text of a missing value is "desconhecido"; data-status stays UNKNOWN.
  // 261213-canvas-fidelity U2 (BR3.1, BR4.2; Q2; table BR6.1): Holders left the table for the token detail, so the
  // row whose holders the list says are UNKNOWN is opened, one detail only, and the detail must show it.
  // 261216-web-canvas-fidelity U2 (BR2.10, BR2.11): the scanner opens on Volume 24h with one page only, so the rows are
  // narrowed by the search first: the simulated token #0 (no holders) is a "BONK" and token #1 (liquidity 0) a "MOON".
  const holdersUnknown = holdersUnknownOnList(page);
  const search = page.getByTestId('scanner-filter-search');
  await search.fill('BONK');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  const detailHolders = page.getByTestId('assessment-panel').getByTestId('assessment-holders');
  // 261216-web-canvas-fidelity (manual validation; adjusted): 10 tokens a page, so the rows of every page are tried.
  const holdersUnknownSeen = await onScannerPages(
    page,
    async () => (await holdersUnknown.open()) !== null,
  );
  expect(holdersUnknownSeen, 'a token with holders unknown in the detail').toBe(true);
  await expect(detailHolders).toHaveAttribute('data-status', 'UNKNOWN');
  await expect(detailHolders).toContainText('desconhecido');
  await page.keyboard.press('Escape');
  await search.fill('MOON');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();
  // The board writes amounts in US$ ("US$ 0,00"): a liquidity informed as 0 stays a known zero, never unknown.
  const zeroLiquidity = page
    .locator('[data-testid^="scanner-liquidity-"][data-status="KNOWN"]')
    .filter({ hasText: /^US\$ 0,00/ });
  // 261216-web-canvas-fidelity (manual validation; adjusted): the token may be on any page of 10.
  expect(
    await onScannerPages(page, async () => (await zeroLiquidity.count()) > 0),
    'a token with a known liquidity of zero',
  ).toBe(true);
  await expect(zeroLiquidity.first()).toBeVisible();
  await search.fill('');
  await page.getByTestId('scanner-filters-apply').click();
  await expect(page.getByTestId('scanner-table')).toBeVisible();

  // 261211-canvas-charts U2 (BR5.1; NFR12.4): the columns "24h" (right after "Price") and "Tendência". The database of
  // the smoke is born empty, so no sample of 24 h ago exists: the change is unknown in the neutral badge, never 0,00%.
  // The search just applied may still take the table away for its loading, and reading the headers does not wait
  // (red ci 53148317408): they are read again until the table is there.
  await expect(async () => {
    const headers = await page
      .getByTestId('scanner-table')
      .getByRole('columnheader')
      .allTextContents();
    // 261213-canvas-fidelity U2 (BR3.1; table BR6.1): "Price" became "Preço".
    expect(headers).toContain('Preço');
    expect(headers.indexOf('24h')).toBe(headers.indexOf('Preço') + 1);
    expect(headers).toContain('Tendência');
  }).toPass({ timeout: 10_000 });
  const change = page.locator('[data-testid^="scanner-change24h-"]').first();
  await expect(change).toHaveAttribute('data-status', 'UNKNOWN');
  await expect(change).toContainText('desconhecido');
  await expect(change).not.toContainText('%');
  // The trend cell is never empty: the sparkline with the direction only for screen readers, or the unknown badge.
  const trend = page.locator('[data-testid^="scanner-trend-"]').first();
  await expect(trend).toHaveAttribute('data-state', /^(ready|none)$/);
  if ((await trend.getAttribute('data-state')) === 'ready') {
    await expect(trend.locator('svg')).toHaveAttribute('aria-hidden', 'true');
    await expect(trend.locator('.sr-only')).toHaveText(
      /^(em alta|em baixa|estável|sem dados suficientes)$/,
    );
  } else {
    await expect(trend).toContainText('desconhecido');
  }

  const replay = await request.post(`${API}/api/v1/auth/verify`, {
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': randomUUID() },
    data: replayPayload,
  });
  expect(replay.status()).toBe(401);
  const problem = await replay.json();
  expect(problem.code).toBe('LOGIN_CHALLENGE_REJECTED');
  expect(problem.reason).toBe('NONCE_ALREADY_USED');

  const correlationId = replay.headers()['x-correlation-id'] ?? '';
  expect(await waitForAuditAction(correlationId, 'LOGIN_REJECTED')).toBe(true);
});
