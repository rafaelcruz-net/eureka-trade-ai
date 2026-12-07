import type { ReactNode } from 'react';

/**
 * 261201-bot-delete-discovery U5 (BR6.5, NFR6.1; project.md Code Style), in the design of the `TableScroll` of the guest
 * app: a wide data table scrolls inside its own region, never the page. The region is named for screen readers and
 * reachable by keyboard (Tab, then the arrow keys scroll it), so no column is clipped or out of reach at 360 px.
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
      // 261206-frontend-redesign U4 (BR4.10): the same region with the classes of the theme, as in apps/web. `relative`
      // makes the region the containing block of an `sr-only` text inside the table (absolute), which otherwise escaped
      // the scroll and widened the page at 360 px (defect D-U2-1 of the web). A long list scrolls inside the region up to
      // 70% of the screen height, and the header of its table stays fixed while it scrolls (BR4.10: `sticky top-0` on
      // the thead of each dense table, denseTableClasses).
      className="relative max-h-[70dvh] max-w-full overflow-x-auto overflow-y-auto rounded-lg border border-border outline-none focus-visible:ring-2 focus-visible:ring-ring"
      role="region"
      aria-label={label}
      tabIndex={0}
      data-testid={testId}
    >
      {children}
    </div>
  );
}
