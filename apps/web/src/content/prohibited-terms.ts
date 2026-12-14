import catalog from '@/content/prohibited-terms.json';
import {
  catalogTexts,
  findProhibited as findProhibitedIn,
  normalize,
  type Violation,
} from '@/lib/i18n/prohibited-terms-scan';

/**
 * The list of prohibited terms of the guest app (BR5.1) and the scan over it. 261213-canvas-fidelity U1 (NFR14.3): the
 * pure functions live in lib/i18n/prohibited-terms-scan.ts, copied to apps/admin; this module keeps the JSON import,
 * re-exports them and keeps the JSON list as the default of findProhibited, so its callers do not change.
 */
export { catalogTexts, normalize, type Violation };

/** Every term checked: the four of BR5.1 and the proposed ones, waiting for the review of the project owner. */
export function prohibitedTerms(): string[] {
  return [...catalog.terms, ...catalog.proposedTerms];
}

/** BR5.1: every text that contains a prohibited term, with the term; empty when the catalog is clean. */
export function findProhibited(
  texts: Array<{ path: string; text: string }>,
  terms: string[] = prohibitedTerms(),
): Violation[] {
  return findProhibitedIn(texts, terms);
}
