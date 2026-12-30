import { randomUUID } from 'node:crypto';
import AxeBuilder from '@axe-core/playwright';
import {
  expect,
  test,
  type Browser,
  type BrowserContext,
  type Page,
  type Request,
} from '@playwright/test';
import { installTestWallet, loadSmokeWallet } from '../support/test-wallet';

/**
 * 261221-site-comercial U1, the slice of the commercial site (BR4.1 to BR4.11, BR5.4; NFR1.6, NFR2.1 to NFR2.3;
 * US1.2 to US1.7, US2.1 to US2.3): the page served by the container `site`, with the theme before the first paint, the
 * form in every state, the four widths, the keyboard, and axe (WCAG 2.1 AA) in five states and two themes.
 *
 * Only TWO cases send to the real api, two requests each: the public route accepts 5 per minute from one origin, and
 * the limit is the shipped one here, so there is room for one more send and no other. The others answer in the browser.
 *
 * 261221-site-comercial U3 (S14; US4.1 to US4.3): the last case follows two requests to the administrator app, where
 * one becomes an invitation and the other is deleted. Its link is never opened, so no account is created and the
 * account of the smoke does not change: the folder has no `zz-` prefix. The invitation stays pending. The request of
 * the case "a real request" stays in the list, for the capture A18 of e2e-captures. It needs SMOKE_ADMIN_WALLET_FILE
 * and ADMIN_BASE_URL.
 *
 * 261221-site-comercial U4 (T1 to T11, F1 to F5; US1.1, US1.3 to US1.6): five cases of the whole page, and none of them
 * sends a request: the links, the questions, the preview, the arrangement by width and the final call. Only the three
 * legal links open the app, in a browser context of their own, because the check of the site allows no other origin.
 *
 * 261221-site-comercial U6 (US5.1, US5.2; BR3.1 to BR3.3; security-design.md SD-11): every opening also calls the count
 * of visits, 60 per minute from one origin. Three cases: one opening adds exactly 1 in the summary of the
 * administrator, so it comes after few openings; a count that is blocked, refused or stuck changes nothing; and nothing
 * stays in the browser. Only the first one is about the real answer.
 *
 * The folder is in the line of scripts/verify.sh, which exports the three variables.
 *
 * On the site, every case ends with the same check: no CSP violation, no cookie, no request to another origin, and no
 * e-mail in the address of the page nor in the storage of the browser.
 */
const SITE = process.env.SITE_BASE_URL ?? 'http://localhost:3002';
const INVITE_PATH = '/api/v1/waitlist/requests';
const VISITS_PATH = '/api/v1/site/visits';
const EMAIL = 'visitante@example.com';
/** A common browser: a declared robot, like a "headless" one, is answered and not counted. */
const COMMON_BROWSER =
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36';

const RECEIVED = 'Pedido recebido. Os convites saem aos poucos, sem data marcada.';
const INVALID = 'Digite um e-mail válido, como voce@exemplo.com.';
const FAILED = 'Não foi possível enviar agora. Tente de novo mais tarde.';
const NOT_LOADED = 'Não foi possível carregar o formulário. Recarregue a página.';
const NO_SCRIPT = 'Para pedir o convite, ative o JavaScript no navegador.';

/** The four sections with an address: the end of the data-testid of each link, the address and the title. */
const SECTIONS = [
  ['features', 'funcionalidades', 'Tudo o que você precisa para analisar, testar e operar.'],
  ['how', 'como-funciona', 'Do convite ao primeiro bot em quatro passos.'],
  ['security', 'seguranca', 'O seu dinheiro só tem um caminho de volta: a sua carteira.'],
  ['questions', 'perguntas', 'Perguntas frequentes'],
] as const;

type Seen = { violations: string[]; darkSeen: boolean; darkBeforeBody: boolean };

