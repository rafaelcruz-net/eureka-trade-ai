import { expect, test, type Page } from '@playwright/test';
import { Client } from 'pg';
import { fillRegistration, type RegistrationPerson } from '../support/registration';
import { generateTestWallet, installTestWallet } from '../support/test-wallet';

/**
 * 261229-cadastro-usuario U1, the walking skeleton slice (US2.1 to US2.5; BR3.7, BR7.5; NFR1.4, NFR3.1, NFR3.2, NFR3.4,
 * NFR9.3): the entry of a new person with the registration, from the invitation to the dashboard, under the strict CSP.
 *
 * scripts/verify.sh generates an invitation of its own for this spec (SMOKE_REGISTRATION_INVITE_CODE, seeded by the
 * test profile and tied to SMOKE_INVITE_EMAIL) and a synthetic CPF (SmokeWalletTool --cpf), and looks for the values of
 * this person in the logs after the run. The first five cases never create an account, so the invitation stays open;
 * the last one uses it. Everything the spec reads in the database goes through the DATABASE_URL of the run.
 *
 * It creates its own account and never touches the one of the smoke, so the folder has no `zz-` prefix.
 */

// The link carries the code and the screen carries personal data, even if invented: no trace, screenshot or video.
test.use({ trace: 'off', screenshot: 'off', video: 'off' });

/** One window of the per-IP login limit (10 per minute), plus a margin. */
const LOGIN_LIMIT_WINDOW_MS = 65_000;

const DARK = /(^|\s)dark(\s|$)/;

function setting(name: string): string {
  const value = process.env[name];
  if (!value) {
    throw new Error(`${name} is not set (scripts/verify.sh exports it)`);
  }
  return value;
}

/** The person of this run, who lives in Brazil. */
function person(): Required<RegistrationPerson> {
  return {
    fullName: setting('SMOKE_REGISTRATION_NAME'),
    email: setting('SMOKE_INVITE_EMAIL'),
    country: 'BR',
    birthDate: '17/05/1990',
    cpf: setting('SMOKE_REGISTRATION_CPF'),
  };
}

function punctuated(cpf: string): string {
  return `${cpf.slice(0, 3)}.${cpf.slice(3, 6)}.${cpf.slice(6, 9)}-${cpf.slice(9)}`;
}

/** Someone who is 17 today, whatever the day: born on the first day of the year. */
function underageBirthDate(): string {
  return `01/01/${new Date().getFullYear() - 17}`;
}

async function openTheInvitation(page: Page): Promise<void> {
  const response = await page.goto(`/convite/${setting('SMOKE_REGISTRATION_INVITE_CODE')}`);
  expect(response?.headers()['cache-control']).toBe('no-store');
  await expect(page.getByTestId('registration-form')).toBeVisible();
}

/** Records every CSP violation: the events of each load and the errors of the console. */
async function recordCsp(page: Page): Promise<() => Promise<string[]>> {
  const consoleViolations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      consoleViolations.push(message.text());
    }
  });
  await page.addInitScript(() => {
    const violations: string[] = [];
    (window as unknown as { __csp: string[] }).__csp = violations;
    document.addEventListener('securitypolicyviolation', (event) => {
      violations.push(`${event.violatedDirective} ${event.blockedURI}`);
    });
  });
  return async () => [
    ...consoleViolations,
    ...(await page.evaluate(() => (window as unknown as { __csp: string[] }).__csp)),
  ];
}

/** Everything the browser keeps outside the memory of the page, plus the address. */
async function keptByTheBrowser(page: Page): Promise<string> {
  const stored = await page.evaluate(async () => ({
    local: { ...localStorage },
    session: { ...sessionStorage },
    cookie: document.cookie,
    databases: (await indexedDB.databases()).map((database) => database.name),
    caches: 'caches' in window ? await caches.keys() : [],
    history: JSON.stringify(history.state),
  }));
  return JSON.stringify({ ...stored, url: page.url(), cookies: await page.context().cookies() });
}

