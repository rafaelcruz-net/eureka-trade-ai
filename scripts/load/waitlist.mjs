// Load scenario "waitlist" of 261221-site-comercial U1 (performance-design.md PD-6; NFR7.1 to NFR7.3; BR6.6): 20 people
// for 5 minutes, one request for an invite every 2 s each (about 10 per second), with synthetic e-mails of the reserved
// domain example.com and 1 send in every 5 repeating an e-mail already sent. The list starts with 100,000 requests
// seeded by the loadtest profile, 1,200 of which complete their 90 days during the sends, so the purge works under load.
// It fails with a p95 above 1 s, any answer other than 202, a request without an answer, a container at 900 MB or more,
// a wait for a connection above 2 s, or no request deleted by the purge during the sends. The pauses of the collector
// and the heap are only recorded. No report, line or error ever carries an e-mail.
// Runs from the host against the environment of scripts/load-test.sh (profiles test,loadtest). The functions take their
// I/O as arguments, so scripts/load/load-test-waitlist.test.mjs runs them without a network.
import { series, seriesMax } from './pnl-by-mode.mjs';

export const WAITLIST_ROUTE = '/api/v1/waitlist/requests';
export const WAITLIST_PACE_MS = 2_000;
export const WAITLIST_LIMITS = { p95Ms: 1_000, memoryMb: 900, connectionWaitSeconds: 2 };
/** The 5th, 10th, 15th send of each person repeats the one before it. */
export const REPEAT_EVERY = 5;

/** Only loopback targets: the load never leaves the machine (synthetic traffic, team.md). */
export function assertLocal(base) {
  const host = new URL(base).hostname;
  if (!['127.0.0.1', 'localhost', '::1', '[::1]'].includes(host)) {
    throw new Error(`the waitlist load scenario only targets localhost, not ${host}`);
  }
}

/** The e-mail of the n-th send of a person (from 0): a new one, or the one before it at every 5th send. */
export function emailOf(run, person, step) {
  const number = step % REPEAT_EVERY === REPEAT_EVERY - 1 ? step - 1 : step;
  return `carga-envio-${run}-${person}-${number}@example.com`;
}

/** Nearest-rank p95 in ms; null without samples. */
export function percentile95(values) {
  if (values.length === 0) return null;
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.max(0, Math.ceil(sorted.length * 0.95) - 1)];
}

/** The two readings of the metrics of the api this scenario needs. */
export function waitlistReading(metrics) {
  return {
    purged: series(metrics, 'waitlist_purged_total'),
    connectionWaitSeconds: seriesMax(metrics, 'hikaricp_connections_acquire_seconds_max', { pool: 'memetrade-pool' }),
  };
}

/** Why the run fails; empty when it passed. */
export function waitlistFailures({ p95Ms, otherStatuses, networkErrors, maxMemoryMb, connectionWaitSeconds, purged, metricErrors }) {
  const memory = Object.entries(maxMemoryMb);
  return [
    ...(p95Ms === null ? ['no sample'] : p95Ms > WAITLIST_LIMITS.p95Ms ? ['p95'] : []),
    ...(otherStatuses > 0 ? ['answer other than 202'] : []),
    ...(networkErrors > 0 ? ['request failed'] : []),
    ...(memory.length === 0 ? ['no memory reading'] : []),
    ...memory.filter(([, mb]) => mb >= WAITLIST_LIMITS.memoryMb).map(([name]) => `memory of ${name}`),
    ...(connectionWaitSeconds === null
      ? ['no connection reading']
      : connectionWaitSeconds > WAITLIST_LIMITS.connectionWaitSeconds
        ? ['wait for a connection']
        : []),
    ...(purged > 0 ? [] : ['no request deleted by the purge during the sends']),
    ...(metricErrors > 0 ? ['metrics could not be read'] : []),
  ];
}

