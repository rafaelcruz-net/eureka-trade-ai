// Test of the load scenario "waitlist" of 261221-site-comercial U1 (Step 22). Run with:
//   node --test scripts/load/load-test-waitlist.test.mjs
// No network: the fetch, the metrics, the clock and the sleep are doubles; synthetic values only.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import {
  assertLocal,
  emailOf,
  percentile95,
  runWaitlist,
  VISITS_ROUTE,
  visitsFailures,
  WAITLIST_LIMITS,
  waitlistFailures,
  waitlistMarkdown,
  waitlistReading,
} from './waitlist.mjs';

const METRICS = (purged, wait = 0.01) => `# HELP waitlist_purged_total x
waitlist_purged_total ${purged}
hikaricp_connections_acquire_seconds_max{pool="memetrade-pool"} ${wait}
hikaricp_connections_acquire_seconds_max{pool="another"} 9.0
`;
const MACHINE = { maxMemoryMb: { api: 700, postgres: 300 }, gcPauseMaxSeconds: 0.05, maxHeapMb: 310 };

/** A virtual clock with a timer queue: time moves only when every pending person waits. */
function virtualIo({
  latency = 50,
  status = () => 202,
  fail = () => false,
  metrics = METRICS,
  // U6: the visits have their own answers, apart from the requests, and the api counts every 204.
  visitLatency = latency,
  visitStatus = () => 204,
  visitFail = () => false,
  lost = 0,
} = {}) {
  let now = Date.parse('2026-12-21T12:00:00Z');
  const start = now;
  const timers = [];
  let scheduled = false;
  function advance() {
    if (scheduled) return;
    scheduled = true;
    setImmediate(() => {
      scheduled = false;
      if (timers.length === 0) return;
      timers.sort((a, b) => a.at - b.at);
      const next = timers.shift();
      now = Math.max(now, next.at);
      next.resolve();
      advance();
    });
  }
  const sleep = (ms) =>
    new Promise((resolve) => {
      timers.push({ at: now + ms, resolve });
      advance();
    });
  const calls = [];
  const visits = [];
  const warnings = [];
  let keys = 0;
  let counted = 1_000;
  async function visit(url, init) {
    const number = visits.push({ url, ...init });
    if (visitFail(number)) throw new TypeError('failed');
    await sleep(visitLatency);
    const answer = visitStatus(number);
    if (answer === 204 && number > lost) counted += 1;
    return { status: answer, arrayBuffer: async () => new ArrayBuffer(0) };
  }
  return {
    visits,
    calls,
    warnings,
    io: {
      apiBase: 'http://127.0.0.1:8080',
      siteOrigin: 'http://localhost:3002',
      run: 'r1',
      now: () => now,
      sleep,
      uuid: () => `key-${++keys}`,
      metrics: async () => `${metrics(now === start ? 0 : 240)}site_visits_total{outcome="counted"} ${counted}.0
site_visits_total{outcome="robot"} 7.0
`,
      watch: async () => MACHINE,
      warn: (line) => warnings.push(line),
      fetch: async (url, init) => {
        if (url.endsWith(VISITS_ROUTE)) return visit(url, init);
        const call = { url, headers: init.headers, email: JSON.parse(init.body).email };
        const number = calls.push(call);
        if (fail(number)) throw new TypeError(`failed for ${call.email}`);
        await sleep(latency);
        return { status: status(number), arrayBuffer: async () => new ArrayBuffer(0) };
      },
    },
  };
}

test('1 send in every 5 repeats the e-mail before it, all of the reserved domain', () => {
  const emails = Array.from({ length: 10 }, (_, step) => emailOf('r', 3, step));
  assert.equal(new Set(emails).size, 8);
  assert.equal(emails[4], emails[3]);
  assert.equal(emails[9], emails[8]);
  assert.ok(emails.every((email) => email.endsWith('@example.com')));
  assert.notEqual(emailOf('r', 1, 0), emailOf('r', 2, 0));
});

