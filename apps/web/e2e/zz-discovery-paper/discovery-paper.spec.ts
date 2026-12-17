import { expect, test, type Page } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { connectAndReachScanner } from '../u4-discovery/sign-in';

/**
 * The slots of the worker run at minute 1 of every 5 (slot-cron '0 1/5 * * * *'); a bot started just after one waits
 * for the next. Six and a half minutes cover the worst case and the refresh of the resolved model (60 s).
 */
const FIRST_CYCLE_WITHIN_MS = 390_000;

/** How far the page scrolls sideways; 0 or less means it does not (BR5.4, project.md "Code Style"). */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/**
 * Walking skeleton of 261201-bot-delete-discovery (team.md "Fatia do intent `261201-bot-delete-discovery`", U1
 * u1-discovery-paper; US1.1, US1.2, US1.3): browser (the wizard with "Descoberta automática", without a mint nor a
 * rule) → API → PAPER bot → cycle of the worker with the simulated market adapter applying the default filter →
 * decision and PAPER order → PAPER ledger → the bot screen with the filters in use and the tokens of the last cycle,
 * never a token with an unknown field and at most 10 per cycle. Simulated sources only, no real wallet, no
 * transaction; REAL stays off.
 *
 * The folder is named zz-* on purpose (project.md "Testing Posture"): Playwright (workers: 1) runs the spec files in
 * the alphabetical order of their paths, and this spec may make a PAPER operation in the smoke account, which the
 * earlier specs expect without operations. The project owner adds it to scripts/verify.sh after zz-paper-real-unico.
 * It stops its bot at the end.
 */
test.describe
  .serial('a PAPER bot in the automatic discovery, from the wizard to its last cycle', () => {
  test.setTimeout(FIRST_CYCLE_WITHIN_MS + 120_000);

  let page: Page;

  test.beforeAll(async ({ browser }) => {
    page = await browser.newPage();
    await installTestWallet(page, loadSmokeWallet());
    await page.goto('/entrar?origem=/scanner');
    await connectAndReachScanner(page);
  });

  test.afterAll(async () => {
    await page.close();
  });

  test('creates the bot in the discovery, starts it and shows its last cycle without unknown', async () => {
    await page.getByTestId('app-nav-bots-link').click();
    await page.waitForURL((url) => url.pathname === '/bots');
    await page.getByTestId('bots-create').click();
    await page.waitForURL((url) => url.pathname === '/bots/new');
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill('Descoberta e2e U1');
    await page.getByTestId('bot-create-submit').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));

    // US1.1 (BR1.1, BR1.5, BR5.1): "Descoberta automática" comes checked with the five rules of the filter in force.
    // 261213-canvas-fidelity U3 (BR2.2, BR2.7): the pages of the canvas; the same clicks in the same order.
    await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 2 de 5: Seleção de tokens');
    await expect(page.getByTestId('wizard-kind-DISCOVERY')).toBeChecked();
    await expect(page.getByTestId('wizard-filter-version')).toContainText('Filtro padrão (versão');
    await expect(page.getByTestId('wizard-filter-rules').getByRole('listitem')).toHaveCount(5);
    await expect(page.getByTestId('wizard-mint')).toHaveCount(0);
    await expect(page.getByTestId('wizard-next-1')).toBeEnabled();
    await page.getByTestId('wizard-next-1').click();
    await expect(page.getByTestId('wizard-step')).toHaveText('Etapa 3 de 5: Saldo virtual');
    await page.getByTestId('wizard-next-2').click();
    await page.getByTestId('wizard-next-3').click();
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname));
    await expect(page.getByTestId('bot-state')).toHaveText('Ativo');

    // US1.2 (BR1.5): the bot screen shows the filter in use; before the first cycle, "Ainda procurando tokens.".
    // 261216-web-canvas-fidelity U3 (BR3.12; Q4; WebBot): "Filtro padrão, versão N" over the chips of the rules.
    await expect(page.getByTestId('bot-filter-default-version')).toContainText(
      'Filtro padrão, versão',
    );
    await expect(page.getByTestId('bot-filter-default-rules').getByRole('listitem')).toHaveCount(5);
    await expect(page.getByTestId('bot-edit-selection')).toBeDisabled();
    await expect(page.getByTestId('bot-edit-selection-blocked')).toHaveText(
      'Pause o bot para editar a seleção.',
    );

    // US1.3: the first cycle of the worker writes the record; the screen reads it again until it appears.
    await expect(async () => {
      await page.reload();
      await expect(page.getByTestId('bot-last-cycle-at')).toBeVisible({ timeout: 10_000 });
    }).toPass({ timeout: FIRST_CYCLE_WITHIN_MS, intervals: [15_000] });

    const rows = page.getByTestId('bot-last-cycle-row');
    const count = await rows.count();
    expect(count, 'at most 10 tokens per cycle (BR2.2)').toBeLessThanOrEqual(10);
    if (count === 0) {
      await expect(page.getByTestId('bot-last-cycle-empty')).toHaveText(
        'Nenhum token passou no filtro no último ciclo.',
      );
    } else {
      // BR2.3: a token chosen by the discovery never has an unknown field.
      // 261213-canvas-fidelity U1 (BR3.3): the negation follows the screen text of a missing value, "desconhecido".
      await expect(page.getByTestId('bot-last-cycle-table')).not.toContainText('desconhecido');
      await expect(page.getByTestId('bot-last-cycle-table')).not.toContainText('unknown');
      // 261216-web-canvas-fidelity U3 (BR3.12; Q4; WebBot): the three columns of the board.
      await expect(page.getByTestId('bot-last-cycle-table').getByRole('columnheader')).toHaveText([
        'Token',
        'Liquidez',
        'Holders',
      ]);
    }
  });

  test('at 360 px the bot screen does not scroll sideways', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    await page.reload();
    await expect(page.getByTestId('bot-last-cycle')).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), 'the bot screen scrolls sideways at 360 px').toBeLessThanOrEqual(
      0,
    );
  });

  test('stops its bot at the end', async () => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await page.getByTestId('bot-stop').click();
    await expect(page.getByTestId('bot-stop-dialog')).toBeVisible();
    await page.getByTestId('bot-stop-confirm').click();
    await expect(page.getByTestId('bot-state')).toHaveText(/Encerrado|Encerramento pendente/);
  });
});