async function person(index, deadline, io, samples) {
  for (let step = 0; io.now() < deadline; step++) {
    const started = io.now();
    try {
      const response = await io.fetch(`${io.apiBase}${WAITLIST_ROUTE}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Origin: io.siteOrigin, 'Idempotency-Key': io.uuid() },
        body: JSON.stringify({ email: emailOf(io.run, index, step) }),
      });
      await response.arrayBuffer?.();
      samples.ms.push(io.now() - started);
      if (response.status !== 202) {
        samples.otherStatuses += 1;
        io.warn?.(`waitlist answer ${response.status}`);
      }
    } catch (failure) {
      samples.networkErrors += 1;
      io.warn?.(`waitlist request failed: ${failure?.name ?? 'unknown'}`);
    }
    await io.sleep(Math.max(0, WAITLIST_PACE_MS - (io.now() - started)));
  }
}

/** Every 5 s: the longest wait for a connection. */
async function watchConnections(deadline, io, reading) {
  while (io.now() < deadline) {
    try {
      const { connectionWaitSeconds } = waitlistReading(await io.metrics());
      reading.connectionWaitSeconds = Math.max(reading.connectionWaitSeconds ?? 0, connectionWaitSeconds);
    } catch (failure) {
      reading.metricErrors += 1;
      io.warn?.(`waitlist metrics: ${failure?.name ?? 'unknown'}`);
    }
    await io.sleep(5_000);
  }
}

/**
 * The whole scenario. `io` = { fetch, metrics, now, sleep, uuid, run, apiBase, siteOrigin, watch?, warn? }; `watch`
 * receives the deadline and resolves with { maxMemoryMb, gcPauseMaxSeconds, maxHeapMb }. Returns the report (no file).
 */
export async function runWaitlist({ users = 20, durationS = 300, io }) {
  assertLocal(io.apiBase);
  const samples = { ms: [], otherStatuses: 0, networkErrors: 0 };
  const reading = { connectionWaitSeconds: null, metricErrors: 0 };
  const purgedBefore = waitlistReading(await io.metrics()).purged;
  const deadline = io.now() + durationS * 1_000;
  const [machine] = await Promise.all([
    io.watch(deadline),
    watchConnections(deadline, io, reading),
    ...Array.from({ length: users }, (_, index) => person(index, deadline, io, samples)),
  ]);
  const measured = {
    p95Ms: percentile95(samples.ms),
    otherStatuses: samples.otherStatuses,
    networkErrors: samples.networkErrors,
    purged: waitlistReading(await io.metrics()).purged - purgedBefore,
    ...reading,
    ...machine,
  };
  const failures = waitlistFailures(measured);
  return {
    scenario: 'waitlist',
    date: new Date(io.now()).toISOString().slice(0, 10),
    users,
    durationSeconds: durationS,
    sends: samples.ms.length,
    limits: WAITLIST_LIMITS,
    ...measured,
    failures,
    passed: failures.length === 0,
  };
}

/** The report of docs/perf/u1-site-waitlist-<date>.md (pt-BR). */
export function waitlistMarkdown(report) {
  const value = (number, unit, digits = 0) =>
    number === null || number === undefined ? 'sem leitura' : `${number.toFixed(digits)} ${unit}`;
  const memory = Object.entries(report.maxMemoryMb)
    .map(([name, mb]) => `| Memória máxima do contêiner \`${name}\` | ${value(mb, 'MB')} | menos de ${report.limits.memoryMb} MB |`)
    .join('\n');
  return `# Carga local — pedido de convite do site (${report.date})

Gerado por \`scripts/load-test.sh\` com \`LOAD_SCENARIO=waitlist\` (perfis \`test,loadtest\`).

- Pessoas: ${report.users}, um envio a cada 2 s · duração: ${report.durationSeconds} s · envios: ${report.sends}
- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**${report.failures.length ? ` (${report.failures.join(', ')})` : ''}

| Medida | Valor | Limite |
|---|---|---|
| p95 de \`POST ${WAITLIST_ROUTE}\` | ${value(report.p95Ms, 'ms')} | ${report.limits.p95Ms} ms |
| Respostas diferentes de 202 | ${report.otherStatuses} | 0 |
| Falhas de rede | ${report.networkErrors} | 0 |
${memory}
| Maior espera por conexão | ${value(report.connectionWaitSeconds, 's', 3)} | ${report.limits.connectionWaitSeconds} s |
| Pedidos apagados pela limpeza durante os envios | ${report.purged} | mais de 0 |
| Maior pausa do coletor (só registro) | ${value(report.gcPauseMaxSeconds, 's', 3)} | — |
| Maior heap usado (só registro) | ${value(report.maxHeapMb, 'MB')} | — |
`;
}
