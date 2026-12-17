import { expect, test } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { connectAndReachScanner } from '../u4-discovery/sign-in';

/**
 * U7 smoke (US5.1, US5.2, BR6.6, BR10.1; Q1 of the Infrastructure Design, option B): sign in with the smoke account of
 * U1, open the P&L screen and check its states without operations - the empty PAPER block, a ledger with at most the
 * initial virtual balance and the state of the last reconciliation. The flow with operations belongs to the smoke of
 * U5. Simulated sources only, no real wallet, no transaction.
 *
 * 261216-web-canvas-fidelity U3 (F8; BR3.14, BR3.15; Q5, Q6; board WebPnl): the screen of the canvas has only the PAPER
 * block (the four cards and "P&L por bot") and "Ledger e conciliação". "Ver por token" and "Verificar agora" left the
 * screen (Q6): the reconciliation is the scheduled one, read in the badge of the section (BR10.1 stays covered by the
 * ReconciliationIT of the API and by the PaperLedger tests of the app).
 */
test('U7: P&L, ledger and reconciliation of an account without operations', async ({ page }) => {
  const wallet = loadSmokeWallet();
  await installTestWallet(page, wallet);

  await page.goto('/entrar?origem=/scanner');
  await connectAndReachScanner(page);
  await page.getByTestId('app-nav-pnl-link').click();
  await page.waitForURL((url) => url.pathname === '/pnl');

  // 261213-canvas-fidelity U3 (BR5.1): the h1 of the canvas, "P&L PAPER", with the mode badge inside it.
  await expect(page.getByTestId('pnl-title')).toHaveText(/^P&L PAPER/);
  await page.getByTestId('pnl-period-LAST_7').check();
  await expect(page).toHaveURL(/periodo=7d/);
  // The smoke of U5 runs earlier with the same account and leaves a PAPER bot without operations, so the block is not
  // "empty" (that state means no PAPER bot at all): no operation in the period shows as zero PAPER orders and a total
  // of zero, never as unknown.
  await expect(page.getByTestId('pnl-block-PAPER-orders')).toHaveText('0');
  await expect(page.getByTestId('pnl-block-PAPER-total')).toContainText('US$ 0,00');
  await expect(page.getByTestId('pnl-block-PAPER-disclaimer')).toBeVisible();
  // The smoke of U5 runs earlier with the same account: creating its PAPER bot records the initial virtual balance and
  // the scheduled reconciliation may not have run yet. So the ledger is either empty or holds only that balance, and
  // the badge shows either the last check or the wait for the first one.
  await expect(
    page
      .getByTestId('ledger-empty')
      .or(page.getByTestId('ledger-entries').getByText(/Saldo virtual inicial/)),
  ).toBeVisible();
  await expect(
    page.getByTestId('reconciliation-ok').or(page.getByTestId('reconciliation-pending')),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: /editar|apagar|excluir/i })).toHaveCount(0);
  await expect(page.getByTestId('reconciliation-check-now')).toHaveCount(0);
});
