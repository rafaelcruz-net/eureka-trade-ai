import { randomUUID } from 'node:crypto';
import { expect, test as base, type Page } from '@playwright/test';
import { Client } from 'pg';
import { airdrop, balance, LAMPORTS_PER_SOL, transfer } from '../real-bot-wallet/local-validator';
import { expectNothingKept, recordCsp, sideScroll, tabTo } from '../support/browser-checks';
import { LOGIN_WINDOW_MS, signInWithinLoginLimit } from '../support/login-limit';
import { fillRegistration, inviteEmail, personInPortugal } from '../support/registration';
import { openRenewingSession } from '../support/session';
import {
  generateTestWallet,
  installTestWallet,
  loadSmokeWallet,
  type SmokeWallet,
} from '../support/test-wallet';

/**
 * 261229-cadastro-usuario U5, Step 12 (US3.1, US3.2, US3.3; NFR11.3 to NFR11.5): a person who already has an account,
 * money and a bot, and no registration, through the whole slice (browser, API, bot wallet, TxSigner, local validator,
 * database): the app opens the list of what is available, the bot stops, the money leaves twice, a refused registration
 * does not hold it, and a complete one opens the app again.
 *
 * The account is born here by SQL with a wallet generated here (as e2e/reacceptance does), with both acceptances, an
 * invented registration and an ACTIVE release on the LOCALNET, in the shape RealTestSeeder writes for the smoke. The
 * wallet is activated, funded and the PAPER bot created through the app; then the row of the registration is deleted,
 * which is how an account from before the registration looks. Another wallet and another account on every run; the
 * account of the smoke is only read, in the last case.
 *
 * It runs after every other spec. It creates a second bot wallet, and the REAL specs of the smoke account need to be
 * alone: the swap answers are recorded for the FIRST key of the kms-sim, and the reconciliation has calls per second
 * for one wallet at a time (red ci 52985781796). It needs SMOKE_PENDING_CPF (scripts/verify.sh).
 */

/**
 * What puts this file last. Playwright runs together the files with the same worker fixtures, group after group, in the
 * order in which each group first appears: with only the `trace: 'off'` below, this file went to the group of
 * anonymization, the first of all. A worker fixture of its own makes a group of its own, after the common one.
 */
const test = base.extend<object, { runsLast: boolean }>({
  runsLast: [true, { option: true, scope: 'worker' }],
});

// The screens carry personal data, even if invented: no trace, screenshot or video.
test.use({ trace: 'off', screenshot: 'off', video: 'off' });

/** The version in force of the test catalog, and the one the REAL requires (memetrade.real.required-terms-version). */
const ACCEPTED_VERSIONS = ['v2', 'v5'];
const DARK = /(^|\s)dark(\s|$)/;
const short = (address: string) => `${address.slice(0, 4)}…${address.slice(-4)}`;
/** What the network may keep of a withdrawal. */
const FEE_MARGIN = 100_000n;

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

