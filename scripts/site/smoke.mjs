// Smoke of the commercial site on the air (261221-site-comercial U5; security-design.md SD-5, NFR10.7). Runs in the job
// "smoke" of site-publish.yml, or by hand:
//   SITE_URL=https://<domain> SITE_API_ORIGIN=https://api.<domain> SITE_SHA=<sha> SITE_CSP="<policy>" node scripts/site/smoke.mjs
// It stops at the first wrong check, with its reason. No package, no credential. The only thing it sends is a request
// for an invite with an invalid e-mail on purpose: the api records nothing and the call spends one of the 5 attempts per
// minute of the runner. The functions take their I/O as arguments, so scripts/site/smoke.test.mjs runs them locally.
import { randomUUID } from 'node:crypto';
import { pathToFileURL } from 'node:url';

export const PAGE_DEADLINE_MS = 120_000;
export const PAGE_PAUSE_MS = 5_000;
const REQUEST_TIMEOUT_MS = 10_000;
const MAX_HOPS = 3;

const LONG_CACHE = 'public, max-age=31536000, immutable';
/** The types of apps/site/scripts/site-server.ts. */
const TYPES = {
  html: 'text/html; charset=utf-8',
  js: 'text/javascript; charset=utf-8',
  css: 'text/css; charset=utf-8',
  svg: 'image/svg+xml',
  woff2: 'font/woff2',
};
/** The list of apps/site/scripts/site-server.ts. */
export const NO_PERMISSIONS = [
  'accelerometer',
  'camera',
  'display-capture',
  'geolocation',
  'gyroscope',
  'magnetometer',
  'microphone',
  'midi',
  'payment',
  'usb',
]
  .map((feature) => `${feature}=()`)
  .join(', ');

/** Reads and checks the four inputs; none is a secret. */
export function readInputs(env) {
  const origin = (name) => {
    const value = env[name] ?? '';
    if (!URL.canParse(value) || new URL(value).origin !== value || !value.startsWith('https://')) {
      throw new Error(`${name} must be an https origin with no path, such as https://example.com`);
    }
    return value;
  };
  const siteUrl = origin('SITE_URL');
  if (siteUrl.startsWith('https://www.')) {
    throw new Error('SITE_URL must be the root domain, without www');
  }
  const apiOrigin = origin('SITE_API_ORIGIN');
  const sha = env.SITE_SHA ?? '';
  if (!/^[0-9a-f]{40}$/.test(sha)) {
    throw new Error('SITE_SHA must be the full 40-character commit SHA');
  }
  const policy = env.SITE_CSP ?? '';
  if (policy === '') {
    throw new Error('SITE_CSP must be the policy of the csp.json of the build');
  }
  return { siteUrl, apiOrigin, sha, policy };
}

function expectHeaders(response, expected, where) {
  for (const [name, value] of Object.entries(expected)) {
    const found = response.headers.get(name);
    if (found !== value) {
      throw new Error(`${where}: header ${name} is ${JSON.stringify(found)}, expected ${JSON.stringify(value)}`);
    }
  }
}

function expectStatus(response, status, where) {
  if (response.status !== status) {
    throw new Error(`${where}: answered ${response.status}, expected ${status}`);
  }
}

async function request(io, url, options = {}) {
  try {
    return await io.fetch(url, { redirect: 'manual', signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS), ...options });
  } catch (cause) {
    const reason = cause?.cause?.code ?? cause?.name ?? 'unknown error';
    throw new Error(`${options.method ?? 'GET'} ${url}: no answer (${reason})`, { cause });
  }
}

/** 1. The page of this commit, with every header. The new page may take a while to arrive, so it tries for 2 minutes. */
async function checkPage({ siteUrl, sha, policy }, io) {
  const deadline = io.now() + PAGE_DEADLINE_MS;
  for (;;) {
    try {
      const response = await request(io, `${siteUrl}/`);
      expectStatus(response, 200, 'page');
      expectHeaders(
        response,
        {
          'content-security-policy': policy,
          'x-content-type-options': 'nosniff',
          'referrer-policy': 'no-referrer',
          'permissions-policy': NO_PERMISSIONS,
          'strict-transport-security': 'max-age=31536000',
          'content-type': TYPES.html,
          'cache-control': 'no-cache',
          'x-amz-meta-build-sha': sha,
        },
        'page',
      );
      return await response.text();
    } catch (failure) {
      if (io.now() + PAGE_PAUSE_MS > deadline) {
        throw failure;
      }
      io.log(`waiting for the page: ${failure.message}`);
      await io.sleep(PAGE_PAUSE_MS);
    }
  }
}

