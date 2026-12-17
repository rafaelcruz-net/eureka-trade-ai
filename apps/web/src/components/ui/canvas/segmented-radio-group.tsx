'use client';

import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.14; board WebPnl; desvio D3-5): the look of the segmented control of the canvas
 * over NATIVE radio inputs, a file of apps/web only. A <fieldset> with its legend for screen readers only; the chip
 * surface, a pill with 4 px around and between the options; each option 36 px high, 0 16 px, a pill, 14 px 600; the
 * chosen one on the active segment of the theme with the text color and the shadow of the theme, the others in the
 * support color. The radios stay in the page, transparent and focusable (the arrows move the choice, as in every
 * group of native radios), so a spec still drives them with `check()` by their role and name and the choice is never
 * told by color alone (the radio is checked).
 *
 * Each radio covers its whole pill (`segmentedRadioInputClasses`: absolute over the relative label, no native
 * appearance, opacity 0), so the pointer lands on the input itself: an `sr-only` radio (1 px, clipped) left the label
 * over it and Playwright's `check()` waited forever on "<label> intercepts pointer events" (CI run 50144059345). The
 * focus ring stays on the pill through `has-[input:focus-visible]`.
 *
 * The texts come from the screen (the legend and each label); no text of its own, no inline style.
 */
export type SegmentedRadioOption<T extends string> = {
  value: T;
  label: string;
  /** The data-testid of the input, when a spec or a test reads it. */
  testId?: string;
};

export type SegmentedRadioGroupProps<T extends string> = {
  legend: string;
  name: string;
  options: readonly SegmentedRadioOption<T>[];
  value: T;
  onChange: (value: T) => void;
  className?: string;
  testId?: string;
};

export const segmentedRadioOptionClasses =
  'relative inline-flex min-h-9 cursor-pointer items-center rounded-full px-4 text-sm font-semibold text-text-secondary has-[input:checked]:bg-segment-active has-[input:checked]:text-foreground has-[input:checked]:shadow-(--shadow-segment) has-[input:focus-visible]:ring-2 has-[input:focus-visible]:ring-ring';

/** The native radio of an option: over the whole pill, transparent, so a click (or `check()`) reaches it directly. */
export const segmentedRadioInputClasses =
  'absolute inset-0 m-0 h-full w-full cursor-pointer appearance-none rounded-full opacity-0';

export function SegmentedRadioGroup<T extends string>({
  legend,
  name,
  options,
  value,
  onChange,
  className,
  testId,
}: SegmentedRadioGroupProps<T>) {
  return (
    <fieldset
      data-slot="segmented-radio-group"
      data-testid={testId}
      className={cn('m-0 inline-flex min-w-0 gap-1 rounded-full border-0 bg-muted p-1', className)}
    >
      <legend className="sr-only">{legend}</legend>
      {options.map((option) => (
        <label key={option.value} className={segmentedRadioOptionClasses}>
          <input
            type="radio"
            name={name}
            value={option.value}
            checked={option.value === value}
            data-testid={option.testId}
            className={segmentedRadioInputClasses}
            onChange={() => onChange(option.value)}
          />
          {option.label}
        </label>
      ))}
    </fieldset>
  );
}
