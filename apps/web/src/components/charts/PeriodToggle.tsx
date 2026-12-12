import { cn } from '@/lib/utils';

/** Contract C7: the props of the period buttons. */
export type PeriodToggleProps = {
  groupLabel: string;
  options: readonly string[];
  value: string;
  onChange: (value: string) => void;
};

/**
 * 261211-canvas-charts U1, ChartKit (contract C7; BR5.6; NFR9.2): the period buttons of a chart. A `role="group"` with
 * its label and one native `<button type="button">` per option with `aria-pressed`, so Tab, Enter and Space work as in
 * any button; each has a touch area of at least 44 by 44 px and the focus ring of the theme. No text of its own: the
 * labels are the options of the caller.
 */
export function PeriodToggle({ groupLabel, options, value, onChange }: PeriodToggleProps) {
  return (
    <div
      role="group"
      aria-label={groupLabel}
      className="inline-flex gap-1 rounded-md border border-border p-1"
    >
      {options.map((option) => {
        const pressed = option === value;
        return (
          <button
            key={option}
            type="button"
            aria-pressed={pressed}
            onClick={() => onChange(option)}
            className={cn(
              'min-h-11 min-w-11 rounded-sm px-3 font-mono text-sm font-semibold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
              pressed
                ? 'bg-primary text-primary-foreground'
                : 'text-muted-foreground hover:bg-muted hover:text-foreground',
            )}
          >
            {option}
          </button>
        );
      })}
    </div>
  );
}
