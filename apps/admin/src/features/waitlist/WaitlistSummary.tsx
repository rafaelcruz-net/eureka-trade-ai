'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import { denseTableClasses, mutedText, noticeClasses } from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Button } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { useFailure } from '@/features/auth/use-failure';
import { useApi } from '@/lib/api/ApiProvider';
import type { WaitlistSummary as Summary } from '@/lib/api/admin-api';
import { count } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { percent } from '@/lib/percent';

const text = messages.waitlist.summary;

/**
 * 261221-site-comercial U6 (US5.2; BR4.4 to BR4.6; mockup T6): the visits of the site, the new requests and the
 * conversion of today and of the last 7 and 28 days, above the waitlist. It reads and fails apart from the list, once
 * when the screen opens; "Tentar de novo" reads only this block and keeps the focus in it.
 */
export function WaitlistSummary() {
  const api = useApi();
  const handled = useFailure();
  // The handler changes with the session; the summary is not read again for that.
  const handledRef = useRef(handled);
  useEffect(() => {
    handledRef.current = handled;
  }, [handled]);

  const [summary, setSummary] = useState<Summary | null>(null);
  const [failed, setFailed] = useState(false);
  const block = useRef<HTMLDivElement>(null);

  const read = useCallback(async () => {
    setFailed(false);
    try {
      setSummary(await api.waitlistSummary());
    } catch (failure) {
      if (!handledRef.current(failure)) {
        setFailed(true);
      }
    }
  }, [api]);

  useEffect(() => {
    void read();
  }, [read]);

  function retry() {
    // The button leaves with the error: the focus waits in the block for the answer.
    block.current?.focus();
    void read();
  }

  return (
    <div
      ref={block}
      role="group"
      aria-label={text.title}
      tabIndex={-1}
      className="grid min-w-0 gap-3"
      data-testid="waitlist-summary"
    >
      <div className={failed ? noticeClasses('destructive') : 'sr-only'}>
        {/* The region exists before its text, so a screen reader announces it without interrupting. */}
        <div role="status" data-testid="waitlist-summary-error">
          {failed ? <p>{text.error}</p> : null}
        </div>
        {failed ? (
          <Button
            type="button"
            variant="outline"
            size="sm"
            data-testid="waitlist-summary-retry"
            onClick={retry}
          >
            {text.retry}
          </Button>
        ) : null}
      </div>
      {summary === null && !failed ? (
        <LoadingState testId="waitlist-summary-loading">{text.loading}</LoadingState>
      ) : null}
      {summary ? (
        <>
          <TableScroll label={text.title} testId="waitlist-summary-scroll">
            <Table className={denseTableClasses} data-testid="waitlist-summary-table">
              <caption>{text.title}</caption>
              <thead>
                <tr>
                  <th scope="col">{text.columns.period}</th>
                  <th scope="col">{text.columns.visits}</th>
                  <th scope="col">{text.columns.requests}</th>
                  <th scope="col">{text.columns.conversion}</th>
                </tr>
              </thead>
              <tbody>
                {summary.periods.map(({ period, visits, requests, conversion }) => (
                  <tr key={period} data-testid={`waitlist-summary-${period}`}>
                    <th scope="row" className="whitespace-nowrap">
                      {text.periods[period]}
                    </th>
                    <td>{count(visits)}</td>
                    <td>{count(requests)}</td>
                    <td className="whitespace-nowrap">{percent(conversion, requests)}</td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </TableScroll>
          <p className={mutedText}>{text.note}</p>
        </>
      ) : null}
    </div>
  );
}
