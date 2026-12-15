'use client';

import { useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  bodyText,
  mutedText,
  noticeClasses,
  pageClasses,
  plainTextClasses,
} from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
import { KILL_SWITCH_BADGE_SIZE, killSwitchVariant } from '@/lib/status-variants';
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
      {/* 261210-restyle-v2 U4 (BR3.3; Q1; artboard AdminKillSwitch): the state in the highlight badge, error while on
          and success while off, with the text of today ("Estado: ACIONADO" / "Estado: DESLIGADO"). The "🛑" and "✅"
          of today leave: no test nor spec reads them and the badge says the state in text (security-design.md). */}
      {/* 261213-canvas-fidelity U5 (BR8.1; artboard AdminKillSwitch): the card is a section named "Estado do kill
          switch", and the whole text of the state ("Estado: DESLIGADO" / "Estado: ACIONADO") is in the badge. */}
      <CardSection aria-label={text.stateLabel} className="max-w-2xl">
        <p className="my-0 flex flex-wrap items-center gap-2" data-testid="kill-switch-state">
          <Badge
            variant={killSwitchVariant(on)}
            size={KILL_SWITCH_BADGE_SIZE}
            data-testid="kill-switch-state-badge"
          >
            {text.state(on ? text.stateOn : text.stateOff)}
          </Badge>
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
      </CardSection>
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