/** Watches the page from before its first script; `check` is the end of every case. */
async function watch(page: Page, context: BrowserContext) {
  const consoleViolations: string[] = [];
  const requests: string[] = [];
  page.on('console', (message) => {
    if (/Content Security Policy/i.test(message.text())) {
      consoleViolations.push(message.text());
    }
  });
  page.on('request', (request) => requests.push(request.url()));
  await page.addInitScript(() => {
    const seen: Seen = { violations: [], darkSeen: false, darkBeforeBody: false };
    (window as unknown as { __seen: Seen }).__seen = seen;
    document.addEventListener('securitypolicyviolation', (event) => {
      seen.violations.push(`${event.violatedDirective} ${event.blockedURI}`);
    });
    new MutationObserver(() => {
      if (!seen.darkSeen && document.documentElement?.classList.contains('dark')) {
        seen.darkSeen = true;
        seen.darkBeforeBody = document.body === null;
      }
    }).observe(document, { subtree: true, attributes: true, attributeFilter: ['class'] });
  });

  return {
    async check() {
      const inPage = await page.evaluate(() => ({
        violations: (window as unknown as { __seen?: Seen }).__seen?.violations ?? [],
        apiOrigin: document.querySelector<HTMLElement>('[data-api-origin]')?.dataset.apiOrigin,
        storage: JSON.stringify([{ ...localStorage }, { ...sessionStorage }]),
        stored: Object.keys(localStorage),
      }));
      expect(inPage.violations, 'CSP violations seen by the page').toEqual([]);
      expect(consoleViolations, 'CSP errors in the console').toEqual([]);
      expect(await context.cookies(), 'cookies').toEqual([]);
      const allowed = [new URL(SITE).origin, inPage.apiOrigin];
      expect(
        requests.filter((url) => !allowed.includes(new URL(url).origin)),
        'requests to another origin',
      ).toEqual([]);
      expect(`${page.url()} ${requests.join(' ')}`, 'an e-mail in an address').not.toMatch(/@|%40/);
      expect(inPage.storage, 'an e-mail in the storage').not.toContain('@');
      expect(
        inPage.stored.filter((key) => key !== 'memetrade.theme'),
        'the storage has only the theme',
      ).toEqual([]);
    },
  };
}

/** Answers the sends in the browser, without the api; returns what was sent. */
async function answer(page: Page, status: number | 'no network') {
  const sent: { email: string; key: string | undefined }[] = [];
  await page.route(`**${INVITE_PATH}`, async (route) => {
    const request = route.request();
    const headers = {
      'Access-Control-Allow-Origin': new URL(SITE).origin,
      'Access-Control-Allow-Headers': 'content-type, idempotency-key',
      'Access-Control-Allow-Methods': 'POST',
    };
    if (request.method() === 'OPTIONS') {
      await route.fulfill({ status: 204, headers });
      return;
    }
    sent.push({
      email: (request.postDataJSON() as { email: string }).email,
      key: request.headers()['idempotency-key'],
    });
    if (status === 'no network') {
      await route.abort('internetdisconnected');
      return;
    }
    await route.fulfill({ status, headers });
  });
  return sent;
}

/** The calls of the page to the count of visits, whatever became of them. */
function visitsOf(page: Page) {
  const calls: Request[] = [];
  page.on('request', (request) => {
    if (request.method() === 'POST' && request.url().endsWith(VISITS_PATH)) {
      calls.push(request);
    }
  });
  return calls;
}

/** Signs the administrator in, in a browser context of its own, and opens the waitlist. */
async function openWaitlistAsAdmin(browser: Browser) {
  const adminWalletFile = process.env.SMOKE_ADMIN_WALLET_FILE;
  const adminBaseUrl = process.env.ADMIN_BASE_URL;
  if (!adminWalletFile || !adminBaseUrl) {
    throw new Error(
      'The waitlist cases need SMOKE_ADMIN_WALLET_FILE and ADMIN_BASE_URL (set by scripts/verify.sh).',
    );
  }
  const adminContext = await browser.newContext({ baseURL: adminBaseUrl, locale: 'pt-BR' });
  const admin = await adminContext.newPage();
  await installTestWallet(admin, loadSmokeWallet(adminWalletFile));
  await admin.goto('/');
  await admin.getByTestId('admin-sign-in-connect-phantom').click();
  await admin.getByTestId('admin-nav-waitlist').click();
  await expect(admin).toHaveURL(/\/lista-de-espera$/);
  return { admin, adminContext };
}

