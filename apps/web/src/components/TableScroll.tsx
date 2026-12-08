import type { ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261121-paper-real-unico U1 (NFR6.1, BR9.3): a wide data table scrolls inside its own region, never the page. The
 * region is named for screen readers and reachable by keyboard (Tab, then the arrow keys scroll it), so no column is
 * clipped or out of reach at 360 px.
 *
 * 261206-frontend-redesign U3 (BR3.7, BR3.10): the old class name `table-scroll` left with legacy.css; the region is
 * marked by `data-slot="table-scroll"`, like the parts of the UI kit. `className` adds the classes of a screen (the
 * orders of the REAL hide the region below 768 px, where their cards take its place).
 */
export function TableScroll({
  label,
  testId,
  className,
  children,
}: {
  label: string;
  testId: string;
  className?: string;
  children: ReactNode;
}) {
  return (
    <div
      // 261206-frontend-redesign U1 (BR1.23): the same region with the classes of the theme. `relative` makes the region
      // the containing block of an `sr-only` text inside the table (absolute), which otherwise escaped the scroll and
      // widened the page at 360 px (U2, /conta).
      data-slot="table-scroll"
      className={cn(
        'relative max-w-full overflow-x-auto rounded-lg border border-border outline-none focus-visible:ring-2 focus-visible:ring-ring',
        className,
      )}
      role="region"
      aria-label={label}
      tabIndex={0}
      data-testid={testId}
    >
      {children}
    </div>
  );
}
