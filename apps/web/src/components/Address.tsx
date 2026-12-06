import { abbreviateMint } from '@/lib/format/format';
import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U1 (BR1.4): a wallet or token address in JetBrains Mono, shortened in the middle by the
 * formatter of today (4 + 4 characters), with the full value in the title. Display only.
 */
export function Address({
  value,
  testId,
  className,
}: {
  value: string;
  testId?: string;
  className?: string;
}) {
  return (
    <span className={cn('font-mono', className)} title={value} data-testid={testId}>
      {abbreviateMint(value)}
    </span>
  );
}
