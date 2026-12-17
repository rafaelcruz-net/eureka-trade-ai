'use client';

import { useRef, useState, type FormEvent } from 'react';
import type { ScannerFilters, SortField } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import {
  SORT_FIELDS,
  validateFilters,
  validateSearch,
  type FilterState,
} from '@/features/scanner/filters';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasField, CanvasLabel, canvasInputClasses } from '@/components/ui/canvas/field';
import { cn } from '@/lib/utils';

const text = messages.scanner.filters;

type Errors = Partial<Record<keyof ScannerFilters, string>>;

/** The id of the field "Buscar token"; the screen gives it the focus back after "Limpar busca" (BR2.6). */
export const SEARCH_FIELD_ID = 'scanner-filter-search';

/**
 * The filters of S3 (US2.2). An invalid value (typed here or refused by the API) shows its error in text below the
 * field (CT-UX-6). Native controls only, keyboard first.
 *
 * 261213-canvas-fidelity U2 (BR2.1 to BR2.3; NFR8.14): "Buscar token" comes first, a native `type="search"` WITHOUT a
 * `name`, so a native submit before hydration never puts the term in the address. The submit always cancels the
 * navigation first; nothing is read while the person types.
 *
 * 261216-web-canvas-fidelity U2 (BR2.10, BR2.11; Q3 and Q6, decision of the founder; board Scanner): the form of the
 * board, `role="search"` named "Filtros" without a visible legend, in a card of radius 20 and 16 px; the fields of the
 * canvas (44 px) wrap 12 px apart, aligned at the bottom: "Buscar token" (2 1 220px, placeholder "Nome ou endereço"),
 * "Liquidez mínima (US$)" (1 1 160px), "Ordenar por" (Volume 24h and Liquidez; a native select, the specs drive it)
 * and "Aplicar" (44 px, 0 22 px, 700). "Mais filtros" and the direction left the screen.
 */
export function ScannerFiltersForm({
  state,
  search,
  serverErrors,
  searchError,
  onApply,
}: {
  state: FilterState;
  /** The term of the search in the state of the screen (never in the address). */
  search: string;
  serverErrors: Errors;
  /** The error of a term refused by the API (a 400 with `search` among the fields). */
  searchError?: string;
  onApply: (state: FilterState, search: string) => void;
}) {
  const [filters, setFilters] = useState<ScannerFilters>(state.filters);
  const [sort, setSort] = useState<SortField>(state.sort);
  const [term, setTerm] = useState(search);
  const [errors, setErrors] = useState<Errors>({});
  const [termError, setTermError] = useState<string | undefined>(undefined);
  const searchRef = useRef<HTMLInputElement>(null);
  const liquidityRef = useRef<HTMLInputElement>(null);
  const shown: Errors = { ...serverErrors, ...errors };
  const shownTermError = termError ?? searchError;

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
    if (Object.keys(found).length === 0) {
      onApply({ filters: normalized, sort }, checked.term);
      return;
    }
    liquidityRef.current?.focus();
  };

  return (
    <form
      role="search"
      aria-label={text.legend}
      className="scanner-filters flex flex-wrap items-end gap-3 rounded-lg border border-border bg-card p-4"
      onSubmit={submit}
      noValidate
      data-testid="scanner-filters"
    >
      <CanvasField
        ref={searchRef}
        id={SEARCH_FIELD_ID}
        data-testid="scanner-filter-search"
        type="search"
        autoComplete="off"
        spellCheck={false}
        label={text.search}
        placeholder={text.searchHelp}
        value={term}
        error={shownTermError}
        errorTestId="scanner-filter-search-error"
        className="flex-[2_1_220px]"
        onChange={(event) => setTerm(event.target.value)}
      />
      <CanvasField
        ref={liquidityRef}
        id="scanner-filter-minLiquidity"
        data-testid="scanner-filter-minLiquidity"
        inputMode="decimal"
        label={text.minLiquidity}
        value={filters.minLiquidity ?? ''}
        error={shown.minLiquidity}
        errorTestId="scanner-filter-minLiquidity-error"
        className="flex-[1_1_160px]"
        onChange={(event) =>
          setFilters((current) => ({ ...current, minLiquidity: event.target.value }))
        }
      />
      <div className="grid min-w-0 flex-[1_1_160px] gap-1.5">
        <CanvasLabel htmlFor="scanner-sort">{text.sort}</CanvasLabel>
        <select
          className={cn(canvasInputClasses, 'cursor-pointer pr-8 pl-3')}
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
      <CanvasButton type="submit" className="px-[22px]" data-testid="scanner-filters-apply">
        {text.apply}
      </CanvasButton>
    </form>
  );
}
