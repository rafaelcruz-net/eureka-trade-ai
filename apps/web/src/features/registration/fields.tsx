import { CanvasLabel, canvasInputClasses } from '@/components/ui/canvas/field';
import type { RegistrationField } from '@/features/registration/checks';
import countries from '@/features/registration/countries.json';
import { registrationMessages } from '@/features/registration/messages';
import { cn } from '@/lib/utils';

/**
 * The pieces the two forms of the registration share (261229-cadastro-usuario U6; taken out of RegistrationForm,
 * unchanged): the ids of the fields, the look of an error and the choice of the country.
 */
export const FIELD_ID: Record<RegistrationField, string> = {
  fullName: 'registration-full-name',
  email: 'registration-email',
  country: 'registration-country',
  birthDate: 'registration-birth-date',
  cpf: 'registration-cpf',
};

/** accessibility-checklist.md: the error has a 2 px border and its text, never only a color. */
export const FIELD_STATE = '[&_input[aria-invalid]]:border-2 [&_[id$=-error]]:font-semibold';

export function countryName(code: string): string {
  return countries.find((country) => country.code === code)?.name ?? code;
}

export function CountryField({
  value,
  disabled,
  help = registrationMessages.fields.country.help,
  error,
  onChange,
}: {
  value: string;
  disabled: boolean;
  help?: string;
  error?: string;
  onChange: (code: string) => void;
}) {
  const id = FIELD_ID.country;
  return (
    <div className="grid min-w-0 gap-1.5">
      <CanvasLabel htmlFor={id}>{registrationMessages.fields.country.label}</CanvasLabel>
      <select
        id={id}
        data-testid={id}
        value={value}
        disabled={disabled}
        autoComplete="off"
        aria-describedby={cn(`${id}-help`, error && `${id}-error`)}
        aria-invalid={error ? true : undefined}
        className={cn(canvasInputClasses, 'cursor-pointer aria-invalid:border-2')}
        onChange={(event) => onChange(event.target.value)}
      >
        {countries.map((country) => (
          <option key={country.code} value={country.code}>
            {country.name}
          </option>
        ))}
      </select>
      <p id={`${id}-help`} className="my-0 text-support text-muted-foreground">
        {help}
      </p>
      {error && (
        <p
          id={`${id}-error`}
          data-testid={`${id}-error`}
          className="my-0 text-support font-semibold text-destructive"
        >
          {error}
        </p>
      )}
    </div>
  );
}
