import {
  SELECTION_KIND_GUARDS,
  SELECTION_KINDS,
  parseSelectionKind,
} from '@/features/bots/selection-kind';

/** 261213-canvas-fidelity U3 (BR1.4, BR1.8, BR2.6, NFR15.4): the closed list of the kinds of a selection. */
describe('parseSelectionKind', () => {
  it.each(['DISCOVERY', 'CUSTOM_RULES', 'TOKENS'])('accepts %s', (kind) => {
    expect(parseSelectionKind(kind)).toBe(kind);
  });

  it('returns null when the value is absent or null', () => {
    expect(parseSelectionKind(undefined)).toBeNull();
    expect(parseSelectionKind(null)).toBeNull();
  });

  it('returns null for a value out of the closed list', () => {
    expect(parseSelectionKind('OTHER')).toBeNull();
    expect(parseSelectionKind('')).toBeNull();
  });

  it('returns null for a value of another case or type', () => {
    expect(parseSelectionKind('tokens')).toBeNull();
    expect(parseSelectionKind(1)).toBeNull();
    expect(parseSelectionKind({ kind: 'TOKENS' })).toBeNull();
  });

  it('lists the three kinds in the order of the canvas, without repetition', () => {
    expect(SELECTION_KINDS).toEqual(['DISCOVERY', 'TOKENS', 'CUSTOM_RULES']);
    expect(new Set(SELECTION_KINDS).size).toBe(SELECTION_KINDS.length);
    expect(SELECTION_KIND_GUARDS).toEqual({ summaryKindsMatch: true, listIsExhaustive: true });
  });
});