async function expectNothingKept(page: Page, who: Required<RegistrationPerson>): Promise<void> {
  const kept = await keptByTheBrowser(page);
  for (const [field, value] of Object.entries({
    fullName: who.fullName,
    email: who.email,
    emailInAddress: encodeURIComponent(who.email),
    birthDate: who.birthDate,
    birthDateSent: who.birthDate.split('/').reverse().join('-'),
    cpf: who.cpf,
    cpfPunctuated: punctuated(who.cpf),
  })) {
    // The message names the field, never the value.
    expect(kept.includes(value), `${field} was kept by the browser`).toBe(false);
  }
}

async function withDatabase<T>(work: (client: Client) => Promise<T>): Promise<T> {
  const client = new Client({ connectionString: setting('DATABASE_URL') });
  await client.connect();
  try {
    return await work(client);
  } finally {
    await client.end();
  }
}

/**
 * The tables of the application where one of the values appears in any column of any row. A row as text shows text,
 * JSON, dates and numbers as they are and a binary column in hexadecimal, so each value is searched in both forms.
 */
async function tablesWith(client: Client, values: string[]): Promise<string[]> {
  const needles = values.flatMap((value) => [value, Buffer.from(value, 'utf8').toString('hex')]);
  const tables = await client.query<{ name: string }>(
    `select format('%I.%I', schemaname, tablename) as name from pg_tables
      where schemaname not in ('pg_catalog', 'information_schema') order by 1`,
  );
  const found: string[] = [];
  for (const { name } of tables.rows) {
    const rows = await client.query(
      `select 1 from ${name} t
        where exists (select 1 from unnest($1::text[]) needle where position(needle in t::text) > 0) limit 1`,
      [needles],
    );
    if (rows.rowCount) {
      found.push(name);
    }
  }
  return found;
}

/** The rows an entry creates, and the state of the invitation of this spec. */
async function whatAnEntryCreates(client: Client): Promise<Record<string, string>> {
  const counts = await client.query<Record<string, string>>(
    `select (select count(*) from tenant) as tenants, (select count(*) from app_user) as users,
            (select count(*) from wallet) as wallets, (select count(*) from terms_acceptance) as acceptances,
            (select count(*) from user_registration) as registrations`,
  );
  return counts.rows[0] ?? {};
}

test('user-registration: a person under 18 is refused, nothing is kept and the invitation stays open', async ({
  page,
}) => {
  const before = await withDatabase(whatAnEntryCreates);
  await openTheInvitation(page);
  const minor = { ...person(), fullName: 'Pessoa de Teste Menor', birthDate: underageBirthDate() };
  await fillRegistration(page, minor);
  await page.getByTestId('registration-submit').click();

  await expect(
    page.getByRole('heading', { level: 1, name: 'Você ainda não pode entrar' }),
  ).toBeVisible();
  await expect(page.getByTestId('registration-underage')).toBeFocused();
  await expectNothingKept(page, minor);
  await withDatabase(async (client) => {
    expect(await whatAnEntryCreates(client)).toEqual(before);
    expect(await tablesWith(client, [minor.fullName])).toEqual([]);
  });

  // The way back keeps what was typed, so only the date is corrected.
  await page.getByTestId('registration-fix-date').click();
  await expect(page.getByTestId('registration-full-name')).toHaveValue(minor.fullName);
  await page.getByTestId('registration-birth-date').fill(person().birthDate);
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('invite-consent-intro')).toBeVisible();
});

