import { Pause } from 'lucide-react';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { realMessages as text } from '@/features/real/messages';

/** BR8.3: the text of a paused reason; an unknown reason is "REAL pausado". */
export function pausedText(reason: string): string {
  return text.paused.reasons[reason] ?? text.paused.title;
}

/**
 * 261113-trading-real-bot U6 (BR8.3, AC2.2, mockups R2 "REAL pausado"): the banner of a paused REAL with its reason in
 * text and the reminder that the withdrawal stays available. Nothing is shown when the REAL is not paused.
 *
 * 261206-frontend-redesign U3 (BR3.3): the pause icon and the same two lines; the element (div) and the role (status)
 * are those of today.
 *
 * 261216-web-canvas-fidelity U4 (BR4.12; NFR3.5): the warning notice of the canvas (`CanvasNotice`, a file of apps/web
 * only) in place of the Alert of the kit shared with apps/admin; the icon is decorative (aria-hidden) next to the text,
 * the role and the data-testid stay.
 */
export function PauseBanner({ reason }: { reason: string }) {
  if (reason === 'NONE' || reason === '') {
    return null;
  }
  return (
    <CanvasNotice variant="warning" icon={Pause} role="status" data-testid="real-pause-banner">
      <p className="font-semibold">{pausedText(reason)}</p>
      <p>{text.paused.withdrawStill}</p>
    </CanvasNotice>
  );
}
