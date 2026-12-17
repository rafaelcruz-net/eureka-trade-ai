'use client';

import Link from 'next/link';
import { formatClock } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import type { ReconciliationSlice } from '@/features/dashboard/dashboard-reducer';
import { dashboardMessages } from '@/features/dashboard/messages';
import { Button } from '@/components/ui/button';
import { textLinkClasses } from '@/components/screen-classes';

const reconciliationText = dashboardMessages.reconciliation;

/**
 * BR3.4 of the U9: "Reconciliado às HH:MM", "N divergências" (link to S6) or "Ainda não conferido"; a failure only here.
 * 261121-paper-real-unico U3 (BR7.1): it left the PnlCard with the card and stays on the dashboard, under the cards by
 * mode, because the reconciliation of the PAPER ledger still matters there.
 */
export function ReconciliationLine({
  slice,
  timeZone,
  onRetry,
}: {
  slice: ReconciliationSlice;
  timeZone?: string;
  onRetry: () => void;
}) {
  const result = slice.result;
  return (
    <div
      className="border-t border-border pt-3 text-sm [&_p]:m-0 [&_p]:flex [&_p]:flex-wrap [&_p]:items-center [&_p]:gap-2"
      data-testid="dashboard-reconciliation"
    >
      {slice.status === 'LOADING' && (
        <p className="text-muted-foreground">{reconciliationText.loading}</p>
      )}
      {slice.status === 'ERROR' && (
        <p role="alert">
          ⚠ {reconciliationText.error}{' '}
          <Button
            type="button"
            variant="outline"
            size="sm"
            data-testid="dashboard-reconciliation-retry"
            onClick={onRetry}
          >
            {dashboardMessages.retry}
          </Button>
        </p>
      )}
      {slice.status === 'READY' && result?.status === 'RECONCILED' && (
        <p>
          ✓{' '}
          {result.checkedAt
            ? reconciliationText.reconciled(formatClock(new Date(result.checkedAt), timeZone))
            : reconciliationText.reconciledNoTime}
        </p>
      )}
      {slice.status === 'READY' && result?.status === 'DIVERGENT' && (
        <p>
          ⚠{' '}
          <Link
            href="/pnl"
            className={textLinkClasses}
            data-testid="dashboard-reconciliation-divergences-link"
          >
            {reconciliationText.divergent(result.divergenceCount)}
          </Link>{' '}
          <span className="text-muted-foreground">({messages.pnl.reconciliationTitle})</span>
        </p>
      )}
      {slice.status === 'READY' && result?.status === 'PENDING' && (
        <p>{reconciliationText.pending}</p>
      )}
    </div>
  );
}
