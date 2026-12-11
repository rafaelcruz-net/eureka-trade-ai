import { cva, type VariantProps } from 'class-variance-authority';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Badge (contract C3; BR4.2 to BR4.5): a label for display only, with no icon and no text of its own: the text
 * the screen gives says the state, so color is never the only signal. Six variants, each color with one meaning in the
 * whole site, from the --badge-<variant>-fg/bg pairs of theme.css (4.5:1 in both palettes):
 *
 * - `paper`: the simulated mode only; `real`: the real money only;
 * - `success`: something working or done; `warning`: asks for a look, without being an error;
 * - `error`: something went wrong or expired; `neutral` (the default): states without urgency and `unknown` data.
 *
 * `size="highlight"` is the same badge in 16 px with a radius of 8 px, for the highlighted state of a screen.
 *
 * 261210-restyle-v2 U3 (BR1.4): the transitional synonyms of the previous kit (`simulated`, `unknown`, `state`) are
 * gone, now that the screens of the U2 and the OrderStateBadge of the U3 use the six variants; `tsc` refuses any of
 * them, and features/badge-variants.test.ts keeps them out of the screens.
 */
export const badgeVariants = cva(
  'inline-flex w-fit shrink-0 items-center gap-1 whitespace-nowrap font-semibold tracking-[0.01em]',
  {
    variants: {
      variant: {
        paper: 'bg-badge-paper-bg text-badge-paper-fg',
        real: 'bg-badge-real-bg text-badge-real-fg',
        success: 'bg-badge-success-bg text-badge-success-fg',
        warning: 'bg-badge-warning-bg text-badge-warning-fg',
        error: 'bg-badge-error-bg text-badge-error-fg',
        neutral: 'bg-badge-neutral-bg text-badge-neutral-fg',
      },
      size: {
        default: 'rounded-sm px-2 py-0.5 text-xs',
        highlight: 'rounded-[8px] px-3 py-1 text-base',
      },
    },
    defaultVariants: {
      variant: 'neutral',
      size: 'default',
    },
  },
);

export type BadgeVariant = 'paper' | 'real' | 'success' | 'warning' | 'error' | 'neutral';

export type BadgeProps = ComponentProps<'span'> & VariantProps<typeof badgeVariants>;

export function Badge({ className, variant, size, ...props }: BadgeProps) {
  return (
    <span
      data-slot="badge"
      className={cn(badgeVariants({ variant, size }), className)}
      {...props}
    />
  );
}
