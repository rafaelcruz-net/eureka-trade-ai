// Test of the smoke of the commercial site (261221-site-comercial U5, Step 9). Run with:
//   node --test scripts/site/smoke.test.mjs
// A local server plays the site and the api; each case changes one answer. No access to the internet: the fetch sends
// every address to that server, which reads the original one from the header x-original.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { after, before, beforeEach, test } from 'node:test';
import { NO_PERMISSIONS, PAGE_DEADLINE_MS, readInputs, runSmoke } from './smoke.mjs';

const SITE = 'https://example.com';
const API = 'https://api.example.com';
const SHA = '3497b2bc49052f01adb93de7094a05880532222b';
const POLICY = "default-src 'self'; script-src 'self' 'sha256-YCLnGx/9jUurZb7ZCgmmON6R0YHrSwFZVMHl2BE0gVo='";
const inputs = { siteUrl: SITE, apiOrigin: API, sha: SHA, policy: POLICY };

const SECURITY = {
  'Content-Security-Policy': POLICY,
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'no-referrer',
  'Permissions-Policy': NO_PERMISSIONS,
  'Strict-Transport-Security': 'max-age=31536000',
};
const PAGE = {
  status: 200,
  headers: {
    ...SECURITY,
    'Content-Type': 'text/html; charset=utf-8',
    'Cache-Control': 'no-cache',
    'x-amz-meta-build-sha': SHA,
  },
  body: '<!doctype html><script src="/assets/client-abc.js"></script>',
};
const NOT_FOUND = { status: 404, headers: { 'Content-Type': 'text/plain; charset=utf-8' }, body: 'Not found\n' };
const REFUSED = {
  status: 400,
  headers: { 'Content-Type': 'application/problem+json', 'Access-Control-Allow-Origin': SITE },
  body: JSON.stringify({ code: 'VALIDATION_FAILED' }),
};
const to = (location) => ({ status: 301, headers: { Location: location } });

let server;
let base;
let answers;
let received;
let clock;
let logs;

/** The answers of a healthy site; a case replaces one of them, by address. */
function healthy() {
  const path = '/smoke/path?from=smoke';
  return {
    [`${SITE}/`]: PAGE,
    [`${SITE}/assets/client-abc.js`]: {
      status: 200,
      headers: {
        ...SECURITY,
        'Content-Type': 'text/javascript; charset=utf-8',
        'Cache-Control': 'public, max-age=31536000, immutable',
      },
      body: 'export {};',
    },
    [`https://www.example.com${path}`]: to(`${SITE}${path}`),
    [`http://example.com${path}`]: to(`${SITE}${path}`),
    [`http://www.example.com${path}`]: to(`https://www.example.com${path}`),
    [`${API}/api/v1/waitlist/requests`]: REFUSED,
  };
}

const io = {
  fetch: (url, options = {}) =>
    fetch(base, { ...options, headers: { ...options.headers, 'x-original': String(url) } }),
  log: (line) => logs.push(line),
  now: () => clock,
  sleep: async (ms) => {
    clock += ms;
  },
};

before(async () => {
  server = createServer((request, response) => {
    let body = '';
    request.on('data', (chunk) => (body += chunk));
    request.on('end', () => {
      const url = request.headers['x-original'];
      received.push({ url, method: request.method, headers: request.headers, body });
      const found = answers[url] ?? NOT_FOUND;
      const answer = Array.isArray(found) ? (found.length > 1 ? found.shift() : found[0]) : found;
      if (answer === 'cut') {
        request.socket.destroy();
        return;
      }
      response.writeHead(answer.status, answer.headers);
      response.end(answer.body);
    });
  });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  base = `http://127.0.0.1:${server.address().port}/`;
});

after(() => {
  server.closeAllConnections();
  server.close();
});

beforeEach(() => {
  answers = healthy();
  received = [];
  logs = [];
  clock = 0;
});

test('a healthy site passes, and the only thing sent is a request with an invalid e-mail', async () => {
  await runSmoke(inputs, io);

  assert.equal(logs.filter((line) => line.startsWith('ok: ')).length, 5);
  const posts = received.filter((call) => call.method !== 'GET');
  assert.equal(posts.length, 1);
  assert.equal(posts[0].headers.origin, SITE);
  assert.match(posts[0].headers['idempotency-key'], /^[0-9a-f-]{36}$/);
  assert.doesNotMatch(JSON.parse(posts[0].body).email, /@/);
});

test('waits for the new page to arrive, and gives up after 2 minutes', async () => {
  const old = { ...PAGE, headers: { ...PAGE.headers, 'x-amz-meta-build-sha': '0'.repeat(40) } };
  answers[`${SITE}/`] = [old, 'cut', PAGE];
  await runSmoke(inputs, io);
  assert.equal(logs.filter((line) => line.startsWith('waiting for the page')).length, 2);

  answers[`${SITE}/`] = old;
  clock = 0;
  await assert.rejects(runSmoke(inputs, io), /x-amz-meta-build-sha/);
  assert.ok(clock > 0 && clock <= PAGE_DEADLINE_MS);
});