const field = (page: Page) => page.getByLabel('Seu e-mail');
const submit = (page: Page) => page.getByTestId('invite-submit');
const status = (page: Page) => page.getByTestId('invite-form').getByRole('status');

async function open(page: Page) {
  await page.goto(`${SITE}/`);
  await expect(field(page)).toBeEnabled();
}

async function send(page: Page, email: string) {
  await field(page).fill(email);
  await submit(page).click();
}

/** WCAG 2.1 AA of the page as it is, in the light and in the dark theme; the theme goes back to the light one. */
async function expectAccessible(page: Page, state: string) {
  for (const theme of ['light', 'dark']) {
    await page.evaluate(
      (dark) => document.documentElement.classList.toggle('dark', dark),
      theme === 'dark',
    );
    const { violations } = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
      .analyze();
    expect(
      violations.map((item) => `${item.id}: ${item.nodes.map((node) => node.html).join(' | ')}`),
      `${state}, ${theme} theme`,
    ).toEqual([]);
  }
  await page.evaluate(() => document.documentElement.classList.remove('dark'));
}

test('the light theme on the first visit and the dark one, once chosen, on the first paint after a reload', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  const seen = () => page.evaluate(() => (window as unknown as { __seen: Seen }).__seen);
  await open(page);
  const toggle = page.getByRole('button', { name: 'Tema escuro' });
  await expect(toggle).toHaveAttribute('aria-pressed', 'false');
  expect((await seen()).darkSeen).toBe(false);

  await toggle.click();
  await expect(toggle).toHaveAttribute('aria-pressed', 'true');

  await page.reload({ waitUntil: 'load' });
  expect(await seen()).toMatchObject({ darkSeen: true, darkBeforeBody: true });
  await expect(toggle).toBeEnabled();
  await expect(toggle).toHaveAttribute('aria-pressed', 'true');
  expect(await page.evaluate(() => getComputedStyle(document.documentElement).colorScheme)).toBe(
    'dark',
  );
  await watched.check();
});

test('one opening of the page by a common browser adds exactly 1 visit in the summary of the administrator', async ({
  browser,
}) => {
  test.setTimeout(120_000);
  const { admin, adminContext } = await openWaitlistAsAdmin(browser);
  // The 28 days only grow here, even when the day turns during the case.
  const visits = async () => {
    const cell = admin.getByTestId('waitlist-summary-LAST_28_DAYS').getByRole('cell').first();
    await expect(cell).toHaveText(/^[\d.]+$/, { timeout: 30_000 });
    return Number((await cell.innerText()).replaceAll('.', ''));
  };
  const before = await visits();

  const context = await browser.newContext({ locale: 'pt-BR', userAgent: COMMON_BROWSER });
  const page = await context.newPage();
  const watched = await watch(page, context);
  const calls = visitsOf(page);
  const answered = page.waitForResponse(
    (response) => response.url().endsWith(VISITS_PATH) && response.request().method() === 'POST',
  );
  await open(page);
  expect((await answered).status()).toBe(204);
  expect(calls).toHaveLength(1);
  await watched.check();
  await context.close();

  await admin.reload();
  expect(await visits()).toBe(before + 1);
  await adminContext.close();
});

