'use client';

import { cn } from '@/lib/utils';
import { fieldErrorText, mutedText } from '@/components/screen-classes';
import { canvasInputClasses, canvasLabelClasses } from '@/components/ui/canvas/field';
import { realFieldClasses, realValueClasses } from '@/features/real/components/real-classes';

/**
 * 261113-trading-real-bot U6 (BR5.1, BR5.2, U6-NFR6.1): a field of an amount in SOL with its visible label, the text the
 * person typed (never turned into a number here), a hint and the reason it was refused, linked by `aria-describedby`.
 * The conversion to lamports happens only in money.ts.
 *
 * 261206-frontend-redesign U3 (BR3.8): the label above the field (the native <input>); the hint and the error keep
 * their ids, roles and data-testid.
 *
 * 261210-restyle-v2 U3 (BR2.1): the amount typed in JetBrains Mono, as in the fields of the artboards of the REAL.
 *
 * 261216-web-canvas-fidelity U4 (BR4.5 to BR4.7; frontend-components "Kit do canvas"): the label and the field of the
 * canvas (`canvasLabelClasses`, `canvasInputClasses`: 13 px 600 label, 44 px field, radius 12, the border of the
 * canvas), in place of the Label and the Input of the kit shared with apps/admin. The field fills the width the screen
 * gives it (`className` of the wrapper); `describedBy` links a note of the screen that is not the hint.
 */
export function SolAmountInput({
  id,
  label,
  value,
  onChange,
  hint,
  error,
  disabled = false,
  testId,
  describedBy,
  className,
}: {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  hint?: string;
  error?: string | null;
  disabled?: boolean;
  testId: string;
  /** The id of a note of the screen that also describes the field (the note of the cap, for instance). */
  describedBy?: string;
  /** Classes of the wrapper of the label and the field. */
  className?: string;
}) {
  const described = [describedBy ?? null, hint ? `${id}-hint` : null, error ? `${id}-error` : null]
    .filter(Boolean)
    .join(' ');
  return (
    <div className={cn(realFieldClasses, className)}>
      <label htmlFor={id} className={canvasLabelClasses}>
        {label}
      </label>
      <input
        id={id}
        type="text"
        data-testid={testId}
        inputMode="decimal"
        autoComplete="off"
        className={cn(canvasInputClasses, realValueClasses)}
        value={value}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        aria-describedby={described || undefined}
        onChange={(event) => onChange(event.target.value)}
      />
      {hint && (
        <p id={`${id}-hint`} className={mutedText}>
          {hint}
        </p>
      )}
      {error && (
        <p
          id={`${id}-error`}
          role="alert"
          className={fieldErrorText}
          data-testid={`${testId}-error`}
        >
          {error}
        </p>
      )}
    </div>
  );
}
