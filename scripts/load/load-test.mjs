// Local load test (U1 NFR3.1, U4 cicd-pipeline.md). 20 virtual users, one action every 2 s, for DURATION_S seconds.
//   LOAD_SCENARIO=u1     login challenges, verifications and the list without filters; every p95 at most 300 ms.
//   LOAD_SCENARIO=u4     plus the list with varied filters and orders (p95 at most 1 s, NFR3.1) and the assessment
//                        detail (p95 at most 500 ms, NFR3.2); the U1 limit of 300 ms stays on challenge and verify.
//   LOAD_SCENARIO=u3     (U3 NFR3.1, NFR3.2) one invitation per user from SMOKE_INVITE_CODES and one wallet per user
//                        generated here: 20 simultaneous verifications with an invitation (p95 at most 500 ms, timed
//                        per request because the route also serves sign-ins without invitation), then DURATION_S of
//                        invitation lookups and Account screens (server p95 at most 300 ms each) and no 429.
//                        261229-cadastro-usuario U1 (NFR7.1 to NFR7.5): before the verification each person opens the
//                        invitation and the 20 check their registration at the same time (p95 at most 500 ms, timed
//                        per request); the creation carries it, with one synthetic CPF per person.
//   LOAD_SCENARIO=growth the U4 actions with 10000 tokens per source: recorded only, never failed (NFR3.5, before G1).
// Server-side p95 per route comes from the Prometheus histogram on the management port. During the run the script
// also reads hikaricp_connections_pending every 5 s (fails when above 0 for more than 10 s in a row), the memory of
// the api and postgres containers (fails above 900 MB) and, at the end, the plan of the history query (fails on a
// Seq Scan on observation_sample, NFR2.6). Never targets anything but localhost; synthetic values only.
import { execFile } from 'node:child_process';
import { createPrivateKey, generateKeyPairSync, randomBytes, randomUUID, sign } from 'node:crypto';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { promisify } from 'node:util';
import { parseU6Sample, U6_SAMPLE_SQL, u6PlanQueries } from './u6-plans.mjs';
import {
  evaluateP95,
  evaluateWindowFailures,
  parseEvaluateSamples,
  U6_EVALUATE_LIMITS,
  U6_EVALUATE_METHOD,
} from './u6-evaluate.mjs';
import { expectedU5Slices, u5SlicesSql } from './u5-slices.mjs';
import { u5DecisionsLine, u5Failures } from './u5-failures.mjs';
import {
  U5_DASHBOARD_ROUTES,
  U5_DASHBOARD_SEED_COUNT_SQL,
  U5_PAPER_FILLS_PER_BOT,
  U5_PNL_SAMPLE_SQL,
  U5_PNL_SEED_COUNT_SQL,
  U5_REAL_ORDERS_PER_BOT,
  U5_SNAPSHOT_HOURS,
  u5DashboardCalls,
  u5DashboardSeedOf,
  u5GcOf,
  u5MarkedAccountsSql,
  u5PaperCountPlanSql,
  u5PaperFillsSql,
  u5PnlCalls,
  u5PnlSampleOf,
  u5PnlSeedOf,
  u5RealOrdersSql,
  u5SnapshotsSql,
} from './u5-dashboard.mjs';
import {
  cyclesWithTokenSql,
  discoveryFailures,
  discoveryMarkdown,
  parseCyclesWithToken,
  parseStopwatch,
  selectionGroups,
  u5Selection,
} from './u5-discovery.mjs';
import { legalMarkdown, runLegal } from './legal.mjs';
import { runWaitlist, waitlistMarkdown } from './waitlist.mjs';
import { reacceptanceMarkdown, runReacceptance } from './reacceptance.mjs';
import { dataRequestsMarkdown, runDataRequests, walletFromSmokeFile } from './data-requests.mjs';
import { REAL_DEFAULTS, realMarkdown, runReal } from './real.mjs';
import {
  histogramP95,
  jvmReading,
  pnlByModeFailures,
  pnlByModeGroups,
  pnlByModeTraffic,
  pnlViewsMarkdown,
  readStats,
  snapshot,
  targetsOf,
} from './pnl-by-mode.mjs';
import { PNL_SAMPLE_SQL, checkPnlPlan, parsePnlSample, pnlPlanQuery } from './pnl-plans.mjs';
import { DELETED_SHARE, deletionIo, deletionPlan, markedShare, seedDeletions } from './bot-deletion-seed.mjs';
import {
  CHARTS_ACCOUNTS,
  CHARTS_ACCOUNTS_COUNT_SQL,
  chartsAccountsSql,
  chartsFailures,
  chartsMarkdown,
  chartsReadStats,
  chartsSnapshotsSql,
  chartsTraffic,
  chartsMints,
  chartsSamplesSql,
  chartsDurationProblem,
  chartsSearchSeedSql,
  chartsSearchSeedProblems,
  matchedOf,
  scannerSearchTerms,
  SCANNER_LIST_ROUTE,
  SEARCH_BROAD_PREFIX,
  SEARCH_CONTROL_PREFIX,
  scannerReadStats,
  scannerTraffic,
  passBetween,
  CHARTS_PRICE_RESET_SQL,
  CHARTS_PRICE_SIZE_SQL,
  CHARTS_PRICE_TOKENS,
  chartsPriceMints,
  chartsPriceSeedSql,
  priceCatchup,
  pricePassBetween,
  priceReadStats,
  priceTraffic,
} from './charts.mjs';
import { REGISTRATION_LIMIT_S, brazil, openAndCheck, portugal } from './registration.mjs';
import { createRequire } from 'node:module';

const run = promisify(execFile);
const API = process.env.API_BASE_URL ?? 'http://127.0.0.1:8080';
const MANAGEMENT = process.env.MANAGEMENT_URL ?? 'http://127.0.0.1:8081';
const SCENARIO = process.env.LOAD_SCENARIO ?? 'u1';
const USERS = Number(process.env.USERS ?? 20);
const DURATION_S = Number(process.env.DURATION_S ?? (SCENARIO === 'u1' ? 300 : 600));
const MEMORY_LIMIT_MB = 900;
const LIMITS_S = {
  challenge: 0.3,
  verify: 0.3,
  list: SCENARIO === 'u1' ? 0.3 : 1.0,
  detail: 0.5,
};
const FAILS = SCENARIO !== 'growth';
const ALPHABET = '123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz';
const FILTERS = [
  '',
  'minLiquidity=10000',
  'maxAgeMinutes=60&sort=LIQUIDITY',
  'minHolders=200&maxRiskScore=69&sort=RISK_SCORE',
  'minVolume24h=50000&order=ASC&sort=VOLUME_24H',
  'sourceId=sim-b&sort=HOLDERS',
];

function base58(bytes) {
  let n = BigInt(`0x${Buffer.from(bytes).toString('hex') || '0'}`);
  let out = '';
  while (n > 0n) {
    out = ALPHABET[Number(n % 58n)] + out;
    n /= 58n;
  }
  for (const b of bytes) {
    if (b !== 0) break;
    out = `1${out}`;
  }
  return out;
}

const wallet = JSON.parse(readFileSync(process.env.SMOKE_WALLET_FILE, 'utf8'));
const key = createPrivateKey({
  key: Buffer.concat([Buffer.from('302e020100300506032b657004220420', 'hex'), Buffer.from(wallet.seed, 'base64')]),
  format: 'der',
  type: 'pkcs8',
});

async function post(path, body) {
  const response = await fetch(`${API}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': randomUUID() },
    body: JSON.stringify(body),
  });
  return { status: response.status, body: await response.json().catch(() => ({})) };
}

async function login() {
  const challenge = await post('/api/v1/auth/challenge', { walletAddress: wallet.address });
  const signature = base58(sign(null, Buffer.from(challenge.body.message, 'utf8'), key));
  const verified = await post('/api/v1/auth/verify', {
    walletAddress: wallet.address,
    message: challenge.body.message,
    signature,
    provider: 'PHANTOM',
  });
  if (verified.status !== 200) throw new Error(`login failed with ${verified.status}`);
  return verified.body.accessToken;
}

async function list(state, query) {
  const response = await fetch(`${API}/api/v1/scanner/tokens?limit=50${query ? `&${query}` : ''}`, {
    headers: { Authorization: `Bearer ${state.token}` },
  });
  const body = await response.json().catch(() => ({}));
  for (const item of body.items ?? []) {
    state.mints.add(`${item.chain}/${item.mint}`);
  }
}

async function detail(state) {
  const known = [...state.mints];
  if (known.length === 0) {
    return list(state, '');
  }
  const target = known[Math.floor(Math.random() * known.length)];
  await fetch(`${API}/api/v1/tokens/${target}/assessment`, { headers: { Authorization: `Bearer ${state.token}` } });
}

async function action(index, step, state) {
  if (step % 3 === 0) {
    return post('/api/v1/auth/challenge', { walletAddress: base58(randomBytes(32)) });
  }
  if (step % 10 === 1 && index === 0) {
    state.token = await login();
    return undefined;
  }
  if (SCENARIO === 'u1') {
    return list(state, '');
  }
  return step % 2 === 0 ? detail(state) : list(state, FILTERS[step % FILTERS.length]);
}

async function user(index, deadline, state) {
  let step = index;
  while (Date.now() < deadline) {
    const started = Date.now();
    try {
      await action(index, step, state);
    } catch (failure) {
      state.errors += 1;
      console.error(`user ${index}: ${failure.name}`);
    }
    step += 1;
    await new Promise((resolve) => setTimeout(resolve, Math.max(0, 2_000 - (Date.now() - started))));
  }
}

function p95(metrics, uri) {
  const escaped = uri.replace(/[/{}]/g, (c) => `\\${c}`);
  const pattern = new RegExp(
    `^http_server_requests_seconds_bucket\\{[^}]*le="([^"]+)"[^}]*uri="${escaped}"[^}]*\\} (\\S+)$|` +
      `^http_server_requests_seconds_bucket\\{[^}]*uri="${escaped}"[^}]*le="([^"]+)"[^}]*\\} (\\S+)$`,
  );
  const buckets = new Map();
  for (const line of metrics.split('\n')) {
    const m = pattern.exec(line);
    if (!m) continue;
    const le = m[1] ?? m[3];
    const count = Number(m[2] ?? m[4]);
    const bound = le === '+Inf' ? Infinity : Number(le);
    buckets.set(bound, (buckets.get(bound) ?? 0) + count);
  }
  const sorted = [...buckets.entries()].sort((a, b) => a[0] - b[0]);
  const total = sorted.at(-1)?.[1] ?? 0;
  if (total === 0) return null;
  return sorted.find(([, count]) => count >= total * 0.95)?.[0] ?? null;
}

/** Pool wait: seconds in a row with pending connections; fails above 10 s (NFR3.1 budget, infrastructure spec). */
async function watchPool(deadline, report) {
  let pendingSince = null;
  while (Date.now() < deadline) {
    try {
      const metrics = await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
      const line = metrics.split('\n').find((l) => l.startsWith('hikaricp_connections_pending{pool="memetrade-pool"'));
      const pending = line ? Number(line.split(' ').at(-1)) : 0;
      report.maxPending = Math.max(report.maxPending, pending);
      if (pending > 0) {
        pendingSince ??= Date.now();
        report.longestPendingSeconds = Math.max(report.longestPendingSeconds, (Date.now() - pendingSince) / 1000);
      } else {
        pendingSince = null;
      }
    } catch (failure) {
      report.poolReadErrors += 1;
      console.error(`pool read: ${failure.name}`);
    }
    await new Promise((resolve) => setTimeout(resolve, 5_000));
  }
}

function megabytes(usage) {
  const [value, unit] = /([\d.]+)\s*([KMG]i?B)/.exec(usage)?.slice(1) ?? ['0', 'MiB'];
  const factor = { KiB: 1 / 1024, KB: 1 / 1000, MiB: 1, MB: 1, GiB: 1024, GB: 1000 }[unit] ?? 1;
  return Number(value) * factor;
}

/** Memory of the api and postgres containers through docker stats, every 15 s. */
async function watchMemory(deadline, report) {
  // U5: the worker container joins when the script passes it (scenario u5).
  const containers = {
    api: process.env.API_CONTAINER,
    postgres: process.env.POSTGRES_CONTAINER,
    // 261211-canvas-charts U1 (NFR1.2): the worker runs the hourly pass of the scenario charts, below 900 MB too.
    ...((SCENARIO === 'u5' || SCENARIO === 'charts') && process.env.WORKER_CONTAINER
      ? { worker: process.env.WORKER_CONTAINER }
      : {}),
  };
  while (Date.now() < deadline) {
    for (const [name, id] of Object.entries(containers)) {
      if (!id) continue;
      try {
        const { stdout } = await run('docker', ['stats', '--no-stream', '--format', '{{.MemUsage}}', id]);
        report.maxMemoryMb[name] = Math.max(report.maxMemoryMb[name] ?? 0, megabytes(stdout.split('/')[0]));
      } catch (failure) {
        console.error(`docker stats ${name}: ${failure.name}`);
      }
    }
    await new Promise((resolve) => setTimeout(resolve, 15_000));
  }
}

/**
 * After the load of be19e3b (founder decision): every 5 s, the longest pause of the collector of the api (its max over
 * the last minutes) and the heap in use, both kept at their largest; only recorded.
 */
async function watchJvm(deadline, report) {
  while (Date.now() < deadline) {
    try {
      const reading = jvmReading(await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text());
      report.gcPauseMaxSeconds = Math.max(report.gcPauseMaxSeconds, reading.gcPauseMaxSeconds);
      report.maxHeapMb = Math.max(report.maxHeapMb, reading.heapUsedMb);
    } catch (failure) {
      console.error(`jvm reading: ${failure.name}`);
    }
    await new Promise((resolve) => setTimeout(resolve, 5_000));
  }
}

/** NFR2.6: the 1-hour price query reads the history through its index, never a sequential scan. */
async function historyPlan() {
  if (!process.env.POSTGRES_CONTAINER) return 'not checked: POSTGRES_CONTAINER not set';
  const sql =
    "EXPLAIN select distinct on (x.chain, x.mint) x.chain, x.mint, x.value from observation_sample x " +
    "where x.field = 'PRICE' and x.status = 'KNOWN' and x.observed_at between now() - interval '65 minutes' " +
    "and now() - interval '60 minutes' order by x.chain, x.mint, x.observed_at desc, x.source_id";
  const { stdout } = await run('docker', [
    'exec',
    process.env.POSTGRES_CONTAINER,
    'psql',
    '-U',
    process.env.DB_SUPERUSER ?? 'postgres',
    '-d',
    process.env.DB_NAME ?? 'memetrade',
    '-c',
    sql,
  ]);
  return stdout;
}

