import { expect, type Page } from '@playwright/test';

/**
 * 261216-web-canvas-fidelity, manual validation of the founder (2026-12-20): the scanner shows 10 tokens a page. A spec
 * that looks for a token with a given trait runs `visit` on the page on screen and, while it returns false and there
 * is a next page, goes to it; it returns whether some page had the token. At most `maxPages` pages.
 */
export async function onScannerPages(
  page: Page,
  visit: () => Promise<boolean>,
  maxPages = 10,
): Promise<boolean> {
  for (let index = 0; index < maxPages; index++) {
    if (await visit()) {
      return true;
    }
    const next = page.getByTestId('scanner-next-page');
    if ((await next.count()) === 0) {
      return false;
    }
    const before = await page.getByTestId('scanner-showing').textContent();
    await next.click();
    await expect(page.getByTestId('scanner-showing')).not.toHaveText(before ?? '');
    await expect(page.getByTestId('scanner-table')).toBeVisible();
  }
  return false;
}
