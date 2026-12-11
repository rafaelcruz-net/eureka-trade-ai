import type { DataRequestView } from '@/lib/api/guest-api';
import { formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { TableScroll } from '@/components/TableScroll';
import { plainTableClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { cn } from '@/lib/utils';
import { DataRequestStatusBadge } from '@/features/data-requests/DataRequestStatusBadge';

const text = messages.dataRequests;

/**
 * u4-data-requests (US5.2): the requests of the person with type, reception, situation and due date, newest first;
 * each row opens its detail. The situation is always text, never only a color.
 */
export function DataRequestList({
  requests,
  selectedId,
  timeZone,
  onOpen,
}: {
  requests: DataRequestView[];
  selectedId: string | null;
  timeZone?: string;
  onOpen: (requestId: string) => void;
}) {
  if (requests.length === 0) {
    return (
      <p className="my-0 text-sm" data-testid="data-requests-empty">
        {text.none}
      </p>
    );
  }
  // 261206-frontend-redesign U2 (W9; BR2.17): the same table inside a TableScroll, so the page never scrolls sideways.
  return (
    <TableScroll label={text.listTitle} testId="data-requests-scroll">
      <Table data-testid="data-requests-list" className={cn(plainTableClasses, 'min-w-[36rem]')}>
        <caption className="sr-only">{text.listTitle}</caption>
        <thead>
          <tr>
            <th scope="col">{text.columns.type}</th>
            <th scope="col">{text.columns.receivedAt}</th>
            <th scope="col">{text.columns.status}</th>
            <th scope="col">{text.columns.dueAt}</th>
            <th scope="col">
              <span className="sr-only">{text.open}</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {requests.map((request) => (
            <tr key={request.requestId} data-testid="data-requests-row">
              <td>{text.types[request.type] ?? request.type}</td>
              <td>{formatInstant(request.receivedAt, timeZone)}</td>
              {/* 261210-restyle-v2 U2 (BR1.4): the situation in the badge of its variant, with the test id and the text
                  of today. */}
              <td>
                <DataRequestStatusBadge status={request.status} testId="data-requests-row-status" />
              </td>
              <td>{formatInstant(request.dueAt, timeZone)}</td>
              <td>
                <button
                  type="button"
                  className={buttonVariants({ variant: 'outline', size: 'sm' })}
                  aria-expanded={selectedId === request.requestId}
                  data-testid="data-requests-row-open"
                  onClick={() => onOpen(request.requestId)}
                >
                  {text.open}
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </Table>
    </TableScroll>
  );
}
