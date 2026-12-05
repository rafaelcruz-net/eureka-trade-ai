import type { AdminDefaultFilterRule } from '@/lib/api/admin-api';

/**
 * 261201-bot-delete-discovery U5 (BR1.2, BR1.3, BR2.1, BR6.2): the checks the screen makes before it sends a version.
 * The server decides; these only say early what it would refuse. Values stay TEXT and are compared as exact decimals
 * (never floating point): 50000 equals 50000.00.
 */
export const FIELDS = ['LIQUIDITY', 'VOLUME_24H', 'HOLDERS', 'AGE_MINUTES', 'RISK_SCORE'] as const;

export type Field = (typeof FIELDS)[number];

export type FilterValues = Record<Field, string>;

/** BR1.3: the fixed minimums; the risk maximum comes from the server (the MEDIUM bound of the ACTIVE weights). */
export const MINIMUMS: Record<Exclude<Field, 'RISK_SCORE'>, string> = {
  LIQUIDITY: '10000',
  VOLUME_24H: '10000',
  HOLDERS: '50',
  AGE_MINUTES: '10',
};

const DECIMAL = /^\d{1,20}(\.\d{1,6})?$/;
const WHOLE = /^\d{1,9}$/;

export function operatorOf(field: Field): 'GTE' | 'LTE' {
  return field === 'RISK_SCORE' ? 'LTE' : 'GTE';
}

export function isWhole(field: Field): boolean {
  return field === 'HOLDERS' || field === 'AGE_MINUTES' || field === 'RISK_SCORE';
}

/** The five values of a version, by field. */
export function valuesOf(rules: AdminDefaultFilterRule[]): FilterValues {
  const values = { LIQUIDITY: '', VOLUME_24H: '', HOLDERS: '', AGE_MINUTES: '', RISK_SCORE: '' };
  for (const rule of rules) {
    if ((FIELDS as readonly string[]).includes(rule.field)) {
      values[rule.field as Field] = rule.value;
    }
  }
  return values;
}

/** The rules of a request, in the fixed order, from the typed values. */
export function rulesOf(values: FilterValues): AdminDefaultFilterRule[] {
  return FIELDS.map((field) => ({
    field,
    operator: operatorOf(field),
    value: values[field].trim(),
  }));
}

/** Exact comparison of two non-negative decimals written as text: -1, 0 or 1. */
export function compareDecimal(left: string, right: string): number {
  const [leftWhole = '0', leftFraction = ''] = left.split('.');
  const [rightWhole = '0', rightFraction = ''] = right.split('.');
  const scale = Math.max(leftFraction.length, rightFraction.length);
  const a = BigInt(leftWhole + leftFraction.padEnd(scale, '0'));
  const b = BigInt(rightWhole + rightFraction.padEnd(scale, '0'));
  return a === b ? 0 : a < b ? -1 : 1;
}

export type Problem =
  | { kind: 'invalid' | 'whole' }
  | { kind: 'minimum' | 'maximum'; bound: string };

/** BR6.2: the problem of each field, if any; {@code riskMax} is the MEDIUM bound read from the server. */
export function check(values: FilterValues, riskMax: number): Partial<Record<Field, Problem>> {
  const problems: Partial<Record<Field, Problem>> = {};
  for (const field of FIELDS) {
    const value = values[field].trim();
    if (isWhole(field) ? !WHOLE.test(value) : !DECIMAL.test(value)) {
      problems[field] = { kind: isWhole(field) ? 'whole' : 'invalid' };
      continue;
    }
    if (field === 'RISK_SCORE') {
      if (compareDecimal(value, String(riskMax)) > 0) {
        problems[field] = { kind: 'maximum', bound: String(riskMax) };
      }
    } else if (compareDecimal(value, MINIMUMS[field]) < 0) {
      problems[field] = { kind: 'minimum', bound: MINIMUMS[field] };
    }
  }
  return problems;
}

/** BR2.1: any field less demanding than the version in force, even when another one tightens. */
export function loosens(proposed: FilterValues, current: FilterValues): boolean {
  return FIELDS.some((field) => {
    const difference = compareDecimal(proposed[field].trim(), current[field]);
    return field === 'RISK_SCORE' ? difference > 0 : difference < 0;
  });
}