test('user-registration: an e-mail that is not the one of the invitation is refused without showing it', async ({
  page,
}) => {
  const before = await withDatabase(whatAnEntryCreates);
  await openTheInvitation(page);
  const other = {
    ...person(),
    fullName: 'Pessoa de Teste Outra',
    email: 'outra.pessoa@example.test',
  };
  await fillRegistration(page, other);
  const answered = page.waitForResponse((r) => r.url().endsWith('/registration-check'));
  await page.getByTestId('registration-submit').click();
  const response = await answered;

  expect(response.status()).toBe(422);
  expect(response.headers()['cache-control']).toContain('no-store');
  const body = await response.text();
  for (const value of [person().email, other.email, other.fullName, other.cpf]) {
    expect(body.includes(value), 'the answer repeats no value').toBe(false);
  }
  await expect(page.getByTestId('registration-email-error')).toHaveText(
    'Use o e-mail que recebeu o convite.',
  );
  await expect(page.getByTestId('registration-email')).toBeFocused();
  await expect(page.locator('body')).not.toContainText(person().email);
  await expect(page.getByTestId('registration-cpf')).toHaveValue(other.cpf);
  await withDatabase(async (client) => {
    expect(await whatAnEntryCreates(client)).toEqual(before);
    expect(await tablesWith(client, [other.fullName, other.email])).toEqual([]);
  });
});

test('user-registration: the form is filled, corrected and sent with the keyboard only', async ({
  page,
}) => {
  await openTheInvitation(page);
  await expect(page.getByRole('heading', { level: 1, name: 'Seu cadastro' })).toBeFocused();

  // From the title to the first field: only the links of the notice are in the way.
  const name = page.getByTestId('registration-full-name');
  for (let presses = 0; presses < 5; presses++) {
    await page.keyboard.press('Tab');
    if (await name.evaluate((element) => element === document.activeElement)) {
      break;
    }
  }
  const { fullName, email, birthDate, cpf } = person();
  await expect(name).toBeFocused();
  await page.keyboard.type(fullName);
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-email')).toBeFocused();
  await page.keyboard.type(email);
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-country')).toBeFocused();
  await expect(page.getByTestId('registration-country')).toHaveValue('BR');
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-birth-date')).toBeFocused();
  await page.keyboard.type('31/02/1990');
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-cpf')).toBeFocused();
  await page.keyboard.type(punctuated(cpf));
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-privacy-link')).toBeFocused();
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('registration-submit')).toBeFocused();
  await page.keyboard.press('Enter');

  // The date does not exist: the summary says how many fields, and the focus goes to the field.
  await expect(page.getByTestId('registration-summary')).toHaveText('Confira 1 campo.');
  await expect(page.getByTestId('registration-birth-date')).toBeFocused();
  await page.keyboard.press('ControlOrMeta+a');
  await page.keyboard.type(birthDate);
  await page.keyboard.press('Enter');

  await expect(page.getByTestId('invite-consent-intro')).toBeVisible();
  await expect(page.getByRole('heading', { level: 1, name: 'Aceites e carteira' })).toBeFocused();
});

test('user-registration: both steps fit in 360 px in the two themes, without a CSP violation', async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  const violations = await recordCsp(page);
  await openTheInvitation(page);

  const sideScroll = () =>
    page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
  const checkBothThemes = async (step: string) => {
    for (const theme of ['light', 'dark']) {
      if (theme === 'dark') {
        await page.getByTestId('theme-toggle').click();
        await expect(page.locator('html')).toHaveClass(DARK);
      } else {
        await expect(page.locator('html')).not.toHaveClass(DARK);
      }
      expect(await sideScroll(), `${step} scrolls to the side in ${theme}`).toBeLessThanOrEqual(0);
    }
    await page.getByTestId('theme-toggle').click();
  };

  // The form at its longest: every error on the screen.
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('registration-summary')).toBeVisible();
  await checkBothThemes('the form');
  await fillRegistration(page, person());
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('invite-doc-summary')).toBeVisible();
  await checkBothThemes('the acceptances');

  expect(await violations()).toEqual([]);
});

