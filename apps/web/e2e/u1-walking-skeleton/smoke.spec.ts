import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import { waitForAuditAction } from '../support/audit-trail';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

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
  await expect(page.getByTestId('scanner-source')).toContainText('simulada');

  const cells = page.locator('[data-testid^="scanner-"][data-status]');
  const known = page.locator('[data-status="KNOWN"]');
  expect(await cells.count()).toBeGreaterThan(0);
  for (const detail of await known.locator('[role="tooltip"]').all()) {
    await expect(detail).toContainText('Horário:');
  }
  const holdersUnknown = page.locator('[data-testid^="scanner-holders-"][data-status="UNKNOWN"]');
  // 261213-canvas-fidelity U1 (BR3.3): the screen text of a missing value is "desconhecido"; data-status stays UNKNOWN.
  await expect(holdersUnknown.first()).toContainText('desconhecido');
  const zeroLiquidity = page
    .locator('[data-testid^="scanner-liquidity-"][data-status="KNOWN"]')
    .filter({ hasText: /^0(?!,)/ });
  await expect(zeroLiquidity.first()).toBeVisible();

  // 261211-canvas-charts U2 (BR5.1; NFR12.4): the columns "24h" (right after "Price") and "Tendência". The database of
  // the smoke is born empty, so no sample of 24 h ago exists: the change is unknown in the neutral badge, never 0,00%.
  const headers = await page
    .getByTestId('scanner-table')
    .getByRole('columnheader')
    .allTextContents();
  expect(headers.indexOf('24h')).toBe(headers.indexOf('Price') + 1);
  expect(headers).toContain('Tendência');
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