test('a count of visits that is blocked, refused or stuck changes neither the page nor the form', async ({
  browser,
}) => {
  test.setTimeout(120_000);
  for (const failure of ['blocked', 'refused', 'stuck'] as const) {
    const context = await browser.newContext({ locale: 'pt-BR' });
    const page = await context.newPage();
    const watched = await watch(page, context);
    const calls = visitsOf(page);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    if (failure === 'refused') {
      // An api without the route refuses the preflight. Playwright accepts every preflight of a page with a route, so
      // this one is answered by the protocol of the browser, before any route exists.
      const browserProtocol = await context.newCDPSession(page);
      browserProtocol.on('Fetch.requestPaused', ({ requestId }) => {
        void browserProtocol.send('Fetch.fulfillRequest', { requestId, responseCode: 403 });
      });
      await browserProtocol.send('Fetch.enable', {
        patterns: [{ urlPattern: `*${VISITS_PATH}` }],
      });
    } else {
      await page.route(`**${VISITS_PATH}`, async (route) => {
        if (failure === 'blocked') {
          await route.abort('blockedbyclient');
        }
        // Stuck: no answer at all; the page gives up after 10 seconds.
      });
    }
    const failed = page.waitForEvent('requestfailed', {
      predicate: (request) => request.url().endsWith(VISITS_PATH),
      timeout: 20_000,
    });

    await open(page);
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    if (failure !== 'stuck') {
      await failed;
    }
    const sent = await answer(page, 202);
    await send(page, EMAIL);
    await expect(page.getByRole('status'), `the form, ${failure}`).toHaveText(RECEIVED);
    expect(sent.map((item) => item.email)).toEqual([EMAIL]);

    // The end of the wait shows nothing either, and nobody calls again.
    await failed;
    await page.waitForTimeout(1_000);
    expect(calls, `the calls, ${failure}`).toHaveLength(1);
    await expect(page.getByRole('status')).toHaveText(RECEIVED);
    expect(errors, `errors of the page, ${failure}`).toEqual([]);
    await watched.check();
    await context.close();
  }
});

test('the count of visits sends nothing about the person and leaves nothing in the browser', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  const calls = visitsOf(page);
  await page.route(`**${VISITS_PATH}`, async (route) => {
    await route.fulfill({
      status: 204,
      headers: { 'Access-Control-Allow-Origin': new URL(SITE).origin },
    });
  });
  const answered = page.waitForResponse((response) => response.url().endsWith(VISITS_PATH));
  await open(page);
  await answered;
  expect(calls).toHaveLength(1);
  const [call] = calls;
  const headers = (await call?.allHeaders()) ?? {};
  expect(headers['idempotency-key']).toMatch(/^[0-9a-f-]{36}$/);
  expect(headers).not.toHaveProperty('cookie');
  expect(headers).not.toHaveProperty('referer');
  expect(call?.postData()).toBeNull();
  expect(new URL(call?.url() ?? SITE).search).toBe('');

  expect(await context.cookies()).toEqual([]);
  expect(
    await page.evaluate(async () => ({
      local: Object.keys(localStorage),
      session: Object.keys(sessionStorage),
      databases: (await indexedDB.databases()).length,
      caches: (await caches.keys()).length,
      workers: (await navigator.serviceWorker.getRegistrations()).length,
    })),
  ).toEqual({ local: [], session: [], databases: 0, caches: 0, workers: 0 });
  await watched.check();
});

test('a real request and the same e-mail again get the same answer', async ({ page, context }) => {
  const watched = await watch(page, context);
  const email = `Spec-${randomUUID()}@example.com`;
  const statuses: number[] = [];
  page.on('response', (response) => {
    if (response.url().endsWith(INVITE_PATH) && response.request().method() === 'POST') {
      statuses.push(response.status());
    }
  });
  for (const attempt of [1, 2]) {
    await open(page);
    await send(page, email);
    const message = page.getByRole('status');
    await expect(message, `send ${attempt}`).toHaveText(RECEIVED);
    await expect(message).toBeFocused();
    await expect(page.getByTestId('invite-form')).toHaveCount(0);
  }
  expect(statuses).toEqual([202, 202]);
  await watched.check();
});

