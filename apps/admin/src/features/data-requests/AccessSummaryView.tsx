import {
  bulletListClasses,
  definitionListClasses,
  sectionTitleClasses,
} from '@/components/screen-classes';
import { CardSection } from '@/components/ui/card';
import type { AccessSummary } from '@/lib/api/admin-api';
import { countryName, dayText } from '@/features/users/correction';
import { count, dateTime, visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';

const text = messages.dataRequests;

/**
 * u4-data-requests (BR4.8): the Access summary of the person of the request (preview or released snapshot); only data
 * of that person, the wallet abbreviated by the server; every value is a React text node.
 */
export function AccessSummaryView({
  summary,
  title,
  timeZone,
  testId,
}: {
  summary: AccessSummary;
  title: string;
  timeZone: string;
  testId: string;
}) {
  return (
    <CardSection aria-label={title} data-testid={testId}>
      <h2 className={sectionTitleClasses}>{title}</h2>
      <dl className={definitionListClasses}>
        <dt>{text.summary.wallet}</dt>
        <dd data-testid={`${testId}-wallet`}>{summary.walletMasked}</dd>
        <dt>{text.summary.provider}</dt>
        <dd>{summary.provider}</dd>
        <dt>{text.summary.accountCreatedAt}</dt>
        <dd>{dateTime(summary.accountCreatedAt, timeZone)}</dd>
        <dt>{text.summary.lastLoginAt}</dt>
        <dd>
          {summary.lastLoginAt
            ? dateTime(summary.lastLoginAt, timeZone)
            : text.summary.neverLoggedIn}
        </dd>
        <dt>{text.summary.acceptedVersions}</dt>
        <dd>
          {summary.acceptedVersions.length === 0 ? (
            text.summary.noVersions
          ) : (
            <ul className={bulletListClasses}>
              {summary.acceptedVersions.map((accepted) => (
                <li key={`${accepted.version}-${accepted.acceptedAt}`}>
                  {text.summary.acceptedVersion(
                    accepted.version,
                    dateTime(accepted.acceptedAt, timeZone),
                  )}
                </li>
              ))}
            </ul>
          )}
        </dd>
        {/* 261229-cadastro-usuario U6 (BR5.1; US7.2): an older copy, or one that could not tell, says nothing of it. */}
        {summary.registration !== undefined ? (
          <>
            <dt>{text.summary.registration}</dt>
            <dd data-testid={`${testId}-registration`}>
              {summary.registration === null ? (
                text.summary.noRegistration
              ) : (
                <RegistrationLines registration={summary.registration} />
              )}
            </dd>
          </>
        ) : null}
        <dt>{text.summary.bots}</dt>
        <dd data-testid={`${testId}-bots`}>{count(summary.botCount)}</dd>
        <dt>{text.summary.paperOrders}</dt>
        <dd data-testid={`${testId}-orders`}>{count(summary.paperOrderCount)}</dd>
        <dt>{text.summary.feedback}</dt>
        <dd data-testid={`${testId}-feedback`}>{count(summary.feedbackCount)}</dd>
        <dt>{text.summary.requests}</dt>
        <dd>
          <ul className={bulletListClasses}>
            {summary.requests.map((line, index) => (
              <li key={`${line.receivedAt}-${index}`}>
                {text.types[line.type] ?? line.type} · {text.status[line.status] ?? line.status} ·{' '}
                {dateTime(line.receivedAt, timeZone)}
              </li>
            ))}
          </ul>
        </dd>
      </dl>
    </CardSection>
  );
}

function RegistrationLines({
  registration,
}: {
  registration: NonNullable<AccessSummary['registration']>;
}) {
  const lines: Array<[string, string]> = [
    [text.summary.fullName, visibleText(registration.fullName)],
    [text.summary.email, visibleText(registration.email)],
    [text.summary.country, countryName(registration.country)],
    [text.summary.birthDate, dayText(registration.birthDate)],
    [text.summary.cpf, registration.cpfMasked ?? text.summary.noCpf],
  ];
  return (
    <ul className={bulletListClasses}>
      {lines.map(([label, value]) => (
        <li key={label}>
          {label}: {value}
        </li>
      ))}
    </ul>
  );
}