test('20 people send every 2 s to the route, each send with its own key, and the run passes', async () => {
  const { io, calls } = virtualIo();
  const report = await runWaitlist({ users: 20, durationS: 60, io });
  assert.equal(calls.length, 20 * 30);
  assert.equal(new Set(calls.map((call) => call.headers['Idempotency-Key'])).size, calls.length);
  assert.ok(calls.every((call) => call.url === 'http://127.0.0.1:8080/api/v1/waitlist/requests'));
  assert.ok(calls.every((call) => call.headers.Origin === 'http://localhost:3002'));
  assert.equal(new Set(calls.map((call) => call.email)).size, (calls.length * 4) / 5);
  assert.deepEqual(report.failures, []);
  assert.equal(report.passed, true);
  assert.equal(report.p95Ms, 50);
  assert.equal(report.purged, 240);
  assert.equal(report.connectionWaitSeconds, 0.01);
});

test('the limits are the ones of the design', () => {
  assert.deepEqual(WAITLIST_LIMITS, { p95Ms: 1_000, memoryMb: 900, connectionWaitSeconds: 2 });
});

test('each missed target fails the run with its name', () => {
  const good = {
    p95Ms: 1_000,
    otherStatuses: 0,
    networkErrors: 0,
    maxMemoryMb: { api: 899 },
    connectionWaitSeconds: 2,
    purged: 1,
    metricErrors: 0,
  };
  assert.deepEqual(waitlistFailures(good), []);
  const cases = [
    [{ p95Ms: 1_001 }, 'p95'],
    [{ p95Ms: null }, 'no sample'],
    [{ otherStatuses: 1 }, 'answer other than 202'],
    [{ networkErrors: 1 }, 'request failed'],
    [{ maxMemoryMb: { api: 899, postgres: 900 } }, 'memory of postgres'],
    [{ maxMemoryMb: {} }, 'no memory reading'],
    [{ connectionWaitSeconds: 2.01 }, 'wait for a connection'],
    [{ connectionWaitSeconds: null }, 'no connection reading'],
    [{ purged: 0 }, 'no request deleted by the purge during the sends'],
    [{ metricErrors: 1 }, 'metrics could not be read'],
  ];
  for (const [change, reason] of cases) {
    assert.deepEqual(waitlistFailures({ ...good, ...change }), [reason]);
  }
});

test('a refusal and a lost request fail the run, and no line carries an e-mail', async () => {
  const { io, warnings } = virtualIo({ status: (n) => (n === 3 ? 429 : 202), fail: (n) => n === 5 });
  const report = await runWaitlist({ users: 2, durationS: 20, io });
  assert.deepEqual(report.failures, ['answer other than 202', 'request failed']);
  assert.equal(report.passed, false);
  assert.equal(warnings.length, 2);
  assert.doesNotMatch(warnings.join('\n') + JSON.stringify(report) + waitlistMarkdown(report), /@/);
});

test('a purge that deleted nothing during the sends fails the run', async () => {
  const { io } = virtualIo({ metrics: () => METRICS(1_200) });
  const report = await runWaitlist({ users: 1, durationS: 10, io });
  assert.deepEqual(report.failures, ['no request deleted by the purge during the sends']);
});

test('the readings come from the main pool and the p95 is the nearest rank', () => {
  assert.deepEqual(waitlistReading(METRICS(7, 0.5)), { purged: 7, connectionWaitSeconds: 0.5 });
  assert.equal(percentile95([]), null);
  assert.equal(percentile95(Array.from({ length: 100 }, (_, i) => i + 1)), 95);
});

test('it never targets another host', async () => {
  assert.throws(() => assertLocal('https://api.example.com'), /only targets localhost/);
  const { io, calls } = virtualIo();
  await assert.rejects(runWaitlist({ io: { ...io, apiBase: 'https://api.example.com' } }), /only targets localhost/);
  assert.equal(calls.length, 0);
});

test('the report in Portuguese has the result, the limits and what is only recorded', async () => {
  const { io } = virtualIo();
  const text = waitlistMarkdown(await runWaitlist({ users: 1, durationS: 10, io }));
  assert.match(text, /Resultado: \*\*aprovado\*\*/);
  assert.match(text, /\| 50 ms \| 1000 ms \|/);
  assert.match(text, /contêiner `postgres` \| 300 MB \| menos de 900 MB/);
  assert.match(text, /pausa do coletor \(só registro\) \| 0\.050 s/);
});

