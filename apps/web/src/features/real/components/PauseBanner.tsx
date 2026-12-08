import { Pause } from 'lucide-react';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { realMessages as text } from '@/features/real/messages';

/** BR8.3: the text of a paused reason; an unknown reason is "REAL pausado". */
export function pausedText(reason: string): string {
  return text.paused.reasons[reason] ?? text.paused.title;
}

/**
 * 261113-trading-real-bot U6 (BR8.3, AC2.2, mockups R2 "REAL pausado"): the banner of a paused REAL with its reason in
 * text and the reminder that the withdrawal stays available. Nothing is shown when the REAL is not paused.
 *
 * 261206-frontend-redesign U3 (BR3.3): the warning Alert of the UI kit, with the pause icon and the same two lines; the
 * element (div) and the role (status) are those of today.
 */
export function PauseBanner({ reason }: { reason: string }) {
  if (reason === 'NONE' || reason === '') {
    return null;
  }
  return (
    <Alert variant="warning" role="status" data-testid="real-pause-banner">
      <Pause aria-hidden="true" />
      <AlertDescription className="text-card-foreground">
        <p className="my-0 font-medium">{pausedText(reason)}</p>
        <p className="my-0">{text.paused.withdrawStill}</p>
      </AlertDescription>
    </Alert>
  );
}
