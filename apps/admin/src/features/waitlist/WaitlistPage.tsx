'use client';

import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  actionsClasses,
  denseTableClasses,
  mutedText,
  noticeClasses,
  pageClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Button } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { useApi } from '@/lib/api/ApiProvider';
import type { WaitlistRequest } from '@/lib/api/admin-api';
import { browserTimeZone, day, visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { useFailure } from '@/features/auth/use-failure';
import { DeleteWaitlistRequestDialog } from '@/features/waitlist/DeleteWaitlistRequestDialog';
import { InviteFromWaitlistDialog } from '@/features/waitlist/InviteFromWaitlistDialog';

const text = messages.waitlist;
const TITLE_ID = 'waitlist-title';

/** What a reading does with the rows: the first one shows the loading, the others keep the rows (BR1.4). */
type Reading = 'first' | 'more' | 'refresh';

/** The row that takes the focus, or null for the title of the screen (BR4.4). */
type FocusTarget = { requestId: string | null };

/**
 * 261221-site-comercial U3 (US4.1 to US4.3; BR1.2 to BR1.6, BR4.3, BR4.4; mockup T6): the requests for an invite of the
 * site, oldest first, with the day each one is deleted by, "Emitir convite" and "Apagar". `summary` is the place of the
 * visits summary of the U6, above the list and independent of it; nothing is shown there now.
 */
export function WaitlistPage({
  guestAppOrigin = 'http://localhost:3000',
  timeZone = browserTimeZone(),
  now,
  summary = null,
}: {
  guestAppOrigin?: string;
  timeZone?: string;
  now?: () => number;
  summary?: ReactNode;
}) {
  const api = useApi();
  const handled = useFailure();
  // The handler changes with the session; the list is not read again for that.
  const handledRef = useRef(handled);
  useEffect(() => {
    handledRef.current = handled;
  }, [handled]);

  const [items, setItems] = useState<WaitlistRequest[] | null>(null);
  const [next, setNext] = useState<string | null>(null);
  const [failed, setFailed] = useState<Reading | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [inviting, setInviting] = useState<WaitlistRequest | null>(null);
  const [deleting, setDeleting] = useState<WaitlistRequest | null>(null);
  const [focus, setFocus] = useState<FocusTarget | null>(null);

  const rows = useRef<WaitlistRequest[]>([]);
  const nextCursor = useRef<string | null>(null);
  const openPages = useRef(1);
  // An id never comes back: a reading that started before the request left must not bring its row again.
  const left = useRef(new Set<string>());
  const lastReading = useRef(0);
  const running = useRef<Reading | null>(null);
  const opener = useRef<HTMLElement | null>(null);
  const afterInvite = useRef<FocusTarget | null>(null);

  const show = useCallback((list: WaitlistRequest[], cursor: string | null) => {
    rows.current = list.filter((item) => !left.current.has(item.requestId));
    nextCursor.current = cursor;
    setItems(rows.current);
    setNext(cursor);
  }, []);

  /** Reads the list; only the answer of the latest reading counts. */
  const read = useCallback(
    async (asked: Reading): Promise<void> => {
      let kind = asked;
      if (kind !== 'first' && running.current !== null && running.current !== kind) {
        // One more page asked during a refresh, or the opposite: a single reading does both.
        openPages.current += 1;
        kind = 'refresh';
      }
      running.current = kind;
      const reading = ++lastReading.current;
      setFailed(null);
      if (kind === 'first') {
        setItems(null);
        openPages.current = 1;
      }
      const pages = kind === 'refresh' ? openPages.current : 1;
      let list = kind === 'more' ? rows.current : [];
      let cursor = kind === 'more' ? nextCursor.current : null;
      try {
        for (let page = 0; page < pages && (page === 0 || cursor !== null); page++) {
          const answer = await api.listWaitlist(cursor);
          list = [...list, ...answer.items];
          cursor = answer.nextCursor ?? null;
        }
      } catch (failure) {
        if (reading === lastReading.current) {
          running.current = null;
          if (!handledRef.current(failure)) {
            setFailed(kind);
          }
        }
        return;
      }
      if (reading !== lastReading.current) {
        return;
      }
      running.current = null;
      if (kind === 'more') {
        openPages.current += 1;
      }
      const before = rows.current;
      const focused = focusedRow();
      show(list, cursor);
      if (focused && !rows.current.some((item) => item.requestId === focused)) {
        setFocus(neighbour(before, focused, rows.current));
      }
    },
    [api, show],
  );

  useEffect(() => {
    void read('first');
  }, [read]);

  // After the commit that closed the dialog or changed the rows, so the row exists and nothing holds the focus.
  useEffect(() => {
    if (focus) {
      focusOn(focus);
      setFocus(null);
    }
  }, [focus]);

  /** Takes the row out of the list and says which one is next (BR4.4). */
  function remove(requestId: string): FocusTarget {
    left.current.add(requestId);
    const before = rows.current;
    show(before, nextCursor.current);
    return neighbour(before, requestId, rows.current);
  }

  /** The focus after a row left. With no row on the screen and more pages, the list is read before deciding. */
  async function settle(target: FocusTarget) {
    if (rows.current.length > 0 || nextCursor.current === null) {
      setFocus(target);
      return;
    }
    openPages.current = 1;
    await readAndFocus();
  }

  async function readAndFocus() {
    await read('refresh');
    setFocus({ requestId: rows.current[0]?.requestId ?? null });
  }

  function open(request: WaitlistRequest, button: HTMLElement, dialog: typeof setInviting) {
    opener.current = button;
    setNotice(null);
    dialog(request);
  }

  function gone(requestId: string) {
    setInviting(null);
    setDeleting(null);
    setNotice(text.gone);
    const target = remove(requestId);
    if (rows.current.length === 0) {
      void readAndFocus();
    } else {
      // The refresh moves the focus again if the row chosen here does not come back (decision R-06 of the code plan).
      setFocus(target);
      void read('refresh');
    }
  }

  function closed(uncertain: boolean) {
    setInviting(null);
    setDeleting(null);
    const target = afterInvite.current;
    afterInvite.current = null;
    if (target) {
      void settle(target);
      return;
    }
    if (opener.current && !opener.current.isConnected) {
      // A refresh took the row away while the dialog was open.
      setFocus({ requestId: rows.current[0]?.requestId ?? null });
    }
    if (uncertain) {
      void read('refresh');
    }
  }

  return (
    <section aria-labelledby={TITLE_ID} className={pageClasses} data-testid="waitlist-page">
      <p className={mutedText}>{text.intro}</p>
      {summary}
      <section aria-label={text.title} className={pageClasses}>
        {/* The region exists before its text, so a screen reader announces it (decision R-07 of the code plan). */}
        <div role="status" className={notice ? undefined : 'sr-only'} data-testid="waitlist-notice">
          {notice ? <p className={noticeClasses('default')}>{notice}</p> : null}
        </div>
        {failed ? (
          <div role="alert" className={noticeClasses('destructive')} data-testid="waitlist-error">
            <p>{text.error}</p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              data-testid="waitlist-retry"
              onClick={() => void read(failed)}
            >
              {text.retry}
            </Button>
          </div>
        ) : null}
        {(items === null || (items.length === 0 && next !== null)) && !failed ? (
          <LoadingState testId="waitlist-loading">{text.loading}</LoadingState>
        ) : null}
        {items !== null && items.length === 0 && next === null ? (
          <p className={mutedText} data-testid="waitlist-empty">
            {text.empty}
          </p>
        ) : null}
        {items !== null && items.length > 0 ? (
          <TableScroll label={text.tableLabel} testId="waitlist-scroll">
            <Table className={denseTableClasses} data-testid="waitlist-table">
              <thead>
                <tr>
                  <th scope="col">{text.columns.email}</th>
                  <th scope="col">{text.columns.requestedAt}</th>
                  <th scope="col">{text.columns.deleteBy}</th>
                  <th scope="col">{text.columns.actions}</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => {
                  const email = visibleText(item.email);
                  return (
                    <tr
                      key={item.requestId}
                      data-request-id={item.requestId}
                      data-testid={`waitlist-row-${item.requestId}`}
                    >
                      <td className="whitespace-nowrap" data-testid="waitlist-email">
                        {email}
                      </td>
                      <td className="whitespace-nowrap">{day(item.requestedAt, timeZone)}</td>
                      <td className="whitespace-nowrap">
                        {text.until(day(item.deleteBy, timeZone))}
                      </td>
                      <td>
                        <div className={cn(actionsClasses, 'flex-nowrap')}>
                          <Button
                            type="button"
                            size="sm"
                            aria-label={text.inviteFor(email)}
                            data-testid={`waitlist-invite-${item.requestId}`}
                            onClick={(event) => open(item, event.currentTarget, setInviting)}
                          >
                            {text.invite}
                          </Button>
                          <Button
                            type="button"
                            variant="outline"
                            size="sm"
                            aria-label={text.deleteOf(email)}
                            data-testid={`waitlist-delete-${item.requestId}`}
                            onClick={(event) => open(item, event.currentTarget, setDeleting)}
                          >
                            {text.delete}
                          </Button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </TableScroll>
        ) : null}
        {next ? (
          <Button
            type="button"
            variant="outline"
            className="w-fit"
            data-testid="waitlist-more"
            onClick={() => {
              setNotice(null);
              void read('more');
            }}
          >
            {text.more}
          </Button>
        ) : null}
      </section>
      {inviting ? (
        <InviteFromWaitlistDialog
          request={inviting}
          guestAppOrigin={guestAppOrigin}
          timeZone={timeZone}
          now={now}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={closed}
          onLeft={() => {
            afterInvite.current = remove(inviting.requestId);
          }}
          onGone={() => gone(inviting.requestId)}
        />
      ) : null}
      {deleting ? (
        <DeleteWaitlistRequestDialog
          request={deleting}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={closed}
          onDeleted={() => {
            setDeleting(null);
            setNotice(text.deleted);
            void settle(remove(deleting.requestId));
          }}
          onGone={() => gone(deleting.requestId)}
        />
      ) : null}
    </section>
  );
}

/** The first row after `requestId` that is still in the list, else the closest one before it, else the title. */
function neighbour(
  before: WaitlistRequest[],
  requestId: string,
  after: WaitlistRequest[],
): FocusTarget {
  const kept = new Set(after.map((item) => item.requestId));
  const index = before.findIndex((item) => item.requestId === requestId);
  const candidates = [...before.slice(index + 1), ...before.slice(0, Math.max(index, 0)).reverse()];
  const found = candidates.find((item) => kept.has(item.requestId)) ?? after[0];
  return { requestId: found?.requestId ?? null };
}

/** The request of the row that has the focus. */
function focusedRow(): string | null {
  return (
    document.activeElement?.closest('[data-request-id]')?.getAttribute('data-request-id') ?? null
  );
}

function focusOn({ requestId }: FocusTarget) {
  const row = Array.from(document.querySelectorAll('[data-request-id]')).find(
    (candidate) => candidate.getAttribute('data-request-id') === requestId,
  );
  const button = row?.querySelector<HTMLElement>('button');
  if (button) {
    button.focus();
    return;
  }
  // The h1 belongs to the frame, which gives it no tab stop: it takes the focus only from here.
  const title = document.getElementById(TITLE_ID);
  title?.setAttribute('tabindex', '-1');
  title?.focus();
}
