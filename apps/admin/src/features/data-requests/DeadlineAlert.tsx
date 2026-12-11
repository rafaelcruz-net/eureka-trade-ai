import { Badge } from '@/components/ui/badge';
import type { AdminDataRequest } from '@/lib/api/admin-api';
import { messages } from '@/lib/i18n/messages';
import { deadlineVariant } from '@/lib/status-variants';

const text = messages.dataRequests;
const DAY_MS = 24 * 60 * 60 * 1000;

/** Whole days until the due date, at least 1 while it is still ahead. */
export function daysUntil(dueAt: string, now: number): number {
  return Math.max(1, Math.ceil((new Date(dueAt).getTime() - now) / DAY_MS));
}

/**
 * u4-data-requests (BR4.16, NFR4.1): the due-date alert of an open request, an icon hidden from assistive technology
 * plus the text "Vencido" or "Vence em X dias" - never the color alone. The server decides overdue and due soon.
 *
 * 261210-restyle-v2 U4 (BR3.2, BR3.9; Q1): the alert is a badge, `error` when overdue and `warning` when due soon, with
 * the same data-testid and text; the hidden symbol of today stays inside it, because AdminDataRequests.test.tsx reads
 * its aria-hidden (security-design.md, symbol table).
 */
export function DeadlineAlert({ request, now }: { request: AdminDataRequest; now: number }) {
  const variant = deadlineVariant(request);
  if (variant === null) {
    return null;
  }
  return (
    <Badge variant={variant} data-testid="deadline-alert">
      <span aria-hidden="true">{request.overdue ? '⚠ ' : '⏰ '}</span>
      {request.overdue ? text.overdue : text.dueIn(daysUntil(request.dueAt, now))}
    </Badge>
  );
}
