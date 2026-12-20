'use client';

import { useEffect, useRef } from 'react';
import { canvasLabelClasses } from '@/components/ui/canvas/field';
import {
  segmentedRadioInputClasses,
  segmentedRadioOptionClasses,
} from '@/components/ui/canvas/segmented-radio-group';
import { botListModeMessages as text } from '@/features/bots/mode-messages';

export type BotModeFilterValue = 'ALL' | 'PAPER' | 'REAL';

export const BOT_MODE_FILTER_VALUES: readonly BotModeFilterValue[] = ['ALL', 'PAPER', 'REAL'];

/** BR1.7: the value of `?mode=` in the address; anything that is not PAPER or REAL is "Todos". */
export function parseModeFilter(value: string | null | undefined): BotModeFilterValue {
  return value === 'PAPER' || value === 'REAL' ? value : 'ALL';
}

/**
 * 261121-paper-real-unico U3 (BR1.1 to BR1.5; AC2.3.1, AC2.3.5): the filter by mode of /bots. Three native radios in a
 * fieldset "Modo"; the arrows change and apply the option without moving the focus; the initial focus is on the
 * checked radio. With PAPER or REAL, "Mostrando N de M bots." is announced politely; both numbers come from the API
 * (BotPage), the screen never counts. No internal state: the value lives in the address.
 */
export function BotModeFilter({
  value,
  onChange,
  matchingCount,
  totalCount,
  autoFocus = true,
}: {
  value: BotModeFilterValue;
  onChange: (value: BotModeFilterValue) => void;
  matchingCount?: number;
  totalCount?: number;
  autoFocus?: boolean;
}) {
  const checked = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (autoFocus) {
      checked.current?.focus();
    }
    // Only on mount: a later change of the option never moves the focus (BR1.4).
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const showCount = value !== 'ALL' && matchingCount !== undefined && totalCount !== undefined;
  // 261206-frontend-redesign U2 (W4; BR2.11): the same three native radios with the look of native-controls; each
  // option is 44 px tall below 768 px (touch target) and they sit in one row from it.
  // Manual validation of the founder (2026-12-20): "Mostrando N de M bots." is an item of its own in the bar of the
  // controls, after the filter, so the segmented control lines up with the select of the state (the bar aligns its
  // items at the bottom).
  return (
    <>
      <div className="grid gap-1.5" data-testid="bots-mode-filter">
        {/* 261216-web-canvas-fidelity U3 (BR3.10; Q1, D3-1, D3-5): the same native radios under the segmented look of the
          canvas (SegmentedRadioGroup): transparent over their whole pill (so check() reaches the input, never the
          label) and focusable, the chosen one on the active segment; the legend reads as the label "Filtrar por
          estado" beside it. */}
        <fieldset className="m-0 grid min-w-0 gap-1.5 border-0 p-0">
          <legend className={`${canvasLabelClasses} mb-1.5 p-0`}>{text.filter.legend}</legend>
          <div className="inline-flex w-fit gap-1 rounded-full bg-muted p-1">
            {BOT_MODE_FILTER_VALUES.map((option) => (
              <label key={option} className={segmentedRadioOptionClasses}>
                <input
                  ref={option === value ? checked : undefined}
                  type="radio"
                  name="bot-mode-filter"
                  value={option}
                  checked={option === value}
                  data-testid={`bots-mode-filter-${option}`}
                  className={segmentedRadioInputClasses}
                  onChange={() => onChange(option)}
                />
                {text.filter[option]}
              </label>
            ))}
          </div>
        </fieldset>
      </div>
      <p
        aria-live="polite"
        aria-atomic="true"
        data-testid="bots-shown"
        className="my-0 pb-2.5 text-sm text-muted-foreground empty:pb-0"
      >
        {showCount ? text.shown(matchingCount, totalCount) : ''}
      </p>
    </>
  );
}
