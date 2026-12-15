'use client';

import Link from 'next/link';
import { useCallback, useEffect, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  denseTableClasses,
  fieldClasses,
  mutedText,
  noticeClasses,
  pageClasses,
  screenHeaderClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { Table } from '@/components/ui/table';
import { useApi } from '@/lib/api/ApiProvider';
import { cn } from '@/lib/utils';
import type { AdminDataRequest, DataRequestStatus } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { dataRequestVariant } from '@/lib/status-variants';
import { AccountState } from '@/features/accounts/AccountState';
import { useFailure } from '@/features/auth/use-failure';
import { DeadlineAlert } from '@/features/data-requests/DeadlineAlert';

const text = messages.dataRequests;
const STATUSES: DataRequestStatus[] = [
  'RECEIVED',
  'AWAITING_VERIFICATION',
  'IN_PROGRESS',
  'DONE',
  'REFUSED',
];

/**
 * u4-data-requests (T6; F2 step 1; BR4.16; US5.3, US5.9; NFR3.2, NFR4.2): the requests by due date, with a visible
 * filter of the situation, a page by cursor ("Carregar mais"), the loading, error ("Tentar de novo") and empty states in
 * text, and the due-date alert with icon and text.
 */
export function AdminDataRequestList({
  timeZone = browserTimeZone(),
  now = () => Date.now(),
}: {
  timeZone?: string;
  now?: () => number;
}) {
  const api = useApi();
  const failure = useFailure();
  // The handler changes with the session; the list loads again only when the filter changes.
  const handledRef = useRef(failure);
  useEffect(() => {
    handledRef.current = failure;
  }, [failure]);
  const [status, setStatus] = useState<DataRequestStatus | ''>('');
  const [items, setItems] = useState<AdminDataRequest[] | null>(null);
  const [next, setNext] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  const load = useCallback(
    async (cursor: string | null) => {
      setFailed(false);
      if (cursor === null) {
        setItems(null);
      }
      try {
        const page = await api.listDataRequests(status === '' ? null : status, cursor);
        setItems((current) => (cursor && current ? [...current, ...page.items] : page.items));
        setNext(page.nextCursor ?? null);
      } catch (refused) {
        if (!handledRef.current(refused)) {
          setFailed(true);
        }
      }
    },
    [api, status],
  );

  useEffect(() => {
    void load(null);
  }, [load]);

  const moment = now();

  return (
    <section
      aria-labelledby="data-requests-title"
      className={pageClasses}
      data-testid="data-requests-page"
    >
      {/* 261213-canvas-fidelity U5 (BR9.1; artboard AdminPedidos): the first line has the native select "Situação"
          before the link to register a request by e-mail in the HTML, the link on the right. */}
      <div className={cn(screenHeaderClasses, 'items-end')}>
        <div className={cn(fieldClasses, 'w-full max-w-xs')}>
          <Label htmlFor="data-requests-filter">{text.filterLabel}</Label>
          {/* BR4.14: the native <select> the tests drive with selectOptions. */}
          <select
            id="data-requests-filter"
            className={nativeControlClasses.select}
            value={status}
            data-testid="data-requests-filter"
            onChange={(event) => setStatus(event.target.value as DataRequestStatus | '')}
          >
            <option value="">{text.filterAll}</option>
            {STATUSES.map((option) => (
              <option key={option} value={option}>
                {text.status[option]}
              </option>
            ))}
          </select>
        </div>
        <p className="my-0">
          <Button asChild variant="outline">
            <Link href="/pedidos/novo" data-testid="data-requests-register">
              {text.register}
            </Link>
          </Button>
        </p>
      </div>
      <section aria-label={text.listLabel} className={pageClasses}>
        {failed ? (
          <div
            role="alert"
            className={noticeClasses('destructive')}
            data-testid="data-requests-error"
          >
            <p>{text.error}</p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              data-testid="data-requests-retry"
              onClick={() => void load(null)}
            >
              {text.retry}
            </Button>
          </div>
        ) : null}
        {items === null && !failed ? (
          <LoadingState testId="data-requests-loading">{text.loading}</LoadingState>
        ) : null}
        {items !== null && items.length === 0 ? (
          <p className={mutedText} data-testid="data-requests-empty">
            {text.empty}
          </p>
        ) : null}
        {items !== null && items.length > 0 ? (
          // 261206-frontend-redesign U4 (BR4.10; AC4.2.1): a dense table in its own scroll region, with a fixed header.
          <TableScroll label={text.tableLabel} testId="data-requests-scroll">
            <Table className={denseTableClasses} data-testid="data-requests-table">
              <thead>
                <tr>
                  <th scope="col">{text.columns.type}</th>
                  <th scope="col">{text.columns.origin}</th>
                  <th scope="col">{text.columns.account}</th>
                  <th scope="col">{text.columns.receivedAt}</th>
                  <th scope="col">{text.columns.dueAt}</th>
                  <th scope="col">{text.columns.status}</th>
                  <th scope="col">{text.columns.alert}</th>
                  <th scope="col">{text.columns.actions}</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.requestId} data-testid="data-requests-row">
                    <td>{text.types[item.type] ?? item.type}</td>
                    <td>{text.origins[item.origin] ?? item.origin}</td>
                    <td>
                      <AccountState
                        userId={item.userId}
                        anonymized={item.accountAnonymized}
                        testId={`data-request-account-${item.requestId}`}
                      />
                    </td>
                    <td className="whitespace-nowrap">{dateTime(item.receivedAt, timeZone)}</td>
                    <td className="whitespace-nowrap">{dateTime(item.dueAt, timeZone)}</td>
                    <td data-testid="data-requests-row-status">
                      {/* 261210-restyle-v2 U4 (BR3.2): the state in its badge, the text of today. */}
                      <Badge variant={dataRequestVariant(item.status)}>
                        {text.status[item.status] ?? item.status}
                      </Badge>
                    </td>
                    <td>
                      <DeadlineAlert request={item} now={moment} />
                    </td>
                    <td>
                      <Link
                        href={`/pedidos/${encodeURIComponent(item.requestId)}`}
                        className={textLinkClasses}
                        data-testid="data-requests-row-open"
                      >
                        {text.open}
                      </Link>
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
            data-testid="data-requests-more"
            onClick={() => void load(next)}
          >
            {text.more}
          </Button>
        ) : null}
      </section>
    </section>
  );
}
