'use client';

import { useId, useRef, useState, type FormEvent } from 'react';
import type { ScannerFilters, SortField, SortOrder, SourceStatus } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import {
  AGE_PRESETS,
  moreFiltersActive,
  SORT_FIELDS,
  validateFilters,
  validateSearch,
  type FilterState,
} from '@/features/scanner/filters';

import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { ChevronDown } from 'lucide-react';

const text = messages.scanner.filters;

type Errors = Partial<Record<keyof ScannerFilters, string>>;

/** The id of the field "Buscar token"; the screen gives it the focus back after "Limpar busca" (BR2.6). */
export const SEARCH_FIELD_ID = 'scanner-filter-search';

/**
 * Filters of S3 (US2.2): age with shortcuts or custom minutes, minimum liquidity, 24 h volume and holders, maximum
 * indicator and origin, plus order. Every field has a visible label with its unit; an invalid value (typed here or
 * refused by the API) shows its error in text next to the field (CT-UX-6). Native controls only, keyboard first.
 *
 * 261213-canvas-fidelity U2 (BR2.1 to BR2.3, BR3.2 to BR3.4; NFR8.14): "Buscar token" comes first, a native
 * `type="search"` WITHOUT a `name`, so a native submit before hydration never puts the term in the address; in view
 * stay "Buscar token", "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" and "Aplicar", and the button "Mais
 * filtros" (aria-expanded, aria-controls) shows the other 6 fields in the same form. The submit always cancels the
 * navigation first; nothing is read while the person types.
 */
