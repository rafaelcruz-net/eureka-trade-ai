import { CircleAlert } from 'lucide-react';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { mutedText } from '@/components/screen-classes';
import type { RealError } from '@/features/real/api';
import { realMessages as text } from '@/features/real/messages';

/**
 * 261113-trading-real-bot U6 (BR8.1, BR8.8, U6-NFR5.1): the error of a part of a REAL screen in text, with the
 * `correlationId` for support and, when given, "Tentar de novo". Never a stack trace, never the console.
 *
 * 261206-frontend-redesign U3 (BR3.3): the destructive Alert of the UI kit with the error icon; the element (div), the
 * role (alert), the texts and the data-testid are those of today.
 *
 * 261216-web-canvas-fidelity U4 (BR4.13): "Tentar de novo" is the secondary pill of the canvas.
 */
export function RealErrorNotice({
  error,
  message,
  onRetry,
  testId,
}: {
  error: RealError;
  /** The text of the part ("Não foi possível carregar…"); the text of the error follows it. */
  message?: string;
  onRetry?: () => void;
  testId: string;
}) {
  return (
    <Alert variant="destructive" role="alert" data-testid={testId}>
      <CircleAlert aria-hidden="true" />
      <AlertDescription className="text-card-foreground">
        {message && <p className="my-0 font-medium">{message}</p>}
        <p className="my-0" data-testid={`${testId}-text`}>
          {error.text}
        </p>
        {error.correlationId && (
          <p className={mutedText} data-testid={`${testId}-correlation`}>
            {text.supportCode(error.correlationId)}
          </p>
        )}
        {onRetry && (
          <button
            type="button"
            className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            onClick={onRetry}
            data-testid={`${testId}-retry`}
          >
            {text.retry}
          </button>
        )}
      </AlertDescription>
    </Alert>
  );
}
