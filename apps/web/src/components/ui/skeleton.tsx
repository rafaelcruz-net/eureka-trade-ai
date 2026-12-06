import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Skeleton (contract C2; BR1.18): a decorative placeholder shown NEXT TO the role="status" element of today,
 * never in its place. It is hidden from screen readers, has no timer of its own, and its pulse stops with reduced
 * motion (theme.css, BR1.22).
 */
export function Skeleton({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="skeleton"
      aria-hidden="true"
      className={cn('animate-pulse rounded-md bg-muted', className)}
      {...props}
    />
  );
}
