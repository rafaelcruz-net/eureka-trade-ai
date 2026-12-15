'use client';

import { useCallback, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  bodyText,
  fieldClasses,
  fieldErrorText,
  mutedText,
  plainTextClasses,
  sectionTitleClasses,
  textareaClasses,
} from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
import { Label } from '@/components/ui/label';
import { useApi } from '@/lib/api/ApiProvider';
import { KILL_SWITCH_BADGE_SIZE, killSwitchVariant } from '@/lib/status-variants';
import { cn } from '@/lib/utils';
import type { RealAdminKillSwitch } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { useAdminAction } from '@/features/real/hooks/useAdminAction';
import { useAdminLoad } from '@/features/real/hooks/useAdminLoad';
import { adminRealMessages as text } from '@/features/real/messages';
import {
  AdminActionDialog,
  reasonLength,
  reasonProblem,
} from '@/features/real/components/AdminActionDialog';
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
  // 261213-canvas-fidelity U5 (Q10 A; BR10.6; NFR15.4): the reason is typed on the screen and checked before the
  // confirmation; it never goes to the browser storage and is cleared only after a change that worked.
  const [reason, setReason] = useState('');
  const [shownError, setShownError] = useState<string | null>(null);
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
      {/* 261213-canvas-fidelity U5 (BR10.6; artboard AdminRealKill): the sentence that sets it apart from the PAPER
          one, the card of the state and the card "O que muda" with the effects and the reason, before the button. */}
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
        <div className="grid max-w-2xl min-w-0 gap-4">
          <CardSection aria-label={copy.stateLabel}>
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
              <span>· {active ? copy.onEffect : copy.offState}</span>
            </p>
            {active && shown.activatedAt && (
              <p className={mutedText}>{copy.since(dateTime(shown.activatedAt, zone))}</p>
            )}
            {shown.reason && <p className={cn(bodyText, plainTextClasses)}>{shown.reason}</p>}
            {typeof shown.cancelledOrders === 'number' && shown.cancelledOrders > 0 && (
              <p className={bodyText}>{copy.cancelled(shown.cancelledOrders)}</p>
            )}
          </CardSection>
          <CardSection aria-label={copy.effectLabel}>
            <h2 className={sectionTitleClasses}>{copy.whatChanges}</h2>
            <ul className="my-0 grid list-none gap-1 p-0 text-sm">
              <li>
                <strong>{copy.onLine.slice(0, copy.onLine.indexOf(':') + 1)}</strong>
                {copy.onLine.slice(copy.onLine.indexOf(':') + 1)}
              </li>
              <li>
                <strong>{copy.offLine.slice(0, copy.offLine.indexOf(':') + 1)}</strong>
                {copy.offLine.slice(copy.offLine.indexOf(':') + 1)}
              </li>
            </ul>
            <div className={fieldClasses}>
              <Label htmlFor="admin-real-kill-switch-reason">{text.reason.label}</Label>
              <textarea
                id="admin-real-kill-switch-reason"
                rows={3}
                className={textareaClasses}
                value={reason}
                aria-invalid={shownError ? true : undefined}
                aria-describedby={
                  shownError
                    ? 'admin-real-kill-switch-reason-count admin-real-kill-switch-reason-error'
                    : 'admin-real-kill-switch-reason-count'
                }
                data-testid="admin-real-kill-switch-reason"
                onChange={(event) => {
                  setReason(event.target.value);
                  setShownError(null);
                }}
              />
              <span id="admin-real-kill-switch-reason-count" className={mutedText}>
                {text.reason.count(reasonLength(reason))}
              </span>
              {shownError ? (
                <p
                  id="admin-real-kill-switch-reason-error"
                  role="alert"
                  className={fieldErrorText}
                  data-testid="admin-real-kill-switch-reason-error"
                >
                  {shownError}
                </p>
              ) : null}
            </div>
            <Button
              ref={opener}
              type="button"
              variant={active ? 'default' : 'destructive'}
              className="w-fit"
              onClick={() => {
                const problem = reasonProblem(reason);
                if (problem) {
                  setShownError(problem);
                  return;
                }
                setShownError(null);
                setOpen(true);
              }}
              data-testid="admin-real-kill-switch-toggle"
            >
              {active ? copy.deactivate : copy.activate}
            </Button>
          </CardSection>
        </div>
      )}
      {open && (
        <AdminActionDialog
          title={active ? copy.deactivateTitle : copy.activateTitle}
          effect={active ? copy.offEffect : copy.onEffect}
          testId="admin-real-kill-switch-dialog"
          state={change.state}
          returnFocusTo={opener.current}
          reasonText={reason}
          onClose={() => {
            change.reset();
            setOpen(false);
          }}
          onSubmit={(trimmed) =>
            void change.submit({ reason: trimmed, activate: !active }).then((result) => {
              if (result) {
                setCurrent(result);
                setOpen(false);
                setReason('');
              }
            })
          }
        />
      )}
    </RealSection>
  );
}
