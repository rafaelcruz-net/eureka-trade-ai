'use client';

import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react';
import { mutedText } from '@/components/screen-classes';
import { canvasButtonVariants, canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { CanvasField, CanvasLabel, canvasInputClasses } from '@/components/ui/canvas/field';
import { canvasNoticeVariants } from '@/components/ui/canvas/notice';
import {
  asksCpf,
  checkField,
  checkRegistration,
  FIELD_ORDER,
  toRegistration,
  type RegistrationErrors,
  type RegistrationField,
  type RegistrationInput,
  type RegistrationValues,
} from '@/features/registration/checks';
import countries from '@/features/registration/countries.json';
import { registrationMessages } from '@/features/registration/messages';
import { cn } from '@/lib/utils';

const text = registrationMessages;

/** accessibility-checklist.md: the error has a 2 px border and its text, never only a color. */
const FIELD_STATE = '[&_input[aria-invalid]]:border-2 [&_[id$=-error]]:font-semibold';

const ID: Record<RegistrationField, string> = {
  fullName: 'registration-full-name',
  email: 'registration-email',
  country: 'registration-country',
  birthDate: 'registration-birth-date',
  cpf: 'registration-cpf',
};

/**
 * The form of the registration (261229-cadastro-usuario U1; BR7.2 to BR7.5, SD-8; boards CadastroConvite, CadastroFora
 * and CadastroErros). The values live only in the state of the page that holds it: no storage, no address, no console.
 * Every field has a visible label and what it is for; the field CPF exists only for Brazil and its value is dropped
 * when the country changes. An error keeps everything typed and takes the focus to the first refused field.
 */
export function RegistrationForm({
  mode = 'invite',
  values,
  refused,
  busy,
  notice,
  onChange,
  onSubmit,
}: {
  /**
   * 261229-cadastro-usuario U5: `existing` is who already has an account. Only three texts change (the help of the
   * e-mail, the sentence about reloading and the button); the fields and their rules are the same.
   */
  mode?: 'invite' | 'existing';
  values: RegistrationValues;
  /** The fields the server refused; a new object shows them and moves the focus. */
  refused?: RegistrationErrors | null;
  busy: boolean;
  /** A notice of the screen (limit, failure), above the button. */
  notice?: ReactNode;
  onChange: (values: RegistrationValues) => void;
  onSubmit: (registration: RegistrationInput) => void;
}) {
  const existing = mode === 'existing';
  const form = useRef<HTMLFormElement>(null);
  const [errors, setErrors] = useState<RegistrationErrors>({});
  /** The summary appears after a refusal of the whole form, not after leaving one field. */
  const [summary, setSummary] = useState(false);
  const [focusErrors, setFocusErrors] = useState(false);

  function refuse(problems: RegistrationErrors) {
    setErrors(problems);
    setSummary(true);
    setFocusErrors(true);
  }

  useEffect(() => {
    if (refused) {
      refuse(refused);
    }
  }, [refused]);

  useEffect(() => {
    if (!focusErrors) {
      return;
    }
    setFocusErrors(false);
    const first = FIELD_ORDER.find((field) => errors[field]);
    if (first) {
      form.current?.querySelector<HTMLElement>(`#${ID[first]}`)?.focus();
    }
  }, [focusErrors, errors]);

  function change(field: RegistrationField, value: string) {
    const next = { ...values, [field]: value };
    const cleared: RegistrationErrors = { ...errors, [field]: undefined };
    if (field === 'country' && !asksCpf(next)) {
      next.cpf = '';
      cleared.cpf = undefined;
    }
    setErrors(cleared);
    onChange(next);
  }

  /** Leaving a field checks it; an empty one waits for the button, so nobody is refused just for passing by. */
  function leave(field: RegistrationField) {
    if (values[field] === '' || errors[field]) {
      return;
    }
    setErrors({ ...errors, [field]: checkField(field, values) });
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (busy) {
      return;
    }
    const problems = checkRegistration(values);
    if (Object.keys(problems).length > 0) {
      refuse(problems);
      return;
    }
    setErrors({});
    setSummary(false);
    onSubmit(toRegistration(values));
  }

  const count = FIELD_ORDER.filter((field) => errors[field]).length;

  function errorOf(field: RegistrationField): string | undefined {
    const problem = errors[field];
    if (!problem) {
      return undefined;
    }
    return problem === 'mismatch' ? text.fields.email.mismatch : text.fields[field].error;
  }

  function input(field: Exclude<RegistrationField, 'country'>) {
    return {
      id: ID[field],
      label: text.fields[field].label,
      help: existing && field === 'email' ? text.existing.emailHelp : text.fields[field].help,
      error: errorOf(field),
      errorTestId: `${ID[field]}-error`,
      'data-testid': ID[field],
      className: FIELD_STATE,
      value: values[field],
      readOnly: busy,
      onChange: (event: { target: { value: string } }) => change(field, event.target.value),
      onBlur: () => leave(field),
    };
  }

  const countryError = errorOf('country');
  return (
    <form
      ref={form}
      noValidate
      autoComplete="off"
      onSubmit={submit}
      data-testid="registration-form"
      className="grid gap-5"
    >
      {summary && count > 0 && (
        <p
          role="alert"
          data-testid="registration-summary"
          className={cn(
            canvasNoticeVariants({ variant: 'warning' }),
            'my-0 font-semibold text-foreground',
          )}
        >
          {text.summary(count)}
        </p>
      )}
      <CanvasField {...input('fullName')} type="text" autoComplete="off" />
      <CanvasField
        {...input('email')}
        type="text"
        inputMode="email"
        autoCapitalize="none"
        spellCheck={false}
        autoComplete="off"
        placeholder={text.fields.email.placeholder}
      />
      <div className="grid min-w-0 gap-1.5">
        <CanvasLabel htmlFor={ID.country}>{text.fields.country.label}</CanvasLabel>
        <select
          id={ID.country}
          data-testid={ID.country}
          value={values.country}
          disabled={busy}
          autoComplete="off"
          aria-describedby={cn(`${ID.country}-help`, countryError && `${ID.country}-error`)}
          aria-invalid={countryError ? true : undefined}
          className={cn(canvasInputClasses, 'cursor-pointer aria-invalid:border-2')}
          onChange={(event) => change('country', event.target.value)}
        >
          {countries.map((country) => (
            <option key={country.code} value={country.code}>
              {country.name}
            </option>
          ))}
        </select>
        <p id={`${ID.country}-help`} className="my-0 text-support text-muted-foreground">
          {text.fields.country.help}
        </p>
        {countryError && (
          <p
            id={`${ID.country}-error`}
            data-testid={`${ID.country}-error`}
            className="my-0 text-support font-semibold text-destructive"
          >
            {countryError}
          </p>
        )}
      </div>
      <div className="grid min-w-0 items-start gap-5 md:grid-cols-2 md:gap-4">
        <CanvasField
          {...input('birthDate')}
          type="text"
          inputMode="numeric"
          autoComplete="off"
          placeholder={text.fields.birthDate.placeholder}
        />
        {asksCpf(values) && (
          <CanvasField
            {...input('cpf')}
            type="text"
            inputMode="numeric"
            autoComplete="off"
            placeholder={text.fields.cpf.placeholder}
          />
        )}
      </div>
      <p className={mutedText}>
        {existing && <>{text.existing.reload} </>}
        <a
          href="/privacidade"
          target="_blank"
          rel="noopener noreferrer"
          className={canvasTextLinkClasses}
          data-testid="registration-privacy-link"
        >
          {text.privacyLink} <span className="sr-only">{text.newTab}</span>
        </a>
      </p>
      {notice}
      {busy && (
        <p role="status" className="my-0 text-sm" data-testid="registration-checking">
          {text.checking}
        </p>
      )}
      <button
        type="submit"
        // aria-disabled keeps the focus on the button while the check runs; submit() ignores a second press.
        aria-disabled={busy || undefined}
        data-testid="registration-submit"
        className={cn(canvasButtonVariants(), 'w-full')}
      >
        {existing ? text.existing.submit : text.submit}
      </button>
    </form>
  );
}