test('an incomplete e-mail shows the error at the field and sends nothing', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  const sent = await answer(page, 202);
  await open(page);
  await expectAccessible(page, 'default');

  await send(page, 'visitante@example');
  await expect(page.getByText(INVALID)).toBeVisible();
  await expect(field(page)).toBeFocused();
  await expect(field(page)).toHaveAttribute('aria-invalid', 'true');
  await expect(field(page)).toHaveAccessibleDescription(INVALID);
  await expectAccessible(page, 'error at the field');
  expect(sent).toEqual([]);

  await send(page, `  ${EMAIL.toUpperCase()} `);
  await expect(page.getByRole('status')).toHaveText(RECEIVED);
  await expectAccessible(page, 'received');
  expect(sent.map((item) => item.email)).toEqual([EMAIL]);
  await watched.check();
});

test('without network the failure keeps the e-mail, and a new try is a new request', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  const sent = await answer(page, 'no network');
  await open(page);
  await send(page, EMAIL);
  await expect(status(page)).toHaveText(FAILED);
  await expect(field(page)).toHaveValue(EMAIL);
  await expect(submit(page)).toBeFocused();
  await expectAccessible(page, 'failure');

  await submit(page).click();
  await expect.poll(() => sent.length).toBe(2);
  await expect(status(page)).toHaveText(FAILED);
  expect(sent[0]?.key).toMatch(/^[0-9a-f-]{36}$/);
  expect(sent[1]?.key).not.toBe(sent[0]?.key);
  await watched.check();
});

test('the limit of the api shows the same failure, and nothing is sent again alone', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  const sent = await answer(page, 429);
  await open(page);
  await send(page, EMAIL);
  await expect(status(page)).toHaveText(FAILED);
  await expect(field(page)).toHaveValue(EMAIL);
  await page.waitForTimeout(2_000);
  expect(sent).toHaveLength(1);
  await watched.check();
});

test('without JavaScript the page says what to do and shows no form that would not work', async ({
  browser,
}) => {
  const context = await browser.newContext({ javaScriptEnabled: false });
  const page = await context.newPage();
  const watched = await watch(page, context);
  await page.goto(`${SITE}/`);
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  // The text locators of Playwright skip what is inside <noscript>, so the paragraph is found by its place.
  const notice = page.locator('noscript p');
  await expect(notice).toBeVisible();
  expect(await notice.evaluate((element) => element.textContent)).toBe(NO_SCRIPT);
  await expect(page.getByTestId('invite-form')).toBeHidden();
  await expect(page.getByTestId('theme-toggle')).toBeHidden();
  await expect(page.getByText(NOT_LOADED)).toBeHidden();
  await expect(page.getByRole('link', { name: 'Entrar' })).toBeVisible();

  // U4 (T9): the six answers are open and there is no button that would do nothing.
  const questions = page.getByTestId('faq');
  await expect(questions.getByRole('heading', { level: 3 })).toHaveCount(6);
  for (const answer of await questions.locator('p').all()) {
    await expect(answer).toBeVisible();
  }
  await expect(questions.locator('p')).toHaveCount(6);
  await expect(questions.getByRole('button')).toHaveCount(0);

  // U4 (R-01): the form is hidden, so "Pedir convite" leads to the block that says what to do.
  await page.getByTestId('site-ask-invite-final').click();
  await expect(page).toHaveURL(`${SITE}/#convite`);
  await expect(notice).toBeInViewport();
  await watched.check();
  await context.close();
});

test('with the script of the site blocked the notice comes after 10 seconds, and nothing can be sent', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await page.route('**/assets/*.js', (route) => route.abort());
  await page.goto(`${SITE}/`);
  const notice = page.getByTestId('invite-not-loaded');
  await expect(field(page)).toBeDisabled();
  await expect(submit(page)).toBeDisabled();
  await expect(page.getByTestId('theme-toggle')).toBeDisabled();
  await page.waitForTimeout(7_000);
  await expect(notice).toBeHidden();
  await expect(notice).toBeVisible({ timeout: 6_000 });
  await expect(notice).toHaveText(NOT_LOADED);
  await expectAccessible(page, 'form not loaded');
  await expect(field(page)).toBeDisabled();
  await watched.check();
});

