import type { ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U2 (BR2.8; board Main, table "Seus bots"): the state of a bot as a dot of 8 px beside its
 * text, a file of apps/web only. The gain color of the theme for an active bot, the flat trend color for the others;
 * the dot is decorative (aria-hidden) and the text always says the state, so color is never the only signal.
 */
export type StatusDotProps = {
  tone: 'active' | 'idle';
  children: ReactNode;
  className?: string;
  testId?: string;
};

export function StatusDot({ tone, children, className, testId }: StatusDotProps) {
  return (
    <span
      data-slot="status-dot"
      data-tone={tone}
      data-testid={testId}
      className={cn('inline-flex items-center gap-2', className)}
    >
      <span
        aria-hidden="true"
        className={cn(
          'size-2 flex-none rounded-full',
          tone === 'active' ? 'bg-gain' : 'bg-trend-flat',
        )}
      />
      {children}
    </span>
  );
}
