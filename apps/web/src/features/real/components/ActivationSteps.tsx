import { cva } from 'class-variance-authority';

/** The state of one step of the rail: before the open one, the open one, after it. */
export type StepState = 'done' | 'current' | 'next';

/** 261213-canvas-fidelity U4 (BR2.2): the state of the step at `index` (1-based) when the step `current` is open. */
export function stepState(index: number, current: number): StepState {
  if (index < current) {
    return 'done';
  }
  return index === current ? 'current' : 'next';
}

/**
 * 261213-canvas-fidelity U4 (BR2.2; NFR9.1): one step as a pill of 13 px and 600. Only pairs the contrast test already
 * checks in both palettes: the open step on the pair of the REAL, a done step on the pair of success, a next step on the
 * muted surface. The state is never said by the color alone (aria-current and the hidden "concluído").
 */
export const activationStepVariants = cva(
  'inline-flex items-center rounded-full px-3 py-1.5 text-[0.8125rem] leading-5 font-semibold',
  {
    variants: {
      state: {
        done: 'bg-badge-success-bg text-badge-success-fg',
        current: 'bg-badge-real-bg text-badge-real-fg',
        next: 'bg-muted text-muted-foreground',
      },
    },
  },
);

/**
 * 261213-canvas-fidelity U4 (BR2.2; founder Q2; WebRealAtivacao): the rail "Etapas da ativação" above the card of the
 * step, in place of "Passo N de 3". It has no state, no text of its own (every text comes by property from the catalog
 * of the REAL) and nothing focusable: the first Tab of the step stays on the action of its card.
 *
 * - the open step: "N · nome" with `aria-current="step"`;
 * - a done step: its name, and `doneLabel` only for screen readers;
 * - a next step: "N · nome".
 */
export function ActivationSteps({
  current,
  steps,
  label,
  doneLabel,
  stepItem,
}: {
  current: 1 | 2 | 3;
  steps: readonly string[];
  label: string;
  doneLabel: string;
  stepItem: (index: number, name: string) => string;
}) {
  return (
    <ol
      aria-label={label}
      className="m-0 flex list-none flex-wrap gap-2 p-0"
      data-testid="real-activation-steps"
    >
      {steps.map((name, position) => {
        const index = position + 1;
        const state = stepState(index, current);
        return (
          <li
            key={name}
            className={activationStepVariants({ state })}
            aria-current={state === 'current' ? 'step' : undefined}
            data-step-state={state}
            data-testid={`real-activation-step-${index}`}
          >
            {state === 'done' ? (
              <>
                {name}
                <span className="sr-only"> {doneLabel}</span>
              </>
            ) : (
              stepItem(index, name)
            )}
          </li>
        );
      })}
    </ol>
  );
}
