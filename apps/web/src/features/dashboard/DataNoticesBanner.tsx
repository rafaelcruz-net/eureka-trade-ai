'use client';

import { formatClock } from '@/lib/format/format';
import { useDashboard } from '@/features/dashboard/DashboardProvider';
import { sourceNotices, type SourceNotice } from '@/features/dashboard/dashboard-reducer';
import { dashboardMessages } from '@/features/dashboard/messages';
import { Alert } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';

const text = dashboardMessages.notices;

/**
 * The band of data notices (BR4.1, BR4.2; AC5.4.2, AC5.4.3): one notice per late or failed source with its name and
 * the time of its last update, "Dados: OK HH:MM" when every source is up to date, and "Os valores podem estar
 * desatualizados" with "Tentar de novo" while the live channel is stale, waiting or reconnecting after a drop. Text
 * and a symbol, never color alone.
 */
export function DataNoticesBanner() {
  const { state, timeZone, retryChannel } = useDashboard();
  const clock = (iso: string) => formatClock(new Date(iso), timeZone);
  const notices = sourceNotices(state.sources.items, state.sources.now);
  const lastSuccess = state.channel.lastSuccessAt;

  return (
    // 261206-frontend-redesign U1 (W2; BR1.18): the same notices, texts, symbols and test ids, framed as warning Alerts.
    <section
      aria-label={text.region}
      className="dashboard-notices grid gap-2 text-sm"
      data-testid="dashboard-data-notices"
    >
      {state.channel.outdated && (
        <Alert
          variant="warning"
          className="flex flex-wrap items-center gap-2"
          data-testid="dashboard-stale-notice"
        >
          <p className="m-0">
            ⚠ {lastSuccess ? text.outdated(clock(lastSuccess)) : text.outdatedNoTime}
          </p>
          <Button
            type="button"
            variant="outline"
            size="sm"
            data-testid="dashboard-stale-retry-button"
            onClick={retryChannel}
          >
            {dashboardMessages.retry}
          </Button>
        </Alert>
      )}
      {/* 261213-canvas-fidelity U2 (BR5.1): the notice of the simulated source, as the board "Main". */}
      {state.sources.items.some((item) => item.source.simulated) && (
        <p
          className="m-0 rounded-lg border border-l-4 border-border border-l-warning bg-card px-4 py-3"
          data-testid="dashboard-simulated-notice"
        >
          ⚠ {text.simulatedSource}
        </p>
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
        <p
          className="m-0 rounded-lg border border-l-4 border-border border-l-warning bg-card px-4 py-3"
          data-testid="dashboard-sources-error"
        >
          ⚠ {text.sourcesError}
        </p>
      )}
      {state.sources.status === 'READY' && notices.length > 0 && (
        <ul
          className="m-0 grid list-none gap-1 rounded-lg border border-l-4 border-border border-l-warning bg-card px-4 py-3"
          data-testid="dashboard-source-notices"
        >
          {notices.map((notice) => (
            <li key={notice.name}>⚠ {noticeText(notice, clock)}</li>
          ))}
        </ul>
      )}
      {state.sources.status === 'READY' && notices.length === 0 && (
        <p className="m-0 text-muted-foreground" data-testid="dashboard-sources-ok">
          ✓ {text.sourcesOk(newestUpdate(state.sources.items, clock))}
        </p>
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

function newestUpdate(
  items: Array<{ lastUpdatedAt?: string }>,
  clock: (iso: string) => string,
): string {
  const newest = items
    .map((item) => item.lastUpdatedAt)
    .filter((value): value is string => Boolean(value))
    .sort()
    .at(-1);
  return newest ? clock(newest) : '';
}
