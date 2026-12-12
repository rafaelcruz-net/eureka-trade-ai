// 261211-canvas-charts U1 (US4.3; BR3.3, BR6.2; NFR1.1 to NFR1.3, NFR5.3, NFR7.5; team.md "Portão de carga das rotas
// novas"): the scenario charts of scripts/load/load-test.mjs. Two measures:
//   - the route of the series of the P&L PAPER, GET /api/v1/pnl/paper/history, read by 20 people over the three
//     periods (1D, 7D, 30D), one read every 2.5 s each (24 per minute, under the limit of 30 per person and minute of
//     the route), for DURATION_S after the warm-up: p95 at most 1 s per period (nearest rank, timed by the client),
//     0 answers other than 200, and every container (api, worker) below 900 MB;
//   - the hourly pass of the snapshots in the worker over the 20 people plus 1 000 synthetic accounts with a PAPER bot
//     and 30 days of snapshots each (seeded here by SQL, synthetic identifiers only): its duration, read from the
//     metrics of the worker (charts_pass_duration_seconds), must stay below 5 minutes. Above 200 ms per account or above
//     4 minutes, the report says to review the batch and to parallelize the accounts inside the pass before the
//     publication (review finding of the plan).
// The pauses of the GC and the heap in use are recorded without a gate (project.md). Everything that touches the
// network or the database comes through io, so scripts/load/load-test-charts.test.mjs checks the gates without a server.

export const CHARTS_LIMITS = {
  seriesP95Seconds: 1.0,
  memoryMb: 900,
  passSeconds: 300,
  passPerAccountMs: 200,
  passReviewSeconds: 240,
};

export const CHART_PERIODS = ['1D', '7D', '30D'];

/** One read every 2.5 s per person: 24 per minute, under the 30 per minute of the limiter of the route (NFR4.4). */
export const CHARTS_PACE_MS = 2_500;

/** NFR7.5, BR3.3: the pass is measured over 1 000 accounts besides the people of the run. */
export const CHARTS_ACCOUNTS = 1_000;

/** NFR5.3: 30 days of hourly snapshots per account (the purge keeps 31). */
export const CHARTS_SNAPSHOT_DAYS = 30;

/** The route a person reads on its n-th request: the three periods in turn. */
export function chartsRoute(step) {
  return `/api/v1/pnl/paper/history?period=${CHART_PERIODS[step % CHART_PERIODS.length]}`;
}

/** Nearest-rank quantile in seconds; null without samples. */
export function nearestRank(values, q) {
  if (values.length === 0) return null;
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.max(0, Math.ceil(q * sorted.length) - 1)];
}

/**
 * The 1 000 synthetic accounts, each with one STOPPED PAPER bot (it enters the pass and runs no cycle). The identifiers
 * are derived from the number of the account, so a second run writes nothing more. No wallet, no personal data.
 */
export function chartsAccountsSql(count = CHARTS_ACCOUNTS) {
  if (!Number.isInteger(count) || count < 1 || count > 10_000) throw new Error('count must be 1 to 10000 accounts');
  const ids = (kind) => `md5('charts-${kind}-' || g)::uuid`;
  return [
    `insert into tenant (tenant_id, name, status, created_at) select ${ids('tenant')}, 'Carga graficos ' || g, 'ACTIVE', now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into app_user (user_id, tenant_id, role, status, created_at) select ${ids('user')}, ${ids('tenant')}, 'BETA_USER', 'ACTIVE', now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into bot_owner (tenant_id, owner_user_id, created_at) select ${ids('tenant')}, ${ids('user')}, now() from generate_series(1, ${count}) g on conflict do nothing;`,
    `insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state, created_at, updated_at, stopped_at, market) select ${ids('bot')}, ${ids('tenant')}, ${ids('user')}, 'Bot carga ' || g, 'MOMENTUM_VOLUME', 'v1', 'STOPPED', now(), now(), now(), 'PAPER' from generate_series(1, ${count}) g on conflict do nothing;`,
  ].join('\n');
}

/**
 * NFR5.3: CHARTS_SNAPSHOT_DAYS days of closed hours of snapshots for every account with a PAPER bot (about 720 per
 * account), KNOWN with a synthetic exact amount, written as the pass writes them (never replacing one).
 */
