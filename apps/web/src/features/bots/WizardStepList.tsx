import { StepPills } from '@/components/ui/canvas/step-pills';

/**
 * 261213-canvas-fidelity U3 (BR2.1, BR3.1; W5, W6, WebBotNovo): the list "Etapas" of the creation and of the wizard,
 * five numbered items with the number hidden from screen readers and `aria-current="step"` on the current one. No
 * state, no text of its own: the names and the label come from the catalogue.
 *
 * 261216-web-canvas-fidelity U3 (BR3.11; Q2; board WebBotNovo): the pills of the steps of the canvas (StepPills): the
 * current step in the colors of the PAPER mode with its dot on the accent, the steps already done in the colors of
 * success, the next ones muted.
 */
export function WizardStepList({
  steps,
  current,
  label,
}: {
  steps: readonly string[];
  current: number;
  label: string;
}) {
  return (
    <StepPills
      label={label}
      testId="wizard-steps"
      steps={steps.map((name, index) => ({
        label: name,
        state: index + 1 === current ? 'current' : index + 1 < current ? 'done' : 'upcoming',
      }))}
    />
  );
}
