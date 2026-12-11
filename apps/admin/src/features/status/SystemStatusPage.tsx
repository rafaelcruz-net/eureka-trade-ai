'use client';

import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  bulletListClasses,
  mutedText,
  noticeClasses,
  pageClasses,
  pageTitleClasses,
  screenHeaderClasses,
  unknownValueClasses,
} from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { cardClasses } from '@/components/ui/card';
import { KILL_SWITCH_BADGE_SIZE, killSwitchVariant, sourceVariant } from '@/lib/status-variants';
import { useApi } from '@/lib/api/ApiProvider';
import { cn } from '@/lib/utils';
import type {
  CountMapPart,
  CountPart,
  KillSwitchPart,
  SourcesPart,
  SystemStatus,
} from '@/lib/api/admin-api';
import { browserTimeZone, count, time } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';

const text = messages.status;

type Part = CountPart | CountMapPart | KillSwitchPart | SourcesPart;

/**
 * A1, the system status (F5; BR3.1 to BR3.3; AC7.4.1): counts and the state of the sources only. Loading, error and
 * UNKNOWN are three distinct visible states: a part that did not answer says "desconhecido" with its reason, never
 * zero. The time of the reading is shown in the time zone of the browser.
 */
export function SystemStatusPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const api = useApi();
  const handled = useFailure();
  const [status, setStatus] = useState<SystemStatus | null>(null);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async () => {
    setFailed(false);
    try {
      setStatus(await api.getSystemStatus());
    } catch (failure) {
      if (!handled(failure)) {
        setFailed(true);
      }
    }
  }, [api, handled]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <section aria-labelledby="status-title" className={pageClasses} data-testid="system-status">
      <div className={screenHeaderClasses}>
        <h1 id="status-title" className={pageTitleClasses}>
          {text.title}
        </h1>
        <Button
          type="button"
          variant="outline"
          data-testid="system-status-refresh"
          onClick={() => void load()}
        >
          {text.refresh}
        </Button>
      </div>
      {failed ? (
        <p role="alert" className={noticeClasses('destructive')} data-testid="system-status-error">
          {text.error}
        </p>
      ) : null}
      {!status && !failed ? (
        <LoadingState testId="system-status-loading">{text.loading}</LoadingState>
      ) : null}
      {status ? (
        <>
          <p className={mutedText} data-testid="system-status-updated">
            {text.updated(time(status.generatedAt, timeZone))}
          </p>
          <dl className="my-0 grid grid-cols-[repeat(auto-fill,minmax(min(100%,17.5rem),1fr))] gap-4">
            <Item label={text.guests} part={status.guestCount} testId="status-guests">
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </Item>
            <Item label={text.invites} part={status.inviteCounts} testId="status-invites">
              {(value: Record<string, number>) => countList(value, text.inviteStatus)}
            </Item>
            <Item label={text.bots} part={status.botCountsByState} testId="status-bots">
              {(value: Record<string, number>) => countList(value, text.botState)}
            </Item>
            <Item label={text.killSwitch} part={status.killSwitch} testId="status-kill-switch">
              {(value: NonNullable<KillSwitchPart['value']>) => (
                // 261210-restyle-v2 U4 (BR3.3): the state in the highlight badge, with the text of today.
                <Badge
                  variant={killSwitchVariant(value.state === 'ON')}
                  size={KILL_SWITCH_BADGE_SIZE}
                  data-testid="status-kill-switch-badge"
                >
                  {value.state === 'ON' ? text.switchOn : text.switchOff}
                </Badge>
              )}
            </Item>
            <Item label={text.sources} part={status.sources} testId="status-sources">
              {(value: NonNullable<SourcesPart['value']>) => (
                <ul className={bulletListClasses}>
                  {value.map((source) => (
                    <li key={source.sourceId} data-testid={`status-source-${source.sourceId}`}>
                      <span className="font-semibold">{source.name}</span>
                      {source.simulated ? ` (${text.simulated})` : ''}:{' '}
                      {/* 261210-restyle-v2 U4 (BR3.6): the state of the source in its badge, text of today. */}
                      <Badge
                        variant={sourceVariant(source.status)}
                        data-testid={`status-source-${source.sourceId}-badge`}
                      >
                        {text.sourceStatus[source.status] ?? source.status}
                      </Badge>
                      {', '}
                      {source.lastUpdatedAt
                        ? text.sourceUpdated(time(source.lastUpdatedAt, timeZone))
                        : text.sourceNever}
                    </li>
                  ))}
                </ul>
              )}
            </Item>
            <Item
              label={text.auditOutbox}
              part={status.auditOutboxPending}
              testId="status-audit-outbox"
            >
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </Item>
            <Item
              label={text.rejectedToday}
              part={status.rejectedOrdersToday}
              testId="status-rejected"
            >
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </Item>
          </dl>
        </>
      ) : null}
    </section>
  );
}

/** 261210-restyle-v2 U4 (BR5.1; artboard AdminEstado): a count of a card, large, in JetBrains Mono. */
function BigNumber({ children }: { children: ReactNode }) {
  return (
    <span className="font-mono text-3xl font-bold tracking-tight tabular-nums">{children}</span>
  );
}

function countList(values: Record<string, number>, labels: Record<string, string>): string {
  return Object.entries(values)
    .map(([key, value]) => `${labels[key] ?? key}: ${count(value)}`)
    .join(' · ');
}

/** One part: its value when OK, "desconhecido (motivo)" when UNKNOWN, never a zero in its place (BR3.3). */
function Item<T>({
  label,
  part,
  testId,
  children,
}: {
  label: string;
  part: Part;
  testId: string;
  children: (value: T) => ReactNode;
}) {
  const known = part.status === 'OK' && part.value !== undefined && part.value !== null;
  // 261206-frontend-redesign U4 (BR4.13; AC4.3.2): the element that carries data-state stays a plain <div> with the
  // classes of the Card, never a Radix component (which would write its own data-state).
  // 261210-restyle-v2 U4 (BR5.3): the same <div>, dl/dt/dd and order, with the surface and the radius of the kit.
  return (
    <div
      className={cn(cardClasses, 'gap-1.5 p-5 md:p-5')}
      data-testid={testId}
      data-state={known ? 'known' : 'unknown'}
    >
      <dt className="text-sm font-semibold text-muted-foreground">{label}</dt>
      <dd className="m-0 text-base font-medium">
        {known ? (
          children(part.value as T)
        ) : (
          <span className={unknownValueClasses}>
            <span aria-hidden="true">? </span>
            {text.unknown} ({text.unknownReason[part.reason ?? 'UNAVAILABLE']})
          </span>
        )}
      </dd>
    </div>
  );
}
