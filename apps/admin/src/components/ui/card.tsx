import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Card (contract C2; BR1.7): the surface of a block of content. A card never grows past its column (min-w-0)
 * and a long value wraps inside it (BR1.23). No text of its own.
 *
 * 261210-restyle-v2 U1 (BR5.3; US1.5): the card of the canvas: radius of 20 px, a border of 1 px and no shadow.
 */
export const cardClasses =
  'flex min-w-0 flex-col gap-4 rounded-lg border border-border bg-card p-5 text-card-foreground shadow-none [overflow-wrap:anywhere] md:p-6';

export function Card({ className, ...props }: ComponentProps<'div'>) {
  return <div data-slot="card" className={cn(cardClasses, className)} {...props} />;
}

/** The same card as a <section>, for a card that is a named region of its screen (aria-labelledby its title). */
export function CardSection({ className, ...props }: ComponentProps<'section'>) {
  return <section data-slot="card" className={cn(cardClasses, className)} {...props} />;
}

export function CardHeader({ className, ...props }: ComponentProps<'div'>) {
  return <div data-slot="card-header" className={cn('grid gap-1', className)} {...props} />;
}

export function CardTitle({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="card-title"
      className={cn('text-lg font-semibold leading-7', className)}
      {...props}
    />
  );
}

export function CardDescription({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="card-description"
      className={cn('text-sm text-muted-foreground', className)}
      {...props}
    />
  );
}

export function CardContent({ className, ...props }: ComponentProps<'div'>) {
  return <div data-slot="card-content" className={cn('grid gap-3', className)} {...props} />;
}

export function CardFooter({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div data-slot="card-footer" className={cn('flex items-center gap-2', className)} {...props} />
  );
}
