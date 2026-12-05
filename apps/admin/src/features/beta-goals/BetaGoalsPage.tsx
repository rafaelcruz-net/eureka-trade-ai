'use client';

import { useCallback, useEffect, useState } from 'react';
import { TableScroll } from '@/components/TableScroll';
import { useFailure } from '@/features/auth/use-failure';
import { useApi } from '@/lib/api/ApiProvider';
import type { BetaGoalsReport, GoalIndicator } from '@/lib/api/admin-api';
import { browserTimeZone, count, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';

const text = messages.betaGoals;

const INDICATORS = ['discoveryShare', 'firstBotWithinFiveMinutes', 'firstOrderWithin24h'] as const;

/**
 * The goals of the beta (261201-bot-delete-discovery U5; F6; BR6.4, BR6.5): three indicators, each with its share, its
 * numerator and denominator, its threshold when one exists and its status IN TEXT (never only a colour); the pending
 * bots of the 24-hour indicator; the window in the time zone of the browser; the fixed note about deleted bots and one
 * row per guest by the short identifier of the account. No total adds the two modes; no wallet is shown.
 */
export function BetaGoalsPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const api = useApi();
  const handled = useFailure();
  const [report, setReport] = useState<BetaGoalsReport | null>(null);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async () => {
    setFailed(false);
    setReport(null);
    try {
      setReport(await api.getBetaGoals());
    } catch (failure) {
      if (!handled(failure)) {
        setFailed(true);
      }
    }
  }, [api, handled]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <section aria-labelledby="beta-goals-title" data-testid="beta-goals-page">
      <h1 id="beta-goals-title">{text.title}</h1>
      {report === null && !failed ? (
        <p role="status" data-testid="beta-goals-loading">
          {text.loading}
        </p>
      ) : null}
      {failed ? (
        <div role="alert" data-testid="beta-goals-error">
          <p className="field-error">{text.error}</p>
          <button type="button" data-testid="beta-goals-retry" onClick={() => void load()}>
            {text.retry}
          </button>
        </div>
      ) : null}
      {report ? <Report report={report} timeZone={timeZone} /> : null}
    </section>
  );
}

function Report({ report, timeZone }: { report: BetaGoalsReport; timeZone: string }) {
  return (
    <>
      <p data-testid="beta-goals-window">
        {report.windowStart && report.windowEnd
          ? text.window(
              dateTime(report.windowStart, timeZone),
              dateTime(report.windowEnd, timeZone),
            )
          : text.noWindow}
      </p>
      <ul className="goal-indicators" data-testid="beta-goals-indicators">
        {INDICATORS.map((name) => (
          <Indicator key={name} name={name} indicator={report[name]} />
        ))}
      </ul>
      <p className="note" data-testid="beta-goals-note">
        {text.note}
      </p>
      <h2 id="beta-goals-guests-title">{text.guestsTitle}</h2>
      {report.guests.length === 0 ? (
        <p data-testid="beta-goals-guests-empty">{text.guestsEmpty}</p>
      ) : (
        <TableScroll label={text.guestsRegion} testId="beta-goals-guests">
          <table>
            <thead>
              <tr>
                <th scope="col">{text.columns.account}</th>
                <th scope="col">{text.columns.firstLogin}</th>
                <th scope="col">{text.columns.firstBot}</th>
                <th scope="col">{text.columns.minutes}</th>
                <th scope="col">{text.columns.kind}</th>
                <th scope="col">{text.columns.traded}</th>
              </tr>
            </thead>
            <tbody>
              {report.guests.map((guest) => (
                <tr key={guest.accountRef} data-testid={`beta-goals-guest-${guest.accountRef}`}>
                  <td>{guest.accountRef}</td>
                  <td>{dateTime(guest.firstLoginAt, timeZone)}</td>
                  <td>{guest.firstBotAt ? dateTime(guest.firstBotAt, timeZone) : text.none}</td>
                  <td>
                    {guest.minutesToFirstBot === undefined
                      ? text.none
                      : count(guest.minutesToFirstBot)}
                  </td>
                  <td>
                    {guest.firstBotSelectionKind
                      ? text.kinds[guest.firstBotSelectionKind]
                      : text.none}
                  </td>
                  <td>{text.traded[guest.firstDiscoveryBotTradedWithin24h]}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </TableScroll>
      )}
    </>
  );
}

/** A share as a percentage with up to 2 decimals, from the exact decimal text of the server (never floating point). */
export function percent(share: string): string {
  const [whole = '0', fraction = ''] = share.split('.');
  const digits = (whole + fraction.padEnd(4, '0').slice(0, 4)).replace(/^0+(?=\d)/, '');
  const padded = digits.padStart(3, '0');
  const integer = padded.slice(0, -2).replace(/^0+(?=\d)/, '');
  const decimals = padded.slice(-2).replace(/0+$/, '');
  return `${integer}${decimals ? `,${decimals}` : ''}%`;
}

function Indicator({
  name,
  indicator,
}: {
  name: (typeof INDICATORS)[number];
  indicator: GoalIndicator;
}) {
  return (
    <li data-testid={`beta-goals-${name}`}>
      <h3>{text.indicators[name]}</h3>
      <p data-testid={`beta-goals-${name}-status`}>
        <strong>{text.status[indicator.status]}</strong>
      </p>
      <p>{text.ratio(count(indicator.numerator), count(indicator.denominator))}</p>
      <p>{indicator.share ? text.share(percent(indicator.share)) : text.noShare}</p>
      {indicator.threshold ? <p>{text.threshold(percent(indicator.threshold))}</p> : null}
      {indicator.pending !== undefined ? (
        <p data-testid={`beta-goals-${name}-pending`}>{text.pending(count(indicator.pending))}</p>
      ) : null}
    </li>
  );
}