test('at 320, 360, 768, 1120, 1280 and 1440 px nothing scrolls sideways, in any state', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await answer(page, 429);
  const expectNoSideScroll = async (state: string) => {
    for (const width of [320, 360, 768, 1120, 1280, 1440]) {
      await page.setViewportSize({ width, height: 900 });
      for (const dark of [false, true]) {
        const extra = await page.evaluate((on) => {
          const root = document.documentElement;
          root.classList.toggle('dark', on);
          const { scrollWidth, clientWidth } = root;
          root.classList.remove('dark');
          return scrollWidth - clientWidth;
        }, dark);
        expect(extra, `${state} at ${width} px, dark: ${dark}`).toBeLessThanOrEqual(0);
      }
      for (const id of ['theme-toggle', 'site-sign-in', 'site-ask-invite', 'invite-submit']) {
        const box = await page.getByTestId(id).boundingBox();
        expect(box?.height, `${id} at ${width} px`).toBeGreaterThanOrEqual(44);
        expect(box?.width, `${id} at ${width} px`).toBeGreaterThanOrEqual(44);
      }
      // U4 (T11): what is touched in the new sections; the links of the footer follow the canvas from 1120 px on.
      const heights = await page
        .locator(
          width < 1120
            ? '[data-testid^="faq-question-"], [data-testid="site-ask-invite-final"], footer a'
            : '[data-testid^="faq-question-"], [data-testid="site-ask-invite-final"]',
        )
        .evaluateAll((all) => all.map((element) => element.getBoundingClientRect().height));
      expect(heights).toHaveLength(width < 1120 ? 15 : 7);
      expect(Math.min(...heights), `the touch at ${width} px`).toBeGreaterThanOrEqual(44);
    }
  };
  await open(page);
  await expectNoSideScroll('default');
  await page.setViewportSize({ width: 360, height: 900 });
  await expect(page.getByRole('button', { name: 'Tema escuro' })).toBeVisible();
  await send(page, 'visitante');
  await expectNoSideScroll('error at the field');
  await send(page, EMAIL);
  await expect(status(page)).toHaveText(FAILED);
  await expectNoSideScroll('failure');
  await watched.check();
});

test('the keyboard reaches every control in order, with a visible focus, and sends the request', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await answer(page, 202);
  await open(page);
  await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);

  const order = [
    'skip-to-content-link',
    'site-brand',
    ...SECTIONS.map(([name]) => `site-nav-${name}`),
    'theme-toggle',
    'site-sign-in',
    'site-ask-invite',
    'invite-email',
    'invite-submit',
    'site-privacy-link',
    ...[1, 2, 3, 4, 5, 6].map((number) => `faq-question-${number}`),
    'site-ask-invite-final',
    ...SECTIONS.map(([name]) => `site-footer-${name}`),
    ...['terms', 'privacy', 'risk', 'contact'].map((name) => `site-footer-${name}`),
  ];
  for (const id of order) {
    await page.keyboard.press('Tab');
    const control = page.getByTestId(id);
    await expect(control).toBeFocused();
    await expect(control).toBeVisible();
    const outline = await control.evaluate((element) => {
      const { outlineStyle, outlineWidth } = getComputedStyle(element);
      return outlineStyle === 'none' ? 0 : Number.parseInt(outlineWidth, 10);
    });
    expect(outline, `the outline of ${id}`).toBeGreaterThan(0);
  }

  // "Pular para o conteúdo" and "Pedir convite" move the focus, not only the scroll.
  await page.getByTestId('skip-to-content-link').focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('main')).toBeFocused();
  await page.getByTestId('site-ask-invite').focus();
  await page.keyboard.press('Enter');
  await expect(field(page)).toBeFocused();

  await page.keyboard.type(EMAIL);
  await page.keyboard.press('Enter');
  await expect(page.getByRole('status')).toHaveText(RECEIVED);
  await expect(page.getByRole('status')).toBeFocused();
  await page.getByTestId('site-ask-invite').click();
  await expect(page.getByRole('status')).toBeFocused();
  await watched.check();
});

