/**
 * 261213-canvas-fidelity U3 (BR2.1, BR3.1; W5, W6, WebBotNovo): the list "Etapas" of the creation and of the wizard,
 * five numbered items with the number hidden from screen readers and `aria-current="step"` on the current one. The
 * highlight comes from the classes of the theme (no loose color, no style); at 360 px the list wraps. No state, no
 * text of its own: the names and the label come from the catalogue.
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
    <ol
      aria-label={label}
      className="my-0 flex list-none flex-wrap gap-2 p-0 text-sm text-muted-foreground"
      data-testid="wizard-steps"
    >
      {steps.map((name, index) => (
        <li
          key={name}
          aria-current={index + 1 === current ? 'step' : undefined}
          className="group flex items-center gap-2 rounded-full px-3 py-1 aria-[current=step]:bg-accent aria-[current=step]:font-semibold aria-[current=step]:text-accent-foreground"
        >
          <span
            aria-hidden="true"
            className="inline-flex size-6 items-center justify-center rounded-full bg-muted font-mono text-xs text-foreground group-aria-[current=step]:bg-primary group-aria-[current=step]:text-primary-foreground"
          >
            {index + 1}
          </span>
          {name}
        </li>
      ))}
    </ol>
  );
}
