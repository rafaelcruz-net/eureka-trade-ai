'use client';

import { formatClock } from '@/lib/format/format';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { dashboardMessages as text } from '@/features/dashboard/messages';

/**
 * "Atualizado às HH:MM", the local time of the last event received (BR5.2). The time is NOT a live region: it changes
 * with every heartbeat and is never announced (BR7.1).
 *
 * 261210-restyle-v2 U1 (W2; BR6.1): the title of the canvas (24 px, bold); the same text, id and test ids.
 *
 * 261213-canvas-fidelity U1 (BR2.1): the h1 "Painel" (dashboard-title) moved to the frame (DashboardScreen gives it
 * to the AppShell); the time stays here, in the content, with the data-testid of today.
 */
export function DashboardHeader() {
  const { state, timeZone } = useDashboard();
  const last = state.channel.lastEventAt;
  return (
    <div className="dashboard-header flex flex-wrap items-baseline justify-between gap-2">
      <p
        className="m-0 text-sm text-muted-foreground tabular-nums"
        data-testid="dashboard-updated-at"
      >
        {last ? text.updatedAt(formatClock(new Date(last), timeZone)) : text.notYetUpdated}
      </p>
    </div>
  );
}
