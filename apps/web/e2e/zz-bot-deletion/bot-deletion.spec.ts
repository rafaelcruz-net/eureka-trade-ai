import { expect, test, type Page } from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';
import { connectAndReachScanner } from '../u4-discovery/sign-in';

/** How far the page scrolls sideways; 0 or less means it does not (project.md "Code Style"). */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** A name of its own per run: the smoke account keeps its bots between runs. */
const RUN = Date.now().toString(36);

/**
 * 261201-bot-delete-discovery U2, Step 23 (US2.1, US2.2, US2.4, US3.2; M5, M7, M11): through the whole slice, the person
 * deletes a VALIDATED PAPER bot from its screen (since 261216-web-canvas-fidelity U3 the list has no deletion), sees the
 * notice "Desfazer" on the list, undoes it, deletes it again from the screen of the bot (which goes to the list with the
 * notice), really deletes a new draft from its screen ("Apagar o rascunho", no notice) and
 * opens the link of the deleted bot ("Bot não encontrado"); the list and the screen do not scroll sideways at 360 px.
 *
 * The spec deletes only bots it creates itself and never starts one, so it changes nothing that zz-discovery-paper
 * expects. The folder is named zz-* (project.md "Testing Posture"); the project owner adds it to scripts/verify.sh
 * after e2e/zz-discovery-paper.
 */
test.describe.serial('the deletion of a PAPER bot, with its undo', () => {
  test.setTimeout(180_000);

  let page: Page;
  let validatedId = '';

  test.beforeAll(async ({ browser }) => {
    page = await browser.newPage();
    await installTestWallet(page, loadSmokeWallet());
    await page.goto('/entrar?origem=/scanner');
    await connectAndReachScanner(page);
  });

  test.afterAll(async () => {
    await page.close();
  });

  async function newDraft(name: string): Promise<string> {
    await page.goto('/bots/new');
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(name);
    await page.getByTestId('bot-create-submit').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    return new URL(page.url()).pathname.split('/').pop() ?? '';
  }

  async function openList() {
    await page.goto('/bots');
    await expect(page.getByTestId('bots-list')).toBeVisible({ timeout: 30_000 });
  }

  // 261216-web-canvas-fidelity U3 (BR3.10, BR3.12; Q1; WebBots, WebBot): the deletion left the list and lives only on
  // the screen of the bot, which goes to the list with the notice "Desfazer"; the undo stays on the list.
  test('a VALIDATED bot is deleted from its screen, the list shows the notice and the undo brings it back', async () => {
    const name = `Excluir e2e ${RUN}`;
    validatedId = await newDraft(name);
    await page.getByTestId('wizard-next-1').click();
    await page.getByTestId('wizard-next-2').click();
    await page.getByTestId('wizard-next-3').click();
    await expect(page.getByTestId('wizard-start')).toBeVisible();

    await openList();
    await expect(page.getByRole('button', { name: `Excluir o bot ${name}` })).toHaveCount(0);
    await page.goto(`/bots/${validatedId}`);
    await page.getByTestId('bot-delete').click();
    await expect(page.getByRole('dialog', { name: 'Excluir o bot' })).toBeVisible();
    await page.getByTestId('bot-delete-confirm').click();
    await page.waitForURL((url) => url.pathname === '/bots');

    const toast = page.getByTestId('bots-undo-toast');
    await expect(toast).toContainText(`“${name}” foi excluído.`);
    await expect(page.getByTestId(`bots-row-${validatedId}`)).toHaveCount(0);

    await page.getByRole('button', { name: 'Desfazer' }).click();
    await expect(toast).toContainText(`“${name}” voltou para a sua lista.`);
    await expect(page.getByTestId(`bots-row-${validatedId}`)).toBeVisible();
  });

  test('the list with the notice does not scroll sideways at 360 px', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    await page.reload();
    await expect(page.getByTestId('bots-list')).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), 'the list scrolls sideways at 360 px').toBeLessThanOrEqual(0);
    await page.setViewportSize({ width: 1280, height: 900 });
  });

  test('deleted again from the screen of the bot, it goes to the list with the notice', async () => {
    await openList();
    await page.goto(`/bots/${validatedId}`);
    await page.getByTestId('bot-delete').click();
    await page.getByTestId('bot-delete-confirm').click();

    await page.waitForURL((url) => url.pathname === '/bots');
    await expect(page.getByTestId('bots-undo-toast')).toBeVisible();
    await expect(page.getByTestId(`bots-row-${validatedId}`)).toHaveCount(0);
  });

  test('a new draft is really deleted, without the notice "Desfazer"', async () => {
    const name = `Rascunho e2e ${RUN}`;
    const draftId = await newDraft(name);

    // 261216-web-canvas-fidelity U3 (BR3.12; Q1): from the screen of the draft, as every deletion now.
    await page.goto(`/bots/${draftId}`);
    await page.getByTestId('bot-delete').click();
    await expect(page.getByRole('dialog', { name: 'Apagar o rascunho' })).toBeVisible();
    await page.getByRole('button', { name: 'Apagar rascunho' }).click();
    await page.waitForURL((url) => url.pathname === '/bots');

    await expect(page.getByTestId('bots-list')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId(`bots-row-${draftId}`)).toHaveCount(0);
    await expect(page.getByTestId('bots-undo-toast')).toHaveCount(0);
  });

  test('the link of the deleted bot shows "Bot não encontrado", also at 360 px', async () => {
    await page.goto(`/bots/${validatedId}`);

    const notFound = page.getByTestId('bot-not-found');
    await expect(notFound).toContainText('Bot não encontrado.', { timeout: 30_000 });
    await expect(notFound).toContainText('Ele pode ter sido excluído.');
    await expect(page.getByRole('link', { name: 'Ver meus bots' })).toHaveAttribute(
      'href',
      '/bots',
    );
    await expect(page.getByTestId('bot-state')).toHaveCount(0);
    await page.setViewportSize({ width: 360, height: 800 });
    expect(await sideScroll(page), 'the screen scrolls sideways at 360 px').toBeLessThanOrEqual(0);
  });
});