/** 2. One file the page names, with the long cache and its type. */
async function checkAsset({ siteUrl }, io, html) {
  const path = html.match(/(?:src|href)="(\/assets\/[^"]+)"/)?.[1];
  if (!path) {
    throw new Error('page: names no file of /assets/');
  }
  const type = TYPES[path.split('.').pop()];
  if (!type) {
    throw new Error(`${path}: unknown type of file`);
  }
  const response = await request(io, `${siteUrl}${path}`);
  expectStatus(response, 200, path);
  expectHeaders(response, { 'content-type': type, 'cache-control': LONG_CACHE, 'x-content-type-options': 'nosniff' }, path);
  await response.arrayBuffer();
}

/** 3. csp.json is not public, and a path that does not exist shows no error of S3. */
async function checkMissing({ siteUrl, sha }, io) {
  for (const path of ['/csp.json', `/smoke-${sha.slice(0, 12)}`]) {
    const response = await request(io, `${siteUrl}${path}`);
    expectStatus(response, 404, path);
    if ((await response.text()).trim() !== 'Not found') {
      throw new Error(`${path}: the 404 has another text than "Not found"`);
    }
  }
}

/** 4. www and http end at the root domain, with the same path and query. */
async function checkRedirects({ siteUrl }, io) {
  const host = new URL(siteUrl).host;
  const path = '/smoke/path?from=smoke';
  const target = `${siteUrl}${path}`;
  for (const start of [`https://www.${host}${path}`, `http://${host}${path}`, `http://www.${host}${path}`]) {
    let url = start;
    for (let hop = 0; url !== target; hop++) {
      if (hop === MAX_HOPS) {
        throw new Error(`${start}: did not reach ${target} in ${MAX_HOPS} redirects`);
      }
      const response = await request(io, url);
      expectStatus(response, 301, url);
      const location = response.headers.get('location');
      if (!location || !URL.canParse(location, url)) {
        throw new Error(`${url}: redirect without a valid address`);
      }
      const next = new URL(location, url).href;
      if (![host, `www.${host}`].includes(new URL(next).host)) {
        throw new Error(`${start}: goes to another domain (${next})`);
      }
      url = next;
    }
  }
}

/** 5. The form reaches the api: an invalid e-mail is refused by the route itself, with the CORS of the site. */
async function checkInvite({ siteUrl, apiOrigin }, io) {
  const response = await request(io, `${apiOrigin}/api/v1/waitlist/requests`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': randomUUID(), Origin: siteUrl },
    body: JSON.stringify({ email: 'smoke-without-at-sign' }),
  });
  if (response.status === 404) {
    throw new Error('invite: 404, the route is off (MEMETRADE_WAITLIST_ENABLED); turn it on and deploy the api first');
  }
  if (response.status === 429) {
    throw new Error('invite: 429, the limit per IP of the runner; wait 1 minute and run only this job again');
  }
  const body = await response.json().catch(() => null);
  if (response.status !== 400 || body?.code !== 'VALIDATION_FAILED') {
    throw new Error(`invite: answered ${response.status} ${body?.code ?? 'without a code'}, expected 400 VALIDATION_FAILED`);
  }
  expectHeaders(response, { 'access-control-allow-origin': siteUrl }, 'invite');
}

/** Runs every check in order; throws at the first wrong one. */
export async function runSmoke(inputs, io) {
  const html = await checkPage(inputs, io);
  io.log('ok: page of this commit with every header');
  await checkAsset(inputs, io, html);
  io.log('ok: file of /assets/ with long cache');
  await checkMissing(inputs, io);
  io.log('ok: csp.json and an unknown path are 404');
  await checkRedirects(inputs, io);
  io.log('ok: www and http lead to the root domain');
  await checkInvite(inputs, io);
  io.log('ok: the form reaches the api');
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    await runSmoke(readInputs(process.env), {
      fetch,
      log: console.log,
      now: Date.now,
      sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
    });
    console.log('site_smoke_passed');
  } catch (failure) {
    console.error(`site_smoke_failed: ${failure.message}`);
    process.exitCode = 1;
  }
}