function markdown(report) {
  const rows = Object.entries(report.p95Seconds)
    .map(([route, value]) => `| ${route} | ${value === null ? 'sem dados' : `${value * 1000} ms`} | ${LIMITS_S[route] * 1000} ms |`)
    .join('\n');
  return `# Carga local — U4 Descoberta e avaliação (${report.date})

- Cenário: \`${report.scenario}\` · usuários: ${report.users} · duração: ${report.durationSeconds} s · tokens por fonte: ${report.tokensPerSource}
- Resultado: **${report.passed ? 'aprovado' : report.scenario === 'growth' ? 'só anotado (crescimento)' : 'reprovado'}**

| Rota | p95 | Limite |
|---|---|---|
${rows}

- Espera do pool: máximo de ${report.pool.maxPending} conexões pendentes; maior sequência ${report.pool.longestPendingSeconds} s (limite 10 s)
- Memória máxima: api ${Math.round(report.maxMemoryMb.api ?? 0)} MB, postgres ${Math.round(report.maxMemoryMb.postgres ?? 0)} MB (limite ${MEMORY_LIMIT_MB} MB)
- Plano do histórico sem \`Seq Scan\` em \`observation_sample\`: ${report.historyPlanWithoutSeqScan ? 'sim' : 'não'}
- Erros de cliente: ${report.errors}
`;
}

// ----- U3 scenario -----

const U3_LIMITS_S = { registrationCheck: REGISTRATION_LIMIT_S, verifyWithInvite: 0.5, lookup: 0.3, account: 0.3 };

/** A wallet generated in this test process (never a real one): public key in Base58 and its signing key. */
function u3Wallet() {
  const { privateKey, publicKey } = generateKeyPairSync('ed25519');
  const spki = publicKey.export({ format: 'der', type: 'spki' });
  return { address: base58(spki.subarray(spki.length - 32)), key: privateKey };
}

/**
 * The current version of the terms, as the invitation screen reads it. Since u1-legal-documents the current version
 * is v2 (Build and Test of 261109-termos-lgpd: a fixed 'v1' was refused with 422 TERMS_VERSION_OUTDATED).
 */
async function currentTermsVersion() {
  const response = await fetch(`${API}/api/v1/legal/current`);
  const body = await response.json().catch(() => ({}));
  if (response.status !== 200 || !body.version) throw new Error(`the current terms could not be read (${response.status})`);
  return body.version;
}

/**
 * Challenge, then the verification with the invitation and the registration (261229-cadastro-usuario U1; Portugal,
 * without a CPF, unless the scenario gives another); returns the client-side time of the verification only.
 */
async function createAccount(code, wallet, termsVersion, registration = portugal()) {
  const challenge = await post('/api/v1/auth/challenge', { walletAddress: wallet.address });
  const signature = base58(sign(null, Buffer.from(challenge.body.message, 'utf8'), wallet.key));
  const started = performance.now();
  const verified = await post('/api/v1/auth/verify', {
    walletAddress: wallet.address,
    message: challenge.body.message,
    signature,
    provider: 'PHANTOM',
    inviteCode: code,
    acceptedTermsVersion: termsVersion,
    registration,
  });
  const seconds = (performance.now() - started) / 1000;
  if (verified.status !== 200) throw new Error(`account creation failed with ${verified.status}`);
  return { token: verified.body.accessToken, seconds };
}

function percentile95(values) {
  if (values.length === 0) return null;
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.min(sorted.length - 1, Math.ceil(sorted.length * 0.95) - 1)];
}

async function u3User(index, deadline, account, state) {
  let step = index;
  while (Date.now() < deadline) {
    const started = Date.now();
    try {
      const response =
        step % 2 === 0
          ? await fetch(`${API}/api/v1/invites/${encodeURIComponent(account.code)}`)
          : await fetch(`${API}/api/v1/account`, { headers: { Authorization: `Bearer ${account.token}` } });
      if (response.status === 429) state.rateLimited += 1;
      else if (response.status !== 200) state.errors += 1;
    } catch (failure) {
      state.errors += 1;
      console.error(`user ${index}: ${failure.name}`);
    }
    step += 1;
    await new Promise((resolve) => setTimeout(resolve, Math.max(0, 2_000 - (Date.now() - started))));
  }
}

function u3Markdown(report) {
  const rows = Object.entries(report.p95Seconds)
    .map(([route, value]) => `| ${route} | ${value === null ? 'sem dados' : `${Math.round(value * 1000)} ms`} | ${U3_LIMITS_S[route] * 1000} ms |`)
    .join('\n');
  return `# Carga local — U3 Convites, contas e sessões (${report.date})

- Cenário: \`u3\` · usuários: ${report.users} · duração: ${report.durationSeconds} s
- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**

| Rota | p95 | Limite |
|---|---|---|
${rows}

- Conferência do cadastro e verificação com convite: ${report.accountsCreated} contas criadas com cadastro, em requisições simultâneas (tempo medido por requisição no cliente)
- Respostas 429 na consulta do convite e na tela Conta (perfil \`loadtest\`): ${report.rateLimited}
- Espera do pool: máximo de ${report.pool.maxPending} conexões pendentes; maior sequência ${report.pool.longestPendingSeconds} s (limite 10 s)
- Memória máxima: api ${Math.round(report.maxMemoryMb.api ?? 0)} MB, postgres ${Math.round(report.maxMemoryMb.postgres ?? 0)} MB (limite ${MEMORY_LIMIT_MB} MB)
- Coletor e heap da api (só registro, sem portão): maior pausa ${report.jvm.gcPauseMaxSeconds} s; maior heap em uso ${Math.round(report.jvm.maxHeapMb)} MB
- Erros de cliente: ${report.errors}
- Falhas: ${report.failures.length === 0 ? 'nenhuma' : report.failures.join(', ')}
`;
}

async function runU3() {
  const codes = (process.env.SMOKE_INVITE_CODES ?? '').split(',').filter((code) => code.length > 0);
  if (codes.length < USERS) throw new Error(`SMOKE_INVITE_CODES has ${codes.length} codes, ${USERS} needed`);
  const termsVersion = await currentTermsVersion();
  // 261229-cadastro-usuario U1 (NFR7.1 to NFR7.3): the check and then the creation, all the people at the same time in
  // each step; one refusal stops the run, so every person gets to an account.
  const io = { apiBase: API, now: () => performance.now(), fetch: (url, init) => fetch(url, init) };
  const people = codes.slice(0, USERS).map((code, n) => ({ code, registration: brazil(n) }));
  const checks = await Promise.all(people.map((person) => openAndCheck(io, person.code, person.registration)));
  const created = await Promise.all(
    people.map(async ({ code, registration }) => ({
      code,
      ...(await createAccount(code, u3Wallet(), termsVersion, registration)),
    })),
  );
  const state = { errors: 0, rateLimited: 0 };
  const deadline = Date.now() + DURATION_S * 1_000;
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const jvm = { gcPauseMaxSeconds: 0, maxHeapMb: 0 };
  await Promise.all([
    ...created.map((account, i) => u3User(i, deadline, account, state)),
    watchPool(deadline, pool),
    watchMemory(deadline, memory),
    watchJvm(deadline, jvm),
  ]);
  const metrics = await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
  const report = {
    scenario: 'u3',
    date: new Date().toISOString().slice(0, 10),
    users: USERS,
    durationSeconds: DURATION_S,
    accountsCreated: created.length,
    errors: state.errors,
    rateLimited: state.rateLimited,
    jvm,
    p95Seconds: {
      registrationCheck: percentile95(checks),
      verifyWithInvite: percentile95(created.map((account) => account.seconds)),
      lookup: p95(metrics, '/api/v1/invites/{code}'),
      account: p95(metrics, '/api/v1/account'),
    },
    pool,
    maxMemoryMb: memory.maxMemoryMb,
  };
  report.failures = [
    ...Object.entries(report.p95Seconds)
      .filter(([route, value]) => value === null || value > U3_LIMITS_S[route])
      .map(([route]) => `p95 ${route}`),
    ...(state.rateLimited > 0 ? ['429 under the loadtest profile'] : []),
    ...(state.errors > 0 ? ['client errors'] : []),
    ...(pool.longestPendingSeconds > 10 ? ['pool wait'] : []),
    ...Object.entries(memory.maxMemoryMb)
      .filter(([, mb]) => mb > MEMORY_LIMIT_MB)
      .map(([name]) => `memory ${name}`),
  ];
  report.passed = report.failures.length === 0;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u3-identity-access-${report.date}.md`, u3Markdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'u3') {
  await runU3();
}

// ----- U7 scenarios (cicd-pipeline.md) -----
//   LOAD_SCENARIO=u7      the load cycle driver of the loadtest profile seeds 20 people with 10000 fills each and
//                         runs 60 bots every 30 s; 20 users read P&L (30 and 366 days), ledger, trades, day usage and
//                         reconciliation, one action every 2 s, for DURATION_S. p95 execute <= 250 ms (NFR3.1, metric
//                         loadtest_paper_execute_seconds), p95 of each C5 route <= 1 s (NFR3.2, NFR3.3), and the plans
//                         of the P&L, ledger and balance queries without a Seq Scan on ledger_entry or fill (NFR2.2).
//   LOAD_SCENARIO=u7-jobs 60 bots with 5 positions for 30 minutes; every marking and pending close round at most 10 s
//                         (NFR3.5), read from the "round finished ... durationMs" lines of the api log.
// The people are the smoke account plus one account per invitation of SMOKE_INVITE_CODES, each with a wallet generated
// here in memory (never a real one). Each person signs in and reads the ledger once: the driver of the loadtest
// profile takes the person from that validated session (it never builds a principal), creates the bots round-robin
// over the people, funds them, opens the positions and seeds the fills, and reports through the health component
// loadtestLedger. Both scenarios write their own section of docs/perf/u7-ledger-pnl-<date>.md.

//   In u7 the driver also closes LOADTEST_CLOSE_BOTS bots (p95 closePositions <= 250 ms, NFR3.1, metric
//   loadtest_paper_close_seconds), every reconciliation round of the api log ("Reconciliation round finished ...
//   durationMs") takes at most 60 s and, after the measurement, "check now" of every person answers within 5 s
//   (NFR3.6, timed here per request).
// Memory guard: 900 MB per container, except PostgreSQL in u7 at 1 GB (1024 MiB). Decision of the project owner on
// 2026-11-04 (review repair R-02 of the U7 code generation): docker stats counts the page cache of the container, and
// the peak was 902 MB with 200 311 fills; every other limit and scenario keeps 900 MB.
const U7_POSTGRES_MEMORY_LIMIT_MB = 1024;
function u7MemoryLimitMb(container) {
  return SCENARIO === 'u7' && container === 'postgres' ? U7_POSTGRES_MEMORY_LIMIT_MB : MEMORY_LIMIT_MB;
}

const U7_LIMITS_S = {
  execute: 0.25,
  close: 0.25,
  pnl: 1.0,
  ledger: 1.0,
  trades: 1.0,
  dayUsage: 1.0,
  reconciliation: 1.0,
  checkNow: 5.0,
};
const RECONCILIATION_ROUND_LIMIT_MS = 60_000;
const U7_ROUTES = {
  pnl: '/api/v1/pnl',
  ledger: '/api/v1/ledger',
  trades: '/api/v1/bots/{botId}/trades',
  dayUsage: '/api/v1/bots/{botId}/day-usage',
  reconciliation: '/api/v1/reconciliation',
};

/** Signs a person in again with its wallet (the access token lasts 15 minutes; the preparation can take longer). */
async function signIn(person) {
  const challenge = await post('/api/v1/auth/challenge', { walletAddress: person.wallet.address });
  const signature = base58(sign(null, Buffer.from(challenge.body.message, 'utf8'), person.wallet.key));
  const verified = await post('/api/v1/auth/verify', {
    walletAddress: person.wallet.address,
    message: challenge.body.message,
    signature,
    provider: 'PHANTOM',
  });
  if (verified.status !== 200) throw new Error(`sign-in failed with ${verified.status}`);
  person.token = verified.body.accessToken;
  return person;
}

/** The smoke account plus one new account per invitation; each reads the ledger once so the driver sees it. */
async function u7People() {
  const codes = (process.env.SMOKE_INVITE_CODES ?? '').split(',').filter((code) => code.length > 0);
  if (codes.length < USERS - 1) throw new Error(`SMOKE_INVITE_CODES has ${codes.length} codes, ${USERS - 1} needed`);
  const smoke = await signIn({ wallet: { address: wallet.address, key } });
  // The invited accounts accept the current terms, as in the U3 scenario (without it the verification is 422; load-test
  // 45946215222 of c8c4724, pnl-by-mode).
  const termsVersion = await currentTermsVersion();
  const invited = await Promise.all(
    codes.slice(0, USERS - 1).map(async (code) => {
      const generated = u3Wallet();
      return { wallet: generated, token: (await createAccount(code, generated, termsVersion)).token };
    }),
  );
  const people = [smoke, ...invited];
  for (const person of people) {
    const response = await fetch(`${API}/api/v1/ledger?limit=1`, { headers: { Authorization: `Bearer ${person.token}` } });
    if (response.status !== 200) throw new Error(`first ledger read failed with ${response.status}`);
  }
  return people;
}

/**
 * Waits for the health component loadtestLedger to be UP (the preparation is over and the cycles run), at most 90
 * minutes, printing the progress every minute. A missing component means the profile or the size is wrong; FAILED
 * stops the scenario with the reason of the driver.
 */
async function waitForPreparation() {
  const deadline = Date.now() + 90 * 60 * 1_000;
  let lastProgress = 0;
  while (Date.now() < deadline) {
    const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
    const component = health.components?.loadtestLedger;
    if (!component) {
      throw new Error('the load cycle driver is not active: SPRING_PROFILES_ACTIVE=test,loadtest and LOADTEST_LEDGER_PEOPLE > 0');
    }
    const details = component.details ?? {};
    if (details.state === 'FAILED') throw new Error(`the load cycle driver failed: ${details.failure}`);
    if (component.status === 'UP') return details;
    if (Date.now() - lastProgress > 60_000) {
      lastProgress = Date.now();
      console.warn(
        `preparation: ${details.state}, people ${details.peopleSeen}/${details.peopleExpected}, fills ${details.fillsRecorded}/${details.fillsExpected}`,
      );
    }
    await new Promise((resolve) => setTimeout(resolve, 10_000));
  }
  throw new Error('the preparation of the load ledger did not finish in 90 minutes');
}

function iso(ms) {
  return new Date(ms).toISOString().replace(/\.\d{3}Z$/, 'Z');
}

/** One reader per person, on that person's own data only; a 401 (expired token) signs the person in again. */
async function u7User(index, deadline, person, botId, state) {
  const to = Math.floor(Date.now() / 1_000) * 1_000 + 86_400_000;
  const actions = [
    `/api/v1/pnl?from=${iso(to - 30 * 86_400_000)}&to=${iso(to)}`,
    `/api/v1/pnl?from=${iso(to - 366 * 86_400_000)}&to=${iso(to)}`,
    '/api/v1/ledger?limit=20',
    botId ? `/api/v1/bots/${botId}/trades?limit=20` : '/api/v1/ledger',
    botId ? `/api/v1/bots/${botId}/day-usage` : '/api/v1/ledger',
    '/api/v1/reconciliation',
  ];
  let step = index;
  while (Date.now() < deadline) {
    const started = Date.now();
    try {
      const response = await fetch(`${API}${actions[step % actions.length]}`, {
        headers: { Authorization: `Bearer ${person.token}` },
      });
      if (response.status === 401) {
        state.reauthenticated += 1;
        await signIn(person);
      } else if (response.status !== 200) {
        state.errors += 1;
        console.error(`user ${index}: status ${response.status} on ${actions[step % actions.length].split('?')[0]}`);
      }
    } catch (failure) {
      state.errors += 1;
      console.error(`user ${index}: ${failure.name}`);
    }
    step += 1;
    await new Promise((resolve) => setTimeout(resolve, Math.max(0, 2_000 - (Date.now() - started))));
  }
}

/** p95 of a plain Micrometer timer histogram (no uri label). */
function timerP95(metrics, name) {
  const buckets = [];
  for (const line of metrics.split('\n')) {
    const m = new RegExp(`^${name}_bucket\\{[^}]*le="([^"]+)"[^}]*\\} (\\S+)$`).exec(line);
    if (m) buckets.push([m[1] === '+Inf' ? Infinity : Number(m[1]), Number(m[2])]);
  }
  buckets.sort((a, b) => a[0] - b[0]);
  const total = buckets.at(-1)?.[1] ?? 0;
  if (total === 0) return null;
  return buckets.find(([, count]) => count >= total * 0.95)?.[0] ?? null;
}

