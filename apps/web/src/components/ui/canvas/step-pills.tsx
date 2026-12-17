import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.11; board WebBotNovo): the pills of the steps of the wizard, a file of apps/web
 * only. An ordered list named by the screen; each pill 13 px 600, a pill with 6 px 12 px and a numbered dot of 20 px
 * (11 px), decorative (the number is in the order of the list). The current step has `aria-current="step"` and the
 * colors of the PAPER mode with the dot on the accent; a done step has the colors of success; the next ones the muted
 * text with the dot on the chip surface. The state is never told by color alone (`aria-current`, and the list order).
 *
 * The texts come from the screen (the name of the list and each label); no text of its own, no inline style.
 */
export type StepPill = {
  label: string;
  state: 'done' | 'current' | 'upcoming';
};

const pillClasses: Record<StepPill['state'], string> = {
  current: 'bg-badge-paper-bg text-badge-paper-fg',
  done: 'bg-badge-success-bg text-badge-success-fg',
  upcoming: 'bg-transparent text-muted-foreground',
};

const dotClasses: Record<StepPill['state'], string> = {
  current: 'bg-primary text-primary-foreground',
  done: 'bg-badge-success-fg text-card',
  upcoming: 'bg-muted text-text-secondary',
};

export function StepPills({
  label,
  steps,
  className,
  testId,
}: {
  /** The accessible name of the list ("Etapas"), from the catalog of the screen. */
  label: string;
  steps: readonly StepPill[];
  className?: string;
  testId?: string;
}) {
  return (
    <ol
      aria-label={label}
      data-slot="step-pills"
      data-testid={testId}
      className={cn('m-0 flex list-none flex-wrap gap-2 p-0', className)}
    >
      {steps.map((step, index) => (
        <li
          key={step.label}
          aria-current={step.state === 'current' ? 'step' : undefined}
          data-state={step.state}
          className={cn(
            'inline-flex items-center gap-2 rounded-full px-3 py-1.5 text-support font-semibold',
            pillClasses[step.state],
          )}
        >
          <span
            aria-hidden="true"
            className={cn(
              'inline-flex size-5 items-center justify-center rounded-full text-[0.6875rem]',
              dotClasses[step.state],
            )}
          >
            {index + 1}
          </span>
          {step.label}
        </li>
      ))}
    </ol>
  );
}
