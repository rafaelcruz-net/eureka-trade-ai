'use client';

import { useCallback, useEffect, useId, useState, type ReactNode } from 'react';
import { LoadingState } from '@/components/LoadingState';
import { mutedText, noticeClasses, pageClasses } from '@/components/screen-classes';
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
 *
 * 261213-canvas-fidelity U5 (BR3.1 to BR3.5; artboard AdminEstado): the first line has the time of the reading on the
 * left and "Atualizar" on the right; four cards (guests, kill switch, refused orders, audit events) with the large
 * value in JetBrains Mono, then three groups (invites, bots, sources) with one line per count. Each part is a plain
 * HTML `section` named by its own h2 and carries data-state="known|unknown" (never a Radix component); an UNKNOWN part
 * says "desconhecido" with its reason on a second line, outside any badge.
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
      <div className="flex flex-wrap items-center justify-between gap-3">
        {status ? (
          <p className={mutedText} data-testid="system-status-updated">
            {text.updated(time(status.generatedAt, timeZone))}
          </p>
        ) : (
          <span />
        )}
        <Button
          type="button"
          variant="outline"
          size="sm"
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
          <div className="grid grid-cols-[repeat(auto-fit,minmax(min(100%,13rem),1fr))] gap-4">
            <StatusCard label={text.guests} part={status.guestCount} testId="status-guests">
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </StatusCard>
            <StatusCard
              label={text.killSwitch}
              part={status.killSwitch}
              testId="status-kill-switch"
            >
              {(value: NonNullable<KillSwitchPart['value']>) => (
                // 261210-restyle-v2 U4 (BR3.3): the state in the highlight badge, with the text of today.
                <Badge
                  variant={killSwitchVariant(value.state === 'ON')}
                  size={KILL_SWITCH_BADGE_SIZE}
                  className="self-start"
                  data-testid="status-kill-switch-badge"
                >
                  {value.state === 'ON' ? text.switchOn : text.switchOff}
                </Badge>
              )}
            </StatusCard>
            <StatusCard
              label={text.rejectedToday}
              part={status.rejectedOrdersToday}
              testId="status-rejected"
            >
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </StatusCard>
            <StatusCard
              label={text.auditOutbox}
              part={status.auditOutboxPending}
              testId="status-audit-outbox"
            >
              {(value: number) => <BigNumber>{count(value)}</BigNumber>}
            </StatusCard>
          </div>
          <div className="grid grid-cols-[repeat(auto-fit,minmax(min(100%,17.5rem),1fr))] gap-4">
            <StatusGroup label={text.invites} part={status.inviteCounts} testId="status-invites">
              {(value: Record<string, number>) => (
                <CountLines values={value} labels={text.inviteStatus} />
              )}
            </StatusGroup>
            <StatusGroup label={text.bots} part={status.botCountsByState} testId="status-bots">
              {(value: Record<string, number>) => (
                <CountLines values={value} labels={text.botState} />
              )}
            </StatusGroup>
            <StatusGroup label={text.sources} part={status.sources} testId="status-sources">
              {(value: NonNullable<SourcesPart['value']>) => (
                <ul className="my-0 grid list-none gap-3 p-0">
                  {value.map((source) => (
                    <li
                      key={source.sourceId}
                      className="flex flex-wrap items-start justify-between gap-2"
                      data-testid={`status-source-${source.sourceId}`}
                    >
                      <span className="grid min-w-0 gap-0.5">
                        <span className="text-sm font-semibold">{source.name}</span>
                        <span className="text-[0.8125rem] text-muted-foreground">
                          {sourceLine(
                            source.simulated,
                            source.lastUpdatedAt
                              ? text.sourceUpdated(time(source.lastUpdatedAt, timeZone))
                              : text.sourceNever,
                          )}
                        </span>
                      </span>
                      {/* 261210-restyle-v2 U4 (BR3.6): the state of the source in its badge, text of today. */}
                      <Badge
                        variant={sourceVariant(source.status)}
                        data-testid={`status-source-${source.sourceId}-badge`}
                      >
                        {text.sourceStatus[source.status] ?? source.status}
                      </Badge>
                    </li>
                  ))}
                </ul>
              )}
            </StatusGroup>
          </div>
        </>
      ) : null}
    </section>
  );
}

/** The line below the name of a source: "simulada · última coleta às <hora>", or only the collection. */
function sourceLine(simulated: boolean | undefined, collection: string): string {
  return simulated ? `${text.simulated} · ${collection}` : collection;
}

/** 261210-restyle-v2 U4 (BR5.1; artboard AdminEstado): a count of a card, large, in JetBrains Mono. */
function BigNumber({ children }: { children: ReactNode }) {
  return (
    <span className="font-mono text-3xl font-bold tracking-tight tabular-nums">{children}</span>
  );
}

/** One line per count, the label on the left and the number on the right, in the order the server sends. */
function CountLines({
  values,
  labels,
}: {
  values: Record<string, number>;
  labels: Record<string, string>;
}) {
  return (
    <dl className="my-0 grid gap-2">
      {Object.entries(values).map(([key, value]) => (
        <div key={key} className="flex items-baseline justify-between gap-3 text-sm">
          <dt className="text-text-secondary">{labels[key] ?? key}</dt>
          <dd className="m-0 font-mono font-semibold tabular-nums">{count(value)}</dd>
        </div>
      ))}
    </dl>
  );
}

/** "desconhecido" in 20 px and its reason on a second line of 13 px, never a zero nor a badge (BR3.3). */
function UnknownValue({ part }: { part: Part }) {
  return (
    <span className="grid gap-0.5">
      <span className="text-xl text-muted-foreground">{text.unknown}</span>
      <span className="text-[0.8125rem] text-muted-foreground">
        {text.unknownReason[part.reason ?? 'UNAVAILABLE']}
      </span>
    </span>
  );
}

function isKnown(part: Part): boolean {
  return part.status === 'OK' && part.value !== undefined && part.value !== null;
}

/**
 * The shell of a part: a plain HTML section named by its h2, with data-state="known|unknown". 261206-frontend-redesign
 * U4 (BR4.13; AC4.3.2): the element that carries data-state is never a Radix component (which writes its own).
 */
function PartSection({
  label,
  part,
  testId,
  className,
  children,
}: {
  label: string;
  part: Part;
  testId: string;
  className?: string;
  children: ReactNode;
}) {
  const titleId = useId();
  return (
    <section
      aria-labelledby={titleId}
      className={cn(cardClasses, 'gap-3 p-5 md:p-5', className)}
      data-testid={testId}
      data-state={isKnown(part) ? 'known' : 'unknown'}
    >
      <h2 id={titleId} className="my-0 text-sm font-semibold text-muted-foreground">
        {label}
      </h2>
      {children}
    </section>
  );
}

/** One of the four cards: the h2 of 14 px and the large value. */
function StatusCard<T>({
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
  return (
    <PartSection label={label} part={part} testId={testId}>
      {isKnown(part) ? children(part.value as T) : <UnknownValue part={part} />}
    </PartSection>
  );
}

/** One of the three groups: the h2 and one line per count (or per source). */
function StatusGroup<T>({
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
  return (
    <PartSection label={label} part={part} testId={testId}>
      {isKnown(part) ? children(part.value as T) : <UnknownValue part={part} />}
    </PartSection>
  );
}
