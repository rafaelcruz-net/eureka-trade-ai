'use client';

import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { messages } from '@/lib/i18n/messages';
import { useKillSwitch } from '@/features/layout/KillSwitchContext';

/**
 * BR7.1, BR2.3: on every administrative screen while the kill switch is ON, "Kill switch ACIONADO" in text and icon
 * (never only color), plus the pending bots and the reconciliation in progress when there are any.
 *
 * 261206-frontend-redesign U4 (BR4.7, BR4.12): the same element (role="status", the same data-testid and texts) as an
 * Alert of the UI kit above the content, with the red side of the destructive tone; the state stays in text.
 */
export function KillSwitchBanner() {
  const { killSwitch } = useKillSwitch();
  if (!killSwitch || killSwitch.state !== 'ON') {
    return null;
  }
  const details = killSwitch.pendingBots > 0 || killSwitch.reconcileNeeded;
  return (
    <div className="mx-auto w-full max-w-[75rem] px-4 pt-4 md:px-6">
      <Alert role="status" variant="destructive" data-testid="kill-switch-banner">
        <AlertTitle>
          <span aria-hidden="true">🛑 </span>
          {messages.banner.on}
        </AlertTitle>
        {details ? (
          <AlertDescription className="text-card-foreground">
            {killSwitch.pendingBots > 0 ? (
              <p className="my-0" data-testid="kill-switch-banner-pending">
                {messages.banner.pending(killSwitch.pendingBots)}
              </p>
            ) : null}
            {killSwitch.reconcileNeeded ? (
              <p className="my-0" data-testid="kill-switch-banner-reconciling">
                {messages.banner.reconciling}
              </p>
            ) : null}
          </AlertDescription>
        ) : null}
      </Alert>
    </div>
  );
}