/** NFR2.2: the plans of the P&L, ledger and balance queries never read ledger_entry or fill sequentially. */
async function u7Plans() {
  if (!process.env.POSTGRES_CONTAINER) return { checked: false, seqScan: [] };
  const queries = {
    balance:
      "select coalesce(sum(amount), 0) from ledger_entry where bot_id = (select bot_id from paper_account limit 1) and mode = 'PAPER'",
    ledger:
      "select * from ledger_entry e where e.owner_user_id = (select owner_user_id from paper_account limit 1) and e.mode = 'PAPER' order by e.created_at desc, e.entry_id desc limit 21",
    pnl:
      "select f.order_id from fill f where f.owner_user_id = (select owner_user_id from paper_account limit 1) and f.mode = 'PAPER' and f.filled_at >= now() - interval '1 day' and f.filled_at < now()",
  };
  const seqScan = [];
  for (const [name, sql] of Object.entries(queries)) {
    const { stdout } = await run('docker', [
      'exec',
      process.env.POSTGRES_CONTAINER,
      'psql',
      '-U',
      process.env.DB_SUPERUSER ?? 'postgres',
      '-d',
      process.env.DB_NAME ?? 'memetrade',
      '-c',
      `EXPLAIN ${sql}`,
    ]);
    if (/Seq Scan on (ledger_entry|fill)\b/.test(stdout)) seqScan.push(name);
  }
  return { checked: true, seqScan };
}

/** NFR3.5 and NFR3.6: the durations of the marking, pending close and reconciliation rounds written in the api log. */
async function jobRounds() {
  if (!process.env.API_CONTAINER) return { marking: [], pendingClose: [], reconciliation: [] };
  const { stdout, stderr } = await run('docker', ['logs', process.env.API_CONTAINER], { maxBuffer: 512 * 1024 * 1024 });
  const durations = (pattern) =>
    [...`${stdout}\n${stderr}`.matchAll(new RegExp(`${pattern} round finished:[^"]*durationMs=(\\d+)`, 'g'))].map(
      (m) => Number(m[1]),
    );
  return {
    marking: durations('Equity marking'),
    pendingClose: durations('Pending close'),
    reconciliation: durations('Reconciliation'),
  };
}

/** NFR3.6: "check now" of every person, one request each, timed here; a 401 signs the person in again first. */
async function checkNow(people) {
  const seconds = [];
  let failures = 0;
  let divergent = 0;
  for (const person of people) {
    const call = () =>
      fetch(`${API}/api/v1/reconciliation/run`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${person.token}`, 'Idempotency-Key': randomUUID() },
      });
    let started = performance.now();
    let response = await call();
    if (response.status === 401) {
      await signIn(person);
      started = performance.now();
      response = await call();
    }
    const elapsed = (performance.now() - started) / 1000;
    const body = await response.json().catch(() => ({}));
    if (response.status !== 200) {
      failures += 1;
      console.error(`check now: status ${response.status}`);
      continue;
    }
    seconds.push(elapsed);
    if (body.status !== 'RECONCILED') {
      divergent += 1;
      console.error(`check now: status ${body.status}`);
    }
  }
  return { seconds, failures, divergent };
}

function u7Section(report) {
  const rows = Object.entries(report.p95Seconds ?? {})
    .map(([route, value]) => `| ${route} | ${value === null ? 'sem dados' : `${Math.round(value * 1000)} ms`} | ${U7_LIMITS_S[route] * 1000} ms |`)
    .join('\n');
  const rounds = report.rounds;
  const jobs =
    rounds && report.scenario === 'u7-jobs'
      ? `\n- Rodadas de marcação: ${rounds.marking.length}, maior ${Math.max(0, ...rounds.marking)} ms (limite 10000 ms)\n- Rodadas de fechamento pendente: ${rounds.pendingClose.length}, maior ${Math.max(0, ...rounds.pendingClose)} ms (limite 10000 ms)`
      : '';
  const reconciliation = rounds
    ? `\n- Rodadas de reconciliação (NFR3.6): ${rounds.reconciliation.length}, durações ${rounds.reconciliation.join(', ') || 'nenhuma'} ms, maior ${Math.max(0, ...rounds.reconciliation)} ms (limite ${RECONCILIATION_ROUND_LIMIT_MS} ms)`
    : '';
  const closing =
    report.scenario === 'u7'
      ? `\n- Bots encerrados com \`closePositions\` (NFR3.1): ${report.driver.closes ?? 0} de ${report.driver.closeBots ?? 0} (falhas: ${report.driver.closeFailures ?? 0})`
      : '';
  const checked = report.checkNow
    ? `\n- "Verificar agora" (NFR3.6): ${report.checkNow.seconds.length} pessoas, maior ${Math.round(Math.max(0, ...report.checkNow.seconds) * 1000)} ms (limite 5000 ms), falhas ${report.checkNow.failures}, divergentes ${report.checkNow.divergent}`
    : '';
  const prepared = report.preparation;
  return `## Cenário \`${report.scenario}\`

- Pessoas: ${prepared.peopleExpected} · bots: ${prepared.bots} · preenchimentos gravados antes da medição: ${prepared.fillsRecorded} · preparação: ${report.preparationSeconds} s
- Usuários lendo as rotas C5: ${report.users} · duração da medição: ${report.durationSeconds} s
- Ciclos do gerador ao fim: ${report.driver.cycles} (falhas técnicas: ${report.driver.cycleFailures})
- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**

| Medida | p95 | Limite |
|---|---|---|
${rows}
${jobs}${closing}${reconciliation}${checked}
- Planos sem \`Seq Scan\` em \`ledger_entry\` ou \`fill\`: ${report.plans.checked ? (report.plans.seqScan.length === 0 ? 'sim' : `não (${report.plans.seqScan.join(', ')})`) : 'não conferido neste cenário'}
- Espera do pool: máximo de ${report.pool.maxPending} conexões pendentes; maior sequência ${report.pool.longestPendingSeconds} s (limite 10 s)
- Memória máxima: api ${Math.round(report.maxMemoryMb.api ?? 0)} MB (limite ${u7MemoryLimitMb('api')} MB), postgres ${Math.round(report.maxMemoryMb.postgres ?? 0)} MB (limite ${u7MemoryLimitMb('postgres')} MB)
- Erros de cliente: ${report.errors} · novos logins por token vencido: ${report.reauthenticated}
- Falhas: ${report.failures.length === 0 ? 'nenhuma' : report.failures.join(', ')}
`;
}

/** Both scenarios share docs/perf/u7-ledger-pnl-<date>.md; each one replaces only its own marked section. */
function writeU7Report(report) {
  const path = `docs/perf/u7-ledger-pnl-${report.date}.md`;
  mkdirSync('docs/perf', { recursive: true });
  let text;
  try {
    text = readFileSync(path, 'utf8');
  } catch (missing) {
    if (missing.code !== 'ENOENT') throw missing;
    text = `# Carga local — U7 Ledger e P&L (${report.date})\n\nGerado por \`scripts/load-test.sh\` (\`LOAD_SCENARIO=u7\` e \`u7-jobs\`).\n`;
  }
  const begin = `<!-- section:${report.scenario} -->`;
  const end = `<!-- /section:${report.scenario} -->`;
  const section = `${begin}\n${u7Section(report)}${end}\n`;
  const at = text.indexOf(begin);
  text = at >= 0 ? text.slice(0, at) + section + text.slice(text.indexOf(end) + end.length + 1) : `${text}\n${section}`;
  writeFileSync(path, text);
}

async function runU7() {
  const preparationStarted = Date.now();
  const people = await u7People();
  const preparation = await waitForPreparation();
  const preparationSeconds = Math.round((Date.now() - preparationStarted) / 1_000);
  for (const person of people) {
    await signIn(person);
    const ledger = await (
      await fetch(`${API}/api/v1/ledger?limit=1`, { headers: { Authorization: `Bearer ${person.token}` } })
    ).json();
    person.botId = ledger.items?.[0]?.botId;
  }
  const state = { errors: 0, reauthenticated: 0 };
  const deadline = Date.now() + DURATION_S * 1_000;
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const users = SCENARIO === 'u7' ? people.length : 0;
  await Promise.all([
    ...people.slice(0, users).map((person, i) => u7User(i, deadline, person, person.botId, state)),
    watchPool(deadline, pool),
    watchMemory(deadline, memory),
    new Promise((resolve) => setTimeout(resolve, Math.max(0, deadline - Date.now()))),
  ]);
  const checked = SCENARIO === 'u7' ? await checkNow(people) : undefined;
  const metrics = await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
  const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
  const report = {
    scenario: SCENARIO,
    date: new Date().toISOString().slice(0, 10),
    users,
    durationSeconds: DURATION_S,
    preparation,
    preparationSeconds,
    driver: health.components?.loadtestLedger?.details ?? {},
    errors: state.errors,
    reauthenticated: state.reauthenticated,
    p95Seconds: {
      execute: timerP95(metrics, 'loadtest_paper_execute_seconds'),
      ...(SCENARIO === 'u7'
        ? {
            close: timerP95(metrics, 'loadtest_paper_close_seconds'),
            ...Object.fromEntries(Object.entries(U7_ROUTES).map(([name, uri]) => [name, p95(metrics, uri)])),
            checkNow: percentile95(checked.seconds),
          }
        : {}),
    },
    checkNow: checked,
    plans: SCENARIO === 'u7' ? await u7Plans() : { checked: false, seqScan: [] },
    rounds: await jobRounds(),
    pool,
    maxMemoryMb: memory.maxMemoryMb,
  };
  const slowRounds =
    SCENARIO === 'u7-jobs'
      ? [...report.rounds.marking, ...report.rounds.pendingClose].filter((ms) => ms > 10_000).length
      : 0;
  const slowReconciliation = report.rounds.reconciliation.filter((ms) => ms > RECONCILIATION_ROUND_LIMIT_MS).length;
  report.failures = [
    ...Object.entries(report.p95Seconds)
      .filter(([name, value]) => value === null || value > U7_LIMITS_S[name])
      .map(([name]) => `p95 ${name}`),
    ...(report.plans.seqScan.length > 0 ? ['query plan'] : []),
    ...(SCENARIO === 'u7-jobs' && report.rounds.marking.length < 60 ? ['fewer than 60 marking rounds'] : []),
    ...(slowRounds > 0 ? [`${slowRounds} job rounds above 10 s`] : []),
    ...(SCENARIO === 'u7' && report.rounds.reconciliation.length === 0 ? ['no reconciliation round'] : []),
    ...(slowReconciliation > 0 ? [`${slowReconciliation} reconciliation rounds above 60 s`] : []),
    ...(checked && checked.failures > 0 ? ['check now failures'] : []),
    ...(checked && checked.divergent > 0 ? ['check now divergent'] : []),
    ...(state.errors > 0 ? ['client errors'] : []),
    ...(Number(report.driver.cycleFailures ?? 0) > 0 ? ['cycle failures'] : []),
    ...(Number(report.driver.closeFailures ?? 0) > 0 ? ['close failures'] : []),
    ...(pool.longestPendingSeconds > 10 ? ['pool wait'] : []),
    ...Object.entries(memory.maxMemoryMb)
      .filter(([name, mb]) => mb > u7MemoryLimitMb(name))
      .map(([name]) => `memory ${name}`),
  ];
  report.passed = report.failures.length === 0;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  writeU7Report(report);
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'u7' || SCENARIO === 'u7-jobs') {
  await runU7();
}

// ----- U6 scenario (cicd-pipeline.md) -----
//   LOAD_SCENARIO=u6  the ledger load prepares 60 PAPER accounts of 20 people (no seeded fills); the load risk driver of
//                     the loadtest profile seeds 10000 rejections on one bot of each person, 80000 on one bot and
//                     200000 approved evaluations 32 to 40 days old, then evaluates one order per bot every 30 s (half
//                     refused) while 20 users read C21 of their bots, one read every 2 s. Two windows of the same run:
//                     before the purge (0 to LOADTEST_U6_PURGE_AT) and with the purge (from there to DURATION_S).
//                     p95 evaluate <= 250 ms in each window (NFR2.1), the second at most 10% above the first; since
//                     loop 3 (F12) both p95 come from the samples of every call (microseconds, health component
//                     loadtestRisk, scripts/load/u6-evaluate.mjs), and the bucket of the timer
//                     loadtest_risk_evaluate_seconds is kept in the report as a reference only. p95 of C21 <= 1 s in
//                     each window (NFR3.1), every batch of the purge <= 100 ms (NFR2.5, from the "Risk purge batch"
//                     lines of the api log, rounded up to the millisecond since loop 3) and no Seq Scan on
//                     order_evaluation or order_rejection in the page of C21, the lookup of the decision and the
//                     selection of the purge. Report: docs/perf/u6-risk-control-<date>.md.
const U6_LIMITS = { ...U6_EVALUATE_LIMITS, rejectionsS: 1.0, batchMs: 100 };

/** Waits for the health component loadtestRisk to be UP (seed done, cycles running), at most 120 minutes. */
async function waitForRisk() {
  const deadline = Date.now() + 120 * 60 * 1_000;
  let lastProgress = 0;
  while (Date.now() < deadline) {
    const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
    const component = health.components?.loadtestRisk;
    if (!component) {
      throw new Error('the load risk driver is not active: SPRING_PROFILES_ACTIVE=test,loadtest and LOADTEST_U6_ENABLED=true');
    }
    const details = component.details ?? {};
    if (details.state === 'FAILED') throw new Error(`the load risk driver failed: ${details.failure}`);
    if (component.status === 'UP') return details;
    if (Date.now() - lastProgress > 60_000) {
      lastProgress = Date.now();
      console.warn(
        `risk preparation: ${details.state}, rejections ${details.rejectionsSeeded}, old approved ${details.oldApprovedSeeded}`,
      );
    }
    await new Promise((resolve) => setTimeout(resolve, 10_000));
  }
  throw new Error('the preparation of the risk load did not finish in 120 minutes');
}

/** Cumulative bucket counts of one histogram series, by upper bound. */
function buckets(metrics, linePattern) {
  const counts = new Map();
  for (const line of metrics.split('\n')) {
    const m = linePattern.exec(line);
    if (!m) continue;
    const le = /le="([^"]+)"/.exec(line)[1];
    const bound = le === '+Inf' ? Infinity : Number(le);
    counts.set(bound, (counts.get(bound) ?? 0) + Number(line.split(' ').at(-1)));
  }
  return counts;
}

