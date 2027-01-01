'use client';

import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { Dialog } from '@/components/Dialog';
import { LoadingState } from '@/components/LoadingState';
import {
  definitionListClasses,
  dialogActionsClasses,
  fieldClasses,
  fieldErrorText,
  formClasses,
  mutedText,
  noticeClasses,
  textareaClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { useApi } from '@/lib/api/ApiProvider';
import type { Registration, RegistrationCorrection, UserRow } from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import {
  checkCorrection,
  CORRECTION_FIELDS,
  countryName,
  dayText,
  refusedFields,
  takesCpf,
  toCorrection,
  valuesOf,
  type CorrectionErrors,
  type CorrectionField,
  type CorrectionValues,
} from '@/features/users/correction';
import countries from '@/features/users/countries.json';

const text = messages.users.dialog;

const ID: Record<CorrectionField, string> = {
  fullName: 'correct-full-name',
  email: 'correct-email',
  country: 'correct-country',
  birthDate: 'correct-birth-date',
  cpf: 'correct-cpf',
  reason: 'correct-reason',
};

type Load = 'loading' | 'error' | 'gone' | 'ready';
type Focus = CorrectionField | 'save';

/**
 * "Corrigir cadastro" (261229-cadastro-usuario U6; US5.3; BR6.3; boards 16 and 18). It reads the registration when it
 * opens. The CPF appears only masked, beside an empty field that keeps the stored one. When the registration changed
 * somewhere else, the fields take the current data, the CPF is cleared and the reason stays. The same content keeps the
 * same Idempotency-Key. What was typed lives only in this component.
 */
export function CorrectRegistrationDialog({
  user,
  onClose,
  onCorrected,
  onGone,
  onFailure,
  returnFocusTo,
}: {
  user: UserRow;
  /** `gone`: the account had already left when the dialog opened. */
  onClose: (gone: boolean) => void;
  onCorrected: () => void;
  /** The account left while it was being corrected. */
  onGone: () => void;
  onFailure: (failure: unknown) => boolean;
  returnFocusTo?: HTMLElement | null;
}) {
  const api = useApi();
  const [load, setLoad] = useState<Load>('loading');
  const [current, setCurrent] = useState<Registration | null>(null);
  const [values, setValues] = useState<CorrectionValues | null>(null);
  const [errors, setErrors] = useState<CorrectionErrors>({});
  const [notice, setNotice] = useState<'changed' | 'failed' | null>(null);
  const [sending, setSending] = useState(false);
  const [focus, setFocus] = useState<Focus | null>(null);
  const body = useRef<HTMLDivElement>(null);
  const running = useRef(false);
  const attempt = useRef<{ content: string; key: string } | null>(null);
  // The handler changes with the session; the registration is not read again for that.
  const handled = useRef(onFailure);
  useEffect(() => {
    handled.current = onFailure;
  }, [onFailure]);

  const read = useCallback(async () => {
    setLoad('loading');
    try {
      const registration = await api.getUserRegistration(user.userId);
      setCurrent(registration);
      setValues(valuesOf(registration));
      setLoad('ready');
      setFocus('fullName');
    } catch (failure) {
      if (!handled.current(failure)) {
        setLoad(isGone(failure) ? 'gone' : 'error');
      }
    }
  }, [api, user.userId]);

  useEffect(() => {
    void read();
  }, [read]);

  // After the commit, so the field exists and is enabled again.
  useEffect(() => {
    if (focus !== null && !sending) {
      body.current
        ?.querySelector<HTMLElement>(`#${focus === 'save' ? 'correct-save' : ID[focus]}`)
        ?.focus();
      setFocus(null);
    }
  }, [focus, sending]);

  function change(field: CorrectionField, value: string) {
    setValues((typed) => typed && { ...typed, [field]: value });
    setErrors((shown) => ({ ...shown, [field]: undefined }));
  }

  function refuse(problems: CorrectionErrors) {
    setErrors(problems);
    setFocus(CORRECTION_FIELDS.find((field) => problems[field]) ?? 'save');
  }

  function keyOf(correction: RegistrationCorrection): string {
    const content = JSON.stringify(correction);
    if (attempt.current?.content !== content) {
      attempt.current = { content, key: api.newKey() };
    }
    return attempt.current.key;
  }

  async function save() {
    if (running.current || !values || !current) {
      return;
    }
    setNotice(null);
    const problems = checkCorrection(values);
    if (Object.keys(problems).length > 0) {
      refuse(problems);
      return;
    }
    running.current = true;
    setSending(true);
    setErrors({});
    try {
      const correction = toCorrection(values, current);
      await api.correctUserRegistration(user.userId, correction, keyOf(correction));
      onCorrected();
    } catch (failure) {
      if (!handled.current(failure)) {
        await refused(failure, values);
      }
    } finally {
      running.current = false;
      setSending(false);
    }
  }

  async function refused(failure: unknown, typed: CorrectionValues) {
    if (isGone(failure)) {
      onGone();
      return;
    }
    const error = failure instanceof ApiError ? failure : null;
    if (error?.code === 'REGISTRATION_CHANGED') {
      await readAgain(typed);
    } else if (error?.code === 'UNDERAGE') {
      refuse({ birthDate: text.errors.underage });
    } else if (error?.code === 'CPF_ALREADY_REGISTERED') {
      refuse({ cpf: text.errors.cpfInUse });
    } else {
      const problems =
        error?.code === 'VALIDATION_FAILED' ? refusedFields(error.fields, typed) : {};
      if (Object.keys(problems).length === 0) {
        setNotice('failed');
      }
      refuse(problems);
    }
  }

  async function readAgain(typed: CorrectionValues) {
    try {
      const registration = await api.getUserRegistration(user.userId);
      setCurrent(registration);
      setValues(valuesOf(registration, typed.reason));
      setNotice('changed');
      setFocus('fullName');
    } catch (failure) {
      if (handled.current(failure)) {
        return;
      }
      if (isGone(failure)) {
        onGone();
        return;
      }
      setNotice('failed');
      setFocus('save');
    }
  }

  function close() {
    if (!running.current) {
      onClose(load === 'gone');
    }
  }

  /** The label, the help and the error of a field, linked to it. */
  function field(
    name: CorrectionField,
    help: string | null,
    control: (props: FieldProps) => ReactNode,
  ) {
    const error = errors[name];
    const describedBy = [help && `${ID[name]}-help`, error && `${ID[name]}-error`]
      .filter(Boolean)
      .join(' ');
    return (
      <div className={fieldClasses}>
        <Label htmlFor={ID[name]}>{text[name]}</Label>
        {help ? (
          <p id={`${ID[name]}-help`} className={mutedText}>
            {help}
          </p>
        ) : null}
        {control({
          id: ID[name],
          'data-testid': ID[name],
          value: values?.[name] ?? '',
          disabled: sending,
          autoComplete: 'off',
          'aria-describedby': describedBy || undefined,
          'aria-invalid': error ? true : undefined,
          onChange: (event) => change(name, event.target.value),
        })}
        {error ? (
          <p id={`${ID[name]}-error`} className={fieldErrorText} data-testid={`${ID[name]}-error`}>
            {error}
          </p>
        ) : null}
      </div>
    );
  }

  const wrong = CORRECTION_FIELDS.filter((name) => errors[name]).length;
  return (
    <Dialog
      title={text.title}
      testId="correct-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
    >
      <div ref={body} className={formClasses}>
        {load === 'loading' ? (
          <LoadingState testId="correct-loading">{text.loading}</LoadingState>
        ) : null}
        {load === 'error' ? (
          <div
            role="alert"
            className={noticeClasses('destructive')}
            data-testid="correct-load-error"
          >
            <p>{text.loadError}</p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              data-testid="correct-retry"
              onClick={() => void read()}
            >
              {text.retry}
            </Button>
          </div>
        ) : null}
        {load === 'gone' ? (
          <p role="alert" className={noticeClasses('warning')} data-testid="correct-gone">
            {messages.users.gone}
          </p>
        ) : null}
        {load === 'ready' && current && values ? (
          <>
            {wrong > 0 ? (
              <p role="alert" className={noticeClasses('warning')} data-testid="correct-summary">
                {text.summary(wrong)}
              </p>
            ) : null}
            {notice === 'changed' ? (
              <div role="alert" className={noticeClasses('warning')} data-testid="correct-changed">
                <p>
                  <strong>{text.changedTitle}</strong>
                </p>
                <p>{text.changedHelp}</p>
                <CurrentData registration={current} />
              </div>
            ) : null}
            {field('fullName', null, (props) => (
              <Input {...props} />
            ))}
            {field('email', null, (props) => (
              <Input {...props} inputMode="email" autoCapitalize="none" spellCheck={false} />
            ))}
            {field('country', null, (props) => (
              <select {...props} className={nativeControlClasses.select}>
                {countries.map((country) => (
                  <option key={country.code} value={country.code}>
                    {country.name}
                  </option>
                ))}
              </select>
            ))}
            {field('birthDate', null, (props) => (
              <Input {...props} inputMode="numeric" placeholder={text.birthDatePlaceholder} />
            ))}
            {takesCpf(values, current)
              ? field(
                  'cpf',
                  current.cpfMasked === null
                    ? text.cpfRequired
                    : text.cpfCurrent(current.cpfMasked),
                  (props) => (
                    <Input {...props} inputMode="numeric" placeholder={text.cpfPlaceholder} />
                  ),
                )
              : null}
            {field('reason', text.reasonHelp, (props) => (
              <textarea {...props} className={textareaClasses} />
            ))}
            {notice === 'failed' ? (
              <div
                role="alert"
                className={noticeClasses('destructive')}
                data-testid="correct-failed"
              >
                <p>
                  <strong>{text.failedTitle}</strong>
                </p>
                <p>{text.failedHelp}</p>
              </div>
            ) : null}
          </>
        ) : null}
        <div className={dialogActionsClasses}>
          <Button
            type="button"
            variant="outline"
            disabled={sending}
            data-testid="correct-cancel"
            onClick={close}
          >
            {load === 'gone' ? text.close : text.cancel}
          </Button>
          {load === 'ready' ? (
            <Button
              id="correct-save"
              type="button"
              disabled={sending}
              data-testid="correct-save"
              onClick={() => void save()}
            >
              {sending ? text.saving : text.save}
            </Button>
          ) : null}
        </div>
      </div>
    </Dialog>
  );
}

interface FieldProps {
  id: string;
  'data-testid': string;
  value: string;
  disabled: boolean;
  autoComplete: string;
  'aria-describedby': string | undefined;
  'aria-invalid': true | undefined;
  onChange: (event: { target: { value: string } }) => void;
}

function CurrentData({ registration }: { registration: Registration }) {
  return (
    <dl className={definitionListClasses} data-testid="correct-current">
      <dt>{text.fullName}</dt>
      <dd>{visibleText(registration.fullName)}</dd>
      <dt>{text.email}</dt>
      <dd>{visibleText(registration.email)}</dd>
      <dt>{text.country}</dt>
      <dd>{countryName(registration.country)}</dd>
      <dt>{text.birthDate}</dt>
      <dd>{dayText(registration.birthDate)}</dd>
      <dt>{messages.users.columns.cpf}</dt>
      <dd>{registration.cpfMasked ?? messages.users.noCpf}</dd>
    </dl>
  );
}

function isGone(failure: unknown): boolean {
  return failure instanceof ApiError && failure.status === 404;
}
