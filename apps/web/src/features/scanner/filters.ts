import type { ScannerFilters, SortField, SortOrder } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';

/** Age shortcuts of S3 in minutes: 1, 5, 15, 30 and 60 minutes, 6 and 24 hours (functional-spec.md). */
export const AGE_PRESETS = [1, 5, 15, 30, 60, 360, 1440] as const;

export const SORT_FIELDS: SortField[] = ['AGE', 'LIQUIDITY', 'VOLUME_24H', 'HOLDERS', 'RISK_SCORE'];

/** The state of the filter form, as typed (text), plus order. */
export interface FilterState {
  filters: ScannerFilters;
  sort: SortField;
  order?: SortOrder;
}

export const FILTER_NAMES: Array<keyof ScannerFilters> = [
  'maxAgeMinutes',
  'minLiquidity',
  'minVolume24h',
  'minHolders',
  'maxRiskScore',
  'sourceId',
];

const DECIMAL = /^\d+(?:[.,]\d+)?$/;
const INTEGER = /^\d{1,9}$/;

/** Reads the filters, sort and order from the address (filters live in the URL). */
export function fromSearchParams(params: URLSearchParams): FilterState {
  const filters: ScannerFilters = {};
  for (const name of FILTER_NAMES) {
    const value = params.get(name);
    if (value) {
      filters[name] = value;
    }
  }
  const sort = params.get('sort');
  const order = params.get('order');
  return {
    filters,
    sort: SORT_FIELDS.includes(sort as SortField) ? (sort as SortField) : 'AGE',
    order: order === 'ASC' || order === 'DESC' ? order : undefined,
  };
}

/** The address of a filter state: only the parameters that have a value. */
export function toSearchParams(state: FilterState): string {
  const params = new URLSearchParams();
  for (const name of FILTER_NAMES) {
    const value = state.filters[name];
    if (value) {
      params.set(name, value);
    }
  }
  if (state.sort !== 'AGE') {
    params.set('sort', state.sort);
  }
  if (state.order) {
    params.set('order', state.order);
  }
  return params.toString();
}

/** The fields of the block "Mais filtros" (BR3.2): it starts open when one of them has a value in the address. */
export const MORE_FILTER_NAMES: Array<keyof ScannerFilters> = [
  'maxAgeMinutes',
  'minVolume24h',
  'minHolders',
  'maxRiskScore',
  'sourceId',
];

/** Whether the block "Mais filtros" starts open: one of its fields, or the direction, comes with the address. */
export function moreFiltersActive(state: FilterState): boolean {
  return MORE_FILTER_NAMES.some((name) => Boolean(state.filters[name])) || Boolean(state.order);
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
 * Validates the typed filters before any request (CT-UX-6); a decimal typed with a comma travels with a dot. Returns
 * the normalized filters and the error text of each invalid field.
 */
export function validateFilters(filters: ScannerFilters): {
  normalized: ScannerFilters;
  errors: Partial<Record<keyof ScannerFilters, string>>;
} {
  const text = messages.scanner.filters;
  const normalized: ScannerFilters = {};
  const errors: Partial<Record<keyof ScannerFilters, string>> = {};
  for (const name of FILTER_NAMES) {
    const value = filters[name]?.trim();
    if (!value) {
      continue;
    }
    if (name === 'minLiquidity' || name === 'minVolume24h') {
      if (DECIMAL.test(value)) {
        normalized[name] = value.replace(',', '.');
      } else {
        errors[name] = text.invalidDecimal;
      }
    } else if (name === 'maxRiskScore') {
      if (INTEGER.test(value) && Number(value) <= 100) {
        normalized[name] = value;
      } else {
        errors[name] = text.invalidRisk;
      }
    } else if (name === 'maxAgeMinutes' || name === 'minHolders') {
      if (INTEGER.test(value)) {
        normalized[name] = value;
      } else {
        errors[name] = text.invalidInteger;
      }
    } else {
      normalized[name] = value;
    }
  }
  return { normalized, errors };
}
