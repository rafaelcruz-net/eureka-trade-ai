import { cva, type VariantProps } from 'class-variance-authority';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Badge (contract C2; BR1.7, BR1.17): a label for display only. The screens give the text and, for `real`
 * and `unknown`, the icon too, so color is never the only signal. No text of its own.
 */
export const badgeVariants = cva(
  'inline-flex w-fit shrink-0 items-center gap-1 whitespace-nowrap rounded-md border px-2 py-0.5 text-xs font-semibold [&>svg]:pointer-events-none [&>svg]:size-3',
  {
    variants: {
      variant: {
        simulated: 'border-muted-foreground bg-transparent text-foreground',
        real: 'border-transparent bg-real text-background',
        unknown: 'border-unknown bg-transparent text-unknown italic',
        state: 'border-border bg-muted text-foreground',
      },
    },
    defaultVariants: {
      variant: 'state',
    },
  },
);

export type BadgeProps = ComponentProps<'span'> & VariantProps<typeof badgeVariants>;

export function Badge({ className, variant, ...props }: BadgeProps) {
  return (
    <span data-slot="badge" className={cn(badgeVariants({ variant }), className)} {...props} />
  );
}
