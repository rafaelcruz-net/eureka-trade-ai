import type { BotSummary, SelectionKind } from '@/lib/api/guest-api';

/**
 * 261213-canvas-fidelity U3 (BR1.4, BR1.8, BR2.6, NFR15.4): the closed list of the kinds of a selection, read from the
 * optional `selectionKind` of the list and from the `kind` of the address. Pure; no text lives here (the labels come
 * from the catalogue).
 */
const KINDS = ['DISCOVERY', 'TOKENS', 'CUSTOM_RULES'] as const satisfies readonly SelectionKind[];

export const SELECTION_KINDS: readonly SelectionKind[] = KINDS;

/** The kind of the summary and the kind of the detail are the same closed list: `tsc` fails when one gains a value. */
type SameKinds<A, B> = [A] extends [B] ? ([B] extends [A] ? true : false) : false;
const summaryKindsMatch: SameKinds<NonNullable<BotSummary['selectionKind']>, SelectionKind> = true;

/** Every kind of the domain is in the list: `tsc` fails when the enum grows and the list does not. */
type Missing = Exclude<SelectionKind, (typeof KINDS)[number]>;
const listIsExhaustive: [Missing] extends [never] ? true : false = true;

export const SELECTION_KIND_GUARDS = { summaryKindsMatch, listIsExhaustive } as const;

/** A value of the list or of the address as a kind, or `null` when it is absent or out of the closed list. */
export function parseSelectionKind(value: unknown): SelectionKind | null {
  if (typeof value !== 'string') {
    return null;
  }
  return (SELECTION_KINDS as readonly string[]).includes(value) ? (value as SelectionKind) : null;
}
