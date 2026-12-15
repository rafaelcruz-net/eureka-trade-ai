'use client';

import { useCallback, useEffect, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  mutedText,
  noticeClasses,
  pageClasses,
  plainTextClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { cardClasses } from '@/components/ui/card';
import { cn } from '@/lib/utils';
import { useApi } from '@/lib/api/ApiProvider';
import type { FeedbackItem } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';

const text = messages.feedback;

/**
 * 261213-canvas-fidelity U5 (BR5.1; NFR14.2): one comment as a card: the line "Tela <tela> · Tenant: <nome> · em
 * <data e hora>" in 13 px and the discreet color, then the comment as plain text, line breaks kept.
 */
function FeedbackCard({ item, timeZone }: { item: FeedbackItem; timeZone: string }) {
  return (
    <article className={cn(cardClasses, 'gap-2')} data-testid={`feedback-item-${item.feedbackId}`}>
      <p className="my-0 text-[0.8125rem] text-muted-foreground">
        {text.screen(item.screen)} · {text.tenant(item.tenantName)} ·{' '}
        {text.at(dateTime(item.createdAt, timeZone))}
      </p>
      <p className={cn(plainTextClasses, 'text-sm')} data-testid="feedback-text">
        {item.text}
      </p>
    </article>
  );
}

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
    <section
      aria-labelledby="feedback-title"
      className={cn(pageClasses, 'max-w-[60rem]')}
      data-testid="feedback-page"
    >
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
        // 261213-canvas-fidelity U5 (BR5.1; artboard AdminFeedback): a list of cards, newest first, 16 px apart; the
        // table and its scroll region leave. The comment stays plain text with its line breaks (BR6.6).
        <ul className="my-0 grid list-none gap-4 p-0" data-testid="feedback-list">
          {items.map((item) => (
            <li key={item.feedbackId} className="min-w-0">
              <FeedbackCard item={item} timeZone={timeZone} />
            </li>
          ))}
        </ul>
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
