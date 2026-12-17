import type { ScannerFilters, SortField } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';

/**
 * 261216-web-canvas-fidelity U2 (BR2.10, BR2.11; Q3 and Q6 of the functional design, decision of the founder; board
 * Scanner): the scanner offers only what the board draws - "Buscar token", "Liquidez mínima (US$)" and "Ordenar por"
 * with the two orders of the board the API accepts (Volume 24h and Liquidez; the board's "Variação 24h" has no order in
 * the API). "Mais filtros" (age, volume, holders, indicator, origin) and the direction left the screen; a parameter of
 * them in an old address is not read.
 */
export const SORT_FIELDS: SortField[] = ['VOLUME_24H', 'LIQUIDITY'];

/** The order the scanner opens on: the first one of the board. */
export const DEFAULT_SORT: SortField = 'VOLUME_24H';

/** The state of the filter form, as typed (text), plus the order. */
export interface FilterState {
  filters: ScannerFilters;
  sort: SortField;
}

/** The filters in view (only the minimum liquidity), the only ones the address keeps. */
export const FILTER_NAMES: Array<keyof ScannerFilters> = ['minLiquidity'];

const DECIMAL = /^\d+(?:[.,]\d+)?$/;

/** Reads the filter and the order from the address (they live in the URL). */
export function fromSearchParams(params: URLSearchParams): FilterState {
  const filters: ScannerFilters = {};
  for (const name of FILTER_NAMES) {
    const value = params.get(name);
    if (value) {
      filters[name] = value;
    }
  }
  const sort = params.get('sort');
  return {
    filters,
    sort: SORT_FIELDS.includes(sort as SortField) ? (sort as SortField) : DEFAULT_SORT,
  };
}

/** The address of a filter state: only the parameters that have a value; the default order is not written. */
export function toSearchParams(state: FilterState): string {
  const params = new URLSearchParams();
  for (const name of FILTER_NAMES) {
    const value = state.filters[name];
    if (value) {
      params.set(name, value);
    }
  }
  if (state.sort !== DEFAULT_SORT) {
    params.set('sort', state.sort);
  }
  return params.toString();
}

const SEARCH = /^[A-Za-z0-9$._-]{1,44}$/;

/**
 * 261213-canvas-fidelity U2 (BR2.3; NFR8.14, NFR15.3): the typed term of "Buscar token", trimmed. Empty means no
 * search (the request goes without `search`); a phrase with spaces or a text longer than 44 characters never leaves the
 * browser. The term lives only in the state of the screen: `toSearchParams` and `fromSearchParams` never write nor
 * read it.
 */
export function validateSearch(raw: string): { term: string } | { error: string } {
  const term = raw.trim();
  if (term === '' || SEARCH.test(term)) {
    return { term };
  }
  return { error: messages.scanner.filters.invalidSearch };
}

export function hasActiveFilters(filters: ScannerFilters): boolean {
  return FILTER_NAMES.some((name) => Boolean(filters[name]));
}

/**
 * Validates the typed filter before any request (CT-UX-6); a decimal typed with a comma travels with a dot. Returns the
 * normalized filters and the error text of each invalid field.
 */
export function validateFilters(filters: ScannerFilters): {
  normalized: ScannerFilters;
  errors: Partial<Record<keyof ScannerFilters, string>>;
} {
  const normalized: ScannerFilters = {};
  const errors: Partial<Record<keyof ScannerFilters, string>> = {};
  const value = filters.minLiquidity?.trim();
  if (value) {
    if (DECIMAL.test(value)) {
      normalized.minLiquidity = value.replace(',', '.');
    } else {
      errors.minLiquidity = messages.scanner.filters.invalidDecimal;
    }
  }
  return { normalized, errors };
}