function routeBuckets(metrics, uri) {
  const escaped = uri.replace(/[/{}]/g, (c) => `\\${c}`);
  return buckets(metrics, new RegExp(`^http_server_requests_seconds_bucket\\{[^}]*uri="${escaped}"[^}]*\\} `));
}

function windowBuckets(metrics, window) {
  return buckets(metrics, new RegExp(`^loadtest_risk_evaluate_seconds_bucket\\{[^}]*window="${window}"[^}]*\\} `));
}

/** p95 of the requests between two snapshots of the same histogram (null without requests). */
function p95Between(before, after) {
  const sorted = [...after.entries()]
    .map(([bound, count]) => [bound, count - (before.get(bound) ?? 0)])
    .sort((a, b) => a[0] - b[0]);
  const total = sorted.at(-1)?.[1] ?? 0;
  if (total === 0) return null;
  return sorted.find(([, count]) => count >= total * 0.95)?.[0] ?? null;
}

async function prometheus() {
  return (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
}

/** One reader per person: the refused orders of each of their bots in turn (404 before a bot is first evaluated). */
async function u6User(index, deadline, person, state) {
  let step = index;
  while (Date.now() < deadline) {
    const started = Date.now();
    const botId = person.bots[step % person.bots.length];
    try {
      const response = await fetch(`${API}/api/v1/bots/${botId}/rejections?limit=50`, {
        headers: { Authorization: `Bearer ${person.token}` },
      });
      if (response.status === 401) {
        state.reauthenticated += 1;
        await signIn(person);
      } else if (response.status === 404) {
        state.notYetEvaluated += 1;
      } else if (response.status !== 200) {
        state.errors += 1;
        console.error(`user ${index}: status ${response.status} on C21`);
      } else {
        state.reads += 1;
      }
    } catch (failure) {
      state.errors += 1;
      console.error(`user ${index}: ${failure.name}`);
    }
    step += 1;
    await new Promise((resolve) => setTimeout(resolve, Math.max(0, 2_000 - (Date.now() - started))));
  }
}

/** The bots of a person, from the ledger entries of their FUNDING (one per bot). */
async function botsOf(person) {
  const response = await fetch(`${API}/api/v1/ledger?limit=100`, { headers: { Authorization: `Bearer ${person.token}` } });
  const body = await response.json().catch(() => ({}));
  return [...new Set((body.items ?? []).map((item) => item.botId).filter(Boolean))];
}

/** NFR2.5: the batches and the totals of the purge round, from the api log. */
async function purgeLog() {
  if (!process.env.API_CONTAINER) return { warmUps: [], batches: [], finished: [] };
  const { stdout, stderr } = await run('docker', ['logs', process.env.API_CONTAINER], { maxBuffer: 512 * 1024 * 1024 });
  const text = `${stdout}\n${stderr}`;
  return {
    // Volta 2, Passo 25: the warm-up of each round, outside the measured time of every batch.
    warmUps: [...text.matchAll(/Risk purge warm-up: durationMs=(\d+)/g)].map((m) => Number(m[1])),
    batches: [...text.matchAll(/Risk purge batch: batch=(\d+), deleted=(\d+), durationMs=(\d+)/g)].map((m) => ({
      batch: Number(m[1]),
      deleted: Number(m[2]),
      durationMs: Number(m[3]),
    })),
    finished: [...text.matchAll(/Risk purge finished:[^"]*deleted=(\d+), batches=(\d+)/g)].map((m) => ({
      deleted: Number(m[1]),
      batches: Number(m[2]),
    })),
  };
}

async function psql(sql) {
  const { stdout } = await run('docker', [
    'exec',
    process.env.POSTGRES_CONTAINER,
    'psql',
    '-At',
    '-U',
    process.env.DB_SUPERUSER ?? 'postgres',
    '-d',
    process.env.DB_NAME ?? 'memetrade',
    '-c',
    sql,
  ]);
  return stdout;
}

/**
 * The plans of the page of C21, the lookup of the decision and the selection of the purge; no Seq Scan allowed. The
 * sample (tenant, person, bot) is read first in a query of its own and enters the EXPLAIN as literals
 * (scripts/load/u6-plans.mjs), so a sample subquery never puts its own Seq Scan in the checked plan (loop 1, F4).
 */
async function u6Plans() {
  if (!process.env.POSTGRES_CONTAINER) return { checked: false, seqScan: [], reason: 'POSTGRES_CONTAINER not set' };
  const sample = parseU6Sample(await psql(U6_SAMPLE_SQL));
  if (sample === null) return { checked: false, seqScan: [], reason: 'no rejection in order_rejection to sample' };
  const queries = u6PlanQueries(sample);
  const seqScan = [];
  const plans = {};
  for (const [name, sql] of Object.entries(queries)) {
    plans[name] = await psql(`EXPLAIN ${sql}`);
    if (/Seq Scan on (order_evaluation|order_rejection)\b/.test(plans[name])) seqScan.push(name);
  }
  return { checked: true, seqScan, plans };
}

/** NFR2.6: rows and size (data and indexes) of the four tables of U6 after the run. */
async function u6Tables() {
  if (!process.env.POSTGRES_CONTAINER) return [];
  const out = await psql(
    "select c.relname, c.reltuples::bigint, pg_total_relation_size(c.oid) from pg_class c " +
      "where c.relname in ('order_evaluation', 'order_rejection', 'rejection_reason_detail', 'risk_purge_run') " +
      'order by c.relname',
  );
  return out
    .trim()
    .split('\n')
    .filter(Boolean)
    .map((line) => {
      const [table, rows, bytes] = line.split('|');
      return { table, rows: Number(rows), megabytes: Math.round(Number(bytes) / 1024 / 1024) };
    });
}

function ms(seconds) {
  return seconds === null ? 'sem dados' : `${Math.round(seconds * 1000)} ms`;
}

/** A p95 in milliseconds with 2 decimals (the samples are exact to 1 microsecond). */
function msPrecise(seconds) {
  return seconds === null ? 'sem dados' : `${(seconds * 1000).toFixed(2).replace('.', ',')} ms`;
}

function u6Markdown(report) {
  const w = report.windows;
  const tables = report.tables.map((t) => `| \`${t.table}\` | ${t.rows} | ${t.megabytes} MB |`).join('\n');
  const batches = report.purge.batches;
  const later = batches.filter((b) => b.batch > 1).map((b) => b.durationMs);
  const ratio =
    w.beforePurge.evaluate && w.withPurge.evaluate !== null
      ? `${((w.withPurge.evaluate / w.beforePurge.evaluate - 1) * 100).toFixed(1).replace('.', ',')}%`
      : 'n/d';
  return `# Carga local — U6 Barreira de limites (${report.date})

Gerado por \`scripts/load-test.sh\` (\`LOAD_SCENARIO=u6\`).

- Pessoas: ${report.people} · bots: ${report.preparation.bots ?? 'n/d'} · leitores da C21: ${report.users} · duração: ${report.durationSeconds} s · expurgo disparado em ${report.purgeAtSeconds} s
- Preparação: ${report.risk.rejectionsSeeded ?? 0} recusas e ${report.risk.oldApprovedSeeded ?? 0} aprovadas antigas semeadas em ${report.preparationSeconds} s
- Avaliações ao fim: ${report.risk.evaluations ?? 0} (aprovadas ${report.risk.approved ?? 0}, recusadas ${report.risk.rejected ?? 0}, puladas sem preço ${report.risk.skipped ?? 0}, falhas técnicas ${report.risk.cycleFailures ?? 0})
- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**

## Janela sem expurgo

| Medida | p95 | Limite |
|---|---|---|
| \`OrderGate.evaluate\` (${w.beforePurge.evaluateSamples} amostras) | ${msPrecise(w.beforePurge.evaluate)} | 250 ms |
| C21 \`GET /api/v1/bots/{botId}/rejections\` | ${ms(w.beforePurge.rejections)} | 1000 ms |

## Janela com expurgo

| Medida | p95 | Limite |
|---|---|---|
| \`OrderGate.evaluate\` (${w.withPurge.evaluateSamples} amostras) | ${msPrecise(w.withPurge.evaluate)} | 250 ms e no máximo 10% acima da primeira janela |
| C21 \`GET /api/v1/bots/{botId}/rejections\` | ${ms(w.withPurge.rejections)} | 1000 ms |

- p95 de \`OrderGate.evaluate\` com expurgo em relação à janela sem expurgo: ${ratio} (limite +10%)
- Forma de cálculo do p95 de \`OrderGate.evaluate\`: ${report.evaluateMethod}. Só como referência, a faixa do histograma \`loadtest_risk_evaluate_seconds\` (a medida até a volta 2) deu ${ms(w.beforePurge.evaluateHistogramBucket)} sem expurgo e ${ms(w.withPurge.evaluateHistogramBucket)} com expurgo
- Rodada do expurgo: ${report.risk.purgeResult ?? 'não rodou'}; apagadas ${report.risk.purgeDeleted ?? 0} em ${report.risk.purgeBatches ?? 0} lotes; tamanho do lote ${report.batchSize}
- Lotes no log (duração arredondada para cima em ms): ${batches.length}; lote 1 ${batches.find((b) => b.batch === 1)?.durationMs ?? 'n/d'} ms; maior ${Math.max(0, ...batches.map((b) => b.durationMs))} ms; lotes 2 em diante de ${later.length === 0 ? 'n/d' : `${Math.min(...later)} a ${Math.max(...later)} ms`} (limite ${U6_LIMITS.batchMs} ms, todos os lotes, o 1 incluído)
- Aquecimento antes do lote 1 (fora do tempo dos lotes): ${report.purge.warmUps.length === 0 ? 'não registrado' : report.purge.warmUps.map((w) => `${w} ms`).join(', ')}

## Banco

| Tabela | Linhas (estimadas) | Tamanho com índices |
|---|---|---|
${tables}

- Planos sem \`Seq Scan\` em \`order_evaluation\` ou \`order_rejection\` (página da C21, procura da decisão, seleção do expurgo): ${report.plans.checked ? (report.plans.seqScan.length === 0 ? 'sim' : `não (${report.plans.seqScan.join(', ')})`) : `não conferido (${report.plans.reason})`}
- Espera do pool: máximo de ${report.pool.maxPending} conexões pendentes; maior sequência ${report.pool.longestPendingSeconds} s (limite 10 s)
- Memória máxima: api ${Math.round(report.maxMemoryMb.api ?? 0)} MB, postgres ${Math.round(report.maxMemoryMb.postgres ?? 0)} MB (limite ${MEMORY_LIMIT_MB} MB)
- Leituras da C21: ${report.reads} com 200, ${report.notYetEvaluated} com 404 (bot ainda não avaliado), erros de cliente ${report.errors}, novos logins ${report.reauthenticated}
- Falhas: ${report.failures.length === 0 ? 'nenhuma' : report.failures.join(', ')}
`;
}

async function runU6() {
  const preparationStarted = Date.now();
  const people = await u7People();
  const preparation = await waitForPreparation();
  const risk = await waitForRisk();
  const preparationSeconds = Math.round((Date.now() - preparationStarted) / 1_000);
  for (const person of people) {
    await signIn(person);
    person.bots = await botsOf(person);
    if (person.bots.length === 0) throw new Error('a person of the load has no bot');
  }
  const purgeAtMs = Number(risk.purgeAtSeconds ?? 300) * 1_000;
  const cyclesStarted = Date.parse(risk.cyclesStartedAt);
  const windowEnd = cyclesStarted + purgeAtMs;
  const deadline = cyclesStarted + DURATION_S * 1_000;
  const state = { errors: 0, reauthenticated: 0, notYetEvaluated: 0, reads: 0 };
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const route = '/api/v1/bots/{botId}/rejections';
  const snapshots = { start: routeBuckets(await prometheus(), route) };
  const firstWindow = new Promise((resolve) => setTimeout(resolve, Math.max(0, windowEnd - Date.now()))).then(
    async () => {
      snapshots.purge = routeBuckets(await prometheus(), route);
    },
  );
  await Promise.all([
    ...people.map((person, i) => u6User(i, deadline, person, state)),
    watchPool(deadline, pool),
    watchMemory(deadline, memory),
    firstWindow,
    new Promise((resolve) => setTimeout(resolve, Math.max(0, deadline - Date.now()))),
  ]);
  const metrics = await prometheus();
  snapshots.end = routeBuckets(metrics, route);
  const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
  const riskDetails = health.components?.loadtestRisk?.details ?? {};
  const evaluateSamples = parseEvaluateSamples(riskDetails);
  delete riskDetails.evaluateMicros;
  const report = {
    scenario: 'u6',
    date: new Date().toISOString().slice(0, 10),
    people: people.length,
    users: people.length,
    durationSeconds: DURATION_S,
    purgeAtSeconds: purgeAtMs / 1_000,
    batchSize: 1000,
    preparation,
    preparationSeconds,
    risk: riskDetails,
    evaluateMethod: U6_EVALUATE_METHOD,
    windows: {
      beforePurge: {
        evaluate: evaluateP95(evaluateSamples.beforePurge),
        evaluateSamples: evaluateSamples.beforePurge.length,
        evaluateHistogramBucket: p95Between(new Map(), windowBuckets(metrics, 'before-purge')),
        rejections: p95Between(snapshots.start, snapshots.purge ?? snapshots.end),
      },
      withPurge: {
        evaluate: evaluateP95(evaluateSamples.withPurge),
        evaluateSamples: evaluateSamples.withPurge.length,
        evaluateHistogramBucket: p95Between(new Map(), windowBuckets(metrics, 'with-purge')),
        rejections: p95Between(snapshots.purge ?? snapshots.end, snapshots.end),
      },
    },
    purge: await purgeLog(),
    plans: await u6Plans(),
    tables: await u6Tables(),
    pool,
    maxMemoryMb: memory.maxMemoryMb,
    ...state,
  };
  const w = report.windows;
  const slowBatches = report.purge.batches.filter((b) => b.durationMs > U6_LIMITS.batchMs).length;
  report.failures = [
    ...evaluateWindowFailures(evaluateSamples.beforePurge, evaluateSamples.withPurge, U6_LIMITS),
    ...[
      ['p95 C21 before the purge', w.beforePurge.rejections, U6_LIMITS.rejectionsS],
      ['p95 C21 with the purge', w.withPurge.rejections, U6_LIMITS.rejectionsS],
    ]
      .filter(([, value, limit]) => value === null || value > limit)
      .map(([name]) => name),
    ...(report.risk.purgeResult === 'SUCCEEDED' ? [] : ['purge round did not succeed']),
    ...(report.purge.batches.length === 0 ? ['no purge batch in the log'] : []),
    ...(slowBatches > 0 ? [`${slowBatches} purge batches above ${U6_LIMITS.batchMs} ms`] : []),
    ...(report.plans.seqScan.length > 0 ? ['query plan'] : []),
    ...(state.errors > 0 ? ['client errors'] : []),
    ...(Number(report.risk.cycleFailures ?? 0) > 0 ? ['cycle failures'] : []),
    ...(pool.longestPendingSeconds > 10 ? ['pool wait'] : []),
    ...Object.entries(memory.maxMemoryMb)
      .filter(([, mb]) => mb > MEMORY_LIMIT_MB)
      .map(([name]) => `memory ${name}`),
  ];
  report.passed = report.failures.length === 0;
  delete report.plans.plans;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u6-risk-control-${report.date}.md`, u6Markdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'u6') {
  await runU6();
}

// ---------------------------------------------------------------------------------------------------------------------
//   LOAD_SCENARIO=u5  (cicd-pipeline.md of U5) api and worker with test,loadtest. The people of u7 (smoke account plus
//                     one invited account each) make 3 ACTIVE bots each through the real C4 routes (create, the three
//                     wizard steps, start), selecting by rule the tokens of the frequent-signal scenario (liquidity
//                     >= 1.000.000 USDC). The bot seed of the api then writes 20000 decisions on one bot of each person
//                     (health component loadtestBots). For DURATION_S (30 minutes; the 5 slices that fit whole in it,
//                     scripts/load/u5-slices.mjs) the worker cycles run with
//                     the stopwatch of the loadtest profile while 20 users act every 2 s (list, S5 screen with its calls
//                     in parallel, decisions, templates, pause and resume) with 20 live channels open.
//                     Limits: p95 cycle <= 2 s (NFR2.1, timer loadtest_bots_cycle_seconds of the worker actuator), p95
//                     barrier plus execution <= 500 ms (NFR2.3, loadtest_bots_gate_seconds), zero decisions for stale
//                     data and every slice completed (NFR2.2), p95 of each C4 route <= 1 s (NFR3.1), p95 of the S5
//                     calls together <= 2 s (NFR3.2), p95 from a command answer to its bot.state event <= 4 s (NFR3.3),
//                     at most 14 active connections in the worker pool and no acquisition above 1 s, memory of api,
//                     postgres and worker <= 900 MB. Report: docs/perf/u5-bots-decision-<date>.md.
const U5_LIMITS = {
  cycleS: 2.0,
  gateS: 0.5,
  routesS: 1.0,
  screenS: 2.0,
  liveS: 4.0,
  maxConnections: 14,
  acquireS: 1.0,
};
const WORKER_MANAGEMENT = process.env.WORKER_MANAGEMENT_URL ?? 'http://127.0.0.1:8082';
const U5_ROUTES = [
  '/api/v1/bots',
  '/api/v1/bots/{botId}',
  '/api/v1/bots/{botId}/decisions',
  '/api/v1/bots/{botId}/commands/{command}',
  '/api/v1/strategy-templates',
  // 261216-web-canvas-fidelity U2 (Step 19): the PAPER equity and the P&L of the period of the new dashboard, read
  // with the list of the bots (which carries the last order of each bot) at every opening.
  ...U5_DASHBOARD_ROUTES,
];
const U5_PARAMETERS = {
  windowMinutes: '15',
  volumeGrowthMinPct: '20.0000',
  priceRiseMinPct: '2.0000',
  takeProfitPct: '10.0000',
  stopLossPct: '5.0000',
  maxHoldMinutes: '240',
  buyFractionPct: '10.0000',
};
const U5_LIMITS_OF_BOT = {
  maxOrderSize: '100.000000',
  maxTokenExposure: '200.000000',
  maxTotalExposure: '500.000000',
  maxDailyLoss: '50.000000',
  maxDrawdown: '10.0000',
  maxSlippage: '2.0000',
  minLiquidity: '10000.000000',
  minIntervalSeconds: 240,
};

/** A C4 call of a person with a fresh Idempotency-Key on writes; signs the person in again on 401. */
async function u5Call(person, method, path, body) {
  for (let attempt = 0; attempt < 2; attempt += 1) {
    const headers = { Authorization: `Bearer ${person.token}` };
    if (method !== 'GET') headers['Idempotency-Key'] = randomUUID();
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const response = await fetch(`${API}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    if (response.status === 401 && attempt === 0) {
      await signIn(person);
      continue;
    }
    return { status: response.status, body: await response.json().catch(() => ({})) };
  }
  throw new Error('unreachable');
}