test('the links of the header and of the footer reach their sections, and the legal ones the pages of the app', async ({
  page,
  context,
  browser,
}) => {
  const watched = await watch(page, context);
  await open(page);
  for (const place of ['nav', 'footer']) {
    for (const [name, id, title] of SECTIONS) {
      await page.getByTestId(`site-${place}-${name}`).click();
      await expect(page).toHaveURL(`${SITE}/#${id}`);
      const heading = page.getByRole('heading', { level: 2, name: title });
      await expect(heading, `${name} from the ${place}`).toBeInViewport();
    }
  }
  await watched.check();

  // The app is another origin, so its pages open in a context of their own.
  const appContext = await browser.newContext({ locale: 'pt-BR' });
  const visitor = await appContext.newPage();
  const document = visitor.getByRole('main', { name: /\S/ });
  for (const [name, address, title] of [
    ['terms', /\/termos$/, 'Termos de uso'],
    ['privacy', /\/privacidade$/, 'Política de privacidade'],
    ['risk', /\/termos#legal-risk-heading$/, 'Termos de uso'],
  ] as const) {
    await visitor.goto(`${SITE}/`);
    await visitor.getByTestId(`site-footer-${name}`).click();
    await expect(visitor).toHaveURL(address);
    await expect(document.getByRole('heading', { level: 1, name: title })).toBeVisible();
  }
  const risk = document.locator('#legal-risk-heading');
  await expect(risk).toHaveText('Aviso de risco');
  await expect(risk).toBeInViewport();
  await appContext.close();
});

test('the questions open one at a time by the keyboard, and pass axe with another one open', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await open(page);
  const question = (number: number) => page.getByTestId(`faq-question-${number}`);
  const answer = (number: number) => page.getByTestId(`faq-answer-${number}`);
  await expect(question(1)).toHaveAttribute('aria-expanded', 'true');
  await expect(answer(1)).toBeVisible();
  await expect(answer(2)).toBeHidden();

  await question(1).focus();
  await page.keyboard.press('Tab');
  await expect(question(2)).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(question(2)).toBeFocused();
  await expect(question(2)).toHaveAttribute('aria-expanded', 'true');
  await expect(answer(2)).toBeVisible();
  await expect(question(1)).toHaveAttribute('aria-expanded', 'false');
  await expect(answer(1)).toBeHidden();
  await expectAccessible(page, 'the second question open');

  await page.keyboard.press('Space');
  await expect(question(2)).toHaveAttribute('aria-expanded', 'false');
  await expect(answer(2)).toBeHidden();
  await watched.check();
});

test('the preview scrolls by the keyboard at 320 px, not the page, and takes no focus at 1440 px', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await page.setViewportSize({ width: 320, height: 900 });
  await open(page);
  const region = page.getByRole('region', { name: 'Tabela da prévia do app' });
  await expect(region).toHaveAttribute('tabindex', '0');
  await page.getByTestId('site-privacy-link').focus();
  await page.keyboard.press('Tab');
  await expect(region).toBeFocused();
  await page.keyboard.press('ArrowRight');
  await expect.poll(() => region.evaluate((element) => element.scrollLeft)).toBeGreaterThan(0);
  expect(await page.evaluate(() => window.scrollX)).toBe(0);

  await page.setViewportSize({ width: 1440, height: 900 });
  await expect(region).not.toHaveAttribute('tabindex');
  await page.getByTestId('site-privacy-link').focus();
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('faq-question-1')).toBeFocused();
  await watched.check();
});

