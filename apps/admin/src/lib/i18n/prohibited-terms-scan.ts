/**
 * 261213-canvas-fidelity U1 (BR5.2, BR5.3; NFR14.2, NFR14.3; security-design.md "Texto que chega ao convidado"): the
 * pure functions of the scan of prohibited terms, without any import of the list. The same file is copied to
 * apps/admin/src/lib/i18n/prohibited-terms-scan.ts (parity in apps/admin/src/lib/theme/parity.test.ts); each app hands
 * it the list of terms of apps/web/src/content/prohibited-terms.json.
 */

/** One text of the interface that contains a prohibited term. */
export interface Violation {
  path: string;
  text: string;
  term: string;
}

/** Lower case without accents (NFD without combining marks), so "Sem Risco" and "sem risco" match the same term. */
export function normalize(value: string): string {
  return value.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

/**
 * The sample arguments of a text function: numbers first (most functions of the main catalog), then strings (the
 * functions of the feature catalogs that format a text they receive, such as "10.5" or a name).
 */
const SAMPLE_ARGUMENTS: ReadonlyArray<ReadonlyArray<unknown>> = [
  [1, 2, 3],
  ['1', '2', '3'],
];

/** The text a function of a catalog produces with the first sample arguments it accepts. */
function produce(fn: (...args: unknown[]) => unknown, path: string): unknown {
  const failures: string[] = [];
  for (const args of SAMPLE_ARGUMENTS) {
    try {
      return fn(...args);
    } catch (failure) {
      failures.push(failure instanceof Error ? failure.message : String(failure));
    }
  }
  throw new Error(`The text function ${path} accepts no sample arguments: ${failures.join('; ')}`);
}

/**
 * Every text of a catalog of messages with its path: strings as they are, functions called with sample arguments
 * (numbers, or strings when the function formats a text). A function that accepts neither fails loudly, so no text
 * escapes the scan in silence.
 */
export function catalogTexts(
  node: unknown,
  path = 'messages',
): Array<{ path: string; text: string }> {
  if (typeof node === 'string') {
    return [{ path, text: node }];
  }
  if (typeof node === 'function') {
    const produced = produce(node as (...args: unknown[]) => unknown, path);
    return typeof produced === 'string' ? [{ path, text: produced }] : [];
  }
  if (node && typeof node === 'object') {
    return Object.entries(node as Record<string, unknown>).flatMap(([key, value]) =>
      catalogTexts(value, `${path}.${key}`),
    );
  }
  return [];
}

/** Every text that contains one of the terms, with the term; empty when the texts are clean. */
export function findProhibited(
  texts: Array<{ path: string; text: string }>,
  terms: string[],
): Violation[] {
  const normalizedTerms = terms.map((term) => ({ term, normalized: normalize(term) }));
  return texts.flatMap(({ path, text }) =>
    normalizedTerms
      .filter(({ normalized }) => normalize(text).includes(normalized))
      .map(({ term }) => ({ path, text, term })),
  );
}
