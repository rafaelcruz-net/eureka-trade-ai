import type { DataRequestStatus } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Badge, type BadgeVariant } from '@/components/ui/badge';

const text = messages.dataRequests;

/**
 * 261210-restyle-v2 U2 (BR1.4; US2.2): one fixed variant of the badge per situation of a data request. A new status of
 * the contract without an entry fails `tsc`.
 */
export const DATA_REQUEST_STATUS_VARIANTS: Record<DataRequestStatus, BadgeVariant> = {
  RECEIVED: 'neutral',
  AWAITING_VERIFICATION: 'neutral',
  IN_PROGRESS: 'warning',
  DONE: 'success',
  REFUSED: 'error',
};

/** The variant of a status; a value outside the map is neutral, with the text received (BR1.4). */
export function dataRequestStatusVariant(status: string): BadgeVariant {
  return DATA_REQUEST_STATUS_VARIANTS[status as DataRequestStatus] ?? 'neutral';
}

/**
 * 261210-restyle-v2 U2 (BR1.4): the situation of a data request in a badge, with only the text of today and the test id
 * it is given (`data-requests-row-status` in the list).
 */
export function DataRequestStatusBadge({
  status,
  testId,
}: {
  status: DataRequestStatus;
  testId?: string;
}) {
  return (
    <Badge variant={dataRequestStatusVariant(status)} data-testid={testId}>
      {text.status[status] ?? status}
    </Badge>
  );
}
