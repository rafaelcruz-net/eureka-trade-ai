import type { DataRequestView } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { dayOf } from '@/features/account/AccountScreen';
import { DataRequestStatusBadge } from '@/features/data-requests/DataRequestStatusBadge';

const text = messages.dataRequests;

/**
 * u4-data-requests (US5.2): the requests of the person, newest first; each one opens its detail. The situation is
 * always text, never only a color.
 *
 * 261216-web-canvas-fidelity U3 (BR3.16; Q9, D3-7; board WebConta): the list of the board, one line "Tipo · Recebido em
 * data · Situação" per request with "Abrir" (a border button) at the end; the due date moved to the detail, where the
 * response is read.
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
      <p className="my-0 text-sm text-muted-foreground" data-testid="data-requests-empty">
        {text.none}
      </p>
    );
  }
  return (
    <ul
      aria-label={text.listTitle}
      data-testid="data-requests-list"
      className="m-0 flex list-none flex-col p-0"
    >
      {requests.map((request) => (
        <li
          key={request.requestId}
          data-testid="data-requests-row"
          className="flex flex-wrap items-center gap-3 border-t border-divider py-3 text-sm [overflow-wrap:anywhere]"
        >
          <span className="font-semibold">{text.types[request.type] ?? request.type}</span>
          <span className="text-muted-foreground">
            {text.receivedOn(dayOf(request.receivedAt, timeZone))}
          </span>
          <DataRequestStatusBadge status={request.status} testId="data-requests-row-status" />
          <button
            type="button"
            className={`${canvasButtonVariants({ variant: 'secondary', size: 'sm' })} ml-auto`}
            aria-expanded={selectedId === request.requestId}
            data-testid="data-requests-row-open"
            onClick={() => onOpen(request.requestId)}
          >
            {text.open}
          </button>
        </li>
      ))}
    </ul>
  );
}
