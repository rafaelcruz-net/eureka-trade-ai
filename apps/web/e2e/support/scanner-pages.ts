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

const ROW_PREFIX = 'scanner-row-select-';
const LIST_PATH = '/api/v1/scanner/tokens';

/**
 * Remembers which tokens the answers of the scanner list say have UNKNOWN holders, and opens the detail of such a
 * token of the page on screen. The list, the trend and the price series of the detail share 60 requests a minute per
 * person (`SCANNER_RATE_LIMIT_PER_MINUTE`), so a spec never opens the rows one by one: the place of the token follows
 * the simulated volume, and on the last page the choices alone went over the limit (CI runs 50865252682 and
 * 51173120419: a 429, and the list showed "Não foi possível carregar a lista"). Call it before the search.
 */
export function holdersUnknownOnList(page: Page): { open: () => Promise<string | null> } {
  const unknownHolders = new Map<string, boolean>();
  page.on('response', async (response) => {
    if (
      response.request().method() !== 'GET' ||
      new URL(response.url()).pathname !== LIST_PATH ||
      !response.ok()
    ) {
      return;
    }
    // The body is gone when the page has already left this load; its rows are not on screen any more.
    const body = (await response.json().catch(() => null)) as {
      items: { mint: string; holders: { status: string } }[];
    } | null;
    body?.items.forEach((item) => unknownHolders.set(item.mint, item.holders.status === 'UNKNOWN'));
  });
  const mintsOnScreen = async (): Promise<string[]> =>
    (
      await page
        .locator(`[data-testid^="${ROW_PREFIX}"]`)
        .evaluateAll((rows) => rows.map((row) => row.getAttribute('data-testid') ?? ''))
    ).map((id) => id.slice(ROW_PREFIX.length));
  return {
    /** Opens the detail of the first row with UNKNOWN holders and returns its mint, or null when the page has none. */
    async open() {
      await expect
        .poll(
          async () => {
            // No row at all is a list that is still loading, never an answer.
            const mints = await mintsOnScreen();
            return mints.length > 0 && mints.every((mint) => unknownHolders.has(mint));
          },
          { message: 'the answer of the list for every row on screen' },
        )
        .toBe(true);
      const mint = (await mintsOnScreen()).find((candidate) => unknownHolders.get(candidate));
      if (!mint) {
        return null;
      }
      await page.getByTestId(`${ROW_PREFIX}${mint}`).click();
      return mint;
    },
  };
}
