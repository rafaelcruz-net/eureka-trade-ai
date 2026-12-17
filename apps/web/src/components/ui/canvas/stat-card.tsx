import type { ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.12, BR3.14, BR3.23; boards WebBot and WebPnl): the card of a big number of the
 * canvas, a file of apps/web only. The surface with the border of the line, radius 20, 20 px of padding and 6 px
 * between its lines: the label (13 px, muted), the value (26 px, 700, -0.02em, tabular numbers, in the color the screen
 * passes: gain, loss or the text, always with the sign in the text) and an optional line below (13 px, muted), the
 * "Período anterior" of the total of the P&L. The grid of the screen places the cards (auto-fit of 220 px, 16 px).
 *
 * The texts come from the screen; no text of its own, no inline style.
 */
export const statGridClasses = 'grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-4';

export function StatCard({
  label,
  value,
  valueClassName,
  extra,
  className,
  testId,
  valueTestId,
  extraTestId,
}: {
  label: ReactNode;
  value: ReactNode;
  /** The color of the value (`text-gain`, `text-loss`); the text color when absent. */
  valueClassName?: string;
  /** The optional line under the value. */
  extra?: ReactNode;
  className?: string;
  testId?: string;
  valueTestId?: string;
  extraTestId?: string;
}) {
  return (
    <div
      data-slot="stat-card"
      data-testid={testId}
      className={cn(
        'flex min-w-0 flex-col gap-1.5 rounded-lg border border-border bg-card p-5 [overflow-wrap:anywhere]',
        className,
      )}
    >
      <span className="text-support text-muted-foreground">{label}</span>
      <span
        data-testid={valueTestId}
        className={cn('text-[1.625rem] font-bold tracking-title tabular-nums', valueClassName)}
      >
        {value}
      </span>
      {extra ? (
        <span data-testid={extraTestId} className="text-support text-muted-foreground">
          {extra}
        </span>
      ) : null}
    </div>
  );
}