export function chartsSnapshotsSql(days = CHARTS_SNAPSHOT_DAYS) {
  if (!Number.isInteger(days) || days < 1 || days > 31) throw new Error('days must be 1 to 31');
  return `insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason, recorded_at)
select a.tenant_id, a.owner_user_id, h, 'PAPER', 'KNOWN', round((extract(epoch from h)::numeric % 1000) / 7, 6), null, h + interval '5 minutes'
from (select distinct tenant_id, owner_user_id from bot where market = 'PAPER' and state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')) a
cross join generate_series(date_trunc('hour', now()) - interval '${days} days', date_trunc('hour', now()) - interval '1 hour', interval '1 hour') h
on conflict (tenant_id, user_id, hour_start) do nothing;`;
}

/** The SQL that counts the accounts the pass walks (with a PAPER bot), for the report. */
export const CHARTS_ACCOUNTS_COUNT_SQL =
  "select count(*) from (select distinct tenant_id, owner_user_id from bot where market = 'PAPER' and state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')) a;";

/**
 * The traffic of the route: each person reads the three periods in turn, one read every CHARTS_PACE_MS; the times are
 * counted only after the warm-up. `io` = { now, sleep, get(route, person) -> { status } }.
 */
export async function chartsTraffic({ people, warmupS, durationS, io }) {
  const warmupEnd = io.now() + warmupS * 1_000;
  const end = warmupEnd + durationS * 1_000;
  const counts = {
    times: Object.fromEntries(CHART_PERIODS.map((period) => [period, []])),
    non200: 0,
    rateLimited: 0,
  };
  const reader = async (person, index) => {
    for (let step = index; io.now() < end; step++) {
      const started = io.now();
      const route = chartsRoute(step);
      const response = await io.get(route, person);
      if (started >= warmupEnd) {
        if (response.status === 200) {
          counts.times[CHART_PERIODS[step % CHART_PERIODS.length]].push((io.now() - started) / 1_000);
        } else {
          counts.non200 += 1;
          if (response.status === 429) counts.rateLimited += 1;
        }
      }
      await io.sleep(Math.max(0, CHARTS_PACE_MS - (io.now() - started)));
    }
  };
  await Promise.all(people.map((person, index) => reader(person, index)));
  return counts;
}

/** The value of the series of the Prometheus text (summed over its labels that match), or 0 when it is absent. */
export function metric(text, name, labels = {}) {
  let total = 0;
  for (const line of String(text ?? '').split('\n')) {
    if (!line.startsWith(`${name}{`) && !line.startsWith(`${name} `)) continue;
    const open = line.indexOf('{');
    const close = line.indexOf('}');
    const inside = open >= 0 && close > open ? line.slice(open + 1, close) : '';
    if (Object.entries(labels).every(([key, value]) => inside.includes(`${key}="${value}"`))) {
      total += Number(line.slice((close >= 0 ? close : name.length) + 1).trim().split(' ')[0]);
    }
  }
  return total;
}

/**
 * What the passes of the P&L did between two readings of the worker metrics: completed runs, points written and the
 * longest duration (charts_pass_duration_seconds_max of the last reading).
 */
export function passBetween(before, after) {
  const labels = { pass: 'pnl' };
  return {
    runs: metric(after, 'charts_pass_runs_total', { ...labels, result: 'ok' })
      - metric(before, 'charts_pass_runs_total', { ...labels, result: 'ok' }),
    pointsWritten: metric(after, 'charts_pass_points_written_total', labels)
      - metric(before, 'charts_pass_points_written_total', labels),
    accountFailures: metric(after, 'charts_pass_account_failures_total', labels)
      - metric(before, 'charts_pass_account_failures_total', labels),
    maxDurationSeconds: metric(after, 'charts_pass_duration_seconds_max', labels),
  };
}

/** The review finding of the plan: above 200 ms per account or above 4 minutes, what to do before the publication. */
export function passAdvice(pass, accounts) {
  if (!pass || pass.maxDurationSeconds === 0 || !accounts) return null;
  const perAccountMs = (pass.maxDurationSeconds * 1_000) / accounts;
  if (perAccountMs > CHARTS_LIMITS.passPerAccountMs || pass.maxDurationSeconds > CHARTS_LIMITS.passReviewSeconds) {
    return (
      `A passada mediu ${pass.maxDurationSeconds.toFixed(1)} s para ${accounts} contas (${perAccountMs.toFixed(0)} ms por conta):`
      + ' rever o tamanho do lote e paralelizar as contas dentro da passada antes da publicação.'
    );
  }
  return null;
}

