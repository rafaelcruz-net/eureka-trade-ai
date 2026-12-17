'use client';

import { CircleAlert } from 'lucide-react';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { dashboardMessages as text } from '@/features/dashboard/messages';

/**
 * The error of ONE card (BR1.2, CT-UX-3): what happened, that the rest of the screen still works, and "Tentar de
 * novo", which repeats only the calls of that card.
 *
 * 261206-frontend-redesign U1 (BR1.18): the same element, role, text and test ids in a destructive Alert; no
 * correlationId is added.
 */
export function CardError({
  card,
  message,
  onRetry,
}: {
  // 261211-canvas-charts U1 (BR5.3): the card of the chart of the P&L PAPER has its own error.
  // 261213-canvas-fidelity U2 (BR5.3): the card "Do scanner" has its own error too.
  // 261216-web-canvas-fidelity U2 (BR2.7): each balance card has its own error too.
  card: 'bots' | 'pnl' | 'chart' | 'scanner' | 'balance-paper' | 'balance-real';
  message: string;
  onRetry: () => void;
}) {
  return (
    <Alert role="alert" variant="destructive" data-testid={`dashboard-card-error-${card}`}>
      <CircleAlert aria-hidden="true" />
      <AlertDescription className="text-foreground">
        <p className="m-0">{message}</p>
        <Button
          type="button"
          variant="outline"
          size="sm"
          data-testid={`dashboard-card-retry-${card}`}
          onClick={onRetry}
        >
          {text.retry}
        </Button>
      </AlertDescription>
    </Alert>
  );
}
