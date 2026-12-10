import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * The look of a text field, shared by Input and the native controls (BR1.8): border of 3:1 and the focus ring.
 * 261210-restyle-v2 U1 (BR5.3, BR5.4): the field of the canvas, 44 px high with a radius of 12 px.
 */
export const fieldClasses =
  'h-11 w-full min-w-0 rounded-md border border-input bg-card px-3.5 py-1 text-sm text-foreground transition-colors duration-150 outline-none placeholder:text-muted-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-60 aria-invalid:border-destructive';

/** shadcn/ui Input (contract C2; BR1.7): the native <input> with the classes of the theme. */
export function Input({ className, type, ...props }: ComponentProps<'input'>) {
  return <input type={type} data-slot="input" className={cn(fieldClasses, className)} {...props} />;
}