/**
 * Three ACTIVE bots of a person, made exactly as the wizard makes them. 261201-bot-delete-discovery U1 (PD-3,
 * NFR4.1): the second bot of each person is in the automatic discovery; the first (the heavy one, with the seeded
 * decisions) and the third (paused and resumed by the user) keep their own rule. A person has at most 3 ACTIVE bots
 * (BotStateMachine.ACTIVE_LIMIT), so the discovery bot takes the place of the second one, never a fourth.
 */
async function u5Bots(person) {
  person.bots = [];
  for (let n = 1; n <= 3; n += 1) {
    const created = await u5Call(person, 'POST', '/api/v1/bots', { templateId: 'MOMENTUM_VOLUME', name: `Carga ${n}` });
    if (created.status !== 201 && created.status !== 200) throw new Error(`create bot failed with ${created.status}`);
    const botId = created.body.botId;
    const steps = [
      {
        step: 1,
        parameters: U5_PARAMETERS,
        tokenSelection: u5Selection(n),
      },
      { step: 2, limits: U5_LIMITS_OF_BOT, virtualBalance: '1000.000000' },
      { step: 3 },
    ];
    for (const step of steps) {
      const saved = await u5Call(person, 'PUT', `/api/v1/bots/${botId}/draft`, step);
      if (saved.status !== 200) throw new Error(`draft step ${step.step} failed with ${saved.status}`);
    }
    const started = await u5Call(person, 'POST', `/api/v1/bots/${botId}/commands/start`);
    if (started.status !== 200) throw new Error(`start failed with ${started.status}`);
    person.bots.push(botId);
  }
}

/** Waits for the health component loadtestBots to be UP with state READY (decisions seeded), at most 60 minutes. */
async function waitForBots() {
  const deadline = Date.now() + 60 * 60 * 1_000;
  let lastProgress = 0;
  while (Date.now() < deadline) {
    const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
    const component = health.components?.loadtestBots;
    if (!component) {
      throw new Error('the load bot seed is not active: SPRING_PROFILES_ACTIVE=test,loadtest and LOADTEST_U5_ENABLED=true');
    }
    const details = component.details ?? {};
    if (details.state === 'FAILED') throw new Error(`the load bot seed failed: ${details.failure}`);
    if (details.state === 'READY') return details;
    if (Date.now() - lastProgress > 60_000) {
      lastProgress = Date.now();
      console.warn(
        `bot preparation: ${details.state}, active ${details.activeBots}/${details.botsExpected}, decisions ${details.decisionsSeeded}/${details.decisionsExpected}`,
      );
    }
    await new Promise((resolve) => setTimeout(resolve, 10_000));
  }
  throw new Error('the preparation of the bot load did not finish in 60 minutes');
}

/**
 * The live channel of a person (C7), read with fetch and the Authorization header (never EventSource). Each bot.state
 * event after a command of that person gives one latency sample; the channel reopens after auth.expired.
 */
async function u5Channel(person, deadline, state) {
  while (Date.now() < deadline) {
    const abort = new AbortController();
    const stop = setTimeout(() => abort.abort(), Math.max(0, deadline - Date.now()));
    try {
      const response = await fetch(`${API}/api/v1/stream/dashboard`, {
        headers: { Authorization: `Bearer ${person.token}`, Accept: 'text/event-stream' },
        signal: abort.signal,
      });
      if (response.status === 401) {
        await signIn(person);
        continue;
      }
      if (response.status !== 200) {
        state.channelErrors += 1;
        await new Promise((resolve) => setTimeout(resolve, 2_000));
        continue;
      }
      state.channelsOpened += 1;
      const decoder = new TextDecoder();
      let buffer = '';
      for await (const chunk of response.body) {
        buffer += decoder.decode(chunk, { stream: true });
        let end;
        while ((end = buffer.indexOf('\n\n')) >= 0) {
          const event = /^event:\s*(.+)$/m.exec(buffer.slice(0, end))?.[1]?.trim();
          buffer = buffer.slice(end + 2);
          if (event === 'bot.state' && person.commandAt) {
            state.liveLatencies.push((Date.now() - person.commandAt) / 1_000);
            person.commandAt = null;
          }
          if (event === 'auth.expired') await signIn(person);
        }
      }
    } catch (failure) {
      if (failure.name !== 'AbortError') {
        state.channelErrors += 1;
        console.error(`channel: ${failure.name}`);
      }
    } finally {
      clearTimeout(stop);
    }
  }
}

/** One person acting every 2 s: list, the S5 screen (its calls in parallel), decisions, templates, pause and resume. */
async function u5User(index, deadline, person, state) {
  const [heavyBot, , commandBot] = person.bots;
  let paused = false;
  let step = index;
  while (Date.now() < deadline) {
    const started = Date.now();
    try {
      const kind = step % 5;
      if (kind === 0) {
        // 261216-web-canvas-fidelity U2 (Step 19): one opening of the dashboard - the list of the bots with the last
        // order of each one, the PAPER equity and the P&L of the last 7 days, in parallel as the screen sends them.
        const calls = await Promise.all(u5DashboardCalls(Date.now()).map((path) => u5Call(person, 'GET', path)));
        state.errors += calls.filter((call) => call.status !== 200).length;
        // 261216-web-canvas-fidelity U3 (Step 22; NFR8.25, NFR8.26): then the screen P&L of the canvas with "7 dias"
        // and the comparison - the PAPER block with the count of the orders, the P&L with the previous window and the
        // first page of the PAPER ledger with the symbols, in parallel as the screen sends them.
        const pnl = await Promise.all(u5PnlCalls(Date.now()).map((path) => u5Call(person, 'GET', path)));
        state.errors += pnl.filter((call) => call.status !== 200).length;
      } else if (kind === 1) {
        const screenStarted = Date.now();
        const calls = await Promise.all([
          u5Call(person, 'GET', `/api/v1/bots/${heavyBot}`),
          u5Call(person, 'GET', `/api/v1/bots/${heavyBot}/day-usage`),
          u5Call(person, 'GET', `/api/v1/bots/${heavyBot}/trades?limit=20`),
          u5Call(person, 'GET', `/api/v1/bots/${heavyBot}/rejections?limit=20`),
          u5Call(person, 'GET', `/api/v1/bots/${heavyBot}/decisions?limit=20`),
        ]);
        state.screens.push((Date.now() - screenStarted) / 1_000);
        // 404 of C21 means "no rejection yet" (U6); any other status but 200 is an error.
        state.errors += calls.filter((c, i) => c.status !== 200 && !(i === 3 && c.status === 404)).length;
      } else if (kind === 2) {
        const page = await u5Call(person, 'GET', `/api/v1/bots/${heavyBot}/decisions?limit=50`);
        if (page.status !== 200) state.errors += 1;
      } else if (kind === 3) {
        const templates = await u5Call(person, 'GET', '/api/v1/strategy-templates');
        if (templates.status !== 200) state.errors += 1;
      } else {
        const command = paused ? 'resume' : 'pause';
        const answer = await u5Call(person, 'POST', `/api/v1/bots/${commandBot}/commands/${command}`);
        if (answer.status === 200) {
          person.commandAt = Date.now();
          paused = !paused;
          state.commands += 1;
        } else if (answer.status !== 409) {
          state.errors += 1;
          console.error(`user ${index}: status ${answer.status} on ${command}`);
        }
      }
    } catch (failure) {
      state.errors += 1;
      console.error(`user ${index}: ${failure.name}`);
    }
    step += 1;
    await new Promise((resolve) => setTimeout(resolve, Math.max(0, 2_000 - (Date.now() - started))));
  }
}

/** The worker pool, every 5 s: the most active connections and the longest acquisition seen. */
async function watchWorkerPool(deadline, report) {
  while (Date.now() < deadline) {
    try {
      const metrics = await (await fetch(`${WORKER_MANAGEMENT}/actuator/prometheus`)).text();
      const read = (prefix) => {
        const line = metrics.split('\n').find((l) => l.startsWith(prefix));
        return line ? Number(line.split(' ').at(-1)) : 0;
      };
      report.maxActive = Math.max(report.maxActive, read('hikaricp_connections_active{'));
      report.maxPending = Math.max(report.maxPending, read('hikaricp_connections_pending{'));
      report.maxAcquireS = Math.max(report.maxAcquireS, read('hikaricp_connections_acquire_seconds_max{'));
    } catch (failure) {
      report.readErrors += 1;
      console.error(`worker pool read: ${failure.name}`);
    }
    await new Promise((resolve) => setTimeout(resolve, 5_000));
  }
}

/** The stopwatch lines of the worker log (one per cycle). */
async function stopwatchLines() {
  if (!process.env.WORKER_CONTAINER) return [];
  const { stdout, stderr } = await run('docker', ['logs', process.env.WORKER_CONTAINER], {
    maxBuffer: 512 * 1024 * 1024,
  });
  // 261201-bot-delete-discovery U1 (PD-3): each line also carries selection=<kind> (scripts/load/u5-discovery.mjs).
  return parseStopwatch(`${stdout}\n${stderr}`);
}

/** NFR4.1: the discovery cycles of the run with a selected token, from cycle_selection_record. */
async function u5CyclesWithToken(startedAt) {
  if (!process.env.POSTGRES_CONTAINER) return null;
  return parseCyclesWithToken(await psql(cyclesWithTokenSql(new Date(startedAt).toISOString())));
}

/** Gate (b) of NFR4.1: the p95 of the own-filter cycles of the run of the previous commit, in ms, when given. */
function u5BaselineCustomP95Ms() {
  const value = process.env.U5_BASELINE_CUSTOM_P95_MS;
  if (value === undefined || value === '') return null;
  const number = Number(value);
  if (!Number.isFinite(number) || number <= 0) throw new Error('U5_BASELINE_CUSTOM_P95_MS must be a positive number');
  return number;
}

/** NFR2.2 and the slices that fit whole in the run (scripts/load/u5-slices.mjs), from the database of the run. */
async function u5Database(startedAt, endedAt) {
  if (!process.env.POSTGRES_CONTAINER) return { checked: false };
  const since = new Date(startedAt).toISOString();
  const value = async (sql) => Number((await psql(sql)).trim() || 0);
  const expected = expectedU5Slices(startedAt, endedAt);
  return {
    checked: true,
    staleDecisions: await value(
      `select count(*) from decision where no_trade_reason = 'STALE_DATA' and created_at >= '${since}'`,
    ),
    slicesExpected: expected.length,
    slices: await value(u5SlicesSql(expected)),
    buyDecisions: await value(`select count(*) from decision where action = 'BUY' and created_at >= '${since}'`),
    sellDecisions: await value(`select count(*) from decision where action = 'SELL' and created_at >= '${since}'`),
    failedCycles: await value(`select count(*) from bot_cycle where status = 'FAILED' and started_at >= '${since}'`),
    completedCycles: await value(
      `select count(*) from bot_cycle where status = 'COMPLETED' and started_at >= '${since}'`,
    ),
    decisions: await value('select count(*) from decision'),
  };
}

