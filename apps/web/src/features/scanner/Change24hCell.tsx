import type { PriceChange24h } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { formatChange24h } from '@/features/scanner/change24h-format';
import { cn } from '@/lib/utils';

const text = messages.scanner;

/**
 * 261211-canvas-charts U2 (C2; BR1.6, BR4.1; NFR9.2): the column "24h". A KNOWN change shows the percentage with the
 * sign written besides the color ("▲" in --gain, "▼" in --loss); a ratio exactly zero shows "0,0%" without an arrow in
 * --text-secondary; UNKNOWN is never 0%. Nothing in it takes the focus, so the Tab order of the row does not change. The
 * app decides KNOWN or UNKNOWN only by `status`.
 *
 * 261216-web-canvas-fidelity U2 (BR2.12; boards Main and Scanner): the writing of the boards - one decimal ("▲ 12,4%"),
 * mono 13 px 500; the unknown is a quiet text ("desconhecido" in the table, "sem dado" in the card "Do scanner"), never
 * a badge nor a zero.
 */
export function Change24hCell({
  change,
  testId,
  unknownText = text.unknown,
}: {
  change: PriceChange24h;
  testId: string;
  unknownText?: string;
}) {
  const format = change.status === 'KNOWN' ? formatChange24h(change.ratio, 1) : null;
  if (format === null) {
    return (
      <span className="text-muted-foreground" data-testid={testId} data-status="UNKNOWN">
        {unknownText}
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
        'font-mono font-medium whitespace-nowrap tabular-nums',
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
