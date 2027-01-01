'use client';

import { useEffect, useRef, useState, type FormEvent } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import {
  isStandingRefusalCode,
  isTermsReacceptance,
  type Registration,
  type RegistrationChange,
} from '@/lib/api/guest-api';
import { actionsClasses } from '@/components/screen-classes';
import { CanvasButton, canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasField } from '@/components/ui/canvas/field';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import {
  asksCpfInAChange,
  checkChange,
  checkField,
  FIELD_ORDER,
  refusedFields,
  toChange,
  type RegistrationErrors,
  type RegistrationField,
  type RegistrationValues,
} from '@/features/registration/checks';
import { CountryField, FIELD_ID, FIELD_STATE } from '@/features/registration/fields';
import { registrationMessages } from '@/features/registration/messages';
import { RegistrationData } from '@/features/registration/RegistrationData';
import { SupportContact } from '@/features/registration/SupportContact';

const text = registrationMessages.section;
const fields = registrationMessages.fields;

type Notice =
  | { kind: 'changed' }
  | { kind: 'limited'; seconds?: number }
  | { kind: 'refused' }
  | { kind: 'failed' };

function waitOf(seconds: number): string {
  return seconds <= 90 ? text.seconds(seconds) : text.minutes(Math.ceil(seconds / 60));
}

/**
 * The form of "Editar cadastro" (261229-cadastro-usuario U6; US4.2; board 13). What was typed lives only in this
 * component and stays through every refusal. When the registration changed somewhere else, the current data appear above
 * the fields, a field the person did not touch takes the current value and the next sending is about them. The same content keeps the same Idempotency-Key, so a sending without an
 * answer can be repeated; other content has another key.
 */
