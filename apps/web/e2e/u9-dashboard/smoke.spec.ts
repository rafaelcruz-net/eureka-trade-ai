import { expect, test } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/** AC5.4.1: a change appears on the dashboard within 60 s, without reloading. */
const LIVE_BUDGET_MS = 60_000;
/** The channel sends its first events at the opening and a heartbeat every 15 s. */
const CHANNEL_BUDGET_MS = 20_000;

/**
 * U9 smoke (US5.3, US5.4; Q5 of the NFR requirements): sign in with the smoke account (no pending origin, so the entry
 * leads to the dashboard), check the three cards and the live channel, create and start a PAPER bot through the
 * wizard, then pause it from the bot screen in a SECOND tab; the first tab shows the bot paused within 60 s without
 * reloading. Simulated sources only, no real wallet, no transaction; REAL stays off.
 */
test('U9: the dashboard shows a pause made in another tab without reloading', async ({
  page,
  context,
}) => {
  test.setTimeout(180_000);
  const wallet = loadSmokeWallet();
  await installTestWallet(page, wallet);

  await page.goto('/entrar');
  await page.getByTestId('login-connect-phantom').click();
  await page.waitForURL((url) => url.pathname === '/');

  // The three cards and the shell.
  // 261213-canvas-fidelity U1 (BR2.7): the h1 in the top bar carries the mode badge inside it, after "Painel".
  await expect(page.getByTestId('dashboard-title')).toHaveText(/^Painel/);
  await expect(page.getByTestId('app-nav-dashboard-link')).toHaveAttribute('aria-current', 'page');
  // 261216-web-canvas-fidelity U2 (board Main; adjusted): the card of the bots is "Seus bots", of the two modes, and
  // the two cards by mode became the two balance cards ("Simulado · PAPER" and "Real · carteira do bot").
  await expect(page.getByTestId('dashboard-bots-card')).toContainText('Seus bots');
  await expect(page.getByTestId('dashboard-balance-paper')).toContainText('Simulado · PAPER');
  // Manual validation of the founder (2026-12-20; adjusted): with every source up to date the band of the notices is
  // empty (no "Dados: OK" and no notice of the simulated source), so it is attached but shows nothing.
  await expect(page.getByTestId('dashboard-data-notices')).toBeAttached();
  await expect(page.getByTestId('dashboard-simulated-notice')).toHaveCount(0);
  await expect(page.getByTestId('dashboard-sources-ok')).toHaveCount(0);
  await expect(page.getByTestId('dashboard-balance-paper-value')).toBeVisible();
  await expect(page.getByTestId('app-wallet-badge')).toContainText(
    `${wallet.address.slice(0, 4)}…${wallet.address.slice(-4)}`,
  );

  // The live channel is open: its first events arrive and no outdated notice is shown.
  await expect(page.getByTestId('dashboard-updated-at')).toContainText('Atualizado às', {
    timeout: CHANNEL_BUDGET_MS,
  });
  await expect(page.getByTestId('dashboard-stale-notice')).toHaveCount(0);

  // A new PAPER bot through the wizard of U5, started from it.
  await page.getByTestId('app-nav-bots-link').click();
  await page.getByTestId('bots-create').click();
  await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
  await page.getByTestId('bot-create-name').fill('Bot do smoke U9');
  await page.getByTestId('bot-create-submit').click();
  await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
  // 261201-bot-delete-discovery U1 (BR1.1): a new bot starts in the discovery; this smoke keeps its own filter.
  await page.getByTestId('wizard-kind-CUSTOM_RULES').check();
  await page.getByTestId('wizard-add-rule').click();
  await page.getByTestId('wizard-rule-0-value').fill('10000');
  await page.getByTestId('wizard-next-1').click();
  await page.getByTestId('wizard-next-2').click();
  await page.getByTestId('wizard-next-3').click();
  await page.getByTestId('wizard-start').click();
  await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname));
  await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
  const botPath = new URL(page.url()).pathname;
  const botId = botPath.split('/').pop() as string;

  // Back to the dashboard: the bot is in use in the table "Seus bots" (261216-web-canvas-fidelity U2, adjusted: the
  // state is a dot and its text, and "Pausar" and the counts left the dashboard; the pause stays in the bot screen).
  await page.getByTestId('app-nav-dashboard-link').click();
  await page.waitForURL((url) => url.pathname === '/');
  const row = page.getByTestId(`dashboard-bot-row-${botId}`);
  const state = page.getByTestId(`dashboard-bot-state-${botId}`);
  await expect(state).toHaveText('Ativo');
  await expect(row).toContainText('PAPER');
  await expect(page.getByTestId(`dashboard-bot-pause-button-${botId}`)).toHaveCount(0);

  // A second tab (same session through the refresh cookie) pauses the bot on its own screen.
  const second = await context.newPage();
  await second.goto(botPath);
  await expect(second.getByTestId('bot-state')).toHaveText('Ativo');
  await second.getByTestId('bot-pause').click();
  await expect(second.getByTestId('bot-state')).toHaveText('Pausado');
  const paused = Date.now();

  // The first tab shows it within 60 s, without any reload.
  await expect(state).toHaveText('Pausado', { timeout: LIVE_BUDGET_MS });
  expect(Date.now() - paused).toBeLessThanOrEqual(LIVE_BUDGET_MS);
  await expect(row).toBeVisible();

  // Leave the smoke account without a bot in use for the next runs.
  await second.getByTestId('bot-stop').click();
  await second.getByTestId('bot-stop-confirm').click();
  await expect(second.getByTestId('bot-state')).toHaveText(/Encerrado|Encerramento pendente/);
  await second.close();
});