function u5Markdown(report) {
  const routes = Object.entries(report.routes)
    .map(([route, p95]) => `| \`${route}\` | ${ms(p95)} | 1000 ms |`)
    .join('\n');
  const db = report.database;
  return `# Carga local — U5 Bots e decisão (${report.date})

Gerado por \`scripts/load-test.sh\` (\`LOAD_SCENARIO=u5\`).

- Pessoas: ${report.people} · bots ativos: ${report.people * 3} · duração: ${report.durationSeconds} s · fonte simulada no cenário de sinais frequentes
- Preparação: ${report.seed.decisionsSeeded ?? 0} decisões semeadas em ${report.preparationSeconds} s
- Painel: ${report.dashboardSeed.markedAccounts} contas PAPER marcadas e ${report.dashboardSeed.confirmedOrders} ordens REAL \`CONFIRMED\` semeadas; cada abertura lê a lista dos bots, o patrimônio PAPER e o P&L dos últimos 7 dias
- Tela P&L: ${report.pnlSeed?.paperFills ?? 'sem dado'} execuções PAPER e ${report.pnlSeed?.snapshots ?? 'sem dado'} retratos horários semeados; cada abertura do painel lê também o bloco PAPER com as ordens, o P&L com a janela anterior e a primeira página do ledger
- GC da api (só registrado): ${report.gc?.pauses ?? 'sem dado'} pausas somando ${report.gc?.pauseSeconds ?? 'sem dado'} s; maior pausa ${report.gc?.maxPauseSeconds ?? 'sem dado'} s; maior heap em uso ${report.gc ? Math.round(report.gc.maxHeapMb) : 'sem dado'} MB
- Plano da contagem das ordens PAPER (só registrado):

\`\`\`
${report.paperCountPlan ?? 'sem dado'}
\`\`\`
- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**

## Ciclo (worker)

| Medida | p95 | Limite |
|---|---|---|
| Ciclo inteiro (NFR2.1) | ${ms(report.cycle)} | 2000 ms |
| Barreira mais execução (NFR2.3) | ${ms(report.gate)} | 500 ms |

- Linhas do cronômetro: ${report.stopwatch.lines}; maior ciclo ${report.stopwatch.maxTotalMs} ms; falhas ${report.stopwatch.failed}
- Fatias completas: ${db.checked ? `${db.slices} de ${db.slicesExpected} que cabem inteiras na janela` : 'não conferido'}; ciclos completos ${db.completedCycles ?? 'n/d'}, com falha ${db.failedCycles ?? 'n/d'}
- Decisões por dado desatualizado durante a carga (NFR2.2): ${db.checked ? db.staleDecisions : 'não conferido'} (limite 0)
${u5DecisionsLine(db)}
- Pool do worker: no máximo ${report.workerPool.maxActive} conexões ativas (limite ${U5_LIMITS.maxConnections}); maior espera ${report.workerPool.maxAcquireS.toFixed(3)} s (limite 1 s)

## Rotas C4 (NFR3.1)

| Rota | p95 | Limite |
|---|---|---|
${routes}

## Tela S5 e canal ao vivo

- Tela S5, chamadas em paralelo (NFR3.2): p95 ${ms(report.screen)} (limite 2000 ms) em ${report.screens} aberturas
- Canal ao vivo, da resposta do comando ao evento \`bot.state\` (NFR3.3): p95 ${ms(report.live)} (limite 4000 ms) em ${report.liveSamples} amostras; canais abertos ${report.channelsOpened}, erros ${report.channelErrors}
- Comandos aceitos: ${report.commands}; erros de cliente ${report.errors}
- Memória máxima: api ${Math.round(report.maxMemoryMb.api ?? 0)} MB, postgres ${Math.round(report.maxMemoryMb.postgres ?? 0)} MB, worker ${Math.round(report.maxMemoryMb.worker ?? 0)} MB (limite ${MEMORY_LIMIT_MB} MB)
- Falhas: ${report.failures.length === 0 ? 'nenhuma' : report.failures.join(', ')}

${discoveryMarkdown(report.selection.groups, report.selection.cyclesWithToken, report.selection.baselineCustomP95Ms)}`;
}

/**
 * 261201-bot-delete-discovery U2 (PD-2; NFR4.1, NFR4.2): marks DELETED_SHARE of the bots of each person through the
 * route DELETE /api/v1/bots/{botId} (scripts/load/bot-deletion-seed.mjs). With `fromExisting`, the PAPER bots of the
 * seed with history are stopped and deleted first; the rest are new bots without orders. Stops the run when a person
 * ends below the share. Returns what the report records.
 */
async function markDeletedShare(people, { fromExisting, botsToCome = 0 }) {
  const io = deletionIo(API, signIn);
  const result = { share: DELETED_SHARE, marked: 0, refused: 0, withHistory: 0, people: people.length };
  for (const person of people) {
    const listed = await io.request(person, 'GET', '/api/v1/bots?limit=100');
    if (listed.status !== 200) throw new Error(`listBots before the deletions failed with ${listed.status}`);
    // u5 marks its bots BEFORE the 3 ACTIVE ones exist (so a new bot can be started and stopped for its history),
    // counting them in the total of the person.
    const items = [...(listed.body.items ?? []), ...Array.from({ length: botsToCome }, () => ({}))];
    const paperWithHistory = items
      .filter((bot) => bot.market === 'PAPER' && bot.state === 'ACTIVE')
      .map((bot) => bot.botId);
    const plan = deletionPlan({
      total: items.length,
      fromExisting,
      // Keep at least one PAPER bot of the seed for the reads of C5 and C6 (targetsOf).
      existingAvailable: Math.max(0, paperWithHistory.length - 1),
    });
    const done = await seedDeletions({ person, plan, existingIds: paperWithHistory, io });
    if (done.marked / plan.total < DELETED_SHARE || markedShare(plan) < DELETED_SHARE) {
      throw new Error(`a person ended with ${done.marked} of ${plan.total} bots marked, below ${DELETED_SHARE}`);
    }
    result.marked += done.marked;
    result.refused += done.refused;
    result.withHistory += done.withHistory;
  }
  return result;
}

async function runU5() {
  const baselineCustomP95Ms = u5BaselineCustomP95Ms();
  const preparationStarted = Date.now();
  const people = await u7People();
  // 261201-bot-delete-discovery U2 (PD-2, NFR4.2): 30% of the bots of each person marked as deleted, all of them new
  // bots, half with history (started and stopped before the 3 ACTIVE bots of the measure exist, so the limit of 3 ACTIVE
  // bots never refuses the start); the 3 ACTIVE bots keep the cycles of the measure.
  const deletions = await markDeletedShare(people, { fromExisting: false, botsToCome: 3 });
  for (const person of people) await u5Bots(person);
  // 261216-web-canvas-fidelity U2 (Step 19): the open PAPER accounts of the run marked and one STOPPED REAL bot per
  // person with CONFIRMED orders, so the list reads the last order of both modes and the equity is known.
  await psql(u5MarkedAccountsSql());
  for (const statement of u5RealOrdersSql(U5_REAL_ORDERS_PER_BOT).split('\n')) await psql(statement);
  const dashboardSeed = u5DashboardSeedOf(await psql(U5_DASHBOARD_SEED_COUNT_SQL));
  // 261216-web-canvas-fidelity U3 (Step 22): the filled PAPER orders of the bots of the run (the count of "Ordens
  // PAPER") and 14 days of hourly snapshots per person (the comparison with the previous 7 days).
  for (const statement of u5PaperFillsSql(U5_PAPER_FILLS_PER_BOT).split('\n')) await psql(statement);
  await psql(u5SnapshotsSql(U5_SNAPSHOT_HOURS));
  const pnlSeed = u5PnlSeedOf(await psql(U5_PNL_SEED_COUNT_SQL));
  const seed = await waitForBots();
  const preparationSeconds = Math.round((Date.now() - preparationStarted) / 1_000);
  for (const person of people) await signIn(person);
  const startedAt = Date.now();
  const deadline = startedAt + DURATION_S * 1_000;
  const state = {
    errors: 0,
    commands: 0,
    screens: [],
    liveLatencies: [],
    channelsOpened: 0,
    channelErrors: 0,
  };
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const workerPool = { maxActive: 0, maxPending: 0, maxAcquireS: 0, readErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const jvm = { gcPauseMaxSeconds: 0, maxHeapMb: 0 };
  const apiBefore = await prometheus();
  const before = Object.fromEntries(U5_ROUTES.map((route) => [route, routeBuckets(apiBefore, route)]));
  await Promise.all([
    ...people.map((person, i) => u5User(i, deadline, person, state)),
    ...people.map((person) => u5Channel(person, deadline, state)),
    watchPool(deadline, pool),
    watchWorkerPool(deadline, workerPool),
    watchMemory(deadline, memory),
    watchJvm(deadline, jvm),
  ]);
  const apiAfter = await prometheus();
  // 261216-web-canvas-fidelity U3 (Step 22; project.md "Testing Posture"): the pauses of the collector and the heap in
  // use, and the plan of the count of the PAPER orders of one person; only recorded, no gate.
  const gcBefore = u5GcOf(apiBefore);
  const gcAfter = u5GcOf(apiAfter);
  const countPlan = await psql(u5PaperCountPlanSql(u5PnlSampleOf(await psql(U5_PNL_SAMPLE_SQL)), Date.now()));
  const worker = await (await fetch(`${WORKER_MANAGEMENT}/actuator/prometheus`)).text();
  const lines = await stopwatchLines();
  const report = {
    scenario: 'u5',
    date: new Date().toISOString().slice(0, 10),
    people: people.length,
    deletions,
    durationSeconds: DURATION_S,
    preparationSeconds,
    seed,
    dashboardSeed,
    pnlSeed,
    gc: {
      pauses: gcAfter.pauses - gcBefore.pauses,
      pauseSeconds: Number((gcAfter.seconds - gcBefore.seconds).toFixed(3)),
      maxPauseSeconds: jvm.gcPauseMaxSeconds,
      maxHeapMb: jvm.maxHeapMb,
    },
    paperCountPlan: countPlan,
    cycle: timerP95(worker, 'loadtest_bots_cycle_seconds'),
    gate: timerP95(worker, 'loadtest_bots_gate_seconds'),
    stopwatch: {
      lines: lines.length,
      maxTotalMs: Math.max(0, ...lines.map((l) => l.totalMs)),
      failed: lines.filter((l) => l.kind === 'FAILED').length,
    },
    routes: Object.fromEntries(
      U5_ROUTES.map((route) => [route, p95Between(before[route], routeBuckets(apiAfter, route))]),
    ),
    screen: percentile95(state.screens),
    screens: state.screens.length,
    live: percentile95(state.liveLatencies),
    liveSamples: state.liveLatencies.length,
    channelsOpened: state.channelsOpened,
    channelErrors: state.channelErrors,
    commands: state.commands,
    errors: state.errors,
    database: await u5Database(startedAt, deadline),
    pool,
    workerPool,
    maxMemoryMb: memory.maxMemoryMb,
    // 261201-bot-delete-discovery U1 (NFR4.1, PD-3): the cycles of each selection group and the discovery hits.
    selection: {
      groups: selectionGroups(lines),
      cyclesWithToken: await u5CyclesWithToken(startedAt),
      baselineCustomP95Ms,
    },
  };
  report.failures = u5Failures(report, U5_LIMITS, MEMORY_LIMIT_MB);
  report.failures.push(
    ...discoveryFailures(report.selection.groups, report.selection.cyclesWithToken, baselineCustomP95Ms),
  );
  report.passed = report.failures.length === 0;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u5-bots-decision-${report.date}.md`, u5Markdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'u5') {
  await runU5();
}

// ----- u1-legal-documents scenario (performance-design.md "Medição") -----
//   LOAD_SCENARIO=legal  20 users for DURATION_S (300 s): half on /termos and /privacidade of the guest app, half on
//                        /api/v1/legal/**; fails with a page p95 above 2 s, an api p95 above 300 ms or any 5xx.
//                        Report: docs/perf/u1-legal-documents-<date>.md (scripts/load/legal.mjs).
async function runLegalScenario() {
  const report = await runLegal({
    users: USERS,
    durationS: DURATION_S,
    io: {
      fetch: (url, init) => fetch(url, init),
      now: () => Date.now(),
      sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
      webBase: process.env.WEB_BASE_URL ?? 'http://127.0.0.1:3000',
      apiBase: API,
      warn: (line) => console.warn(line),
    },
  });
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u1-legal-documents-${report.date}.md`, legalMarkdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'legal') {
  await runLegalScenario();
}

// ----- 261221-site-comercial U1 scenario "waitlist" (performance-design.md PD-6) -----
//   LOAD_SCENARIO=waitlist  20 people for DURATION_S (300 s), one request for an invite every 2 s each, over the 100000
//                           requests seeded by the loadtest profile. Fails with a p95 above 1 s, any answer other than
//                           202, a container at 900 MB, a wait for a connection above 2 s or no purge during the sends.
//                           U6 (PD-4): each person also sends one visit every 2 s, judged by the same p95, the answer
//                           204 and the number of visits the api counted.
//                           Report: docs/perf/u1-site-waitlist-<date>.md (scripts/load/waitlist.mjs).
async function runWaitlistScenario() {
  const report = await runWaitlist({
    users: USERS,
    durationS: DURATION_S,
    io: {
      fetch: (url, init) => fetch(url, init),
      metrics: async () => {
        const response = await fetch(`${MANAGEMENT}/actuator/prometheus`);
        if (response.status !== 200) throw new Error(`the metrics answered ${response.status}`);
        return response.text();
      },
      now: () => Date.now(),
      sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
      uuid: () => randomUUID(),
      run: randomUUID().slice(0, 8),
      apiBase: API,
      siteOrigin: process.env.SITE_ORIGIN || 'http://localhost:3002',
      watch: async (deadline) => {
        const machine = { maxMemoryMb: {}, gcPauseMaxSeconds: 0, maxHeapMb: 0 };
        await Promise.all([watchMemory(deadline, machine), watchJvm(deadline, machine)]);
        return machine;
      },
      warn: (line) => console.warn(line),
    },
  });
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u1-site-waitlist-${report.date}.md`, waitlistMarkdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'waitlist') {
  await runWaitlistScenario();
}

// ----- u3-reacceptance scenario (performance-design.md NFR3.1, NFR3.2) -----
//   LOAD_SCENARIO=reacceptance  20 outdated guests (acceptance of v1 only, test catalog "reviewed") created through
//                               DATABASE_URL with the `pg` client of apps/web, the same SQL path as the e2e spec; each
//                               one is locked, accepts v2 and passes. Fails with a p95 of the acceptance above 500 ms
//                               or of the lock check above 5 ms (histograms of /actuator/prometheus).
//                               Report: docs/perf/u3-reacceptance-<date>.md (scripts/load/reacceptance.mjs).
async function runReacceptanceScenario() {
  if (!process.env.DATABASE_URL) {
    throw new Error('DATABASE_URL is not set (scripts/load-test.sh exports it for the reacceptance scenario)');
  }
  const { Client } = createRequire(new URL('../../apps/web/package.json', import.meta.url))('pg');
  const client = new Client({ connectionString: process.env.DATABASE_URL });
  await client.connect();
  try {
    const report = await runReacceptance({
      users: USERS,
      io: {
        fetch: (url, init) => fetch(url, init),
        now: () => Date.now(),
        apiBase: API,
        managementBase: MANAGEMENT,
        warn: (line) => console.warn(line),
        insertOutdatedGuest: async (statements) => {
          await client.query('begin');
          try {
            for (const statement of statements) {
              await client.query(statement.text, statement.values);
            }
            await client.query('commit');
          } catch (failure) {
            await client.query('rollback');
            throw failure;
          }
        },
      },
    });
    mkdirSync('docs/perf', { recursive: true });
    writeFileSync(`docs/perf/u3-reacceptance-${report.date}.md`, reacceptanceMarkdown(report));
    console.warn(JSON.stringify(report));
    process.exitCode = report.passed ? 0 : 1;
  } finally {
    await client.end();
  }
  process.exit(process.exitCode ?? 0);
}

if (SCENARIO === 'reacceptance') {
  await runReacceptanceScenario();
}

// ----- u4-data-requests scenario (performance-design.md NFR3.1 to NFR3.3) -----
//   LOAD_SCENARIO=data-requests  20 guests created through SMOKE_INVITE_CODES create a request of each type and list
//                                theirs for DURATION_S (300 s), one action every 2 s, over the 1000 requests seeded by
//                                the loadtest profile; the administrator (SMOKE_ADMIN_WALLET_FILE) reads the list, the
//                                detail and the preview. Fails with a guest p95 above 500 ms, an administrator p95
//                                above 1 s or an unexpected status. Report: docs/perf/u4-data-requests-<date>.md.
async function runDataRequestsScenario() {
  const adminWalletFile = process.env.SMOKE_ADMIN_WALLET_FILE;
  if (!adminWalletFile) {
    throw new Error('SMOKE_ADMIN_WALLET_FILE is not set (scripts/load-test.sh exports it for data-requests)');
  }
  const report = await runDataRequests({
    users: USERS,
    durationS: DURATION_S,
    codes: (process.env.SMOKE_INVITE_CODES ?? '').split(',').filter((code) => code.length > 0),
    adminWallet: walletFromSmokeFile(readFileSync(adminWalletFile, 'utf8')),
    io: {
      fetch: (url, init) => fetch(url, init),
      now: () => performance.now(),
      sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
      apiBase: API,
      warn: (line) => console.warn(line),
    },
  });
  report.date = new Date().toISOString().slice(0, 10);
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u4-data-requests-${report.date}.md`, dataRequestsMarkdown(report));
  console.warn(JSON.stringify(report));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'data-requests') {
  await runDataRequestsScenario();
}

