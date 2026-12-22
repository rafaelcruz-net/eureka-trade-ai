import { cn } from '@/lib/utils';

/**
 * 261221-site-comercial U1: the pills of the canvas of the site (buttons and links with the look of a button), at least
 * 44 px high and never underlined. Each control adds its padding and its size.
 */
const BASE =
  'inline-flex items-center justify-center rounded-full no-underline whitespace-nowrap cursor-pointer disabled:cursor-not-allowed';

export function primaryPill(className?: string): string {
  return cn(BASE, 'bg-primary font-bold text-primary-foreground', className);
}

export function outlinePill(className?: string): string {
  return cn(BASE, 'border border-btn-border bg-card font-semibold text-foreground', className);
}
