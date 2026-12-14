import type { PriceChange24h } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Badge } from '@/components/ui/badge';
import { formatChange24h } from '@/features/scanner/change24h-format';
import { cn } from '@/lib/utils';

const text = messages.scanner;

/**
 * 261211-canvas-charts U2 (C2; BR1.6, BR4.1; NFR9.2): the column "24h". A KNOWN change shows the percentage with the
 * sign written besides the color ("▲ +" in --gain, "▼ −" in --loss); a ratio exactly zero shows "0,00%" without an arrow
 * in --text-secondary; UNKNOWN is the neutral badge of the unknown, never 0,00%. Nothing in it takes the focus, so the
 * Tab order of the row does not change. The app decides KNOWN or UNKNOWN only by `status`.
 */
export function Change24hCell({ change, testId }: { change: PriceChange24h; testId: string }) {
  if (change.status !== 'KNOWN') {
    return (
      <span className="inline-flex justify-end" data-testid={testId} data-status="UNKNOWN">
        <Badge variant="neutral">
          <span aria-hidden="true">?</span> {text.unknown}
        </Badge>
      </span>
    );
  }
  const format = formatChange24h(change.ratio);
  if (format === null) {
    return (
      <span className="inline-flex justify-end" data-testid={testId} data-status="UNKNOWN">
        <Badge variant="neutral">
          <span aria-hidden="true">?</span> {text.unknown}
        </Badge>
      </span>
    );
  }
  const shown =
    format.sign > 0
      ? text.change24hUp(format.percent)
      : format.sign < 0
        ? text.change24hDown(format.percent)
        : text.change24hZero(format.percent);
  return (
    <span
      className={cn(
        // 261213-canvas-fidelity U1 (BR1.3): the numbers in JetBrains Mono 500 (font-medium), as on the canvas.
        'inline-flex justify-end font-mono font-medium whitespace-nowrap tabular-nums',
        format.sign > 0 && 'text-gain',
        format.sign < 0 && 'text-loss',
        format.sign === 0 && 'text-text-secondary',
      )}
      data-testid={testId}
      data-status="KNOWN"
      data-sign={format.sign > 0 ? 'up' : format.sign < 0 ? 'down' : 'zero'}
    >
      {shown}
    </span>
  );
}