test('refuses the page without any one of its headers', async () => {
  for (const name of [...Object.keys(SECURITY), 'Cache-Control']) {
    const headers = { ...PAGE.headers };
    delete headers[name];
    answers[`${SITE}/`] = { ...PAGE, headers };
    await assert.rejects(runSmoke(inputs, io), new RegExp(`page: header ${name} is null`, 'i'));
  }
});

test('refuses a CSP that is not the one of the build', async () => {
  answers[`${SITE}/`] = {
    ...PAGE,
    headers: { ...PAGE.headers, 'Content-Security-Policy': `${POLICY} https://cdn.example.net` },
  };
  await assert.rejects(runSmoke(inputs, io), /header content-security-policy/);
});

test('refuses a file of assets with a short cache or the wrong type, and a page without files', async () => {
  const url = `${SITE}/assets/client-abc.js`;
  const right = answers[url];
  answers[url] = { ...right, headers: { ...right.headers, 'Cache-Control': 'no-cache' } };
  await assert.rejects(runSmoke(inputs, io), /client-abc\.js: header cache-control/);
  answers[url] = { ...right, headers: { ...right.headers, 'Content-Type': 'binary/octet-stream' } };
  await assert.rejects(runSmoke(inputs, io), /client-abc\.js: header content-type/);
  answers[`${SITE}/`] = { ...PAGE, body: '<!doctype html>' };
  await assert.rejects(runSmoke(inputs, io), /names no file of \/assets\//);
});

test('refuses a public csp.json and an error of S3', async () => {
  answers[`${SITE}/csp.json`] = { status: 200, headers: {}, body: '{}' };
  await assert.rejects(runSmoke(inputs, io), /\/csp\.json: answered 200, expected 404/);
  answers[`${SITE}/csp.json`] = { status: 404, headers: {}, body: '<Error><Code>AccessDenied</Code></Error>' };
  await assert.rejects(runSmoke(inputs, io), /\/csp\.json: the 404 has another text/);
});

test('refuses a www that answers, loses the path or leaves the domain', async () => {
  const www = 'https://www.example.com/smoke/path?from=smoke';
  answers[www] = PAGE;
  await assert.rejects(runSmoke(inputs, io), /www\.example\.com.*answered 200, expected 301/);
  answers[www] = to(`${SITE}/`);
  await assert.rejects(runSmoke(inputs, io), /https:\/\/example\.com\/: answered 200, expected 301/);
  answers[www] = to(www);
  await assert.rejects(runSmoke(inputs, io), /did not reach .* in 3 redirects/);
  answers[www] = to('https://example.net/smoke/path?from=smoke');
  await assert.rejects(runSmoke(inputs, io), /goes to another domain/);
});

test('says with its own message that the route is off or that the runner hit the limit', async () => {
  const url = `${API}/api/v1/waitlist/requests`;
  answers[url] = { status: 404, headers: {}, body: '{}' };
  await assert.rejects(runSmoke(inputs, io), /the route is off \(MEMETRADE_WAITLIST_ENABLED\)/);
  answers[url] = { status: 429, headers: {}, body: '{}' };
  await assert.rejects(runSmoke(inputs, io), /the limit per IP of the runner/);
});

test('refuses the CORS of another origin and any other answer of the api', async () => {
  const url = `${API}/api/v1/waitlist/requests`;
  answers[url] = { ...REFUSED, headers: { ...REFUSED.headers, 'Access-Control-Allow-Origin': 'https://example.net' } };
  await assert.rejects(runSmoke(inputs, io), /invite: header access-control-allow-origin/);
  answers[url] = { ...REFUSED, status: 202 };
  await assert.rejects(runSmoke(inputs, io), /answered 202 VALIDATION_FAILED, expected 400/);
  answers[url] = { ...REFUSED, body: 'not json' };
  await assert.rejects(runSmoke(inputs, io), /answered 400 without a code/);
  answers[url] = 'cut';
  await assert.rejects(runSmoke(inputs, io), /POST .*waitlist\/requests: no answer/);
});

test('refuses wrong inputs before any request', () => {
  const env = { SITE_URL: SITE, SITE_API_ORIGIN: API, SITE_SHA: SHA, SITE_CSP: POLICY };
  assert.deepEqual(readInputs(env), inputs);
  for (const [name, value] of [
    ['SITE_URL', 'http://example.com'],
    ['SITE_URL', 'https://example.com/'],
    ['SITE_URL', 'https://www.example.com'],
    ['SITE_API_ORIGIN', ''],
    ['SITE_SHA', 'main'],
    ['SITE_CSP', ''],
  ]) {
    assert.throws(() => readInputs({ ...env, [name]: value }), new RegExp(name));
  }
});

test('expects the Permissions-Policy of the local server', () => {
  const source = readFileSync(new URL('../../apps/site/scripts/site-server.ts', import.meta.url), 'utf8');
  const list = source.match(/NO_PERMISSIONS = \[([\s\S]*?)\]/)[1];
  const features = [...list.matchAll(/'([a-z-]+)'/g)].map((match) => `${match[1]}=()`);
  assert.equal(NO_PERMISSIONS, features.join(', '));
});
