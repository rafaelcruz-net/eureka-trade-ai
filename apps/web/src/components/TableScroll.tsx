import type { ReactNode } from 'react';

/**
 * 261121-paper-real-unico U1 (NFR6.1, BR9.3): a wide data table scrolls inside its own region, never the page. The
 * region is named for screen readers and reachable by keyboard (Tab, then the arrow keys scroll it), so no column is
 * clipped or out of reach at 360 px.
 */
export function TableScroll({
  label,
  testId,
  children,
}: {
  label: string;
  testId: string;
  children: ReactNode;
}) {
  return (
    <div
      // 261206-frontend-redesign U1 (BR1.23): the same region with the classes of the theme. `relative` makes the region
      // the containing block of an `sr-only` text inside the table (absolute), which otherwise escaped the scroll and
      // widened the page at 360 px (U2, /conta).
      className="table-scroll relative max-w-full overflow-x-auto rounded-lg border border-border outline-none focus-visible:ring-2 focus-visible:ring-ring"
      role="region"
      aria-label={label}
      tabIndex={0}
      data-testid={testId}
    >
      {children}
    </div>
  );
}
