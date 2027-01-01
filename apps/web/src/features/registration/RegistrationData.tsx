import type { Registration } from '@/lib/api/guest-api';
import { FIELD_ORDER } from '@/features/registration/checks';
import { countryName } from '@/features/registration/fields';
import { registrationMessages } from '@/features/registration/messages';
import { cn } from '@/lib/utils';

const text = registrationMessages;

/** A calendar day as it was registered; it has no time zone, so it never goes through Date. */
function dayOf(isoDay: string): string {
  return isoDay.split('-').reverse().join('/');
}

/** The five data in the order and with the names of the form; the CPF comes masked from the API. */
export function registrationRows(registration: Omit<Registration, 'version'>) {
  const values: Record<keyof typeof text.fields, string> = {
    fullName: registration.fullName,
    email: registration.email,
    country: countryName(registration.country),
    birthDate: dayOf(registration.birthDate),
    cpf: registration.cpfMasked ?? text.section.noCpf,
  };
  return FIELD_ORDER.map((field) => ({
    field,
    label: text.fields[field].label,
    value: values[field],
  }));
}

/** The registration as a list (board 12). */
export function RegistrationData({
  registration,
  testId = 'registration-data',
}: {
  registration: Registration;
  testId?: string;
}) {
  return (
    <dl
      data-testid={testId}
      className="m-0 grid grid-cols-[repeat(auto-fit,minmax(min(100%,220px),1fr))] gap-3"
    >
      {registrationRows(registration).map(({ field, label, value }) => (
        <div
          key={field}
          className="flex min-w-0 flex-col gap-1 rounded-inner bg-muted px-4 py-3.5 [overflow-wrap:anywhere]"
        >
          <dt className="text-support text-muted-foreground">{label}</dt>
          <dd
            data-testid={`${testId}-${field}`}
            className={cn(
              'm-0 font-semibold',
              field === 'cpf' && registration.cpfMasked !== null && 'font-mono',
            )}
          >
            {value}
          </dd>
        </div>
      ))}
    </dl>
  );
}