export function ScannerFiltersForm({
  state,
  search,
  sources,
  serverErrors,
  searchError,
  onApply,
}: {
  state: FilterState;
  /** The term of the search in the state of the screen (never in the address). */
  search: string;
  sources: SourceStatus[];
  serverErrors: Errors;
  /** The error of a term refused by the API (a 400 with `search` among the fields). */
  searchError?: string;
  onApply: (state: FilterState, search: string) => void;
}) {
  const [filters, setFilters] = useState<ScannerFilters>(state.filters);
  const [sort, setSort] = useState<SortField>(state.sort);
  const [order, setOrder] = useState<SortOrder | ''>(state.order ?? '');
  const [term, setTerm] = useState(search);
  const presetAge = AGE_PRESETS.some((m) => String(m) === state.filters.maxAgeMinutes);
  const [customAge, setCustomAge] = useState(Boolean(state.filters.maxAgeMinutes) && !presetAge);
  const [errors, setErrors] = useState<Errors>({});
  const [termError, setTermError] = useState<string | undefined>(undefined);
  const [open, setOpen] = useState(() => moreFiltersActive(state));
  const searchRef = useRef<HTMLInputElement>(null);
  const moreId = useId();
  const shown: Errors = { ...serverErrors, ...errors };
  const shownTermError = termError ?? searchError;

  const set = (name: keyof ScannerFilters, value: string) =>
    setFilters((current) => ({ ...current, [name]: value }));

  const submit = (event: FormEvent) => {
    // NFR8.14 (R-02): always first, even when the term is refused.
    event.preventDefault();
    const { normalized, errors: found } = validateFilters(filters);
    const checked = validateSearch(term);
    setErrors(found);
    if ('error' in checked) {
      setTermError(checked.error);
      searchRef.current?.focus();
      return;
    }
    setTermError(undefined);
    const invalid = Object.keys(found) as (keyof ScannerFilters)[];
    if (invalid.length === 0) {
      onApply({ filters: normalized, sort, order: order || undefined }, checked.term);
      return;
    }
    // An error in a field of "Mais filtros" is never left hidden: the block opens and the first invalid field takes
    // the focus after the render that shows it.
    if (invalid.some((name) => name !== 'minLiquidity')) setOpen(true);
    const first = invalid[0];
    window.setTimeout(() => document.getElementById(`scanner-filter-${first}`)?.focus(), 0);
  };

  const field = (name: keyof ScannerFilters, label: string, inputMode: 'decimal' | 'numeric') => (
    <div className="filter-field grid min-w-0 gap-1.5">
      <Label htmlFor={`scanner-filter-${name}`}>{label}</Label>
      <Input
        id={`scanner-filter-${name}`}
        data-testid={`scanner-filter-${name}`}
        inputMode={inputMode}
        value={filters[name] ?? ''}
        aria-invalid={Boolean(shown[name])}
        aria-describedby={shown[name] ? `scanner-filter-${name}-error` : undefined}
        onChange={(event) => set(name, event.target.value)}
      />
      {shown[name] && (
        <span
          id={`scanner-filter-${name}-error`}
          className="text-xs text-destructive"
          data-testid={`scanner-filter-${name}-error`}
        >
          {shown[name]}
        </span>
      )}
    </div>
  );

  const grid =
    'grid min-w-0 grid-cols-[repeat(auto-fill,minmax(min(100%,11rem),1fr))] items-end gap-4';

  return (
    // 261206-frontend-redesign U1 (W3; BR1.8): the same fields, labels, ids and test ids; the <select>s stay native
    // (specs and tests drive them with selectOption) with the classes of the theme.
    <form className="scanner-filters" onSubmit={submit} noValidate data-testid="scanner-filters">
      {/* 261210-restyle-v2 U1 (W3; BR6.1): the filters in a card of the canvas, with the fields of the kit (44 px). */}
      <fieldset className="m-0 grid min-w-0 gap-4 rounded-lg border border-border bg-card p-5">
        <legend className="px-1 text-sm font-bold">{text.legend}</legend>
        <div className={grid}>
          <div className="filter-field grid min-w-0 gap-1.5">
            <Label htmlFor={SEARCH_FIELD_ID}>{text.search}</Label>
            <Input
              ref={searchRef}
              id={SEARCH_FIELD_ID}
              data-testid="scanner-filter-search"
              type="search"
              autoComplete="off"
              spellCheck={false}
              placeholder={text.searchHelp}
              value={term}
              aria-invalid={Boolean(shownTermError)}
              aria-describedby={
                shownTermError
                  ? `${SEARCH_FIELD_ID}-help ${SEARCH_FIELD_ID}-error`
                  : `${SEARCH_FIELD_ID}-help`
              }
              onChange={(event) => setTerm(event.target.value)}
            />
            <span id={`${SEARCH_FIELD_ID}-help`} className="sr-only">
              {text.searchHelp}
            </span>
            {shownTermError && (
              <span
                id={`${SEARCH_FIELD_ID}-error`}
                className="text-xs text-destructive"
                data-testid="scanner-filter-search-error"
              >
                {shownTermError}
              </span>
            )}
          </div>
          {field('minLiquidity', text.minLiquidity, 'decimal')}
          <div className="filter-field grid min-w-0 gap-1.5">
            <Label htmlFor="scanner-sort">{text.sort}</Label>
            <select
              className={nativeControlClasses.select}
              id="scanner-sort"
              data-testid="scanner-sort"
              value={sort}
              onChange={(event) => setSort(event.target.value as SortField)}
            >
              {SORT_FIELDS.map((value) => (
                <option key={value} value={value}>
                  {text.sortOptions[value]}
                </option>
              ))}
            </select>
          </div>
          <div className="flex flex-wrap items-end gap-2">
            <Button
              type="button"
              variant="outline"
              data-testid="scanner-more-filters"
              aria-expanded={open}
              aria-controls={moreId}
              onClick={() => setOpen((current) => !current)}
            >
              {text.moreFilters}
              <ChevronDown aria-hidden="true" className={open ? 'rotate-180' : undefined} />
            </Button>
            <Button type="submit" data-testid="scanner-filters-apply">
              {text.apply}
            </Button>
          </div>
        </div>
        <fieldset
          id={moreId}
          className={`m-0 min-w-0 border-0 p-0 ${grid}`}
          data-testid="scanner-more-filters-block"
          hidden={!open}
        >
          <legend className="sr-only">{text.moreFilters}</legend>
          <div className="filter-field grid min-w-0 gap-1.5">
            <Label htmlFor="scanner-filter-age">{text.maxAge}</Label>
            <select
              className={nativeControlClasses.select}
              id="scanner-filter-age"
              data-testid="scanner-filter-age"
              value={customAge ? 'custom' : (filters.maxAgeMinutes ?? '')}
              onChange={(event) => {
                const value = event.target.value;
                setCustomAge(value === 'custom');
                set('maxAgeMinutes', value === 'custom' ? '' : value);
              }}
            >
              <option value="">{text.maxAgeAny}</option>
              {AGE_PRESETS.map((minutes) => (
                <option key={minutes} value={String(minutes)}>
                  {text.ageOption(minutes)}
                </option>
              ))}
              <option value="custom">{text.maxAgeCustom}</option>
            </select>
          </div>
          {customAge && field('maxAgeMinutes', text.maxAgeCustomLabel, 'numeric')}
          {field('minVolume24h', text.minVolume24h, 'decimal')}
          {field('minHolders', text.minHolders, 'numeric')}
          {field('maxRiskScore', text.maxRiskScore, 'numeric')}
          <div className="filter-field grid min-w-0 gap-1.5">
            <Label htmlFor="scanner-filter-source">{text.source}</Label>
            <select
              className={nativeControlClasses.select}
              id="scanner-filter-source"
              data-testid="scanner-filter-source"
              value={filters.sourceId ?? ''}
              onChange={(event) => set('sourceId', event.target.value)}
            >
              <option value="">{text.anySource}</option>
              {sources.map((source) => (
                <option key={source.source.sourceId} value={source.source.sourceId}>
                  {source.source.name}
                </option>
              ))}
            </select>
          </div>
          <div className="filter-field grid min-w-0 gap-1.5">
            <Label htmlFor="scanner-order">{text.order}</Label>
            <select
              className={nativeControlClasses.select}
              id="scanner-order"
              data-testid="scanner-order"
              value={order}
              onChange={(event) => setOrder(event.target.value as SortOrder | '')}
            >
              <option value="">—</option>
              <option value="ASC">{text.ascending}</option>
              <option value="DESC">{text.descending}</option>
            </select>
          </div>
        </fieldset>
      </fieldset>
    </form>
  );
}