test('from 1120 px on the header is one line and the preview stands beside the text; at 1119 px, below it', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await open(page);
  const top = async (id: string) => (await page.getByTestId(id).boundingBox())?.y ?? Number.NaN;
  const menu = page.getByRole('navigation', { name: 'Seções do site' });
  const preview = page.getByTestId('preview-region');
  const form = page.getByTestId('invite-form');
  for (const width of [1120, 1280, 1440]) {
    await page.setViewportSize({ width, height: 900 });
    await expect(menu).toBeVisible();
    const line = await top('site-brand');
    for (const id of [...SECTIONS.map(([name]) => `site-nav-${name}`), 'site-ask-invite']) {
      expect(Math.abs((await top(id)) - line), `${id} at ${width} px`).toBeLessThan(2);
    }
    const [left, right] = [await form.boundingBox(), await preview.boundingBox()];
    expect(right?.x, `the preview at ${width} px`).toBeGreaterThan(
      (left?.x ?? Number.NaN) + (left?.width ?? Number.NaN),
    );
  }

  await page.setViewportSize({ width: 1119, height: 900 });
  await expect(menu).toBeHidden();
  const [above, below] = [await form.boundingBox(), await preview.boundingBox()];
  expect(below?.y).toBeGreaterThan((above?.y ?? Number.NaN) + (above?.height ?? Number.NaN));
  await watched.check();
});

test('"Pedir convite" of the final call takes the focus to the field', async ({
  page,
  context,
}) => {
  const watched = await watch(page, context);
  await open(page);
  await page.getByTestId('site-ask-invite-final').click();
  await expect(field(page)).toBeFocused();
  await expect(field(page)).toBeInViewport();
  await watched.check();
});

test('a request of the site reaches the administrator, who invites one person and deletes the other', async ({
  page,
  context,
  browser,
}) => {
  test.setTimeout(120_000);
  const invited = `convidar-${randomUUID()}@example.com`;
  const deleted = `apagar-${randomUUID()}@example.com`;
  const watched = await watch(page, context);
  for (const email of [invited, deleted]) {
    await open(page);
    await send(page, email);
    await expect(page.getByRole('status')).toHaveText(RECEIVED);
  }
  await watched.check();

  const { admin, adminContext } = await openWaitlistAsAdmin(browser);
  const row = (email: string) => admin.getByRole('row').filter({ hasText: email });
  await expect(row(invited)).toHaveCount(1);
  await expect(row(deleted)).toHaveCount(1);
  await expect(row(invited)).toContainText(/\d{2}\/\d{2}\/\d{4}.*até \d{2}\/\d{2}\/\d{4}/);

  await admin.getByRole('button', { name: `Emitir convite para ${invited}` }).click();
  const invite = admin.getByTestId('waitlist-invite-dialog');
  await expect(invite).toContainText(invited);
  await admin.getByTestId('waitlist-invite-tenant').selectOption({ index: 1 });
  await admin.getByTestId('waitlist-invite-submit').click();
  await expect(admin.getByTestId('waitlist-invite-link')).toHaveValue(/\/convite\/[A-Za-z0-9_-]+$/);
  await expect(invite).toContainText(invited);
  await admin.getByTestId('waitlist-invite-close').click();
  await expect(row(invited)).toHaveCount(0);

  await admin.getByRole('button', { name: `Apagar o pedido de ${deleted}` }).click();
  await expect(admin.getByTestId('waitlist-delete-dialog')).toContainText(deleted);
  await admin.getByTestId('waitlist-delete-confirm').click();
  await expect(admin.getByTestId('waitlist-notice')).toHaveText('Pedido apagado.');
  await expect(row(deleted)).toHaveCount(0);

  // Both left the server, not only the screen.
  await admin.reload();
  await expect(
    admin.getByTestId('waitlist-table').or(admin.getByTestId('waitlist-empty')),
  ).toBeVisible({ timeout: 30_000 });
  await expect(row(invited)).toHaveCount(0);
  await expect(row(deleted)).toHaveCount(0);

  // 261229-cadastro-usuario U2 (BR2.1, BR6.2): the e-mail of the request goes with the invitation, which stays open.
  await admin.getByTestId('admin-nav-invites').click();
  await expect(admin.getByTestId('invites-table')).toBeVisible({ timeout: 30_000 });
  await expect(row(invited)).toHaveCount(1);
  await expect(row(invited).getByTestId('invite-email')).toHaveText(invited);
  await expect(row(invited).getByTestId('invite-status')).toHaveText('PENDENTE');
  await adminContext.close();
});
