import { randomUUID } from 'node:crypto';
import { Client } from 'pg';
import { personInPortugal } from './registration';
import type { SmokeWallet } from './test-wallet';

/**
 * 261229-cadastro-usuario U6 and U7: an account of its own for a spec, and where a value is in the database. Taken out of
 * e2e/registration-care when e2e/registration-block needed the same.
 */

/** The version in force of the test catalog, and the one the REAL requires (memetrade.real.required-terms-version). */
const ACCEPTED_VERSIONS = ['v2', 'v5'];

/** A setting that scripts/verify.sh exports. */
export function setting(name: string): string {
  const value = process.env[name];
  if (!value) {
    throw new Error(`${name} is not set (scripts/verify.sh exports it)`);
  }
  return value;
}

export async function withDatabase<T>(work: (client: Client) => Promise<T>): Promise<T> {
  const client = new Client({ connectionString: setting('DATABASE_URL') });
  await client.connect();
  try {
    return await work(client);
  } finally {
    await client.end();
  }
}

/** A person already inside, born by SQL: both acceptances and an invented registration abroad, without a CPF. */
export async function insertGuest(wallet: SmokeWallet, tenantName: string): Promise<string> {
  const tenantId = randomUUID();
  const userId = randomUUID();
  const person = personInPortugal();
  await withDatabase(async (client) => {
    await client.query('begin');
    await client.query(
      `insert into tenant (tenant_id, name, status, created_at)
       values ($1, $2, 'ACTIVE', now())`,
      [tenantId, tenantName],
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
export async function tablesWith(value: string): Promise<string[]> {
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
