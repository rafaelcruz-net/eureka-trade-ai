import { randomUUID } from 'node:crypto';
import { expect, test, type Page } from '@playwright/test';
import { Client } from 'pg';
import { expectNothingKept, recordCsp, sideScroll, tabTo } from '../support/browser-checks';
import {
  adminSignInWithinLoginLimit,
  LOGIN_WINDOW_MS,
  signInWithinLoginLimit,
} from '../support/login-limit';
import { personInPortugal } from '../support/registration';
import { ADMIN_RENEWAL, openRenewingSession } from '../support/session';
import {
  generateTestWallet,
  installTestWallet,
  loadSmokeWallet,
  type SmokeWallet,
} from '../support/test-wallet';

/**
 * 261229-cadastro-usuario U6, Step 15 (US4.1, US4.2, US5.1 to US5.3, US7.2; NFR2.2, NFR9.2, NFR9.4, NFR11.4): the
 * registration of a person who is already inside, through the whole slice (the two browsers, the API and the database):
 * the person sees and changes it, the administrator finds and corrects it, a change over newer data is refused, the
 * copy of the data brings it, and nothing of it stays in the browsers.
 *
 * The account is born here by SQL, with a wallet generated here (as e2e/registration-pending does): both acceptances
 * and an invented registration abroad, without a CPF. The CPF enters through the app, so it is ciphered by the API. The
 * account of the smoke is never touched. It needs SMOKE_CARE_CPF, SMOKE_CARE_EMAIL, SMOKE_CARE_REASON and
 * SMOKE_CARE_TERM (scripts/verify.sh, which looks for the four in the logs afterwards).
 *
 * Two logins only, one per app; at the end it waits until both are out of the window of the limit per IP, so the next
 * spec finds the window free.
 */

// The screens carry personal data, even if invented: no trace, screenshot or video.
test.use({ trace: 'off', screenshot: 'off', video: 'off' });

/** The version in force of the test catalog, and the one the REAL requires (memetrade.real.required-terms-version). */
const ACCEPTED_VERSIONS = ['v2', 'v5'];
const DARK = /(^|\s)dark(\s|$)/;
const CORRECTED_NAME = 'Pessoa de Teste Corrigida';
const NEWER_NAME = 'Pessoa de Teste Mais Nova';

