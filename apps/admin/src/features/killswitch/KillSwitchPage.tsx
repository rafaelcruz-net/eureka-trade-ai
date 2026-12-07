'use client';

import { useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  bodyText,
  mutedText,
  noticeClasses,
  pageClasses,
  pageTitleClasses,
  plainTextClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { browserTimeZone, dateTime } from '@/lib/format';
import { cn } from '@/lib/utils';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';
import { KillSwitchDialog } from '@/features/killswitch/KillSwitchDialog';
import { useKillSwitch } from '@/features/layout/KillSwitchContext';

const text = messages.killSwitch;

/**
 * The kill switch screen (F2, F3; BR2.7, BR7.2; AC7.2.1, AC7.2.4): the current state, who (masked wallet), when and
 * why; the pending bots and the reconciliation in progress; one action, "Acionar" or "Desligar", each behind its
 * confirmation dialog. The answer of the change replaces the state of the banner on every screen.
 */
export function KillSwitchPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const { killSwitch, failed, replace } = useKillSwitch();
  const handled = useFailure();
  const [dialog, setDialog] = useState<'ON' | 'OFF' | null>(null);
  const opener = useRef<HTMLButtonElement>(null);

  if (failed && !killSwitch) {
    return (
      <p role="alert" className={noticeClasses('destructive')} data-testid="kill-switch-error">
        {text.error}
      </p>
    );
  }
  if (!killSwitch) {
    return <LoadingState testId="kill-switch-loading">{text.loading}</LoadingState>;
  }
  const on = killSwitch.state === 'ON';
  // 261206-frontend-redesign U4 (BR4.12; AC4.3.1): the state in text (and icon) at the top of a Card with the side
  // of its tone, never color alone; today's confirmation dialog, without a new step.
  return (
    <section
      aria-labelledby="kill-switch-title"
      className={pageClasses}
      data-testid="kill-switch-page"
    >
      <h1 id="kill-switch-title" className={pageTitleClasses}>
        {text.title}
      </h1>
      <Card className={cn('max-w-2xl border-l-4', on ? 'border-l-destructive' : 'border-l-gain')}>
        <p className="my-0 text-lg font-semibold" data-testid="kill-switch-state">
          <span aria-hidden="true">{on ? '🛑 ' : '✅ '}</span>
          {text.state(on ? text.stateOn : text.stateOff)}
        </p>
        {killSwitch.changedAt ? (
          <p className={mutedText} data-testid="kill-switch-change">
            {text.changedBy(killSwitch.changedBy ?? '—')}{' '}
            {text.changedAt(dateTime(killSwitch.changedAt, timeZone))}
          </p>
        ) : (
          <p className={mutedText} data-testid="kill-switch-change">
            {text.neverChanged}
          </p>
        )}
        {killSwitch.reason ? (
          <p className={cn(bodyText, plainTextClasses)} data-testid="kill-switch-reason">
            {text.reason(killSwitch.reason)}
          </p>
        ) : null}
        {killSwitch.pendingBots > 0 ? (
          <p className={noticeClasses('warning')} data-testid="kill-switch-pending">
            {text.pending(killSwitch.pendingBots)}
          </p>
        ) : null}
        {killSwitch.reconcileNeeded ? (
          <p className={noticeClasses('warning')} data-testid="kill-switch-reconciling">
            {text.reconciling}
          </p>
        ) : null}
        <Button
          type="button"
          ref={opener}
          variant={on ? 'default' : 'destructive'}
          className="w-fit"
          data-testid={on ? 'kill-switch-deactivate' : 'kill-switch-activate'}
          onClick={() => setDialog(on ? 'OFF' : 'ON')}
        >
          {on ? text.deactivate : text.activate}
        </Button>
      </Card>
      {dialog ? (
        <KillSwitchDialog
          target={dialog}
          activeBots={killSwitch.activeBotsToPause ?? 0}
          returnFocusTo={opener.current}
          onClose={() => setDialog(null)}
          onFailure={handled}
          onChanged={(next) => {
            replace({ ...next, activeBotsToPause: killSwitch.activeBotsToPause });
            setDialog(null);
          }}
        />
      ) : null}
    </section>
  );
}