test('user-registration: nothing of the form is kept by the browser, and a reload erases it', async ({
  page,
}) => {
  const who = person();
  await openTheInvitation(page);
  await fillRegistration(page, who);
  await expectNothingKept(page, who);
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('invite-doc-summary')).toBeVisible();
  await expectNothingKept(page, who);

  await page.reload();
  await expect(page.getByTestId('registration-form')).toBeVisible();
  for (const field of ['full-name', 'email', 'birth-date', 'cpf']) {
    await expect(page.getByTestId(`registration-${field}`)).toHaveValue('');
  }
  await expectNothingKept(page, who);
});

test('user-registration: the entry goes from the invitation to the dashboard, with the CPF unreadable in the database', async ({
  page,
}) => {
  const who = person();
  const wallet = generateTestWallet();
  const violations = await recordCsp(page);
  await installTestWallet(page, wallet);
  await openTheInvitation(page);
  await fillRegistration(page, who);
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('invite-doc-summary')).toBeVisible();
  await page.getByTestId('invite-accept-terms').check();
  await page.getByTestId('invite-accept-risk').check();
  await connect(page);
  await expect(page.getByTestId('app-nav-account-link')).toBeVisible();
  await expectNothingKept(page, who);
  expect(await violations()).toEqual([]);

  await withDatabase(async (client) => {
    const row = await client.query<{
      full_name: string;
      email: string;
      country: string;
      birth_date: string;
      encrypted: boolean;
      key_version: number;
      fingerprint: boolean;
      invite_emails: string;
    }>(
      `select r.full_name, r.email, r.country, r.birth_date::text as birth_date, r.cpf_key_version as key_version,
              octet_length(r.cpf_encrypted) > 11 as encrypted, length(r.cpf_fingerprint) > 11 as fingerprint,
              (select count(*) from invite i
                 join terms_acceptance a on a.invite_id = i.invite_id
                where a.user_id = r.user_id and i.email is not null) as invite_emails
         from user_registration r join wallet w on w.user_id = r.user_id
        where w.address = $1`,
      [wallet.address],
    );
    expect(row.rowCount, 'the account has its registration').toBe(1);
    expect(row.rows[0]).toMatchObject({
      country: 'BR',
      birth_date: '1990-05-17',
      encrypted: true,
      key_version: 1,
      fingerprint: true,
      // BR4.7: the used invitation keeps no e-mail.
      invite_emails: '0',
    });
    expect(row.rows[0]?.full_name === who.fullName && row.rows[0]?.email === who.email).toBe(true);
    // The name proves that the search sees the row; the CPF is in no table, as digits or with punctuation.
    expect(await tablesWith(client, [who.fullName])).toEqual(['public.user_registration']);
    expect(await tablesWith(client, [who.cpf, punctuated(who.cpf)])).toEqual([]);
  });

  // The same invitation is worth nothing now, and the screen shows the way to the normal entry.
  await page.goto(`/convite/${setting('SMOKE_REGISTRATION_INVITE_CODE')}`);
  await expect(page.getByTestId('invite-status')).toContainText('Este convite já foi usado.');
  await expect(page.getByTestId('invite-go-to-entry')).toHaveAttribute('href', '/entrar');
});

/** Connects the wallet; on the real login limit (429) waits one window and tries once more, with the data kept. */
async function connect(page: Page): Promise<void> {
  await page.getByTestId('invite-connect-phantom').click();
  const home = page
    .waitForURL((url) => url.pathname === '/')
    .then(() => 'home' as const)
    .catch(() => 'timeout' as const);
  const limited = page
    .getByTestId('invite-rejected-reason')
    .filter({ hasText: 'Muitas tentativas' })
    .waitFor()
    .then(() => 'rate-limited' as const)
    .catch(() => 'timeout' as const);
  if ((await Promise.race([home, limited])) === 'home') {
    return;
  }
  test.info().setTimeout(test.info().timeout + LOGIN_LIMIT_WINDOW_MS);
  await page.waitForTimeout(LOGIN_LIMIT_WINDOW_MS);
  await page.getByTestId('invite-try-again').click();
  await page.getByTestId('invite-connect-phantom').click();
  await page.waitForURL((url) => url.pathname === '/');
}
