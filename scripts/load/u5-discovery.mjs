// 261201-bot-delete-discovery U1 (performance-requirements.md NFR4.1, NFR4.2; performance-design.md PD-3): the pure
// part of the discovery measure of the load scenario u5 of scripts/load/load-test.mjs. The cycle lines of the worker
// stopwatch carry selection=<kind>; this module groups them, computes the p95 of each group by the nearest rank, and
// names the gates the run broke. No I/O here, so scripts/load/load-test-u5-discovery.test.mjs imports it without
// running the load script. The limits come from the requirements and never change here.

/** NFR4.1: the gates of the discovery measure. */
export const DISCOVERY_LIMITS = Object.freeze({
  /** (a) and (b): at most 1.2 times the p95 compared. */
  ratio: 1.2,
  /** At least 500 measured cycles in each group. */
  minCycles: 500,
  /** At least 80% of the discovery cycles with one selected token or more. */
  minCyclesWithToken: 0.8,
});

/** The selection of every bot of a person in the scenario: bots 1 and 3 keep their own rule, bot 2 is in discovery. */
export function u5Selection(n) {
  return n === 2
    ? { kind: 'DISCOVERY', tokens: [], rules: [] }
    : { kind: 'CUSTOM_RULES', tokens: [], rules: [{ field: 'LIQUIDITY', operator: 'GTE', value: '1000000' }] };
}

/** The stopwatch line of one cycle (the pattern of before the U1 still matches; selection is optional). */
const LINE =
  /Loadtest cycle timing totalMs=(\d+) decisionMs=(\d+) gateMs=(\d+) kind=(\w+)(?: selection=(DISCOVERY|CUSTOM_RULES|TOKENS))?/;

/** Every stopwatch line of the worker log, with its selection kind when the line has one. */
export function parseStopwatch(text) {
  return text
    .split('\n')
    .map((line) => LINE.exec(line))
    .filter(Boolean)
    .map((m) => ({
      totalMs: Number(m[1]),
      decisionMs: Number(m[2]),
      gateMs: Number(m[3]),
      kind: m[4],
      selection: m[5] ?? null,
    }));
}

/** The p95 by the nearest rank (the 95th percentile of n values is the ceil(0.95 n)-th smallest); null when empty. */
export function nearestRankP95(values) {
  if (values.length === 0) return null;
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.ceil(0.95 * sorted.length) - 1];
}

/** The completed cycles of each selection group, with their count and p95 in ms (failed cycles are left out). */
export function selectionGroups(lines) {
  const groups = {};
  for (const kind of ['DISCOVERY', 'CUSTOM_RULES']) {
    const totals = lines.filter((l) => l.selection === kind && l.kind !== 'FAILED').map((l) => l.totalMs);
    groups[kind] = { cycles: totals.length, p95Ms: nearestRankP95(totals) };
  }
  return groups;
}

/**
 * The gates of NFR4.1 the run broke, in the order of the report; an empty list means the discovery measure passed.
 *
 * @param groups the result of {@link selectionGroups}
 * @param cyclesWithToken the discovery cycles with a selected token and all of them, from cycle_selection_record
 * @param baselineCustomP95Ms the p95 of the CUSTOM_RULES cycles of the run of the previous commit (gate (b)), or null
 *     when the run has none; then (b) is reported as not checked, never as passed
 */
export function discoveryFailures(groups, cyclesWithToken, baselineCustomP95Ms, limits = DISCOVERY_LIMITS) {
  const failures = [];
  const discovery = groups.DISCOVERY;
  const custom = groups.CUSTOM_RULES;
  if (discovery.cycles < limits.minCycles) failures.push(`discovery cycles below ${limits.minCycles}`);
  if (custom.cycles < limits.minCycles) failures.push(`own-filter cycles below ${limits.minCycles}`);
  if (discovery.p95Ms === null || custom.p95Ms === null) {
    failures.push('p95 by selection not measured');
  } else if (discovery.p95Ms > limits.ratio * custom.p95Ms) {
    failures.push('(a) discovery p95 above 1.2 x own filters');
  }
  if (baselineCustomP95Ms !== null && custom.p95Ms !== null && custom.p95Ms > limits.ratio * baselineCustomP95Ms) {
    failures.push('(b) own-filter p95 above 1.2 x the previous run');
  }
  if (!cyclesWithToken || cyclesWithToken.total === 0) {
    failures.push('discovery cycles with a token not measured');
  } else if (cyclesWithToken.withToken / cyclesWithToken.total < limits.minCyclesWithToken) {
    failures.push('discovery cycles with a token below 80%');
  }
  return failures;
}

/** The SQL of the discovery cycles of the run in cycle_selection_record: "<with token>|<all>". */
export function cyclesWithTokenSql(sinceIso) {
  return (
    "select count(*) filter (where selected_count > 0) || '|' || count(*) from cycle_selection_record " +
    `where filter_kind = 'DEFAULT' and outcome = 'SELECTED' and cycle_at >= '${sinceIso}'`
  );
}

/** Reads the answer of {@link cyclesWithTokenSql}. */
export function parseCyclesWithToken(text) {
  const [withToken, total] = String(text).trim().split('|').map(Number);
  return Number.isFinite(withToken) && Number.isFinite(total) ? { withToken, total } : null;
}

/** The section of the report (pt-BR) with the two groups, the gates and the fraction of discovery cycles with a token. */
export function discoveryMarkdown(groups, cyclesWithToken, baselineCustomP95Ms) {
  const ms = (value) => (value === null ? 'n/d' : `${value} ms`);
  const fraction =
    cyclesWithToken && cyclesWithToken.total > 0
      ? `${((100 * cyclesWithToken.withToken) / cyclesWithToken.total).toFixed(1)}% (${cyclesWithToken.withToken} de ${cyclesWithToken.total})`
      : 'não conferido';
  return `## Descoberta automática (261201-bot-delete-discovery U1, NFR4.1)

| Grupo | Ciclos medidos | p95 do ciclo | Mínimo de ciclos |
|---|---|---|---|
| Descoberta (\`DISCOVERY\`) | ${groups.DISCOVERY.cycles} | ${ms(groups.DISCOVERY.p95Ms)} | ${DISCOVERY_LIMITS.minCycles} |
| Filtros próprios (\`CUSTOM_RULES\`) | ${groups.CUSTOM_RULES.cycles} | ${ms(groups.CUSTOM_RULES.p95Ms)} | ${DISCOVERY_LIMITS.minCycles} |

- Portão (a): p95 da descoberta até 1,2 × o p95 dos filtros próprios do mesmo run
- Portão (b): p95 dos filtros próprios até 1,2 × o do run anterior: ${baselineCustomP95Ms === null ? 'não conferido (U5_BASELINE_CUSTOM_P95_MS ausente)' : `${baselineCustomP95Ms} ms de referência`}
- Ciclos da descoberta com pelo menos 1 token: ${fraction} (mínimo 80%)
`;
}
