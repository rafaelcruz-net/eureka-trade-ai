// 261201-bot-delete-discovery U1, Step 25 (NFR4.1, NFR4.2; performance-design.md PD-3): the discovery measure of the
// load scenario u5. Run with:
//   node --test scripts/load/load-test-u5-discovery.test.mjs
// Synthetic lines and counts only; no database, no network, no container.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  cyclesWithTokenSql,
  DISCOVERY_LIMITS,
  discoveryFailures,
  discoveryMarkdown,
  nearestRankP95,
  parseCyclesWithToken,
  parseStopwatch,
  selectionGroups,
  u5Selection,
} from './u5-discovery.mjs';

function lines(selection, totals, kind = 'COMPLETED') {
  return totals
    .map((total) => `Loadtest cycle timing totalMs=${total} decisionMs=1 gateMs=0 kind=${kind} selection=${selection}`)
    .join('\n');
}

const repeat = (value, n) => Array.from({ length: n }, () => value);

test('each person has two bots with its own rule and the second one in the discovery', () => {
  assert.deepEqual(u5Selection(2), { kind: 'DISCOVERY', tokens: [], rules: [] });
  for (const n of [1, 3]) {
    assert.equal(u5Selection(n).kind, 'CUSTOM_RULES');
    assert.deepEqual(u5Selection(n).rules, [{ field: 'LIQUIDITY', operator: 'GTE', value: '1000000' }]);
  }
});

test('reads the selection of each line and still reads the lines of before the U1', () => {
  const parsed = parseStopwatch(
    [
      'x Loadtest cycle timing totalMs=120 decisionMs=30 gateMs=10 kind=COMPLETED selection=DISCOVERY',
      'Loadtest cycle timing totalMs=80 decisionMs=20 gateMs=5 kind=COMPLETED',
      'something else',
    ].join('\n'),
  );

  assert.deepEqual(parsed, [
    { totalMs: 120, decisionMs: 30, gateMs: 10, kind: 'COMPLETED', selection: 'DISCOVERY' },
    { totalMs: 80, decisionMs: 20, gateMs: 5, kind: 'COMPLETED', selection: null },
  ]);
});

test('the p95 is the nearest rank: the 95th of 100 values, the 1st of 1, none of none', () => {
  assert.equal(nearestRankP95(Array.from({ length: 100 }, (_, i) => i + 1)), 95);
  assert.equal(nearestRankP95([7]), 7);
  assert.equal(nearestRankP95([]), null);
});

test('groups the completed cycles by selection, leaving the failed ones out', () => {
  const groups = selectionGroups(
    parseStopwatch(
      [
        lines('DISCOVERY', [100, 200]),
        lines('DISCOVERY', [9_000], 'FAILED'),
        lines('CUSTOM_RULES', [50]),
        lines('TOKENS', [1]),
      ].join('\n'),
    ),
  );

  assert.deepEqual(groups, {
    DISCOVERY: { cycles: 2, p95Ms: 200 },
    CUSTOM_RULES: { cycles: 1, p95Ms: 50 },
  });
});

test('a run with 500 cycles per group, (a) within 1.2 x and 80% of hits passes', () => {
  const groups = { DISCOVERY: { cycles: 500, p95Ms: 120 }, CUSTOM_RULES: { cycles: 500, p95Ms: 100 } };

  assert.deepEqual(discoveryFailures(groups, { withToken: 400, total: 500 }, 100), []);
});

test('each gate of NFR4.1 fails on its own and never passes unmeasured', () => {
  const ok = { DISCOVERY: { cycles: 600, p95Ms: 100 }, CUSTOM_RULES: { cycles: 600, p95Ms: 100 } };
  const hits = { withToken: 500, total: 600 };

  assert.deepEqual(
    discoveryFailures({ ...ok, DISCOVERY: { cycles: 499, p95Ms: 100 } }, hits, null),
    [`discovery cycles below ${DISCOVERY_LIMITS.minCycles}`],
  );
  assert.deepEqual(discoveryFailures({ ...ok, CUSTOM_RULES: { cycles: 10, p95Ms: 100 } }, hits, null), [
    `own-filter cycles below ${DISCOVERY_LIMITS.minCycles}`,
  ]);
  assert.deepEqual(discoveryFailures({ ...ok, DISCOVERY: { cycles: 600, p95Ms: 121 } }, hits, null), [
    '(a) discovery p95 above 1.2 x own filters',
  ]);
  assert.deepEqual(discoveryFailures(ok, hits, 83), ['(b) own-filter p95 above 1.2 x the previous run']);
  assert.deepEqual(discoveryFailures(ok, { withToken: 479, total: 600 }, null), [
    'discovery cycles with a token below 80%',
  ]);
  assert.deepEqual(discoveryFailures(ok, null, null), ['discovery cycles with a token not measured']);
  assert.deepEqual(
    discoveryFailures({ DISCOVERY: { cycles: 600, p95Ms: null }, CUSTOM_RULES: { cycles: 600, p95Ms: 100 } }, hits, null),
    ['p95 by selection not measured'],
  );
});

test('the limits are the ones of the requirements and cannot be changed by a caller', () => {
  assert.deepEqual({ ...DISCOVERY_LIMITS }, { ratio: 1.2, minCycles: 500, minCyclesWithToken: 0.8 });
  assert.throws(() => {
    DISCOVERY_LIMITS.minCycles = 1;
  }, TypeError);
});

test('counts the discovery cycles of the run with a token from the records', () => {
  const sql = cyclesWithTokenSql('2026-12-02T12:00:00.000Z');

  assert.match(sql, /from cycle_selection_record/);
  assert.match(sql, /filter_kind = 'DEFAULT'/);
  assert.match(sql, /cycle_at >= '2026-12-02T12:00:00.000Z'/);
  assert.deepEqual(parseCyclesWithToken('412|500\n'), { withToken: 412, total: 500 });
  assert.equal(parseCyclesWithToken(''), null);
});

test('the report section carries both groups, both gates and the hits', () => {
  const text = discoveryMarkdown(
    { DISCOVERY: { cycles: 510, p95Ms: 130 }, CUSTOM_RULES: { cycles: 1_020, p95Ms: 120 } },
    { withToken: 459, total: 510 },
    null,
  );

  assert.match(text, /Descoberta \(`DISCOVERY`\) \| 510 \| 130 ms/);
  assert.match(text, /Filtros próprios \(`CUSTOM_RULES`\) \| 1020 \| 120 ms/);
  assert.match(text, /não conferido \(U5_BASELINE_CUSTOM_P95_MS ausente\)/);
  assert.match(text, /90\.0% \(459 de 510\)/);
});
