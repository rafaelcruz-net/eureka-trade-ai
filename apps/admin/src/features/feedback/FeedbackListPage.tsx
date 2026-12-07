'use client';

import { useCallback, useEffect, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  denseTableClasses,
  mutedText,
  noticeClasses,
  pageClasses,
  pageTitleClasses,
  plainTextClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Button } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { useApi } from '@/lib/api/ApiProvider';
import type { FeedbackItem } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';

const text = messages.feedback;

/**
 * The comments of the guests (F8; BR6.5, BR6.6; AC6.1.4): newest first by cursor, with the tenant name, the screen and
 * the time; the text is rendered as TEXT (never HTML or Markdown) and keeps its line breaks. No person, no wallet.
 */
export function FeedbackListPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const api = useApi();
  const handled = useFailure();
  const [items, setItems] = useState<FeedbackItem[] | null>(null);
  const [next, setNext] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  const load = useCallback(
    async (cursor: string | null) => {
      setFailed(false);
      try {
        const page = await api.listFeedback(cursor);
        setItems((current) => (cursor && current ? [...current, ...page.items] : page.items));
        setNext(page.nextCursor ?? null);
      } catch (failure) {
        if (!handled(failure)) {
          setFailed(true);
        }
      }
    },
    [api, handled],
  );

  useEffect(() => {
    void load(null);
  }, [load]);

  return (
    <section aria-labelledby="feedback-title" className={pageClasses} data-testid="feedback-page">
      <h1 id="feedback-title" className={pageTitleClasses}>
        {text.title}
      </h1>
      {failed ? (
        <p role="alert" className={noticeClasses('destructive')} data-testid="feedback-error">
          {text.error}
        </p>
      ) : null}
      {items === null && !failed ? (
        <LoadingState testId="feedback-loading">{text.loading}</LoadingState>
      ) : null}
      {items !== null && items.length === 0 ? (
        <p className={mutedText} data-testid="feedback-empty">
          {text.empty}
        </p>
      ) : null}
      {items !== null && items.length > 0 ? (
        // 261206-frontend-redesign U4 (BR4.10; AC4.2.1): a dense table in its own scroll region with a fixed header,
        // newest first; the comment stays plain text with its line breaks (BR6.6).
        <TableScroll label={text.title} testId="feedback-scroll">
          <Table className={denseTableClasses} data-testid="feedback-list">
            <thead>
              <tr>
                <th scope="col">{text.columns.origin}</th>
                <th scope="col">{text.columns.comment}</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.feedbackId} data-testid={`feedback-item-${item.feedbackId}`}>
                  <td className="min-w-40 text-muted-foreground">
                    {text.tenant(item.tenantName)} · {text.screen(item.screen)} ·{' '}
                    {text.at(dateTime(item.createdAt, timeZone))}
                  </td>
                  <td className="min-w-64">
                    <p className={plainTextClasses} data-testid="feedback-text">
                      {item.text}
                    </p>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </TableScroll>
      ) : null}
      {next ? (
        <Button
          type="button"
          variant="outline"
          className="w-fit"
          data-testid="feedback-more"
          onClick={() => void load(next)}
        >
          {text.more}
        </Button>
      ) : null}
    </section>
  );
}
