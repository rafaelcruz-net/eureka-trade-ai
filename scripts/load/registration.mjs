// The registration of the load scenarios that create an account (261229-cadastro-usuario U1; BR8.1 to BR8.3; PD-4).
// Every invitation seeded in the test profile is tied to one synthetic e-mail (SMOKE_INVITE_EMAIL), and the api of the
// load runs with the registration on, so an account is only created with a registration of that e-mail.
//   - LOAD_SCENARIO=u3 uses people who live in Brazil, each with a synthetic CPF of its own: open the invitation, check
//     the form, create the account (p95 of the check and of the creation at most 500 ms, NFR7.1 and NFR7.2).
//   - every other scenario uses people who live in Portugal, without a CPF.
// The functions take their I/O as arguments, so scripts/load/load-test-registration.test.mjs runs them without a
// network. Only invented people: the CPF comes from a fixed seed, the same as the test helper of the api
// (testsupport/TestCpfs.java). No value of a registration is ever written to a message or to a report.
import { randomUUID } from 'node:crypto';

export const REGISTRATION_LIMIT_S = 0.5;
export const FULL_NAME = 'Pessoa de Teste';
export const BIRTH_DATE = '1990-05-17';

const CPF_TOTAL = 1_000_000_000;
const CPF_SEED = 261_229_001;
const CPF_STEP = 618_033_989;

/** The e-mail of every seeded invitation: the one of the test overlay, or its default. */
export function inviteEmail(env = process.env) {
  return env.SMOKE_INVITE_EMAIL || 'convite@example.test';
}

function checkDigit(digits) {
  let sum = 0;
  for (let i = 0; i < digits.length; i += 1) sum += Number(digits[i]) * (digits.length + 1 - i);
  const rest = sum % 11;
  return rest < 2 ? 0 : 11 - rest;
}

/** The synthetic CPF number `n` (11 digits, check digits right); two numbers never give the same one. */
export function syntheticCpf(n) {
  if (!Number.isInteger(n) || n < 0) throw new Error('the number of a synthetic CPF starts at 0');
  const base = String((CPF_SEED + CPF_STEP * n) % CPF_TOTAL).padStart(9, '0');
  const first = checkDigit(base);
  return `${base}${first}${checkDigit(`${base}${first}`)}`;
}

/** Someone who lives in Brazil, with the CPF number `n`. */
export function brazil(n, email = inviteEmail()) {
  return { fullName: FULL_NAME, email, country: 'BR', birthDate: BIRTH_DATE, cpf: syntheticCpf(n) };
}

/** Someone who lives in Portugal, without a CPF. */
export function portugal(email = inviteEmail()) {
  return { fullName: FULL_NAME, email, country: 'PT', birthDate: BIRTH_DATE };
}

/** The registration of an account created by SQL (Portugal, no CPF); parameterised, values are never inlined. */
export function registrationStatement(userId, tenantId, email = inviteEmail()) {
  return {
    text:
      'insert into user_registration' +
      ' (user_id, tenant_id, full_name, email, country, birth_date, created_at, updated_at)' +
      " values ($1, $2, $3, $4, 'PT', $5, now(), now())",
    values: [userId, tenantId, FULL_NAME, email, BIRTH_DATE],
  };
}

/**
 * The first two steps of the entry, as the screen does: open the invitation, which must ask for the registration, and
 * check the form. Returns the time of the check only, in seconds. Any other answer stops the scenario with the status,
 * never with a value of the person.
 */
export async function openAndCheck(io, code, registration) {
  const path = `${io.apiBase}/api/v1/invites/${encodeURIComponent(code)}`;
  const opened = await io.fetch(path);
  if (opened.status !== 200) throw new Error(`the invitation could not be opened (${opened.status})`);
  const invite = await opened.json();
  if (invite.registrationRequired !== true) throw new Error('the invitation does not ask for the registration');
  const started = io.now();
  const checked = await io.fetch(`${path}/registration-check`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': randomUUID() },
    body: JSON.stringify(registration),
  });
  const seconds = (io.now() - started) / 1000;
  if (checked.status !== 204) throw new Error(`the check of the registration failed with ${checked.status}`);
  return seconds;
}
