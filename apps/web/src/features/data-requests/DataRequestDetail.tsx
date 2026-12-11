import type { DataRequestView } from '@/lib/api/guest-api';
import { formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { definitionListClasses, subTitleClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { AccessSummaryView } from '@/features/data-requests/AccessSummaryView';
import { DataRequestStatusBadge } from '@/features/data-requests/DataRequestStatusBadge';

const text = messages.dataRequests;
/** u4-data-requests (NFR2.5): the texts keep their line breaks as plain text (the old `pre-wrap`). */
export const PLAIN_TEXT = 'whitespace-pre-wrap [overflow-wrap:anywhere]';

/**
 * u4-data-requests (BR4.4, US5.2): one request of the person. The response, the reason and the summary appear only once
 * the request is DONE or REFUSED (the server sends null before); the texts keep their line breaks as text nodes.
 */
export function DataRequestDetail({
  request,
  timeZone,
  onClose,
}: {
  request: DataRequestView;
  timeZone?: string;
  onClose: () => void;
}) {
  const closed = request.status === 'DONE' || request.status === 'REFUSED';
  return (
    <section
      aria-labelledby="data-request-detail-title"
      // 261206-frontend-redesign U2 (W9): the detail as a bordered block inside the card of the section.
      className="grid gap-3 rounded-lg border border-border p-4 [&_h4]:my-0 [&_h4]:text-sm [&_h4]:font-semibold [&_p]:my-0"
      data-testid="data-request-detail"
    >
      <h3 id="data-request-detail-title" tabIndex={-1} className={subTitleClasses}>
        {text.detailTitle(text.types[request.type] ?? request.type)}
      </h3>
      <dl className={definitionListClasses}>
        <dt>{text.columns.status}</dt>
        {/* 261210-restyle-v2 U2 (BR1.4): the situation in the badge of its variant; the test id stays on the dd. */}
        <dd data-testid="data-request-detail-status">
          <DataRequestStatusBadge status={request.status} />
        </dd>
        <dt>{text.columns.receivedAt}</dt>
        <dd>{formatInstant(request.receivedAt, timeZone)}</dd>
        <dt>{text.columns.dueAt}</dt>
        <dd>{formatInstant(request.dueAt, timeZone)}</dd>
      </dl>
      {!closed && <p data-testid="data-request-detail-pending">{text.pending}</p>}
      {request.status === 'DONE' && (
        <>
          <h4>{text.response}</h4>
          <p className={PLAIN_TEXT} data-testid="data-request-detail-response">
            {request.response ?? text.noResponse}
          </p>
        </>
      )}
      {request.status === 'REFUSED' && (
        <>
          <h4>{text.refusalReason}</h4>
          <p className={PLAIN_TEXT} data-testid="data-request-detail-reason">
            {request.refusalReason}
          </p>
        </>
      )}
      {closed && request.accessSummary && (
        <AccessSummaryView summary={request.accessSummary} timeZone={timeZone} />
      )}
      <button
        type="button"
        className={cn(buttonVariants({ variant: 'outline' }), 'justify-self-start')}
        data-testid="data-request-detail-close"
        onClick={onClose}
      >
        {text.close}
      </button>
    </section>
  );
}
