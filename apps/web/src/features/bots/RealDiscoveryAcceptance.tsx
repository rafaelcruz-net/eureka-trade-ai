'use client';

import { ApiError } from '@/lib/api/client';
import { mutedText, noticeClasses } from '@/components/screen-classes';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;

/** The code of the API when a REAL bot in discovery is written without the acceptance (U3, BR1.1, BR1.2). */
export const ACCEPTANCE_REQUIRED = 'REAL_DISCOVERY_ACCEPTANCE_REQUIRED';

/** BR3.4: the warning and the box appear only for a REAL bot with "Descoberta automática" (the default filter). */
export function realDiscoveryAsked(market: string | undefined, kind: string | undefined): boolean {
  return market === 'REAL' && kind === 'DISCOVERY';
}

/** Whether a failure is the 422 of a missing acceptance (BR3.2). */
export function isAcceptanceRequired(failure: unknown): boolean {
  return failure instanceof ApiError && failure.code === ACCEPTANCE_REQUIRED;
}

/** The id of the reason linked to the button that stays disabled until the box is checked (BR3.1). */
export function acceptanceReasonId(idPrefix: string): string {
  return `${idPrefix}-real-accept-reason`;
}

/**
 * 261201-bot-delete-discovery U3 (M3, M10; BR3.1 to BR3.5): the fixed warning in the current alert box (amber border
 * and the "!" icon) and the mandatory box, never checked when it appears; the screen unchecks it whenever the choice
 * changes. While unchecked, the reason is written below and linked to the button by `aria-describedby`. The text wraps,
 * so nothing scrolls sideways at 360 px.
 */
export function RealDiscoveryAcceptance({
  idPrefix,
  accepted,
  onChange,
}: {
  idPrefix: string;
  accepted: boolean;
  onChange: (accepted: boolean) => void;
}) {
  const boxId = `${idPrefix}-real-accept`;
  return (
    <div className="grid gap-2" data-testid={`${idPrefix}-real-acceptance`}>
      <p className={noticeClasses('warning', 'block')} data-testid={`${idPrefix}-real-warning`}>
        <span aria-hidden="true">! </span>
        {text.realWarning}
      </p>
      <p className="my-0 flex items-center gap-2 text-sm">
        <input
          id={boxId}
          type="checkbox"
          checked={accepted}
          data-testid={boxId}
          className={nativeControlClasses.checkbox}
          onChange={(event) => onChange(event.target.checked)}
        />{' '}
        <label htmlFor={boxId}>{text.realAccept}</label>
      </p>
      {!accepted && (
        <p
          id={acceptanceReasonId(idPrefix)}
          className={mutedText}
          data-testid={`${idPrefix}-real-accept-reason`}
        >
          {text.realAcceptNeeded}
        </p>
      )}
    </div>
  );
}
