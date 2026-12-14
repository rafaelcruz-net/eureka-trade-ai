import { messages } from '@/lib/i18n/messages';
import type { PnlAmount } from '@/lib/api/guest-api';
import { signedText, signOf } from '@/features/pnl/decimal';
import { signColorClasses, unknownBadgeClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';

const text = messages.pnl;

/** A signed USDC amount: sign, digits and a word, so color is never the only signal (BR10.1, accessibility). */
export function SignedValue({ value, testId }: { value: string; testId: string }) {
  const sign = signOf(value);
  const word = sign === 'gain' ? text.gain : sign === 'loss' ? text.loss : text.zero;
  return (
    // 261206-frontend-redesign U2 (BR2.8): the color of the theme for the sign, with the sign and the word in text.
    // 261210-restyle-v2 U2 (W8): the digits in JetBrains Mono (font-mono), the word in the text font.
    // 261213-canvas-fidelity U1 (BR1.3): the digits in JetBrains Mono 500 (font-medium), as on the canvas.
    <span
      className={cn('font-mono font-medium tabular-nums', signColorClasses(sign))}
      data-testid={testId}
      data-sign={sign}
    >
      {signedText(value)}{' '}
      <span className="font-sans font-normal text-muted-foreground">({word})</span>
    </span>
  );
}

/** A P&L amount: the signed value, or "unknown" with its reason; never a zero standing for an unknown (BR6.3). */
export function PnlAmountView({ amount, testId }: { amount: PnlAmount; testId: string }) {
  if (amount.status === 'UNKNOWN') {
    // 261210-restyle-v2 U2 (BR4.1, BR1.3): the neutral badge with the same test id, data-status and text (the reason
    // included), wrapping a long reason at 360 px; never a zero.
    return (
      <Badge
        variant="neutral"
        className={unknownBadgeClasses}
        data-testid={testId}
        data-status="UNKNOWN"
      >
        {text.unknown} ({text.unknownReason[amount.reason] ?? amount.reason})
      </Badge>
    );
  }
  return <SignedValue value={amount.value} testId={testId} />;
}
