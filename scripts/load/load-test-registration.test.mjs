// Test of the registration of the load scenarios (261229-cadastro-usuario U1, Step 23; BR8.2, BR8.3). Run with:
//   node --test scripts/load/load-test-registration.test.mjs
// No network: the fetch and the clock are doubles; invented people only.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import {
  brazil,
  inviteEmail,
  openAndCheck,
  portugal,
  registrationStatement,
  syntheticCpf,
} from './registration.mjs';

const script = readFileSync(new URL('./load-test.mjs', import.meta.url), 'utf8');

/** The two routes of the entry; the check takes `checkMs` of the clock. */
function fakeApi({ open = 200, registrationRequired = true, check = 204, checkMs = 120 } = {}) {
  let clock = 0;
  const calls = [];
  return {
    calls,
    apiBase: 'http://127.0.0.1:8080',
    now: () => clock,
    fetch: async (url, init = {}) => {
      calls.push({ url, init });
      if (init.method !== 'POST') {
        clock += 1_000;
        return { status: open, json: async () => ({ registrationRequired }) };
      }
      clock += checkMs;
      return { status: check, json: async () => ({}) };
    },
  };
}

test('every synthetic CPF has 11 digits, right check digits and belongs to one person only', () => {
  const numbers = Array.from({ length: 200 }, (_, n) => syntheticCpf(n));
  assert.equal(new Set(numbers).size, 200);
  assert.deepEqual(numbers, Array.from({ length: 200 }, (_, n) => syntheticCpf(n)), 'the seed is fixed');
  for (const cpf of numbers) {
    assert.match(cpf, /^\d{11}$/);
    for (const size of [9, 10]) {
      const sum = [...cpf.slice(0, size)].reduce((total, digit, i) => total + Number(digit) * (size + 1 - i), 0);
      assert.equal(Number(cpf[size]), ((sum * 10) % 11) % 10);
    }
  }
  assert.throws(() => syntheticCpf(-1), /starts at 0/);
  assert.throws(() => syntheticCpf(1.5), /starts at 0/);
});

test('people in Brazil carry a CPF, people in Portugal none, both with the e-mail of the seeded invitations', () => {
  assert.equal(inviteEmail({}), 'convite@example.test');
  assert.equal(inviteEmail({ SMOKE_INVITE_EMAIL: 'outro@example.test' }), 'outro@example.test');
  const inBrazil = brazil(3, 'convite@example.test');
  assert.deepEqual([inBrazil.country, inBrazil.cpf], ['BR', syntheticCpf(3)]);
  const inPortugal = portugal('convite@example.test');
  assert.equal(inPortugal.country, 'PT');
  assert.equal('cpf' in inPortugal, false);
  assert.equal(inPortugal.email, inBrazil.email);
  const statement = registrationStatement('u', 't', 'convite@example.test');
  assert.deepEqual(statement.values.slice(0, 2), ['u', 't']);
  assert.doesNotMatch(statement.text, /@|cpf/, 'values are parameters, and there is no CPF');
});

test('the entry opens the invitation, checks the form and times the check only', async () => {
  const io = fakeApi();
  const registration = brazil(1);

  assert.equal(await openAndCheck(io, 'code/a', registration), 0.12);

  assert.deepEqual(
    io.calls.map((call) => call.url),
    [
      'http://127.0.0.1:8080/api/v1/invites/code%2Fa',
      'http://127.0.0.1:8080/api/v1/invites/code%2Fa/registration-check',
    ],
  );
  assert.ok(io.calls[1].init.headers['Idempotency-Key']);
  assert.deepEqual(JSON.parse(io.calls[1].init.body), registration);
});

test('a refusal at any point stops the scenario with the status and without a value of the person', async () => {
  const registration = brazil(2);
  for (const [api, expected] of [
    [fakeApi({ open: 404 }), /could not be opened \(404\)/],
    [fakeApi({ registrationRequired: false }), /does not ask for the registration/],
    [fakeApi({ check: 429 }), /failed with 429/],
    [fakeApi({ check: 503 }), /failed with 503/],
  ]) {
    await assert.rejects(openAndCheck(api, 'code', registration), (failure) => {
      assert.match(failure.message, expected);
      for (const value of [registration.cpf, registration.email, registration.fullName]) {
        assert.equal(failure.message.includes(value), false);
      }
      return true;
    });
  }
});

test('u3 checks before it creates, with one CPF per person, and gates both times at 500 ms', () => {
  const u3 = script.slice(script.indexOf('async function runU3()'), script.indexOf("if (SCENARIO === 'u3')"));
  const checked = u3.indexOf('openAndCheck(io, person.code, person.registration)');
  const created = u3.indexOf('createAccount(code, u3Wallet(), termsVersion, registration)');
  assert.ok(checked > 0 && created > checked, 'the check comes before the creation');
  assert.match(u3, /registration: brazil\(n\)/);
  assert.match(u3, /registrationCheck: percentile95\(checks\)/);
  assert.match(script, /U3_LIMITS_S = \{ registrationCheck: REGISTRATION_LIMIT_S, verifyWithInvite: 0\.5,/);
  assert.match(script, /createAccount\(code, wallet, termsVersion, registration = portugal\(\)\)/);
});