export function RegistrationEdit({
  registration,
  onSaved,
  onCancel,
  onGone,
  onNewer,
  onSessionEnded,
}: {
  registration: Registration;
  onSaved: () => void;
  onCancel: () => void;
  /** The registration was turned off meanwhile. */
  onGone: () => void;
  /** It changed somewhere else: what is stored now. */
  onNewer: (registration: Registration) => void;
  onSessionEnded: () => void;
}) {
  const api = useApi();
  const form = useRef<HTMLFormElement>(null);
  const [values, setValues] = useState<RegistrationValues>({
    fullName: registration.fullName,
    email: registration.email,
    country: registration.country,
    birthDate: '',
    cpf: '',
  });
  const [errors, setErrors] = useState<RegistrationErrors>({});
  const [summary, setSummary] = useState(false);
  const [focusErrors, setFocusErrors] = useState(false);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [sending, setSending] = useState(false);
  const waiting = useRef(false);
  const mounted = useRef(true);
  const attempt = useRef<{ content: string; key: string } | null>(null);

  useEffect(() => {
    mounted.current = true;
    form.current?.querySelector<HTMLElement>(`#${FIELD_ID.fullName}`)?.focus();
    return () => {
      mounted.current = false;
    };
  }, []);

  useEffect(() => {
    if (!focusErrors) {
      return;
    }
    setFocusErrors(false);
    const first = FIELD_ORDER.find((field) => errors[field]);
    if (first) {
      form.current?.querySelector<HTMLElement>(`#${FIELD_ID[first]}`)?.focus();
    }
  }, [focusErrors, errors]);

  const asksCpf = asksCpfInAChange(values, registration);

  function refuse(problems: RegistrationErrors) {
    setErrors(problems);
    setSummary(true);
    setFocusErrors(true);
  }

  function change(field: RegistrationField, value: string) {
    const next = { ...values, [field]: value };
    const cleared: RegistrationErrors = { ...errors, [field]: undefined };
    if (field === 'country' && !asksCpfInAChange(next, registration)) {
      next.cpf = '';
      cleared.cpf = undefined;
    }
    setErrors(cleared);
    setValues(next);
  }

  /** Leaving a field checks it; an empty one waits for the button. */
  function leave(field: RegistrationField) {
    if (values[field] !== '' && !errors[field]) {
      setErrors({ ...errors, [field]: checkField(field, values) });
    }
  }

  function keyOf(body: RegistrationChange): string {
    const content = JSON.stringify(body);
    if (attempt.current?.content !== content) {
      attempt.current = { content, key: crypto.randomUUID() };
    }
    return attempt.current.key;
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (waiting.current) {
      return;
    }
    const problems = checkChange(values, registration);
    if (Object.keys(problems).length > 0) {
      setNotice(null);
      refuse(problems);
      return;
    }
    waiting.current = true;
    setSending(true);
    setErrors({});
    setSummary(false);
    setNotice(null);
    try {
      const body = toChange(values, registration);
      await api.changeRegistration(body, keyOf(body));
      if (mounted.current) {
        onSaved();
      }
    } catch (failure) {
      await answer(failure);
    } finally {
      waiting.current = false;
      if (mounted.current) {
        setSending(false);
      }
    }
  }

  async function answer(failure: unknown) {
    if (!mounted.current) {
      return;
    }
    const error = failure instanceof ApiError ? failure : null;
    if (error?.status === 401) {
      onSessionEnded();
      return;
    }
    if (error?.status === 404) {
      onGone();
      return;
    }
    // The handlers of the API layer are already taking the person to another screen.
    if (isTermsReacceptance(failure) || isStandingRefusalCode(error?.code)) {
      return;
    }
    if (error?.code === 'REGISTRATION_CHANGED') {
      await readAgain();
      return;
    }
    if (error?.code === 'REGISTRATION_NOT_ACCEPTED') {
      setNotice({ kind: 'refused' });
      return;
    }
    if (error?.code === 'VALIDATION_FAILED') {
      const refused = refusedFields(error.fields, 'check');
      if (Object.keys(refused).length > 0) {
        refuse(refused);
        return;
      }
    }
    setNotice(
      error?.status === 429
        ? { kind: 'limited', seconds: error.retryAfterSeconds }
        : { kind: 'failed' },
    );
  }

  /** What was typed over the newer data: an untouched field sent as it was would undo the other change. */
  function over(newer: Registration, typed: RegistrationValues): RegistrationValues {
    const kept = (field: 'fullName' | 'email' | 'country') =>
      typed[field] === registration[field] ? newer[field] : typed[field];
    const next = {
      ...typed,
      fullName: kept('fullName'),
      email: kept('email'),
      country: kept('country'),
    };
    return asksCpfInAChange(next, newer) ? next : { ...next, cpf: '' };
  }

  async function readAgain() {
    try {
      const newer = await api.getRegistration();
      if (!mounted.current) {
        return;
      }
      setValues((typed) => over(newer, typed));
      onNewer(newer);
      setNotice({ kind: 'changed' });
    } catch (failure) {
      // A second change of the registration while reading is not possible: a reading has no version.
      await answer(failure);
    }
  }

  function input(field: 'fullName' | 'email' | 'cpf') {
    const id = FIELD_ID[field];
    return {
      id,
      label: fields[field].label,
      error: errors[field] && fields[field].error,
      errorTestId: `${id}-error`,
      'data-testid': id,
      className: FIELD_STATE,
      type: 'text',
      autoComplete: 'off',
      value: values[field],
      readOnly: sending,
      onChange: (event: { target: { value: string } }) => change(field, event.target.value),
      onBlur: () => leave(field),
    };
  }

  const count = FIELD_ORDER.filter((field) => errors[field]).length;
  return (
    <form
      ref={form}
      noValidate
      autoComplete="off"
      onSubmit={(event) => void submit(event)}
      data-testid="registration-edit-form"
      className="grid gap-5"
    >
      {summary && count > 0 && (
        <CanvasNotice role="alert" variant="warning" data-testid="registration-summary">
          <p className="font-semibold">{registrationMessages.summary(count)}</p>
        </CanvasNotice>
      )}
      {notice?.kind === 'changed' && (
        <>
          <CanvasNotice role="alert" variant="warning" data-testid="registration-changed">
            <p className="font-semibold">{text.changedTitle}</p>
            <p>{text.changedBody}</p>
          </CanvasNotice>
          <RegistrationData registration={registration} testId="registration-current" />
        </>
      )}
      <CanvasField {...input('fullName')} />
      <CanvasField
        {...input('email')}
        inputMode="email"
        autoCapitalize="none"
        spellCheck={false}
        placeholder={fields.email.placeholder}
      />
      <CountryField
        value={values.country}
        disabled={sending}
        help={asksCpf ? text.countryAsksCpf : undefined}
        error={errors.country && fields.country.error}
        onChange={(code) => change('country', code)}
      />
      {asksCpf && (
        <CanvasField
          {...input('cpf')}
          help={text.cpfHelp}
          inputMode="numeric"
          placeholder={fields.cpf.placeholder}
        />
      )}
      {notice && notice.kind !== 'changed' && (
        <CanvasNotice
          role="alert"
          variant="warning"
          data-testid={`registration-save-${notice.kind}`}
        >
          {notice.kind === 'limited' && (
            <p>{notice.seconds ? text.limited(waitOf(notice.seconds)) : text.limitedNoWait}</p>
          )}
          {notice.kind === 'refused' && (
            <>
              <p>{registrationMessages.existing.refused}</p>
              <SupportContact email={null} />
            </>
          )}
          {notice.kind === 'failed' && (
            <>
              <p className="font-semibold">{text.failedTitle}</p>
              <p>{text.failedBody}</p>
            </>
          )}
        </CanvasNotice>
      )}
      {sending && (
        <p role="status" className="my-0 text-sm" data-testid="registration-saving">
          {text.saving}
        </p>
      )}
      <div className={actionsClasses}>
        <button
          type="submit"
          // aria-disabled keeps the focus on the button while it waits; submit() ignores a second press.
          aria-disabled={sending || undefined}
          data-testid="registration-save"
          className={canvasButtonVariants()}
        >
          {text.save}
        </button>
        <CanvasButton
          type="button"
          variant="secondary"
          aria-disabled={sending || undefined}
          data-testid="registration-cancel"
          onClick={() => {
            if (!waiting.current) {
              onCancel();
            }
          }}
        >
          {text.cancel}
        </CanvasButton>
      </div>
    </form>
  );
}