/** The account as the app would have created it, with the release of the REAL already past its quarantine. */
async function insertGuest(wallet: SmokeWallet): Promise<string> {
  const tenantId = randomUUID();
  const userId = randomUUID();
  const person = personInPortugal();
  await withDatabase(async (client) => {
    await client.query('begin');
    await client.query(
      `insert into tenant (tenant_id, name, status, created_at)
       values ($1, 'Registration pending e2e tenant', 'ACTIVE', now())`,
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
    await client.query(
      `insert into real_release (release_id, user_id, network, requested_by, requested_at, effective_at, state)
       values ($1, $2, 'LOCALNET', $2, now() - interval '25 hours', now() - interval '1 hour', 'ACTIVE')`,
      [randomUUID(), userId],
    );
    await client.query('commit');
  });
  return userId;
}

/** Is there a registration for this person? */
function registered(column: 'user_id' | 'address', value: string): Promise<boolean> {
  const where = column === 'user_id' ? 'r.user_id = $1::uuid' : 'w.address = $1';
  return withDatabase(async (client) => {
    const row = await client.query(
      `select 1 from user_registration r join wallet w on w.user_id = r.user_id where ${where}`,
      [value],
    );
    return row.rowCount === 1;
  });
}

/** Someone who is 17 today, whatever the day: born on the first day of the year. */
function underageBirthDate(): string {
  return `01/01/${new Date().getFullYear() - 17}`;
}

test.describe.serial('an account without a registration: only the way out', () => {
  test.setTimeout(300_000);

  let page: Page;
  let main: SmokeWallet;
  let userId = '';
  let botId = '';
  let violations: string[] = [];

  /** The person of this run, who lives in Brazil. */
  const person = () => ({
    fullName: 'Pessoa de Teste Pendente',
    email: inviteEmail(),
    country: 'BR',
    birthDate: '17/05/1990',
    cpf: setting('SMOKE_PENDING_CPF'),
  });

  async function openWithdrawal() {
    await openRenewingSession(page, '/real/deposito-saque');
    await expect(page.getByTestId('real-withdraw-available')).toBeVisible({ timeout: 30_000 });
  }

  /** Confirms the open withdrawal and waits until the screen says it was confirmed and the money arrived. */
  async function withdraw(atLeast: bigint) {
    const before = await balance(main.address);
    await expect(page.getByTestId('real-withdraw-confirm-destination')).toHaveText(
      short(main.address),
    );
    // With the keyboard only (NFR9.1), as the rest of the way of the first withdrawal.
    await tabTo(page, page.getByTestId('real-withdraw-confirm-submit'));
    await page.keyboard.press('Enter');
    await expect(page.getByTestId('real-withdraw-state')).toContainText('Confirmado', {
      timeout: 120_000,
    });
    await expect(async () => {
      expect(await balance(main.address)).toBeGreaterThan(before + atLeast - FEE_MARGIN);
    }).toPass({ timeout: 60_000, intervals: [3_000] });
  }

  test.beforeAll(async ({ browser }) => {
    test.setTimeout(LOGIN_WINDOW_MS * 3 + 420_000);
    setting('SMOKE_PENDING_CPF');
    main = generateTestWallet();
    userId = await insertGuest(main);
    page = await browser.newPage();
    violations = await recordCsp(page);
    await installTestWallet(page, main);
    await signInWithinLoginLimit(page);

    // The bot wallet, with the money of the person.
    await openRenewingSession(page, '/real/ativacao');
    await expect(page.getByTestId('real-activation-consent')).toBeVisible({ timeout: 30_000 });
    await page.getByTestId('real-activation-cap').fill('1');
    await page.getByTestId('real-activation-sign').click();
    await page.getByTestId('real-activation-confirm-submit').click();
    const address = page.getByTestId('real-activation-address');
    await expect(address).toBeVisible({ timeout: 60_000 });
    const botAddress = (await address.textContent())?.trim() ?? '';
    await airdrop(main.address, 2n * LAMPORTS_PER_SOL);
    await transfer(main, botAddress, LAMPORTS_PER_SOL);
    await expect(async () => {
      await openWithdrawal();
      await expect(page.getByTestId('real-withdraw-available')).not.toHaveText('0,000000000 SOL', {
        timeout: 2_000,
      });
    }).toPass({ timeout: 120_000, intervals: [5_000] });

    // An active PAPER bot whose own filter no simulated token passes, so it has nothing to sell when it stops.
    await openRenewingSession(page, '/bots/new');
    await page.getByTestId('bot-create-MOMENTUM_VOLUME').check();
    await page.getByTestId('bot-create-name').fill('Bot do cadastro pendente');
    await page.getByTestId('bot-create-submit').click();
    await page.waitForURL((url) => /^\/bots\/new\/[0-9a-f-]{36}$/.test(url.pathname));
    await page.getByTestId('wizard-kind-CUSTOM_RULES').check();
    await page.getByTestId('wizard-add-rule').click();
    await page.getByTestId('wizard-rule-0-value').fill('999999999');
    await page.getByTestId('wizard-next-1').click();
    await page.getByTestId('wizard-next-2').click();
    await page.getByTestId('wizard-next-3').click();
    await page.getByTestId('wizard-start').click();
    await page.waitForURL((url) => /^\/bots\/[0-9a-f-]{36}$/.test(url.pathname));
    await expect(page.getByTestId('bot-state')).toHaveText('Ativo');
    botId = new URL(page.url()).pathname.split('/').pop() ?? '';

    // From here on the account looks like one from before the registration.
    await withDatabase((client) =>
      client.query('delete from user_registration where user_id = $1', [userId]),
    );
  });

  test.afterAll(async () => {
    await page?.close();
  });

  test('registration-pending: the entry opens the list of what is available, and the dashboard comes back to it', async () => {
    // A new entry, as somebody who had left: the session of the preparation is gone.
    await page.context().clearCookies();
    for (let attempt = 1; ; attempt++) {
      await page.goto('/entrar');
      await page.getByTestId('login-connect-phantom').click();
      const title = page.getByTestId('registration-title');
      const limited = page.getByText('Muitas tentativas');
      await expect(title.or(limited).first()).toBeVisible({ timeout: 30_000 });
      if (await title.isVisible()) {
        break;
      }
      expect(attempt, 'login still rate limited after three windows').toBeLessThan(3);
      await page.waitForTimeout(LOGIN_WINDOW_MS);
    }
    await expect(page).toHaveURL(/\/cadastro$/);
    await expect(page.getByTestId('registration-form')).toBeVisible();
    await expect(page.getByTestId('exit-withdraw-link')).toHaveAttribute(
      'href',
      '/real/deposito-saque',
    );

    await openRenewingSession(page, '/');
    await page.waitForURL((url) => url.pathname === '/cadastro');
    await expect(page.getByTestId('registration-title')).toBeVisible();

    await page.getByTestId('exit-bots-link').click();
    await expect(page.getByTestId('exit-nav').getByRole('link')).toHaveText([
      'Início',
      'Bots',
      'Saque',
      'Ordens',
      'Conta',
    ]);
    await expect(page.getByTestId('exit-only-notice')).toContainText(
      'Cadastro pendente: só saídas',
    );
  });

  test('registration-pending: the bot stops and a withdrawal reaches the main wallet', async () => {
    await openRenewingSession(page, '/bots');
    await page.getByTestId(`exit-bot-link-${botId}`).click();
    await expect(page.getByTestId('exit-bot-state')).toBeVisible();
    await page.getByTestId('exit-bot-stop').click();
    await expect(page.getByTestId('bot-stop-dialog')).toBeVisible();
    await page.getByTestId('bot-stop-confirm').click();
    await expect(page.getByTestId('exit-bot-state')).toHaveText('Encerrado', { timeout: 120_000 });

    await openWithdrawal();
    await expect(page.getByTestId('real-deposit')).toHaveCount(0);
    await tabTo(page, page.getByTestId('real-withdraw-amount'));
    await page.keyboard.type('0,4');
    await tabTo(page, page.getByTestId('real-withdraw-submit'));
    await page.keyboard.press('Enter');
    await withdraw((LAMPORTS_PER_SOL * 4n) / 10n);
  });

  test('registration-pending: a refusal by age is said in text and does not hold the money', async () => {
    const minor = { ...person(), birthDate: underageBirthDate() };
    await openRenewingSession(page, '/cadastro');
    await fillRegistration(page, minor);
    await page.getByTestId('registration-submit').click();
    await expect(page.getByTestId('registration-refused-reason')).toBeVisible();
    await expect(page.getByTestId('registration-no-purchases')).toBeVisible();
    expect(await registered('user_id', userId)).toBe(false);
    await expectNothingKept(page, {
      fullName: minor.fullName,
      email: minor.email,
      birthDate: minor.birthDate,
      cpf: minor.cpf,
    });

    await openWithdrawal();
    await expect(page.getByTestId('exit-only-notice')).toContainText(
      'Cadastro recusado: só saídas',
    );
    await page.getByTestId('real-withdraw-all').click();
    await withdraw(LAMPORTS_PER_SOL / 2n);
  });

  test('registration-pending: the screens fit in 360 px in the two themes, without a CSP violation', async () => {
    await page.setViewportSize({ width: 360, height: 800 });
    const screens: Array<[string, string]> = [
      ['/cadastro', 'exit-actions'],
      ['/bots', 'exit-bots-list'],
      [`/bots/${botId}`, 'exit-bot'],
      ['/real/deposito-saque', 'real-withdraw'],
      ['/real/ordens?aba=condicionais', 'real-orders-panel-conditionals'],
      ['/conta', 'data-requests-section'],
    ];
    for (const [path, content] of screens) {
      await openRenewingSession(page, path);
      await expect(page.getByTestId(content)).toBeVisible({ timeout: 30_000 });
      await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);
      for (const theme of ['light', 'dark']) {
        if (theme === 'dark') {
          await page.getByTestId('theme-toggle').click();
          await expect(page.locator('html')).toHaveClass(DARK);
        }
        expect(
          await sideScroll(page),
          `${path} scrolls to the side in ${theme}`,
        ).toBeLessThanOrEqual(0);
      }
      await page.getByTestId('theme-toggle').click();
      await expect(page.locator('html')).not.toHaveClass(DARK);
    }
    expect(violations).toEqual([]);
    await page.setViewportSize({ width: 1440, height: 900 });
  });

  test('registration-pending: the registration filled again opens the dashboard; the smoke account keeps its own', async () => {
    const who = person();
    await openRenewingSession(page, '/cadastro');
    // With the keyboard only (NFR9.1); Brazil is already chosen.
    await tabTo(page, page.getByTestId('registration-refill'));
    await page.keyboard.press('Enter');
    for (const [field, value] of [
      ['registration-full-name', who.fullName],
      ['registration-email', who.email],
      ['registration-birth-date', who.birthDate],
      ['registration-cpf', who.cpf],
    ] as const) {
      await tabTo(page, page.getByTestId(field));
      await page.keyboard.type(value);
    }
    await expect(page.getByTestId('registration-country')).toHaveValue('BR');
    await tabTo(page, page.getByTestId('registration-submit'));
    await page.keyboard.press('Enter');

    await page.waitForURL((url) => url.pathname === '/', { timeout: 30_000 });
    await expect(page.getByTestId('app-primary-nav')).toBeVisible();
    await expect(page.getByTestId('exit-only-notice')).toHaveCount(0);
    await expectNothingKept(page, {
      fullName: who.fullName,
      email: who.email,
      birthDate: who.birthDate,
      cpf: who.cpf,
    });
    expect(violations).toEqual([]);

    expect(await registered('user_id', userId)).toBe(true);
    // NFR11.5: this spec never touched the account every other spec depends on.
    expect(await registered('address', loadSmokeWallet().address)).toBe(true);
  });
});
