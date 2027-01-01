import type { Registration, RegistrationChange, RegistrationInput } from '@/lib/api/guest-api';
import countries from '@/features/registration/countries.json';

/**
 * The checks of the registration in the browser (261229-cadastro-usuario U1; BR1.1 to BR1.6, BR7.4). They only help
 * the person before the request; the server decides, with the same rules, plus the age and the e-mail of the
 * invitation. Pure functions: nothing here is stored, logged or sent.
 */
export type { RegistrationInput };

/** What the person typed, as typed. */
export interface RegistrationValues {
  fullName: string;
  email: string;
  country: string;
  birthDate: string;
  cpf: string;
}

export type RegistrationField = keyof RegistrationValues;

/** The reason of a refused field; the text comes from the catalog and never repeats the value. */
export type FieldProblem = 'error' | 'mismatch';

export type RegistrationErrors = Partial<Record<RegistrationField, FieldProblem>>;

export const BRAZIL = 'BR';

/** The order of the screen, also the order of the focus after an error. */
export const FIELD_ORDER: readonly RegistrationField[] = [
  'fullName',
  'email',
  'country',
  'birthDate',
  'cpf',
];

export const NO_VALUES: RegistrationValues = {
  fullName: '',
  email: '',
  country: BRAZIL,
  birthDate: '',
  cpf: '',
};

const COUNTRY_CODES: ReadonlySet<string> = new Set(countries.map((country) => country.code));

const MAX_NAME_LENGTH = 120;
const MAX_EMAIL_LENGTH = 254;
const HIDDEN_CHARACTER = /[\p{Cc}\p{Cf}\p{Zl}\p{Zp}\p{Cs}\p{Co}\p{Cn}]/u;

export function trimSpaces(value: string): string {
  return value.replace(/^\p{Zs}+|\p{Zs}+$/gu, '');
}

function isFullName(typed: string): boolean {
  const name = trimSpaces(typed);
  if (name.length > MAX_NAME_LENGTH || HIDDEN_CHARACTER.test(name)) {
    return false;
  }
  return name.split(/\p{Zs}+/u).filter((word) => /\p{L}/u.test(word)).length >= 2;
}

function isEmail(typed: string): boolean {
  const email = typed.replace(/^ +| +$/g, '').toLowerCase();
  if (email.length > MAX_EMAIL_LENGTH || HIDDEN_CHARACTER.test(email) || /\p{Zs}/u.test(email)) {
    return false;
  }
  const [user, domain, ...rest] = email.split('@');
  if (!user || !domain || rest.length > 0) {
    return false;
  }
  const parts = domain.split('.');
  return parts.length >= 2 && parts.every((part) => part !== '');
}

/** The typed day, month and year (`31/12/1990` or `31121990`) as `1990-12-31`, or null when the day does not exist. */
export function isoBirthDate(typed: string): string | null {
  const text = trimSpaces(typed);
  const parts =
    /^(\d{2})(\d{2})(\d{4})$/.exec(text) ?? /^(\d{1,2})[/.\- ](\d{1,2})[/.\- ](\d{4})$/.exec(text);
  if (!parts) {
    return null;
  }
  const iso = `${parts[3]}-${(parts[2] as string).padStart(2, '0')}-${(parts[1] as string).padStart(2, '0')}`;
  const parsed = new Date(`${iso}T00:00:00Z`);
  // A day outside the calendar is not a date, or moves to the next month.
  return !Number.isNaN(parsed.getTime()) && parsed.toISOString().startsWith(iso) ? iso : null;
}

function isCpf(typed: string): boolean {
  const digits = typed.replace(/[.\- ]/g, '');
  if (!/^\d{11}$/.test(digits) || /^(\d)\1{10}$/.test(digits)) {
    return false;
  }
  return [9, 10].every((count) => {
    let sum = 0;
    for (let index = 0; index < count; index += 1) {
      sum += parseInt(digits.charAt(index), 10) * (count + 1 - index);
    }
    const rest = sum % 11;
    return digits.charAt(count) === String(rest < 2 ? 0 : 11 - rest);
  });
}

/** The field CPF exists only for whoever lives in Brazil (BR7.3). */
export function asksCpf(values: RegistrationValues): boolean {
  return values.country === BRAZIL;
}

/** The problem of one field, or undefined when the browser accepts it. */
export function checkField(
  field: RegistrationField,
  values: RegistrationValues,
): FieldProblem | undefined {
  const accepted: Record<RegistrationField, () => boolean> = {
    fullName: () => isFullName(values.fullName),
    email: () => isEmail(values.email),
    country: () => COUNTRY_CODES.has(values.country),
    birthDate: () => isoBirthDate(values.birthDate) !== null,
    cpf: () => !asksCpf(values) || isCpf(values.cpf),
  };
  return accepted[field]() ? undefined : 'error';
}

/** Every refused field at once (BR1.1). */
export function checkRegistration(values: RegistrationValues): RegistrationErrors {
  const errors: RegistrationErrors = {};
  for (const field of FIELD_ORDER) {
    const problem = checkField(field, values);
    if (problem) {
      errors[field] = problem;
    }
  }
  return errors;
}

/** The body of the request; the CPF goes only for Brazil. Call it with values the checks accepted. */
export function toRegistration(values: RegistrationValues): RegistrationInput {
  return {
    fullName: trimSpaces(values.fullName),
    email: trimSpaces(values.email),
    country: values.country,
    birthDate: isoBirthDate(values.birthDate) ?? '',
    ...(asksCpf(values) ? { cpf: trimSpaces(values.cpf) } : {}),
  };
}

/** U6 (BR1.4): the CPF is asked in a change only while there is none and the person lives in Brazil. */
export function asksCpfInAChange(values: RegistrationValues, current: Registration): boolean {
  return asksCpf(values) && current.cpfMasked === null;
}

/** U6: the refused fields of a change; the birth date is not part of it (BR1.2). */
export function checkChange(values: RegistrationValues, current: Registration): RegistrationErrors {
  const errors = checkRegistration(values);
  delete errors.birthDate;
  if (!asksCpfInAChange(values, current)) {
    delete errors.cpf;
  }
  return errors;
}

/** U6: the body of a change. Call it with values the checks accepted. */
export function toChange(values: RegistrationValues, current: Registration): RegistrationChange {
  return {
    fullName: trimSpaces(values.fullName),
    email: trimSpaces(values.email),
    country: values.country,
    ...(asksCpfInAChange(values, current) ? { cpf: trimSpaces(values.cpf) } : {}),
    version: current.version,
  };
}

const PREFIX = 'registration.';

/**
 * The fields the server refused, from the check (`fullName`) or from the creation (`registration.fullName`). Fields of
 * other parts of the request are left out.
 */
export function refusedFields(
  fields: ReadonlyArray<{ field: string }>,
  source: 'check' | 'creation',
): RegistrationErrors {
  const errors: RegistrationErrors = {};
  for (const { field } of fields) {
    if (source === 'creation' && !field.startsWith(PREFIX)) {
      continue;
    }
    const name = source === 'creation' ? field.slice(PREFIX.length) : field;
    const known = FIELD_ORDER.find((candidate) => candidate === name);
    if (known) {
      errors[known] = 'error';
    }
  }
  return errors;
}