// ----- 261113-trading-real-bot scenario "real" (operation/performance-validation, Q1 to Q5) -----
//   LOAD_SCENARIO=real  the REAL stack of the e2e (local validator, kms-sim, recorded Jupiter, TxSigner) with the pilot
//                       times 2: 21 bot wallets (smoke account as the founder plus SMOKE_INVITE_CODES), 3 REAL bots each,
//                       20 people on the screen and an administrator (SMOKE_ADMIN_WALLET_FILE) for 15 minutes, then
//                       "vender tudo e sacar" in 5 wallets for 5 minutes, then a burst of 21 withdrawals in 10 s every
//                       minute for 5 minutes. Fails on any missed target of scripts/load/real-stats.mjs, any error,
//                       duplicate transaction or growing queue. Report: load-test-report.json and
//                       docs/perf/real-trading-<date>.md. The phases can be shortened only by REAL_*_S, never the limits.
async function runRealScenario() {
  const adminWalletFile = process.env.SMOKE_ADMIN_WALLET_FILE;
  const fixtures = process.env.RECORDED_FIXTURES;
  if (!adminWalletFile || !fixtures || !process.env.TXSIGNER_CONTAINER || !process.env.POSTGRES_CONTAINER) {
    throw new Error('SMOKE_ADMIN_WALLET_FILE, RECORDED_FIXTURES, TXSIGNER_CONTAINER and POSTGRES_CONTAINER are set by scripts/load-test.sh');
  }
  const recorded = Object.fromEntries(
    readFileSync(fixtures, 'utf8')
      .split('\n')
      .map((line) => line.split('=').map((part) => part.trim()))
      .filter(([name, value]) => name && value),
  );
  const rpcBase = process.env.SOLANA_RPC_URL ?? 'http://127.0.0.1:8899';
  const sql = async (text, { seqScanOff = false } = {}) => {
    const { stdout } = await run(
      'docker',
      [
        'exec',
        process.env.POSTGRES_CONTAINER,
        'psql',
        '-qAt',
        '-F',
        '|',
        '-v',
        'ON_ERROR_STOP=1',
        '-U',
        process.env.DB_SUPERUSER ?? 'postgres',
        '-d',
        process.env.DB_NAME ?? 'memetrade',
        ...(seqScanOff ? ['-c', 'set enable_seqscan = off'] : []),
        '-c',
        text,
      ],
      { maxBuffer: 16 * 1024 * 1024 },
    );
    // -q keeps the "SET" of enable_seqscan out of the output: only the rows (or the plan) come back.
    return stdout;
  };
  const seconds = (name, fallback) => Number(process.env[name] ?? fallback);
  const report = await runReal({
    config: {
      ...REAL_DEFAULTS,
      steadyS: seconds('REAL_STEADY_S', REAL_DEFAULTS.steadyS),
      peakS: seconds('REAL_PEAK_S', REAL_DEFAULTS.peakS),
      burstS: seconds('REAL_BURST_S', REAL_DEFAULTS.burstS),
    },
    founder: { address: wallet.address, key },
    adminWallet: walletFromSmokeFile(readFileSync(adminWalletFile, 'utf8')),
    codes: (process.env.SMOKE_INVITE_CODES ?? '').split(',').filter((code) => code.length > 0),
    recorded,
    io: {
      fetch: (url, init) => fetch(url, init),
      now: () => Date.now(),
      wallNow: () => Date.now(),
      sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
      apiBase: API,
      rpcBase,
      rpc: async (method, params) => {
        const response = await fetch(rpcBase, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ jsonrpc: '2.0', id: 1, method, params }),
        });
        const body = await response.json();
        if (body.error) throw new Error(`${method} failed: ${body.error.message}`);
        return body.result;
      },
      sql,
      apiMetrics: async () => (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text(),
      workerMetrics: async () => (await fetch(`${WORKER_MANAGEMENT}/actuator/prometheus`)).text(),
      txsignerMetrics: async () =>
        (
          await run(
            'docker',
            ['exec', process.env.TXSIGNER_CONTAINER, 'wget', '-q', '-O', '-', 'http://127.0.0.1:8444/actuator/prometheus'],
            { maxBuffer: 16 * 1024 * 1024 },
          )
        ).stdout,
      warn: (line) => console.warn(line),
      // 261201-bot-delete-discovery U3 (PD-3): the cycle lines of the worker, grouped by selection.
      stopwatchLines,
    },
  });
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/real-trading-${report.date}.md`, realMarkdown(report));
  console.warn(JSON.stringify({ passed: report.passed, failures: report.failures }));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'real') {
  await runRealScenario();
}

// ----- 261121-paper-real-unico U2 scenario "pnl-by-mode" (nfr-requirements NFR1.1 to NFR1.9, D-NFR1) -----
//   LOAD_SCENARIO=pnl-by-mode  the smoke account plus one account per SMOKE_INVITE_CODES sign in and read C4 once, so
//                              the seed of the loadtest profile (com.memetrade.pnl.loadtest.LoadtestPnlSeed) takes them
//                              from their validated sessions and gives each one 5 PAPER and 5 REAL bots with 2 years of
//                              history; then 20 users read GET /api/v1/pnl/by-mode and GET /api/v1/real/pnl every 2 s
//                              for DURATION_S after PNL_WARMUP_S of warm-up. The gates are in scripts/load/pnl-by-mode.mjs
//                              (p95 of C4 <= 1 s, p95 of the attribution of the P&L path <= 500 ms, no answer other than
//                              200, no mismatch, timeouts <= 0.5%, no other UNAVAILABLE) and the plan of the main REAL
//                              read in scripts/load/pnl-plans.mjs. Report: load-test-report.json and
//                              docs/perf/u2-real-bot-pnl-<date>.md.
//                              261121-paper-real-unico U3 (NFR1.6, D-NFR2, R-04): before the warm-up each person reads
//                              GET /api/v1/bots?market=REAL and ?market=PAPER to choose the bot of C5 and a pair of the
//                              same templateId for C6 (the run stops at once when one is missing); the cycle has 9
//                              labelled reads (scripts/load/pnl-by-mode.mjs) and the report adds `reads` (count, p50,
//                              p95, p99 per label), the sides of C6 UNAVAILABLE by cause, the two groups U2 and U3 and
//                              docs/perf/u3-pnl-views-<date>.md.
async function waitForPnlSeed() {
  const deadline = Date.now() + 90 * 60 * 1_000;
  let lastProgress = 0;
  while (Date.now() < deadline) {
    const health = await (await fetch(`${MANAGEMENT}/actuator/health`)).json().catch(() => ({}));
    const component = health.components?.loadtestPnl;
    if (!component) throw new Error('the pnl seed is not active: SPRING_PROFILES_ACTIVE=test,loadtest and LOADTEST_PNL_PEOPLE');
    const details = component.details ?? {};
    if (details.state === 'FAILED') throw new Error(`the pnl seed failed: ${details.failure}`);
    if (component.status === 'UP' && details.state === 'UP') return details;
    if (Date.now() - lastProgress > 60_000) {
      lastProgress = Date.now();
      console.warn(`pnl seed: ${details.state}, people ${details.peopleSeeded}/${details.peopleExpected}`);
    }
    await new Promise((resolve) => setTimeout(resolve, 10_000));
  }
  throw new Error('the pnl seed did not finish in 90 minutes');
}

async function pnlPlan() {
  if (!process.env.POSTGRES_CONTAINER) return { usesIndex: false, seqScan: false, passed: false, plan: 'not checked' };
  const psql = async (text) =>
    (
      await run(
        'docker',
        ['exec', process.env.POSTGRES_CONTAINER, 'psql', '-qAt', '-F', '|', '-U', process.env.DB_SUPERUSER ?? 'postgres',
          '-d', process.env.DB_NAME ?? 'memetrade', '-c', text],
        { maxBuffer: 16 * 1024 * 1024 },
      )
    ).stdout;
  const sample = parsePnlSample(await psql(PNL_SAMPLE_SQL));
  if (sample === null) return { usesIndex: false, seqScan: false, passed: false, plan: 'no REAL ledger row' };
  const plan = await psql(`EXPLAIN ${pnlPlanQuery(sample)}`);
  return { ...checkPnlPlan(plan), plan };
}

function pnlByModeMarkdown(report) {
  return `# Carga — U2 P&L REAL por bot, cenário pnl-by-mode (${report.date})

Gerado por \`scripts/load-test.sh\` (\`LOAD_SCENARIO=pnl-by-mode\`), 261121-paper-real-unico U2 (NFR1.1 a NFR1.9).

- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**${report.failures.length ? ` (${report.failures.join('; ')})` : ''}
- Pessoas simultâneas: ${report.users}; duração medida: ${report.durationSeconds} s, depois de ${report.warmupSeconds} s de aquecimento
- p95 de \`GET /api/v1/pnl/by-mode\`: ${report.byModeP95Seconds ?? 'sem dado'} s (meta 1 s)
- p95 de \`GET /api/v1/real/pnl\`: ${report.realPnlP95Seconds ?? 'sem dado'} s (só registrado, NFR1.2)
- p95 da atribuição no caminho \`PNL\`: ${report.attributionP95Seconds ?? 'sem dado'} s (meta 0,5 s; o que a leitura espera, decisão do fundador depois do c5b3a66)
- p95 da passada feita pelas threads próprias: ${report.buildP95Seconds ?? 'sem dado'} s (só registrado)
- Leituras de C4 contadas: ${report.readsByMode}; respostas diferentes de 200: ${report.non200}
- Blocos REAL \`UNAVAILABLE\` por causa: ${JSON.stringify(report.unavailable)}; divergências: ${report.mismatches}
- Plano da leitura REAL principal: índice ${report.plan.usesIndex ? 'usado' : 'não usado'}, Seq Scan no ledger ${report.plan.seqScan ? 'sim' : 'não'}
- Maior espera do pool: ${report.longestPendingSeconds} s; memória máxima (MB): ${JSON.stringify(report.maxMemoryMb)}
- Reuso da passada REAL (loop-back 2, só registrado): ${JSON.stringify(report.passReuse ?? {})}; eventos guardados no fim: ${report.passCacheEvents ?? 'sem dado'}
- GC da api (só registrado, depois do be19e3b): ${report.gc?.pauses ?? 'sem dado'} pausas somando ${report.gc?.pauseSeconds ?? 'sem dado'} s; maior pausa ${report.gc?.maxPauseSeconds ?? 'sem dado'} s; maior heap em uso ${report.gc ? Math.round(report.gc.maxHeapMb) : 'sem dado'} MB
`;
}

