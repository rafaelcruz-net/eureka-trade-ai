import { randomUUID } from 'node:crypto';
import { expect, test, type Page, type Response } from '@playwright/test';
import { signInWithinLoginLimit } from '../support/login-limit';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261206-frontend-redesign U2 (nfr-design/security-design.md section 1; BR2.15, BR2.17; NFR3.7, NFR6.2; AC5.1.3,
 * AC5.1.6): the eleven routes of the PAPER screens with the new look, under the strict CSP. For each route the spec
 * waits for a data-testid of the screen READY (never the loading skeleton), then checks that the page does not scroll
 * sideways at 360 px; every CSP violation the browser reports fails the test that saw it; the HTML of the routes that
 * render on the server carries no `style=` attribute (the routes with a session deliver only the shell: their markup
 * is covered by the CSP event and by ESLint).
 *
 * It creates one draft (as `newDraft` of zz-bot-deletion) to open the wizard and the bot screen, and deletes it through
 * the dialog of the bot screen, checking that the scroll lock carries the nonce; the draft never operated, so it is
 * really deleted. An afterAll repeats the deletion through the API if the draft is still there. The invitation with an
 * invalid code is loaded ONCE (the lookup is limited to 10 per minute per IP); the new acceptance is never sent. The
 * folder is named zz-* (project.md "Testing Posture"): the owner adds it at the END of scripts/verify.sh, after
 * e2e/zz-real-close-delete.
 */

const NARROW = { width: 360, height: 800 };
const RUN = Date.now().toString(36);
const INVALID_INVITE = 'u2-convite-invalido-0000';

/** How far the page scrolls sideways; 0 or less means it does not. */
async function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** The nonce the server put in the CSP of a document response. */
function nonceOf(response: Response | null): string {
  const csp = response?.headers()['content-security-policy'] ?? '';
  const nonce = /style-src [^;]*'nonce-([^']+)'/.exec(csp)?.[1];
  expect(nonce, 'the document carries a style-src nonce').toBeTruthy();
  return nonce as string;
}

/** Every CSP violation of the page: the DOM event and the console errors of the browser (as e2e/csp-radix). */
async function watchViolations(page: Page): Promise<string[]> {
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      violations.push(`console: ${message.text()}`);
    }
  });
  await page.exposeFunction('__reportU2CspViolation', (text: string) => violations.push(text));
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (event) => {
      (window as unknown as { __reportU2CspViolation: (t: string) => void }).__reportU2CspViolation(
        `event: ${event.violatedDirective} ${event.blockedURI} ${event.sourceFile}:${event.lineNumber}`,
      );
    });
  });
  return violations;
}

/** The access token and the origin of the API, read from the answers of the session the page itself receives. */
type ApiSession = { token: string; origin: string };

function watchSession(page: Page): () => ApiSession | null {
  let session: ApiSession | null = null;
  page.on('response', (response) => {
    const url = new URL(response.url());
    if (!/\/api\/v1\/auth\/(refresh|verify)$/.test(url.pathname) || !response.ok()) {
      return;
    }
    response
      .json()
      .then((body: { accessToken?: string }) => {
        if (body.accessToken) {
          session = { token: body.accessToken, origin: url.origin };
        }
      })
      .catch(() => {
        // An answer without a JSON body carries no token; the last good one stays.
      });
  });
  return () => session;
}

