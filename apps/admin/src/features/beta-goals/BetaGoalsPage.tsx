'use client';

import { useCallback, useEffect, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  bodyText,
  cardGridClasses,
  denseTableClasses,
  mutedText,
  noticeClasses,
  pageClasses,
  sectionTitleClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { cardClasses } from '@/components/ui/card';
import { goalVariant } from '@/lib/status-variants';
import { Table } from '@/components/ui/table';
import { cn } from '@/lib/utils';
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
    <section
      aria-labelledby="beta-goals-title"
      className={pageClasses}
      data-testid="beta-goals-page"
    >
      {report === null && !failed ? (
        <LoadingState testId="beta-goals-loading">{text.loading}</LoadingState>
      ) : null}
      {failed ? (
        <div role="alert" className={noticeClasses('destructive')} data-testid="beta-goals-error">
          <p>{text.error}</p>
          <Button
            type="button"
            size="sm"
            data-testid="beta-goals-retry"
            onClick={() => void load()}
          >
            {text.retry}
          </Button>
        </div>
      ) : null}
      {report ? <Report report={report} timeZone={timeZone} /> : null}
    </section>
  );
}

function Report({ report, timeZone }: { report: BetaGoalsReport; timeZone: string }) {
  return (
    <>
      <p className={mutedText} data-testid="beta-goals-window">
        {report.windowStart && report.windowEnd
          ? text.window(
              dateTime(report.windowStart, timeZone),
              dateTime(report.windowEnd, timeZone),
            )
          : text.noWindow}
      </p>
      <ul className={cardGridClasses} data-testid="beta-goals-indicators">
        {INDICATORS.map((name) => (
          <Indicator key={name} name={name} indicator={report[name]} />
        ))}
      </ul>
      {/* 261213-canvas-fidelity U5 (BR7.1): the note as discreet text, without the border of a notice. */}
      <p className={mutedText} data-testid="beta-goals-note">
        {text.note}
      </p>
      <section aria-labelledby="beta-goals-guests-title" className={pageClasses}>
        <h2 id="beta-goals-guests-title" className={sectionTitleClasses}>
          {text.guestsTitle}
        </h2>
        {report.guests.length === 0 ? (
          <p className={mutedText} data-testid="beta-goals-guests-empty">
            {text.guestsEmpty}
          </p>
        ) : (
          <TableScroll label={text.guestsRegion} testId="beta-goals-guests">
            <Table className={denseTableClasses}>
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
            </Table>
          </TableScroll>
        )}
      </section>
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
    // 261206-frontend-redesign U4: each indicator is a card of the theme, its status in text (never color alone).
    // 261213-canvas-fidelity U5 (BR7.1; artboard AdminMetas): the name in an h2, the ratio in 30 px and 700, the share
    // and the target on one line, then the result in its badge (text of today) and the pending bots when they come.
    <li className={cn(cardClasses, 'gap-2')} data-testid={`beta-goals-${name}`}>
      <h2 className={subTitleClasses}>{text.indicators[name]}</h2>
      <p className="my-0 font-mono text-[1.875rem] leading-9 font-bold tabular-nums">
        {text.ratio(count(indicator.numerator), count(indicator.denominator))}
      </p>
      <p className={cn(bodyText, 'text-text-secondary')}>
        {indicator.share ? text.share(percent(indicator.share)) : text.noShare}
        {indicator.threshold ? ` · ${text.threshold(percent(indicator.threshold))}` : ''}
      </p>
      <p className={bodyText} data-testid={`beta-goals-${name}-status`}>
        {/* 261210-restyle-v2 U4 (BR3.7): the result in its badge, the text of today. */}
        <Badge variant={goalVariant(indicator.status)}>
          {text.status[indicator.status] ?? indicator.status}
        </Badge>
      </p>
      {indicator.pending !== undefined ? (
        <p className={mutedText} data-testid={`beta-goals-${name}-pending`}>
          {text.pending(count(indicator.pending))}
        </p>
      ) : null}
    </li>
  );
}
