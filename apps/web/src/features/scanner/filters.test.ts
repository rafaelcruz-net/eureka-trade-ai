import { messages } from '@/lib/i18n/messages';
import {
  DEFAULT_SORT,
  fromSearchParams,
  hasActiveFilters,
  SORT_FIELDS,
  toSearchParams,
  validateFilters,
  validateSearch,
  type FilterState,
} from '@/features/scanner/filters';
import { listQuery } from '@/lib/api/guest-api';

/**
 * 261216-web-canvas-fidelity U2 (BR2.10, BR2.11; Q3 and Q6, decision of the founder): the scanner keeps only the filter
 * and the orders of the board. Adjusted: the address keeps the minimum liquidity and the order (Volume 24h by default,
 * or Liquidez); the parameters of "Mais filtros" and the direction are no longer read. Deleted by decision of the
 * founder: the case of "Mais filtros" opening with one of its fields in the address.
 */
describe('scanner filters', () => {
  it('reads and writes the address with only the filter in view and the order', () => {
    const state = fromSearchParams(
      new URLSearchParams('minLiquidity=10&sort=LIQUIDITY&order=ASC&minHolders=1&color=red'),
    );

    expect(state).toEqual({ filters: { minLiquidity: '10' }, sort: 'LIQUIDITY' });
    expect(toSearchParams(state)).toBe('minLiquidity=10&sort=LIQUIDITY');
    expect(toSearchParams({ filters: {}, sort: DEFAULT_SORT })).toBe('');
  });

  it('an order the board does not offer in the address falls back to Volume 24h', () => {
    for (const sort of ['PRICE', 'AGE', 'HOLDERS', 'RISK_SCORE']) {
      expect(fromSearchParams(new URLSearchParams(`sort=${sort}`))).toEqual({
        filters: {},
        sort: 'VOLUME_24H',
      });
    }
  });

  it('offers only the two orders of the board the API accepts, Volume 24h first', () => {
    expect(SORT_FIELDS).toEqual(['VOLUME_24H', 'LIQUIDITY']);
    expect(DEFAULT_SORT).toBe('VOLUME_24H');
  });

  it('accepts a decimal with comma or dot and refuses negatives and letters', () => {
    expect(validateFilters({ minLiquidity: '1000,5' })).toEqual({
      normalized: { minLiquidity: '1000.5' },
      errors: {},
    });
    for (const value of ['1.000,5', '-3', 'abc']) {
      expect(validateFilters({ minLiquidity: value })).toEqual({
        normalized: {},
        errors: { minLiquidity: messages.scanner.filters.invalidDecimal },
      });
    }
    expect(validateFilters({ minLiquidity: '  ' })).toEqual({ normalized: {}, errors: {} });
  });

  it('knows when the filter is active', () => {
    expect(hasActiveFilters({})).toBe(false);
    expect(hasActiveFilters({ minLiquidity: '10' })).toBe(true);
    expect(hasActiveFilters({ sourceId: 'sim-b' })).toBe(false);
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

    expect(state).toEqual({ filters: { minLiquidity: '10' }, sort: 'VOLUME_24H' });
    expect(toSearchParams(state)).toBe('minLiquidity=10');
    expect(toSearchParams({ ...state, search: 'bonk' } as FilterState)).not.toContain('search');
  });

  it('the request carries the trimmed term only when it is not empty', () => {
    expect(listQuery({ cursor: null, limit: 50, search: ' bo ' })).toBe('limit=50&search=bo');
    expect(listQuery({ cursor: null, limit: 50, search: '  ' })).toBe('limit=50');
    expect(listQuery({ cursor: null, limit: 4 })).toBe('limit=4');
  });
});