/** The gates of the scenario; the GC and the heap are only recorded. */
export function chartsFailures(report) {
  const failures = [];
  for (const period of CHART_PERIODS) {
    const p95 = report.reads?.[period]?.p95 ?? null;
    if (p95 === null) failures.push(`no sample of ${period}`);
    else if (p95 > CHARTS_LIMITS.seriesP95Seconds) failures.push(`p95 ${period} above 1 s`);
  }
  if (report.non200 > 0) failures.push('answers other than 200');
  for (const [container, megabytes] of Object.entries(report.maxMemoryMb ?? {})) {
    if (['api', 'worker'].includes(container) && megabytes >= CHARTS_LIMITS.memoryMb) {
      failures.push(`memory of ${container} at or above 900 MB`);
    }
  }
  if (!report.pass || report.pass.pointsWritten <= 0) failures.push('no writing pass measured');
  else if (report.pass.maxDurationSeconds >= CHARTS_LIMITS.passSeconds) failures.push('pass of 5 minutes or more');
  return failures;
}

/** count, p50, p95 and p99 (seconds) of the reads of each period. */
export function chartsReadStats(times) {
  return Object.fromEntries(
    CHART_PERIODS.map((period) => {
      const values = times[period] ?? [];
      return [
        period,
        {
          count: values.length,
          p50: nearestRank(values, 0.5),
          p95: nearestRank(values, 0.95),
          p99: nearestRank(values, 0.99),
        },
      ];
    }),
  );
}

/** The report of docs/perf/u1-pnl-chart-<date>.md (pt-BR). */
export function chartsMarkdown(report) {
  const seconds = (value) => (value === null || value === undefined ? 'sem dado' : `${value.toFixed(3)} s`);
  const rows = CHART_PERIODS.map((period) => {
    const read = report.reads?.[period] ?? { count: 0, p50: null, p95: null, p99: null };
    return `| ${period} | ${read.count} | ${seconds(read.p50)} | ${seconds(read.p95)} | ${seconds(read.p99)} | 1 s |`;
  }).join('\n');
  const advice = passAdvice(report.pass, report.accounts);
  return `# Carga — U1 Gráfico do P&L PAPER, cenário charts (${report.date})

Gerado por \`scripts/load-test.sh\` com \`LOAD_SCENARIO=charts\` (261211-canvas-charts U1, NFR1.1 a NFR1.3, NFR7.5).

- Resultado: **${report.passed ? 'aprovado' : 'reprovado'}**${report.failures.length ? ` (${report.failures.join('; ')})` : ''}
- Pessoas simultâneas: ${report.users}; duração medida: ${report.durationSeconds} s, depois de ${report.warmupSeconds} s de aquecimento
- Respostas diferentes de 200: ${report.non200} (das quais 429: ${report.rateLimited})

| Período | Leituras | p50 | p95 | p99 | Meta do p95 |
|---|---|---|---|---|---|
${rows}

## Passada de retratos (worker)

- Contas com bot PAPER percorridas: ${report.accounts ?? 'sem dado'} (${CHARTS_ACCOUNTS} sintéticas mais as pessoas da carga), com ${CHARTS_SNAPSHOT_DAYS} dias de retratos cada
- Passadas concluídas na medida: ${report.pass?.runs ?? 'sem dado'}; pontos gravados: ${report.pass?.pointsWritten ?? 'sem dado'}; falhas de conta: ${report.pass?.accountFailures ?? 'sem dado'}
- Maior duração da passada: ${report.pass ? `${report.pass.maxDurationSeconds.toFixed(1)} s` : 'sem dado'} (meta abaixo de 300 s; revisão acima de 240 s ou de 200 ms por conta)
${advice ? `- **Ação antes da publicação:** ${advice}\n` : ''}
## Memória, GC e heap (sem portão)

- Memória máxima por contêiner (MB): ${JSON.stringify(report.maxMemoryMb ?? {})} (meta abaixo de 900 MB na api e no worker)
- GC da api: ${report.gc?.pauses ?? 'sem dado'} pausas somando ${report.gc?.pauseSeconds ?? 'sem dado'} s; maior pausa ${report.gc?.maxPauseSeconds ?? 'sem dado'} s; maior heap em uso ${report.gc ? Math.round(report.gc.maxHeapMb) : 'sem dado'} MB
`;
}