test.describe.serial('the PAPER screens of U2 at 360 px, under the strict CSP', () => {
  let page: Page;
  let violations: string[];
  let session: () => ApiSession | null;
  let draftId = '';
  let draftDeleted = false;

  test.beforeAll(async ({ browser }) => {
    // Up to three windows of the login limit, as the other specs that sign in once.
    test.setTimeout(300_000);
    page = await browser.newPage({ viewport: NARROW, locale: 'pt-BR' });
    violations = await watchViolations(page);
    session = watchSession(page);
    await installTestWallet(page, loadSmokeWallet());
    await signInWithinLoginLimit(page);
  });

  test.afterAll(async () => {
    // A guarantee: the draft of this run never stays in the smoke account (tolerant of a draft already deleted).
    const api = session();
    if (draftId && !draftDeleted && api) {
      const response = await page.request.delete(`${api.origin}/api/v1/bots/${draftId}`, {
        headers: { Authorization: `Bearer ${api.token}`, 'Idempotency-Key': randomUUID() },
      });
      expect([200, 204, 404], `cleanup of the draft ${draftId}`).toContain(response.status());
    }
    await page.close();
  });

  test.afterEach(() => {
    // Emptied after each check, so one violation fails only the test that saw it, not every later one.
    const seen = violations.splice(0);
    expect(seen, 'CSP violations seen by the browser').toEqual([]);
  });

  /** Opens a route, waits for its screen ready and checks the width at 360 px. */
  async function measure(path: string, ready: string): Promise<Response | null> {
    const response = await page.goto(path);
    await expect(page.getByTestId(ready).first()).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
    return response;
  }

  test('W4 /bots, W8 /pnl and W9 /conta do not scroll sideways at 360 px', async () => {
    await measure('/bots', 'bots-counter');
    // 261216-web-canvas-fidelity U3 (BR3.14; WebPnl): the PAPER cards of the canvas are the ready sign of /pnl.
    await measure('/pnl', 'pnl-block-PAPER-cards');
    await measure('/conta', 'account-details');
  });

  test('W5 /bots/new does not scroll sideways at 360 px before the draft is sent', async () => {
    await measure('/bots/new', 'bot-create-step');
    await expect(page.getByTestId('bot-create-MOMENTUM_VOLUME')).toBeVisible({ timeout: 30_000 });
    expect(await sideScroll(page), '/bots/new with the templates').toBeLessThanOrEqual(0);
  });

  test('W6 /bots/new/[botId] (the wizard of a new draft) does not scroll sideways at 360 px', async () => {
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill(`Largura U2 ${RUN}`);
    await page.getByTestId('bot-create-submit').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname), {
      timeout: 30_000,
    });
    draftId = new URL(page.url()).pathname.split('/').pop() ?? '';
    expect(draftId).toMatch(/^[0-9a-f-]{36}$/);

    await measure(`/bots/new/${draftId}`, 'wizard-step');
  });

  // 261213-canvas-fidelity U3 (BR4.4, BR4.8; Q7): the bar of shortcuts left the bot screen; the same measure at 360 px
  // now checks the section "Estado do bot" and the summary cards that took its place.
  test('W7 /bots/[botId] does not scroll sideways at 360 px and shows the state section and the summary cards', async () => {
    await measure(`/bots/${draftId}`, 'bot-state');
    await expect(page.getByTestId('bot-shortcuts')).toHaveCount(0);
    await expect(page.getByTestId('bot-header')).toBeVisible();
    await expect(page.getByTestId('bot-summary-cards')).toBeVisible();
  });

  test('the deletion dialog of the draft locks the scroll with a <style> that carries the nonce, and deletes it', async () => {
    const nonce = nonceOf(await page.goto(`/bots/${draftId}`));
    await expect(page.getByTestId('bot-state')).toBeVisible({ timeout: 30_000 });

    await page.getByTestId('bot-delete').click();
    await expect(page.getByTestId('bot-delete-dialog')).toBeVisible();
    const nonces = await page.evaluate(() =>
      Array.from(document.querySelectorAll('style')).map((style) => style.nonce ?? ''),
    );
    expect(nonces.length, 'the scroll lock injected a <style>').toBeGreaterThan(0);
    for (const value of nonces) {
      expect(value, 'every <style> carries the nonce of the request').toBe(nonce);
    }
    expect(await sideScroll(page), 'the dialog at 360 px').toBeLessThanOrEqual(0);

    await page.getByTestId('bot-delete-confirm').click();
    await page.waitForURL((url) => url.pathname === '/bots', { timeout: 30_000 });
    draftDeleted = true;
    await expect(page.getByTestId(`bots-row-${draftId}`)).toHaveCount(0, { timeout: 30_000 });
  });

  test('W12 /novo-aceite shows the summary and the two boxes at 360 px, and nothing is sent', async () => {
    await measure('/novo-aceite', 'reacceptance-version');
    await expect(page.getByTestId('reacceptance-page')).toBeVisible();
    await expect(page.getByTestId('reacceptance-accept-terms')).not.toBeChecked();
    await expect(page.getByTestId('reacceptance-accept-risk')).not.toBeChecked();
  });

  test('W10 /convite and W11 /convite/[codigo] (loaded once) at 360 px, without style= in their HTML', async () => {
    for (const [path, ready] of [
      ['/convite', 'invite-code-form'],
      [`/convite/${INVALID_INVITE}`, 'invite-not-found'],
    ] as const) {
      const response = await measure(path, ready);
      expect(response?.status(), path).toBe(200);
      const html = (await response?.text()) ?? '';
      expect(html, `${path} delivers a style attribute`).not.toMatch(/<[^>]+\sstyle=/i);
    }
  });

  test('W13 /termos and W14 /privacidade at 360 px, without style= in their HTML', async () => {
    for (const path of ['/termos', '/privacidade']) {
      const response = await page.goto(path);
      expect(response?.status(), path).toBe(200);
      // The pages stream behind loading.tsx: the visible main is the one with a name (as e2e/legal-documents).
      const content = page.getByRole('main', { name: /\S/ });
      await expect(content.getByTestId('legal-version')).toBeVisible({ timeout: 30_000 });
      expect(await sideScroll(page), `${path} scrolls sideways at 360 px`).toBeLessThanOrEqual(0);
      const html = (await response?.text()) ?? '';
      expect(html, `${path} delivers a style attribute`).not.toMatch(/<[^>]+\sstyle=/i);
    }
  });

  test('the shell of the routes with a session, delivered by the server, has no style attribute', async () => {
    for (const path of ['/bots', '/bots/new', '/pnl', '/conta', '/novo-aceite']) {
      const response = await page.request.get(path);
      expect(response.status(), path).toBe(200);
      expect(await response.text(), `${path} delivers a style attribute`).not.toMatch(
        /<[^>]+\sstyle=/i,
      );
    }
  });
});
