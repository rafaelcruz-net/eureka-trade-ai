'use client';

import { TriangleAlert } from 'lucide-react';
import { formatClock } from '@/lib/format/format';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { sourceNotices, type SourceNotice } from '@/features/dashboard/dashboard-reducer';
import { dashboardMessages } from '@/features/dashboard/messages';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasNotice } from '@/components/ui/canvas/notice';

const text = dashboardMessages.notices;

/**
 * The band of data notices (BR4.1, BR4.2; AC5.4.2, AC5.4.3): one notice per late or failed source with its name and
 * the time of its last update, and "Os valores podem estar desatualizados" with "Tentar de novo" while the live channel
 * is stale, waiting or reconnecting after a drop. Text and a symbol, never color alone.
 *
 * 261216-web-canvas-fidelity U2 (BR2.12, BR2.13; board Main): the notices of a late, failed or unknown source and of
 * the stale channel use the warning notice of the canvas with the icon of attention. The test ids of today stay.
 * Manual validation of the founder (deviation from the board Main): no notice of the simulated source and no "Dados:
 * OK HH:MM" when every source is up to date; the band shows only what needs attention, and the time of the last update
 * stays in the top bar ("Atualizado às HH:MM").
 */
export function DataNoticesBanner() {
  const { state, timeZone, retryChannel } = useDashboard();
  const clock = (iso: string) => formatClock(new Date(iso), timeZone);
  const notices = sourceNotices(state.sources.items, state.sources.now);
  const lastSuccess = state.channel.lastSuccessAt;

  return (
    <section
      aria-label={text.region}
      className="dashboard-notices grid gap-2 text-sm"
      data-testid="dashboard-data-notices"
    >
      {state.channel.outdated && (
        <CanvasNotice
          variant="warning"
          icon={TriangleAlert}
          role="status"
          className="flex-wrap"
          data-testid="dashboard-stale-notice"
        >
          <span className="inline-flex flex-wrap items-center gap-3">
            <span>{lastSuccess ? text.outdated(clock(lastSuccess)) : text.outdatedNoTime}</span>
            <CanvasButton
              type="button"
              variant="secondary"
              size="sm"
              data-testid="dashboard-stale-retry-button"
              onClick={retryChannel}
            >
              {dashboardMessages.retry}
            </CanvasButton>
          </span>
        </CanvasNotice>
      )}
      {state.sources.status === 'LOADING' && (
        <p
          className="m-0 text-muted-foreground"
          aria-busy="true"
          data-testid="dashboard-sources-loading"
        >
          {text.sourcesLoading}
        </p>
      )}
      {state.sources.status === 'ERROR' && (
        <CanvasNotice variant="warning" icon={TriangleAlert} data-testid="dashboard-sources-error">
          {text.sourcesError}
        </CanvasNotice>
      )}
      {state.sources.status === 'READY' && notices.length > 0 && (
        <CanvasNotice variant="warning" icon={TriangleAlert}>
          <ul className="m-0 grid list-none gap-1 p-0" data-testid="dashboard-source-notices">
            {notices.map((notice) => (
              <li key={notice.name}>{noticeText(notice, clock)}</li>
            ))}
          </ul>
        </CanvasNotice>
      )}
    </section>
  );
}

function noticeText(notice: SourceNotice, clock: (iso: string) => string): string {
  switch (notice.kind) {
    case 'never':
      return text.sourceNever(notice.name);
    case 'failed':
      return notice.lastUpdatedAt
        ? text.sourceFailed(notice.name, clock(notice.lastUpdatedAt))
        : text.sourceNever(notice.name);
    case 'stale':
      return text.sourceStale(notice.name, clock(notice.lastUpdatedAt));
  }
}
