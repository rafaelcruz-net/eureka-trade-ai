'use client';

import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U2 (BR2.11, BR2.14; boards Main and Scanner): the segmented control of the canvas, a file
 * of apps/web only. A group named for screen readers on the chip surface, a pill with 4 px around and 4 px between the
 * buttons; each button 32 px high, 0 14 px, a pill, 13 px 600; the chosen one on the active segment of the theme with
 * the text color and the shadow of the theme, the others in the support color. Every button says whether it is the
 * chosen one (`aria-pressed`), so the choice is never told by color alone.
 *
 * The texts come from the screen (the group name and each label); no text of its own, no inline style.
 */
export type SegmentedOption<T extends string> = {
  value: T;
  label: string;
};

export type SegmentedControlProps<T extends string> = {
  /** The accessible name of the group ("Período", "Intervalo"), from the catalog of the screen. */
  label: string;
  options: readonly SegmentedOption<T>[];
  value: T;
  onChange: (value: T) => void;
  className?: string;
  testId?: string;
};

export const segmentedGroupClasses = 'inline-flex gap-1 rounded-full bg-muted p-1';

export const segmentedButtonClasses =
  'min-h-8 cursor-pointer rounded-full border-0 bg-transparent px-3.5 text-support font-semibold text-text-secondary outline-none focus-visible:ring-2 focus-visible:ring-ring aria-pressed:bg-segment-active aria-pressed:text-foreground aria-pressed:shadow-(--shadow-segment)';

export function SegmentedControl<T extends string>({
  label,
  options,
  value,
  onChange,
  className,
  testId,
}: SegmentedControlProps<T>) {
  return (
    <div
      role="group"
      aria-label={label}
      data-slot="segmented-control"
      data-testid={testId}
      className={cn(segmentedGroupClasses, className)}
    >
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          aria-pressed={option.value === value}
          data-value={option.value}
          className={segmentedButtonClasses}
          onClick={() => {
            if (option.value !== value) {
              onChange(option.value);
            }
          }}
        >
          {option.label}
        </button>
      ))}
    </div>
  );
}