async function runPnlByModeScenario() {
  const people = await u7People();
  for (const person of people) {
    const response = await fetch(`${API}/api/v1/pnl/by-mode`, { headers: { Authorization: `Bearer ${person.token}` } });
    if (response.status !== 200) throw new Error(`first read of C4 failed with ${response.status}`);
  }
  await waitForPnlSeed();
  for (const person of people) await signIn(person);
  // 261201-bot-delete-discovery U2 (PD-2, NFR4.1): 30% of the bots of each person marked as deleted before the reads,
  // half of them PAPER bots of the seed with history, half new bots without orders.
  const deletions = await markDeletedShare(people, { fromExisting: true });
  // U3: the bot of C5 and the pair of C6 of each person, read through the API like the screens (never from the seed).
  for (const person of people) {
    const bots = async (market) => {
      const response = await fetch(`${API}/api/v1/bots?market=${market}&limit=100`, {
        headers: { Authorization: `Bearer ${person.token}` },
      });
      if (response.status !== 200) throw new Error(`listBots with market ${market} failed with ${response.status}`);
      return (await response.json()).items ?? [];
    };
    person.targets = targetsOf(await bots('PAPER'), await bots('REAL'));
    if (person.targets === null) {
      throw new Error('a person of the seed has no REAL bot or no PAPER and REAL pair of the same templateId');
    }
  }
  const warmupS = Number(process.env.PNL_WARMUP_S ?? 60);
  const io = {
    now: () => Date.now(),
    sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
    get: async (route, person) => {
      let response = await fetch(`${API}${route}`, { headers: { Authorization: `Bearer ${person.token}` } });
      if (response.status === 401) {
        await signIn(person);
        response = await fetch(`${API}${route}`, { headers: { Authorization: `Bearer ${person.token}` } });
      }
      const body = await response.json().catch(() => null);
      return { status: response.status, body };
    },
  };
  const deadline = Date.now() + (warmupS + DURATION_S) * 1_000;
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const jvm = { gcPauseMaxSeconds: 0, maxHeapMb: 0 };
  const traffic = pnlByModeTraffic({ people, warmupS, durationS: DURATION_S, io });
  const watchers = Promise.all([watchPool(deadline, pool), watchMemory(deadline, memory), watchJvm(deadline, jvm)]);
  await new Promise((resolve) => setTimeout(resolve, warmupS * 1_000));
  const before = snapshot(await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text());
  const counts = await traffic;
  await watchers;
  const metrics = await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
  const after = snapshot(metrics);
  const unavailable = Object.fromEntries(
    Object.keys(after.unavailable).map((cause) => [cause, after.unavailable[cause] - before.unavailable[cause]]),
  );
  const compareUnavailable = Object.fromEntries(
    Object.keys(after.compareUnavailable).map((cause) => [
      cause,
      after.compareUnavailable[cause] - before.compareUnavailable[cause],
    ]),
  );
  const { times, ...measured } = counts;
  const plan = await pnlPlan();
  const report = {
    scenario: SCENARIO,
    date: new Date().toISOString().slice(0, 10),
    users: people.length,
    deletions,
    warmupSeconds: warmupS,
    durationSeconds: DURATION_S,
    byModeP95Seconds: p95(metrics, '/api/v1/pnl/by-mode'),
    realPnlP95Seconds: p95(metrics, '/api/v1/real/pnl'),
    attributionP95Seconds: histogramP95(metrics, 'pnl_real_attribution_read_seconds', { path: 'PNL' }),
    // After the load of c5b3a66 (founder decision): the passes of the builders, off the reads; only recorded.
    buildP95Seconds: histogramP95(metrics, 'pnl_real_pass_build_seconds', {}),
    ...measured,
    reads: readStats(times),
    unavailable,
    compareUnavailable,
    mismatches: after.mismatches - before.mismatches,
    passReuse: Object.fromEntries(
      Object.keys(after.passReuse).map((outcome) => [outcome, after.passReuse[outcome] - before.passReuse[outcome]]),
    ),
    passCacheEvents: after.passCacheEvents,
    gc: {
      pauses: after.gcPauses - before.gcPauses,
      pauseSeconds: Number((after.gcPauseSeconds - before.gcPauseSeconds).toFixed(3)),
      maxPauseSeconds: jvm.gcPauseMaxSeconds,
      maxHeapMb: jvm.maxHeapMb,
    },
    plan: { usesIndex: plan.usesIndex, seqScan: plan.seqScan, passed: plan.passed },
    longestPendingSeconds: pool.longestPendingSeconds,
    maxMemoryMb: memory.maxMemoryMb,
    memoryLimitMb: MEMORY_LIMIT_MB,
  };
  report.groups = pnlByModeGroups(report);
  report.failures = pnlByModeFailures(report);
  report.passed = report.failures.length === 0;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  // The report of the U2 keeps its own gates: its failures and result are those of the group U2 (R-04).
  writeFileSync(
    `docs/perf/u2-real-bot-pnl-${report.date}.md`,
    pnlByModeMarkdown({ ...report, passed: report.groups.u2.passed, failures: report.groups.u2.failures }),
  );
  writeFileSync(`docs/perf/u3-pnl-views-${report.date}.md`, pnlViewsMarkdown(report));
  console.warn(JSON.stringify({ passed: report.passed, groups: report.groups }));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'pnl-by-mode') {
  await runPnlByModeScenario();
}

/**
 * 261211-canvas-charts U1 (US4.3; NFR1.1 to NFR1.3, NFR7.5; scripts/load/charts.mjs): the route of the series of the
 * P&L PAPER read by the 20 people of the pnl seed over the three periods, then the hourly pass of the worker measured
 * over them plus 1 000 synthetic accounts with 30 days of snapshots. The pass writes only from hh:00 to hh:19, so after
 * the reads the scenario waits (at most CHARTS_PASS_WAIT_S, 65 minutes by default) for a pass that wrote points.
 */
async function chartsPsql(text) {
  if (!process.env.POSTGRES_CONTAINER) throw new Error('the scenario charts needs POSTGRES_CONTAINER for its seed');
  return (
    await run(
      'docker',
      ['exec', process.env.POSTGRES_CONTAINER, 'psql', '-qAt', '-v', 'ON_ERROR_STOP=1', '-U',
        process.env.DB_SUPERUSER ?? 'postgres', '-d', process.env.DB_NAME ?? 'memetrade', '-c', text],
      { maxBuffer: 16 * 1024 * 1024 },
    )
  ).stdout;
}

async function runChartsScenario() {
  // 261213-canvas-fidelity U2 (BR7.1, R-04): a run too short to measure every crossing is refused before any seed.
  const tooShort = chartsDurationProblem(DURATION_S);
  if (tooShort) {
    console.error(`charts: ${tooShort}`);
    process.exit(1);
  }
  const people = await u7People();
  await waitForPnlSeed();
  for (const person of people) await signIn(person);
  for (const statement of chartsAccountsSql(CHARTS_ACCOUNTS).split('\n')) await chartsPsql(statement);
  await chartsPsql(chartsSnapshotsSql());
  // 261211-canvas-charts U2 (BR5.2): 24 h of 5-minute samples of the 100 synthetic tokens of the trend.
  const trendMints = chartsMints();
  for (const statement of chartsSamplesSql(trendMints).split('\n')) await chartsPsql(statement);
  // 261213-canvas-fidelity U2 (BR7.1, R-01): the CHRT get a recent price, so they are in the list (the control CH).
  await chartsPsql(chartsSearchSeedSql(trendMints));
  // 261211-canvas-charts U3 (BR6.3; NFR1.1 to NFR1.4): 5 000 tokens in the list with 24 h of samples and old hourly
  // points; the recent hourly points are deleted at the end of the warm-up (below).
  const priceMints = chartsPriceMints(CHARTS_PRICE_TOKENS);
  for (const statement of chartsPriceSeedSql(CHARTS_PRICE_TOKENS).split('\n')) await chartsPsql(statement);
  const accounts = Number((await chartsPsql(CHARTS_ACCOUNTS_COUNT_SQL)).trim());
  const workerMetrics = async () => (await fetch(`${WORKER_MANAGEMENT}/actuator/prometheus`)).text();
  const workerBefore = await workerMetrics();
  const warmupS = Number(process.env.CHARTS_WARMUP_S ?? 60);
  const io = {
    now: () => Date.now(),
    sleep: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
    get: async (route, person) => {
      let response = await fetch(`${API}${route}`, { headers: { Authorization: `Bearer ${person.token}` } });
      if (response.status === 401) {
        await signIn(person);
        response = await fetch(`${API}${route}`, { headers: { Authorization: `Bearer ${person.token}` } });
      }
      await response.arrayBuffer();
      return { status: response.status };
    },
  };
  const deadline = Date.now() + (warmupS + DURATION_S) * 1_000;
  const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
  const memory = { maxMemoryMb: {} };
  const jvm = { gcPauseMaxSeconds: 0, maxHeapMb: 0 };
  // 261211-canvas-charts U2 (BR5.2; NFR1.5): the list and the trend of the scanner in the same window; a trend answer
  // reports how many items it carried, so a cut URL (fewer than 100 items or not 200) fails the run.
  const scannerIo = {
    ...io,
    get: async (route, person) => {
      const call = () => fetch(`${API}${route}`, { headers: { Authorization: `Bearer ${person.token}` } });
      let response = await call();
      if (response.status === 401) {
        await signIn(person);
        response = await call();
      }
      if (response.status !== 200) {
        await response.arrayBuffer();
        return { status: response.status };
      }
      const body = await response.json();
      if (route.startsWith('/api/v1/scanner/trends')) {
        return { status: response.status, items: Array.isArray(body.items) ? body.items.length : 0 };
      }
      // 261213-canvas-fidelity U2 (BR7.1): the matched total of a list answer, for the probe and the invalid measure.
      return { status: response.status, matched: matchedOf(body), items: body.items };
    },
  };
  // 261213-canvas-fidelity U2 (BR7.1, R-01): the probe of the universe before the measure, and the terms of the first
  // page; below the floors the run is an invalid measure, without traffic.
  const probePerson = people[0];
  const firstPage = await scannerIo.get(SCANNER_LIST_ROUTE, probePerson);
  const searchRoute = (term) => `${SCANNER_LIST_ROUTE}&${new URLSearchParams({ search: term }).toString()}`;
  const probe = {
    universe: firstPage.matched,
    ch: (await scannerIo.get(searchRoute(SEARCH_CONTROL_PREFIX), probePerson)).matched,
    broad: (await scannerIo.get(searchRoute(SEARCH_BROAD_PREFIX), probePerson)).matched,
  };
  const terms = scannerSearchTerms(firstPage.items);
  const probeProblems = chartsSearchSeedProblems(probe);
  if (probeProblems.length > 0) {
    const invalid = {
      scenario: SCENARIO,
      date: new Date().toISOString().slice(0, 10),
      invalidMeasure: true,
      probe,
      terms,
      failures: probeProblems.map((problem) => `invalid measure: ${problem}`),
      passed: false,
    };
    writeFileSync('load-test-report.json', JSON.stringify(invalid, null, 2));
    console.warn(JSON.stringify({ passed: false, failures: invalid.failures }));
    process.exit(1);
  }
  const traffic = chartsTraffic({ people, warmupS, durationS: DURATION_S, io });
  const scannerReads = scannerTraffic({
    people,
    warmupS,
    durationS: DURATION_S,
    io: scannerIo,
    mints: trendMints,
    terms,
  });
  const priceReads = priceTraffic({ people, warmupS, durationS: DURATION_S, io, mints: priceMints });
  const watchers = Promise.all([watchPool(deadline, pool), watchMemory(deadline, memory), watchJvm(deadline, jvm)]);
  await new Promise((resolve) => setTimeout(resolve, warmupS * 1_000));
  const before = snapshot(await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text());
  // 261211-canvas-charts U3: the next price pass recovers 23 hours while the people read.
  await chartsPsql(CHARTS_PRICE_RESET_SQL);
  const priceWorkerBefore = await workerMetrics();
  const counts = await traffic;
  const scannerCounts = await scannerReads;
  const priceCounts = await priceReads;
  await watchers;
  const after = snapshot(await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text());
  const pricePass = pricePassBetween(priceWorkerBefore, await workerMetrics());
  let workerLog = '';
  if (process.env.WORKER_CONTAINER) {
    const { stdout, stderr } = await run('docker', ['logs', process.env.WORKER_CONTAINER], {
      maxBuffer: 512 * 1024 * 1024,
    });
    workerLog = `${stdout}\n${stderr}`;
  }
  const relationBytes = Number((await chartsPsql(CHARTS_PRICE_SIZE_SQL)).trim());
  const passWaitDeadline = Date.now() + Number(process.env.CHARTS_PASS_WAIT_S ?? 3_900) * 1_000;
  const passMemory = { maxMemoryMb: {} };
  let pass = passBetween(workerBefore, await workerMetrics());
  while (pass.pointsWritten <= 0 && Date.now() < passWaitDeadline) {
    console.warn('charts: waiting for a pass of the worker that writes points (hh:00 to hh:19)');
    await watchMemory(Math.min(passWaitDeadline, Date.now() + 60_000), passMemory);
    pass = passBetween(workerBefore, await workerMetrics());
  }
  const maxMemoryMb = { ...memory.maxMemoryMb };
  for (const [container, megabytes] of Object.entries(passMemory.maxMemoryMb)) {
    maxMemoryMb[container] = Math.max(maxMemoryMb[container] ?? 0, megabytes);
  }
  const report = {
    scenario: SCENARIO,
    date: new Date().toISOString().slice(0, 10),
    users: people.length,
    warmupSeconds: warmupS,
    durationSeconds: DURATION_S,
    reads: chartsReadStats(counts.times),
    non200: counts.non200,
    rateLimited: counts.rateLimited,
    scanner: { ...scannerReadStats(scannerCounts, trendMints), probe, terms },
    price: {
      ...priceReadStats(priceCounts),
      tokens: CHARTS_PRICE_TOKENS,
      pass: pricePass,
      catchup: priceCatchup(workerLog),
      relationBytes,
    },
    accounts,
    pass,
    gc: {
      pauses: after.gcPauses - before.gcPauses,
      pauseSeconds: Number((after.gcPauseSeconds - before.gcPauseSeconds).toFixed(3)),
      maxPauseSeconds: jvm.gcPauseMaxSeconds,
      maxHeapMb: jvm.maxHeapMb,
    },
    longestPendingSeconds: pool.longestPendingSeconds,
    maxMemoryMb,
    memoryLimitMb: MEMORY_LIMIT_MB,
  };
  report.failures = chartsFailures(report);
  report.passed = report.failures.length === 0;
  writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u1-pnl-chart-${report.date}.md`, chartsMarkdown(report));
  console.warn(JSON.stringify({ passed: report.passed, failures: report.failures }));
  process.exit(report.passed ? 0 : 1);
}

if (SCENARIO === 'charts') {
  await runChartsScenario();
}

const state = { token: await login(), errors: 0, mints: new Set() };
const deadline = Date.now() + DURATION_S * 1_000;
const pool = { maxPending: 0, longestPendingSeconds: 0, poolReadErrors: 0 };
const memory = { maxMemoryMb: {} };
await Promise.all([
  ...Array.from({ length: USERS }, (_, i) => user(i, deadline, state)),
  watchPool(deadline, pool),
  watchMemory(deadline, memory),
]);

const metrics = await (await fetch(`${MANAGEMENT}/actuator/prometheus`)).text();
const plan = await historyPlan().catch((failure) => `plan failed: ${failure.name}`);
const report = {
  scenario: SCENARIO,
  date: new Date().toISOString().slice(0, 10),
  users: USERS,
  durationSeconds: DURATION_S,
  tokensPerSource: Number(process.env.MARKET_SIMULATED_TOKENS_PER_SOURCE ?? 200),
  errors: state.errors,
  p95Seconds: {
    challenge: p95(metrics, '/api/v1/auth/challenge'),
    verify: p95(metrics, '/api/v1/auth/verify'),
    list: p95(metrics, '/api/v1/scanner/tokens'),
    ...(SCENARIO === 'u1' ? {} : { detail: p95(metrics, '/api/v1/tokens/{chain}/{mint}/assessment') }),
  },
  pool,
  maxMemoryMb: memory.maxMemoryMb,
  historyPlanWithoutSeqScan: !/Seq Scan on observation_sample/.test(plan),
};
const failures = [
  ...Object.entries(report.p95Seconds)
    .filter(([route, value]) => value === null || value > LIMITS_S[route])
    .map(([route]) => `p95 ${route}`),
  ...(pool.longestPendingSeconds > 10 ? ['pool wait'] : []),
  ...Object.entries(memory.maxMemoryMb)
    .filter(([, mb]) => mb > MEMORY_LIMIT_MB)
    .map(([name]) => `memory ${name}`),
  ...(report.historyPlanWithoutSeqScan ? [] : ['history plan']),
];
report.failures = failures;
report.passed = failures.length === 0;
writeFileSync('load-test-report.json', JSON.stringify(report, null, 2));
if (SCENARIO !== 'u1') {
  mkdirSync('docs/perf', { recursive: true });
  writeFileSync(`docs/perf/u4-discovery-${report.date}${SCENARIO === 'growth' ? '-growth' : ''}.md`, markdown(report));
}
console.warn(JSON.stringify(report));
process.exit(FAILS && failures.length > 0 ? 1 : 0);
