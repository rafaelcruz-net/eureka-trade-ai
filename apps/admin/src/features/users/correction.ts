import type { Registration, RegistrationCorrection } from '@/lib/api/admin-api';
import { codePoints } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import countries from '@/features/users/countries.json';

/**
 * The correction of a registration in the browser (261229-cadastro-usuario U6; BR3.2, BR3.3, BR3.5, BR6.3). Pure
 * functions. The browser checks only what it needs to build the request, the date and the reason; the rules of the other
 * fields have one place, the API, and its refusals come back field by field.
 */
const text = messages.users.dialog.errors;

export const BRAZIL = 'BR';
export const MAX_REASON = 500;

export interface CorrectionValues {
  fullName: string;
  email: string;
  country: string;
  birthDate: string;
  cpf: string;
  reason: string;
}

export type CorrectionField = keyof CorrectionValues;
export type CorrectionErrors = Partial<Record<CorrectionField, string>>;

/** The order of the dialog, also the order of the focus after an error. */
export const CORRECTION_FIELDS: readonly CorrectionField[] = [
  'fullName',
  'email',
  'country',
  'birthDate',
  'cpf',
  'reason',
];

export function countryName(code: string): string {
  return countries.find((country) => country.code === code)?.name ?? code;
}

/** `1990-12-31` as `31/12/1990`: a registered day has no time zone, so it never goes through Date. */
export function dayText(isoDay: string): string {
  return isoDay.split('-').reverse().join('/');
}

/** The typed day (`31/12/1990` or `31121990`) as `1990-12-31`, or null when it does not exist. */
export function isoDay(typed: string): string | null {
  const day = typed.trim();
  const parts =
    /^(\d{2})(\d{2})(\d{4})$/.exec(day) ?? /^(\d{1,2})[/.\- ](\d{1,2})[/.\- ](\d{4})$/.exec(day);
  if (!parts) {
    return null;
  }
  const iso = `${parts[3]}-${parts[2]!.padStart(2, '0')}-${parts[1]!.padStart(2, '0')}`;
  const parsed = new Date(`${iso}T00:00:00Z`);
  return !Number.isNaN(parsed.getTime()) && parsed.toISOString().startsWith(iso) ? iso : null;
}

export function valuesOf(registration: Registration, reason = ''): CorrectionValues {
  return {
    fullName: registration.fullName,
    email: registration.email,
    country: registration.country,
    birthDate: dayText(registration.birthDate),
    cpf: '',
    reason,
  };
}

/** A CPF can be changed; the first one exists only for who lives in Brazil (BR1.4, BR3.3). */
export function takesCpf(values: CorrectionValues, current: Registration): boolean {
  return current.cpfMasked !== null || values.country === BRAZIL;
}

/** What is wrong with a reason of 1 to 500 characters; the API also refuses one with a CPF. */
export function reasonProblem(typed: string): string | null {
  const reason = typed.trim();
  if (reason === '') {
    return text.reasonMissing;
  }
  return codePoints(reason) > MAX_REASON ? text.reasonTooLong : null;
}

export function checkCorrection(values: CorrectionValues): CorrectionErrors {
  const errors: CorrectionErrors = {};
  if (isoDay(values.birthDate) === null) {
    errors.birthDate = text.birthDate;
  }
  const reason = reasonProblem(values.reason);
  if (reason !== null) {
    errors.reason = reason;
  }
  return errors;
}

/** The body of the correction; an empty CPF is not sent, which keeps the stored one. */
export function toCorrection(
  values: CorrectionValues,
  current: Registration,
): RegistrationCorrection {
  const cpf = values.cpf.trim();
  return {
    fullName: values.fullName.trim(),
    email: values.email.trim(),
    country: values.country,
    birthDate: isoDay(values.birthDate) ?? '',
    ...(cpf !== '' && takesCpf(values, current) ? { cpf } : {}),
    version: current.version,
    reason: values.reason.trim(),
  };
}

/** The refusal of the API in the words of the screen; a field the dialog does not know is left out. */
export function refusedFields(
  fields: ReadonlyArray<{ field: string }>,
  values: CorrectionValues,
): CorrectionErrors {
  const known: Record<CorrectionField, string> = {
    fullName: text.fullName,
    email: text.email,
    country: text.country,
    birthDate: text.birthDate,
    cpf: values.cpf.trim() === '' ? text.cpfMissing : text.cpf,
    reason: text.reasonRefused,
  };
  const errors: CorrectionErrors = {};
  for (const field of CORRECTION_FIELDS) {
    if (fields.some((refused) => refused.field === field)) {
      errors[field] = known[field];
    }
  }
  return errors;
}
