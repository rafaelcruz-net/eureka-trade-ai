'use client';

import { useCallback, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import { bodyText, mutedText, plainTextClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { useApi } from '@/lib/api/ApiProvider';
import { KILL_SWITCH_BADGE_SIZE, killSwitchVariant } from '@/lib/status-variants';
import { cn } from '@/lib/utils';
import type { RealAdminKillSwitch } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { useAdminAction } from '@/features/real/hooks/useAdminAction';
import { useAdminLoad } from '@/features/real/hooks/useAdminLoad';
import { adminRealMessages as text } from '@/features/real/messages';
import { AdminActionDialog } from '@/features/real/components/AdminActionDialog';
import { RealLoadError, RealSection } from '@/features/real/components/RealSection';

const copy = text.killSwitch;

/**
 * 261113-trading-real-bot U6, A1 `/real/kill-switch` (US8.1; BR9.2, BR9.4; S35): the kill switch of the bot wallets on
 * its own screen titled "Kill switch REAL", apart from the page `kill-switch` of the PAPER. On, it says "Novas ordens
 * REAL bloqueadas para todos; saques liberados". Switching it on or off asks the reason and the confirmation.
 */
export function RealKillSwitchScreen({ timeZone }: { timeZone?: string }) {
  const api = useApi();
  const zone = timeZone ?? browserTimeZone();
  const { load, reload } = useAdminLoad(useCallback(() => api.getRealKillSwitch(), [api]));
  const [current, setCurrent] = useState<RealAdminKillSwitch | null>(null);
  const [open, setOpen] = useState(false);
  const opener = useRef<HTMLButtonElement>(null);
  const shown = current ?? (load.kind === 'ready' ? load.data : null);
  const active = Boolean(shown?.active);
  const change = useAdminAction(
    (body: { reason: string; activate: boolean }, key: string) =>
      body.activate
        ? api.activateRealKillSwitch({ reason: body.reason }, key)
        : api.deactivateRealKillSwitch({ reason: body.reason }, key),
    api.newKey,
  );

  return (
    <RealSection title={copy.title} testId="admin-real-kill-switch">
      <p className={mutedText}>{copy.separate}</p>
      {load.kind === 'loading' && !shown && (
        <LoadingState testId="admin-real-kill-switch-loading">{text.loading}</LoadingState>
      )}
      {load.kind === 'error' && !shown && (
        <RealLoadError
          error={load.error}
          message={copy.error}
          onRetry={reload}
          testId="admin-real-kill-switch-error"
        />
      )}
      {shown && (
        // 261206-frontend-redesign U4 (BR4.12; AC4.3.1): the state in text (and icon) at the top of a Card with the side
        // of its tone; today's confirmation dialog, without a new step.
        // 261210-restyle-v2 U4 (BR3.3; Q1; artboard AdminRealKillSwitch): the highlight badge wraps only the word of the
        // state, error while on and success while off, inside the same admin-real-kill-switch-state with the effect. The
        // "⛔" and "○" of today leave: no test nor spec reads them and the badge says the state in text.
        <Card className="max-w-2xl">
          <p
            role="status"
            className="my-0 flex flex-wrap items-center gap-x-2 gap-y-1 text-lg font-semibold"
            data-testid="admin-real-kill-switch-state"
          >
            <Badge
              variant={killSwitchVariant(active)}
              size={KILL_SWITCH_BADGE_SIZE}
              data-testid="admin-real-kill-switch-badge"
            >
              {active ? copy.on : copy.off}
            </Badge>{' '}
            <span>· {active ? copy.onEffect : copy.offEffect}</span>
          </p>
          {active && shown.activatedAt && (
            <p className={mutedText}>{copy.since(dateTime(shown.activatedAt, zone))}</p>
          )}
          {shown.reason && <p className={cn(bodyText, plainTextClasses)}>{shown.reason}</p>}
          {typeof shown.cancelledOrders === 'number' && shown.cancelledOrders > 0 && (
            <p className={bodyText}>{copy.cancelled(shown.cancelledOrders)}</p>
          )}
          <Button
            ref={opener}
            type="button"
            variant={active ? 'default' : 'destructive'}
            className="w-fit"
            onClick={() => setOpen(true)}
            data-testid="admin-real-kill-switch-toggle"
          >
            {active ? copy.deactivate : copy.activate}
          </Button>
        </Card>
      )}
      {open && (
        <AdminActionDialog
          title={active ? copy.deactivateTitle : copy.activateTitle}
          effect={active ? copy.offEffect : copy.onEffect}
          testId="admin-real-kill-switch-dialog"
          state={change.state}
          returnFocusTo={opener.current}
          onClose={() => {
            change.reset();
            setOpen(false);
          }}
          onSubmit={(reason) =>
            void change.submit({ reason, activate: !active }).then((result) => {
              if (result) {
                setCurrent(result);
                setOpen(false);
              }
            })
          }
        />
      )}
    </RealSection>
  );
}
