import { expect, test, type Page } from '@playwright/test';
import { waitForAuditAction } from '../support/audit-trail';
import { adminSignInWithinLoginLimit, LOGIN_WINDOW_MS } from '../support/login-limit';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/** How far the page scrolls sideways; 0 or less means it does not (project.md "Code Style"). */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** The five values of the version 1 of the migration, in the fixed order of the screens. */
const VERSION_ONE = {
  LIQUIDITY: '50000',
  VOLUME_24H: '100000',
  HOLDERS: '200',
  AGE_MINUTES: '60',
  RISK_SCORE: '69',
} as const;

/** Fills the five fields of the form of M9. */
async function fill(page: Page, values: Record<keyof typeof VERSION_ONE, string>) {
  for (const [field, value] of Object.entries(values)) {
    await page.getByTestId(`default-filter-input-${field}`).fill(value);
  }
}

/** Saves the form and returns the correlation id of the POST that created the version. */
async function save(page: Page, viaDialog: boolean): Promise<string> {
  const created = page.waitForResponse(
    (response) =>
      response.url().endsWith('/api/v1/admin/discovery/default-filter/versions') &&
      response.request().method() === 'POST' &&
      response.status() === 201,
  );
  await page.getByTestId('default-filter-save').click();
  if (viaDialog) {
    const dialog = page.getByTestId('default-filter-dialog');
    await expect(dialog.getByTestId('default-filter-dialog-paper')).toBeVisible();
    await expect(dialog.getByTestId('default-filter-dialog-real')).toBeVisible();
    // 261213-canvas-fidelity U5 (Q8 C; BR6.4): the notice of the next cycle stays inside the loosening dialog.
    await expect(dialog).toContainText('A mudança vale a partir do próximo ciclo');
    await dialog.getByTestId('default-filter-dialog-confirm').click();
  }
  const response = await created;
  return response.headers()['x-correlation-id'] ?? '';
}

/**
 * 261201-bot-delete-discovery U5, Step 16 (US5.1, US5.2, US5.4; NFR6.1, NFR8.2): the administrator enters with the
 * throw-away wallet of scripts/verify.sh at 360 px, opens the default filter (M9) without a sideways scroll of the
 * page, creates a version that only tightens (no dialog), finds it in the history as the version in force and in the
 * audit trail, opens the goals of the beta at 360 px and ends by creating a version with the values of the version 1
 * (a loosening, confirmed in the dialog with the PAPER and REAL counts on separate lines), so the cycles of the
 * following runs read the same values as before.
 *
 * Preconditions of scripts/verify.sh: SMOKE_ADMIN_WALLET_FILE, ADMIN_BASE_URL and DATABASE_URL. The folder is named
 * zz-* (project.md "Testing Posture"); the project owner adds it to scripts/verify.sh after zz-real-close-delete.
 */
test('U5: the default filter of the discovery and the goals of the beta at 360 px', async ({
  browser,
}) => {
  const adminWalletFile = process.env.SMOKE_ADMIN_WALLET_FILE;
  const adminBaseUrl = process.env.ADMIN_BASE_URL;
  if (!adminWalletFile || !adminBaseUrl) {
    throw new Error(
      'The U5 spec needs SMOKE_ADMIN_WALLET_FILE and ADMIN_BASE_URL (set by scripts/verify.sh).',
    );
  }
  // Two waits of the login window at most (adminSignInWithinLoginLimit) on top of the 180 s of the spec.
  test.info().setTimeout(180_000 + 2 * LOGIN_WINDOW_MS);

  // 1. The administrator enters at 360 px.
  const context = await browser.newContext({
    baseURL: adminBaseUrl,
    locale: 'pt-BR',
    timezoneId: 'America/Sao_Paulo',
    viewport: { width: 360, height: 800 },
  });
  const admin = await context.newPage();
  await installTestWallet(admin, loadSmokeWallet(adminWalletFile));
  await adminSignInWithinLoginLimit(admin);
  await expect(admin.getByTestId('admin-navigation')).toBeVisible();

  // 2. M9: the version in force and the history, without a sideways scroll of the page.
  // 261213-canvas-fidelity U5 (Q8 C; BR6.1; NFR1.5): "Versão vigente: N" beside "Nova versão"; the card of the
  // version in force and the fixed note of the next cycle left the screen (the note is in the dialog, step 5).
  await admin.getByTestId('admin-nav-default-filter').click();
  await expect(admin).toHaveURL(/\/filtro-padrao$/);
  await expect(admin.getByTestId('default-filter-current')).toBeVisible();
  await expect(admin.getByTestId('default-filter-current')).toContainText(/Versão vigente: \d+/);
  await expect(admin.getByTestId('default-filter-next-cycle')).toHaveCount(0);
  await expect(
    admin.getByRole('region', { name: 'Histórico das versões do filtro padrão' }),
  ).toBeVisible();
  expect(await sideScroll(admin)).toBeLessThanOrEqual(0);

  // 3. A version that only tightens: no dialog, created, audited and in force in the history.
  const liquidity = await admin.getByTestId('default-filter-input-LIQUIDITY').inputValue();
  const tighter = (BigInt(liquidity.split('.')[0] ?? '0') + 1n).toString();
  await fill(admin, { ...VERSION_ONE, LIQUIDITY: tighter });
  const tightened = await save(admin, false);
  await expect(admin.getByTestId('default-filter-message')).toContainText('criada');
  await expect(admin.getByTestId('default-filter-dialog')).toHaveCount(0);
  const inForce = admin.locator('[data-testid^="default-filter-history-row-"]').first();
  await expect(inForce).toContainText('vigente');
  await expect(inForce).toContainText(`→ ${tighter}`);
  expect(await waitForAuditAction(tightened, 'DEFAULT_FILTER_VERSION_CREATED')).toBe(true);
  expect(await sideScroll(admin)).toBeLessThanOrEqual(0);

  // 4. The goals of the beta at 360 px: three indicators, their status in text and the fixed note.
  await admin.getByTestId('admin-nav-beta-goals').click();
  await expect(admin).toHaveURL(/\/metas$/);
  await expect(admin.getByTestId('beta-goals-indicators')).toBeVisible();
  await expect(admin.getByTestId('beta-goals-discoveryShare-status')).not.toBeEmpty();
  await expect(admin.getByTestId('beta-goals-note')).toBeVisible();
  expect(await sideScroll(admin)).toBeLessThanOrEqual(0);

  // 5. Back to the values of the version 1: a loosening, confirmed in the dialog, audited.
  await admin.getByTestId('admin-nav-default-filter').click();
  await expect(admin.getByTestId('default-filter-current')).toBeVisible();
  await fill(admin, VERSION_ONE);
  const restored = await save(admin, true);
  await expect(admin.getByTestId('default-filter-message')).toContainText('criada');
  // 261213-canvas-fidelity U5 (Q8 C; NFR1.5): the value in force is read in the first row of the history and in the
  // field, since the card default-filter-current-<campo> left the screen.
  const restoredRow = admin.locator('[data-testid^="default-filter-history-row-"]').first();
  await expect(restoredRow).toContainText('vigente');
  await expect(restoredRow).toContainText('→ 50000');
  await expect(admin.getByTestId('default-filter-input-LIQUIDITY')).toHaveValue('50000');
  expect(await waitForAuditAction(restored, 'DEFAULT_FILTER_VERSION_CREATED')).toBe(true);

  await admin.getByTestId('admin-sign-out').click();
  await expect(admin.getByTestId('admin-sign-in')).toBeVisible();
  await context.close();
});
