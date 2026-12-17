import { expect, test } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { connectAndReachScanner } from '../u4-discovery/sign-in';

/** NFR3.2 (Q1 of the Infrastructure Design, option A): the bot screen S5 is visible in under 2 s. */
const SCREEN_BUDGET_MS = 2_000;

/**
 * U5 smoke (US4.1, US4.3, US4.8, US4.12): sign in with the smoke account of U1, create a PAPER bot through the 4 steps
 * of the wizard with a scanner rule, start it and then pause, resume and stop it, checking the state and the reason in
 * text and the label "MODO PAPER (simulado)" on every screen. Simulated sources only, no real wallet, no transaction;
 * REAL stays off.
 */
test('U5: wizard, start, pause, resume and stop of a PAPER bot', async ({ page }) => {
  const wallet = loadSmokeWallet();
  await installTestWallet(page, wallet);

  await page.goto('/entrar?origem=/scanner');
  await connectAndReachScanner(page);
  await page.getByTestId('app-nav-bots-link').click();
  await page.waitForURL((url) => url.pathname === '/bots');
  // 261121-paper-real-unico U1 (BR4.2): one list for both modes, each bot with its mode in text.
  // 261216-web-canvas-fidelity U3 (BR3.10; Q1; WebBots): the h1 of the canvas, "Bots", without the badge of a mode.
  await expect(page.getByTestId('bots-title')).toHaveText('Bots');
  await expect(page.getByTestId('bots-counter')).toContainText('de 3 bots ativos');

  // Step 0: template and name.
  await page.getByTestId('bots-create').click();
  await page.waitForURL((url) => url.pathname === '/bots/new');
  await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
  await page.getByTestId('bot-create-name').fill('Bot do smoke U5');
  await page.getByTestId('bot-create-submit').click();
  await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
  // 261121-paper-real-unico U1 (BR1.6): the wizard shows the mode of its bot, fixed since the creation.
  await expect(page.getByTestId('wizard-title')).toContainText('SIMULADO');
  await expect(page.getByTestId('wizard-mode')).toContainText(
    'não pode ser trocado depois da criação',
  );

  // Step 1: the default parameters and one scanner rule (liquidity >= 10.000 USDC). 261201-bot-delete-discovery U1
  // (BR1.1): a new bot starts in "Descoberta automática"; this smoke keeps its own filter.
  // 261213-canvas-fidelity U3 (BR2.2, BR2.7 to BR2.10): the pages of the canvas: Seleção de tokens, Saldo virtual,
  // Limites (saves server steps 2 and 3) and Revisão with the start.
  await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 2 de 5: Seleção de tokens');
  await expect(page.getByTestId('wizard-kind-DISCOVERY')).toBeChecked();
  await page.getByTestId('wizard-kind-CUSTOM_RULES').check();
  await expect(page.getByTestId('wizard-next-1')).toBeDisabled();
  await page.getByTestId('wizard-add-rule').click();
  await page.getByTestId('wizard-rule-0-value').fill('10000');
  await page.getByTestId('wizard-next-1').click();

  // Step 2: the default balance, then the proportional limits on their own page.
  await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 3 de 5: Saldo virtual');
  await page.getByTestId('wizard-next-2').click();
  await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 4 de 5: Limites');
  await expect(page.getByTestId('wizard-limits-maxOrderSize')).toHaveValue('100.000000');
  await page.getByTestId('wizard-next-3').click();

  // Step 3: review with the hypotheses of the simulation, holding the start.
  await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 5 de 5: Revisão');
  await expect(page.getByTestId('wizard-hypotheses')).toContainText(
    'não garantem resultados reais',
  );

  // Step 4: start from the review; the bot screen opens with the confirmed state, in under 2 s.
  await expect(page.getByTestId('wizard-start')).toBeVisible();
  const started = Date.now();
  await page.getByTestId('wizard-start').click();
  await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname));
  await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
  expect(Date.now() - started).toBeLessThan(SCREEN_BUDGET_MS);
  // 261121-paper-real-unico U3 (BR9.3): the badge of the mode replaces "MODO PAPER (simulado)" next to the name.
  // 261216-web-canvas-fidelity U3 (BR3.12; Q4; WebBot): the line "Modo: Simulado" left the detail; the badge says it.
  await expect(page.getByTestId('bot-title')).toContainText('SIMULADO');
  await expect(page.getByTestId('bot-mode-badge')).toBeVisible();

  await page.getByTestId('bot-pause').click();
  await expect(page.getByTestId('bot-state')).toHaveText('Pausado');
  await expect(page.getByTestId('bot-reasons')).toContainText('pausado por você');

  await page.getByTestId('bot-resume').click();
  await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
  await expect(page.getByTestId('bot-reasons')).toHaveCount(0);

  await page.getByTestId('bot-stop').click();
  await expect(page.getByTestId('bot-stop-dialog')).toBeVisible();
  await page.getByTestId('bot-stop-confirm').click();
  await expect(page.getByTestId('bot-state')).toHaveText(/Encerrado|Encerramento pendente/);
  // 261201-bot-delete-discovery U1 (BR4.3): a stopped bot has no command left; only the selection stays editable.
  // U2: "Excluir" stays available on a stopped bot, so the controls hold the selection and the deletion.
  await expect(page.getByTestId('bot-controls').getByRole('button')).toHaveCount(2);
  await expect(page.getByTestId('bot-edit-selection')).toBeVisible();
  await expect(page.getByTestId('bot-delete')).toBeVisible();

  // A fresh visit of S5 is also visible in under 2 s.
  const reopened = Date.now();
  await page.reload();
  await expect(page.getByTestId('bot-state')).toBeVisible();
  expect(Date.now() - reopened).toBeLessThan(SCREEN_BUDGET_MS);
});