function setting(name: string): string {
  const value = process.env[name];
  if (!value) {
    throw new Error(`${name} is not set (scripts/verify.sh exports it)`);
  }
  return value;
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

/** A person with an account from before the CPF of this spec: abroad, with both acceptances. */
async function insertGuest(wallet: SmokeWallet): Promise<string> {
  const tenantId = randomUUID();
  const userId = randomUUID();
  const person = personInPortugal();
  await withDatabase(async (client) => {
    await client.query('begin');
    await client.query(
      `insert into tenant (tenant_id, name, status, created_at)
       values ($1, 'Registration care e2e tenant', 'ACTIVE', now())`,
      [tenantId],
    );
    await client.query(
      `insert into app_user (user_id, tenant_id, role, status, created_at)
       values ($1, $2, 'BETA_USER', 'ACTIVE', now())`,
      [userId, tenantId],
    );
    await client.query(
      `insert into wallet (wallet_id, user_id, address, provider, verified_at)
       values ($1, $2, $3, 'PHANTOM', now())`,
      [randomUUID(), userId, wallet.address],
    );
    for (const version of ACCEPTED_VERSIONS) {
      await client.query(
        `insert into terms_acceptance
           (acceptance_id, user_id, tenant_id, terms_version, accepted_at, invite_id, source)
         values ($1, $2, $3, $4, now() - interval '1 hour', null, 'REACCEPTANCE')`,
        [randomUUID(), userId, tenantId, version],
      );
    }
    await client.query(
      `insert into user_registration
         (user_id, tenant_id, full_name, email, country, birth_date, created_at, updated_at)
       values ($1, $2, $3, $4, $5, $6, now(), now())`,
      [
        userId,
        tenantId,
        person.fullName,
        person.email,
        person.country,
        person.birthDate.split('/').reverse().join('-'),
      ],
    );
    await client.query('commit');
  });
  return userId;
}

/**
 * The tables where a value appears in any column of any row. A row as text shows text, JSON and dates as they are and
 * a binary column in hexadecimal, so the value is searched in both forms.
 */
async function tablesWith(value: string): Promise<string[]> {
  const needles = [value, Buffer.from(value, 'utf8').toString('hex')];
  return withDatabase(async (client) => {
    const tables = await client.query<{ name: string }>(
      `select format('%I', tablename) as name from pg_tables where schemaname = 'public' order by 1`,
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
  });
}

test.describe.serial('the registration of a person who is already inside', () => {
  test.setTimeout(180_000);

  let page: Page;
  let admin: Page;
  let userId = '';
  let lastLogin = 0;
  let violations: string[] = [];
  let adminViolations: string[] = [];

  /** The CPF as every screen shows it. */
  const masked = () => {
    const cpf = setting('SMOKE_CARE_CPF');
    return `***.${cpf.slice(3, 6)}.${cpf.slice(6, 9)}-**`;
  };
  const personal = () => ({
    cpf: setting('SMOKE_CARE_CPF'),
    email: setting('SMOKE_CARE_EMAIL'),
    reason: setting('SMOKE_CARE_REASON'),
    term: setting('SMOKE_CARE_TERM'),
    correctedName: CORRECTED_NAME,
    newerName: NEWER_NAME,
  });

  async function openAccount() {
    await openRenewingSession(page, '/conta');
    await expect(page.getByTestId('registration-data')).toBeVisible({ timeout: 30_000 });
  }

  async function findInTheAdmin(term: string) {
    await admin.getByTestId('users-term').fill(term);
    await admin.getByTestId('users-search').click();
  }

  /** Corrects the name through the dialog, with the reason of this run and with the keyboard only (NFR9.1). */
  async function correctTheName(name: string) {
    await tabTo(admin, admin.getByTestId(`users-correct-${userId}`));
    await admin.keyboard.press('Enter');
    await expect(admin.getByTestId('correct-full-name')).toBeFocused({ timeout: 30_000 });
    await admin.keyboard.press('Control+A');
    await admin.keyboard.type(name);
    await tabTo(admin, admin.getByTestId('correct-reason'));
    await admin.keyboard.type(setting('SMOKE_CARE_REASON'));
    await tabTo(admin, admin.getByTestId('correct-save'));
    await admin.keyboard.press('Enter');
    await expect(admin.getByTestId('correct-dialog')).toHaveCount(0);
    await expect(admin.getByTestId(`users-row-${userId}`)).toContainText(name);
  }

  test.beforeAll(async ({ browser }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 6 + 180_000);
    personal();
    const wallet = generateTestWallet();
    userId = await insertGuest(wallet);
    page = await browser.newPage();
    violations = await recordCsp(page);
    await installTestWallet(page, wallet);
    await signInWithinLoginLimit(page);

    admin = await browser.newPage({
      baseURL: setting('ADMIN_BASE_URL'),
      locale: 'pt-BR',
      timezoneId: 'America/Sao_Paulo',
    });
    adminViolations = await recordCsp(admin);
    await installTestWallet(admin, loadSmokeWallet(setting('SMOKE_ADMIN_WALLET_FILE')));
    await adminSignInWithinLoginLimit(admin);
    lastLogin = Date.now();
  });

  test.afterAll(async () => {
    test.setTimeout(LOGIN_WINDOW_MS + 60_000);
    await page?.close();
    await admin?.close();
    const wait = lastLogin + LOGIN_WINDOW_MS - Date.now();
    if (lastLogin > 0 && wait > 0) {
      await new Promise((resolve) => setTimeout(resolve, wait));
    }
  });

  test('registration-care: the person sees the registration and changes it, with the CPF only masked', async () => {
    await openAccount();
    await expect(page.getByTestId('registration-data-fullName')).toHaveText('Pessoa de Teste');
    await expect(page.getByTestId('registration-data-cpf')).toHaveText('sem CPF (mora fora)');

    // With the keyboard only (NFR9.1); the country is a native select, chosen by its value.
    await tabTo(page, page.getByTestId('registration-edit'));
    await page.keyboard.press('Enter');
    await tabTo(page, page.getByTestId('registration-email'));
    await page.keyboard.press('Control+A');
    await page.keyboard.type(setting('SMOKE_CARE_EMAIL'));
    await page.getByTestId('registration-country').selectOption('BR');
    await tabTo(page, page.getByTestId('registration-cpf'));
    await page.keyboard.type(setting('SMOKE_CARE_CPF'));
    await tabTo(page, page.getByTestId('registration-save'));
    await page.keyboard.press('Enter');

    await expect(page.getByTestId('registration-saved')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('registration-data-cpf')).toHaveText(masked());
    await expect(page.getByTestId('registration-data-email')).toHaveText(
      setting('SMOKE_CARE_EMAIL'),
    );
    await expect(page.getByTestId('registration-data-country')).toHaveText('Brasil');
    await expectNothingKept(page, personal());
    // The message names what was searched, never the value.
    expect(await tablesWith(setting('SMOKE_CARE_CPF')), 'the CPF is readable').toEqual([]);
  });

  test('registration-care: the administrator finds the person and corrects the registration', async () => {
    await admin.getByTestId('admin-nav-users').click();
    await expect(admin.getByTestId('users-table')).toBeVisible({ timeout: 30_000 });
    await findInTheAdmin(setting('SMOKE_CARE_TERM'));
    await expect(admin.getByTestId('users-empty')).toContainText('Ninguém encontrado');

    await findInTheAdmin(setting('SMOKE_CARE_EMAIL'));
    const row = admin.getByTestId(`users-row-${userId}`);
    await expect(row).toContainText(masked());
    await expect(row).toContainText('Ativa');
    await correctTheName(CORRECTED_NAME);
    await expect(admin.getByTestId('users-notice')).toContainText('Cadastro atualizado.');
    await expect(admin.getByTestId(`users-correct-${userId}`)).toBeFocused();
    await expectNothingKept(admin, personal());

    expect(await tablesWith(setting('SMOKE_CARE_REASON')), 'where the reason is').toEqual([
      'admin_action_reason',
    ]);
    expect(await tablesWith(setting('SMOKE_CARE_TERM')), 'where the term is').toEqual([]);
    await openAccount();
    await expect(page.getByTestId('registration-data-fullName')).toHaveText(CORRECTED_NAME);
  });

  test('registration-care: a change over newer data is refused, shows them and then is saved', async () => {
    await openAccount();
    await page.getByTestId('registration-edit').click();
    await page.getByTestId('registration-full-name').fill('Pessoa de Teste Atrasada');
    await correctTheName(NEWER_NAME);

    await page.getByTestId('registration-save').click();
    await expect(page.getByTestId('registration-changed')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('registration-current')).toContainText(NEWER_NAME);

    await page.getByTestId('registration-full-name').fill('Pessoa de Teste Conferida');
    await page.getByTestId('registration-save').click();
    await expect(page.getByTestId('registration-saved')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByTestId('registration-data-fullName')).toHaveText(
      'Pessoa de Teste Conferida',
    );
    await expect(page.getByTestId('registration-data-cpf')).toHaveText(masked());
  });

  test('registration-care: the copy of the data brings the registration with the CPF masked', async () => {
    await openAccount();
    await page.getByTestId('data-request-type').selectOption('ACCESS');
    await page.getByTestId('data-request-details').fill('Pedido de cópia do teste');
    const created = page.waitForResponse(
      (response) =>
        response.url().endsWith('/api/v1/privacy/requests') &&
        response.request().method() === 'POST',
    );
    await page.getByTestId('data-request-submit').click();
    const answer = await created;
    expect(answer.status()).toBe(201);
    const { requestId } = (await answer.json()) as { requestId: string };

    await openRenewingSession(admin, `/pedidos/${requestId}`, ADMIN_RENEWAL);
    await expect(admin.getByTestId('data-request-preview-registration')).toContainText(masked(), {
      timeout: 30_000,
    });
    await admin.getByTestId('data-request-start').click();
    await expect(admin.getByTestId('data-request-status')).toContainText('Em andamento');
    await admin.getByTestId('data-request-response').fill('Resposta do teste');
    await admin.getByTestId('data-request-release').check();
    await admin.getByTestId('data-request-done').click();
    await expect(admin.getByTestId('data-request-status')).toContainText('Concluído');

    await openAccount();
    await page.getByTestId('data-requests-row-open').first().click();
    const copy = page.getByTestId('access-summary-registration');
    await expect(copy).toContainText('Pessoa de Teste Conferida');
    await expect(copy).toContainText(`CPF: ${masked()}`);
    expect(await tablesWith(setting('SMOKE_CARE_CPF')), 'the CPF is readable').toEqual([]);
  });

  test('registration-care: the screens fit in 360 px in the two themes, without a CSP violation', async () => {
    async function fits(of: Page, what: string) {
      expect(await sideScroll(of), `${what} scrolls to the side`).toBeLessThanOrEqual(0);
      await expect(of.getByRole('heading', { level: 1, includeHidden: true })).toHaveCount(1);
    }
    await page.setViewportSize({ width: 360, height: 800 });
    await admin.setViewportSize({ width: 360, height: 800 });
    await openAccount();
    await openRenewingSession(admin, '/usuarios', ADMIN_RENEWAL);
    await expect(admin.getByTestId('users-table')).toBeVisible({ timeout: 30_000 });
    const region = admin.getByRole('region', { name: 'Tabela de usuários' });
    await expect(region).toHaveAttribute('tabindex', '0');
    expect(await region.evaluate((box) => box.clientWidth)).toBeLessThanOrEqual(360);

    for (const theme of ['light', 'dark']) {
      for (const app of [page, admin]) {
        if (theme === 'dark') {
          await app.getByTestId('theme-toggle').click();
          await expect(app.locator('html')).toHaveClass(DARK);
        } else {
          await expect(app.locator('html')).not.toHaveClass(DARK);
        }
      }
      await fits(page, `the account in ${theme}`);
      await page.getByTestId('registration-edit').click();
      await expect(page.getByTestId('registration-edit-form')).toBeVisible();
      await fits(page, `the change in ${theme}`);
      await page.getByTestId('registration-cancel').click();

      await fits(admin, `the users in ${theme}`);
      await admin.getByTestId(`users-correct-${userId}`).click();
      await expect(admin.getByTestId('correct-save')).toBeVisible({ timeout: 30_000 });
      await fits(admin, `the correction in ${theme}`);
      await admin.getByTestId('correct-cancel').click();
      await expect(admin.getByTestId('correct-dialog')).toHaveCount(0);
    }

    // The only thing the browsers keep is the choice of the theme.
    await expectNothingKept(page, personal());
    await expectNothingKept(admin, personal());
    expect(violations).toEqual([]);
    expect(adminViolations).toEqual([]);
  });
});
