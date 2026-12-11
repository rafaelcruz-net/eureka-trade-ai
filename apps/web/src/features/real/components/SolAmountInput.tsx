'use client';

import { cn } from '@/lib/utils';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { fieldErrorText, mutedText } from '@/components/screen-classes';
import { realFieldClasses, realValueClasses } from '@/features/real/components/real-classes';

/**
 * 261113-trading-real-bot U6 (BR5.1, BR5.2, U6-NFR6.1): a field of an amount in SOL with its visible label, the text the
 * person typed (never turned into a number here), a hint and the reason it was refused, linked by `aria-describedby`.
 * The conversion to lamports happens only in money.ts.
 *
 * 261206-frontend-redesign U3 (BR3.8): the Label and the Input of the UI kit (the native <input>), the label above the
 * field; the hint and the error keep their ids, roles and data-testid.
 *
 * 261210-restyle-v2 U3 (BR2.1): the amount typed in JetBrains Mono, as in the fields of the artboards of the REAL.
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
}: {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  hint?: string;
  error?: string | null;
  disabled?: boolean;
  testId: string;
}) {
  const described = [hint ? `${id}-hint` : null, error ? `${id}-error` : null]
    .filter(Boolean)
    .join(' ');
  return (
    <div className={cn(realFieldClasses, 'max-w-sm')}>
      <Label htmlFor={id}>{label}</Label>
      <Input
        id={id}
        data-testid={testId}
        inputMode="decimal"
        autoComplete="off"
        className={realValueClasses}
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