// 261221-site-comercial U6, Step 10 (performance-design.md PD-4): the count of visits in the same scenario.
test('each person also sends one visit every 2 s, as a common browser, without a body and with its own key', async () => {
  const { io, calls, visits } = virtualIo();
  const report = await runWaitlist({ users: 20, durationS: 60, io });
  assert.equal(visits.length, calls.length);
  assert.equal(visits.length, 20 * 30);
  for (const visit of visits) {
    assert.equal(visit.url, 'http://127.0.0.1:8080/api/v1/site/visits');
    assert.equal(visit.method, 'POST');
    assert.equal(visit.body, undefined);
    assert.deepEqual(Object.keys(visit.headers).sort(), ['Idempotency-Key', 'Origin', 'User-Agent']);
    assert.match(visit.headers['User-Agent'], /^Mozilla\/5\.0 /);
    assert.doesNotMatch(visit.headers['User-Agent'], /bot|crawler|spider|headless/i);
  }
  assert.equal(new Set(visits.map((visit) => visit.headers['Idempotency-Key'])).size, visits.length);
  assert.equal(report.passed, true);
  assert.deepEqual(report.visits, { sends: 600, p95Ms: 50, answered: 600, otherStatuses: 0, networkErrors: 0, counted: 600 });
  assert.match(waitlistMarkdown(report), /\| Visitas contadas pela API \| 600 \| 600 \(respostas 204\) \|/);
});

test('each missed target of the visits fails the run with its name', () => {
  const good = { p95Ms: 1_000, answered: 10, otherStatuses: 0, networkErrors: 0, counted: 10 };
  assert.deepEqual(visitsFailures(good), []);
  const cases = [
    [{ p95Ms: 1_001 }, 'p95 of the visits'],
    [{ p95Ms: null }, 'no sample of the visits'],
    [{ otherStatuses: 1 }, 'answer to a visit other than 204'],
    [{ networkErrors: 1 }, 'visit failed'],
    [{ counted: 9 }, 'visits counted other than the answers 204'],
    [{ counted: 11 }, 'visits counted other than the answers 204'],
  ];
  for (const [change, reason] of cases) {
    assert.deepEqual(visitsFailures({ ...good, ...change }), [reason]);
  }
});

test('slow, refused and lost visits fail the run by themselves, with the requests all right', async () => {
  const slow = await runWaitlist({ users: 1, durationS: 10, io: virtualIo({ visitLatency: 1_500 }).io });
  assert.deepEqual(slow.failures, ['p95 of the visits']);
  const { io, warnings } = virtualIo({ visitStatus: (n) => (n === 2 ? 429 : 204), visitFail: (n) => n === 3 });
  const refused = await runWaitlist({ users: 1, durationS: 20, io });
  assert.deepEqual(refused.failures, ['answer to a visit other than 204', 'visit failed']);
  assert.deepEqual(warnings, ['visit answer 429', 'visit failed: TypeError']);
});

test('a visit answered with 204 that the api did not count fails the run', async () => {
  const report = await runWaitlist({ users: 1, durationS: 10, io: virtualIo({ lost: 1 }).io });
  assert.deepEqual(report.failures, ['visits counted other than the answers 204']);
  assert.equal(report.visits.answered - report.visits.counted, 1);
});

test('the script seeds only this scenario and waits for the line of the seed before the sends', () => {
  const script = readFileSync(new URL('../load-test.sh', import.meta.url), 'utf8');
  assert.match(script, /LOADTEST_WAITLIST_SEED:-100000/);
  assert.match(script, /\[ "\$LOAD_SCENARIO" = "waitlist" \] \|\| export LOADTEST_WAITLIST_SEED=0/);
  const wait = script.indexOf('waitlist_load_seed_completed');
  assert.ok(wait > script.indexOf('up -d --build --wait'));
  assert.ok(wait < script.indexOf('node scripts/load/load-test.mjs'));
});
