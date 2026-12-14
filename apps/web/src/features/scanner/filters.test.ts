import { messages } from '@/lib/i18n/messages';
import {
  fromSearchParams,
  hasActiveFilters,
  moreFiltersActive,
  toSearchParams,
  validateFilters,
  validateSearch,
  type FilterState,
} from '@/features/scanner/filters';
import { listQuery } from '@/lib/api/guest-api';

describe('scanner filters', () => {
  it('reads and writes the address with only the filled filters', () => {
    const state = fromSearchParams(
      new URLSearchParams('minLiquidity=10&sort=HOLDERS&order=ASC&color=red'),
    );

    expect(state).toEqual({ filters: { minLiquidity: '10' }, sort: 'HOLDERS', order: 'ASC' });
    expect(toSearchParams(state)).toBe('minLiquidity=10&sort=HOLDERS&order=ASC');
    expect(toSearchParams({ filters: {}, sort: 'AGE' })).toBe('');
  });

  it('an unknown sort or order in the address falls back to the defaults', () => {
    expect(fromSearchParams(new URLSearchParams('sort=PRICE&order=up'))).toEqual({
      filters: {},
      sort: 'AGE',
      order: undefined,
    });
  });

  it('accepts a decimal with comma or dot and refuses negatives, letters and a risk above 100', () => {
    const { normalized, errors } = validateFilters({
      minLiquidity: '1.000,5',
      minVolume24h: '2,5',
      minHolders: '-3',
      maxRiskScore: '101',
      maxAgeMinutes: '15',
      sourceId: 'sim-a',
    });

    expect(normalized).toEqual({ minVolume24h: '2.5', maxAgeMinutes: '15', sourceId: 'sim-a' });
    expect(errors).toEqual({
      minLiquidity: messages.scanner.filters.invalidDecimal,
      minHolders: messages.scanner.filters.invalidInteger,
      maxRiskScore: messages.scanner.filters.invalidRisk,
    });
  });

  it('knows when a filter is active', () => {
    expect(hasActiveFilters({})).toBe(false);
    expect(hasActiveFilters({ sourceId: 'sim-b' })).toBe(true);
  });

  it('the list query carries only the parameters that have a value', () => {
    expect(
      listQuery({
        cursor: 'c',
        limit: 50,
        sort: 'RISK_SCORE',
        order: 'DESC',
        filters: { minHolders: '1', sourceId: '' },
      }),
    ).toBe('limit=50&cursor=c&sort=RISK_SCORE&order=DESC&minHolders=1');
  });
});

/** 261213-canvas-fidelity U2 (BR2.3, BR2.4, BR3.2; NFR8.4, NFR8.14, NFR15.3). */
describe('token search', () => {
  const invalid = messages.scanner.filters.invalidSearch;

  it('an empty or blank term is no search', () => {
    expect(validateSearch('')).toEqual({ term: '' });
    expect(validateSearch('   ')).toEqual({ term: '' });
  });

  it('trims the term and keeps the literal signs', () => {
    expect(validateSearch('  bo$._-  ')).toEqual({ term: 'bo$._-' });
    expect(validateSearch('a'.repeat(44))).toEqual({ term: 'a'.repeat(44) });
  });

  it('a phrase with spaces, 45 or 88 characters, or another character never leaves the browser', () => {
    for (const term of ['two words', 'a'.repeat(45), 'k'.repeat(88), 'bo%', "bo'nk", 'bönk']) {
      expect(validateSearch(term)).toEqual({ error: invalid });
    }
  });

  it('the address never carries the term: toSearchParams never writes it and fromSearchParams never reads it', () => {
    const state = fromSearchParams(new URLSearchParams('search=bonk&minLiquidity=10'));

    expect(state).toEqual({ filters: { minLiquidity: '10' }, sort: 'AGE', order: undefined });
    expect(toSearchParams(state)).toBe('minLiquidity=10');
    expect(toSearchParams({ ...state, search: 'bonk' } as FilterState)).not.toContain('search');
  });

  it('the request carries the trimmed term only when it is not empty', () => {
    expect(listQuery({ cursor: null, limit: 50, search: ' bo ' })).toBe('limit=50&search=bo');
    expect(listQuery({ cursor: null, limit: 50, search: '  ' })).toBe('limit=50');
    expect(listQuery({ cursor: null, limit: 4 })).toBe('limit=4');
  });

  it('"Mais filtros" starts open only with one of its fields or the direction in the address', () => {
    expect(
      moreFiltersActive(fromSearchParams(new URLSearchParams('minLiquidity=1&sort=HOLDERS'))),
    ).toBe(false);
    expect(moreFiltersActive(fromSearchParams(new URLSearchParams('search=bo')))).toBe(false);
    for (const query of [
      'maxAgeMinutes=5',
      'minVolume24h=1',
      'minHolders=1',
      'maxRiskScore=9',
      'sourceId=sim-a',
      'order=DESC',
    ]) {
      expect(moreFiltersActive(fromSearchParams(new URLSearchParams(query)))).toBe(true);
    }
  });
});
