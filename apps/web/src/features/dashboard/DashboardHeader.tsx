'use client';

import { formatClock } from '@/lib/format/format';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { dashboardMessages as text } from '@/features/dashboard/messages';

/**
 * h1 "Painel" (equal to the menu item, BR6.2) and "Atualizado às HH:MM", the local time of the last event received
 * (BR5.2). The time is NOT a live region: it changes with every heartbeat and is never announced (BR7.1).
 *
 * 261210-restyle-v2 U1 (W2; BR6.1): the title of the canvas (24 px, bold); the same text, id and test ids.
 */
export function DashboardHeader() {
  const { state, timeZone } = useDashboard();
  const last = state.channel.lastEventAt;
  return (
    <div className="dashboard-header flex flex-wrap items-baseline justify-between gap-2">
      <h1
        id="dashboard-title"
        className="m-0 text-2xl leading-8 font-bold tracking-tight"
        data-testid="dashboard-title"
      >
        {text.title}
      </h1>
      <p
        className="m-0 text-sm text-muted-foreground tabular-nums"
        data-testid="dashboard-updated-at"
      >
        {last ? text.updatedAt(formatClock(new Date(last), timeZone)) : text.notYetUpdated}
      </p>
    </div>
  );
}
