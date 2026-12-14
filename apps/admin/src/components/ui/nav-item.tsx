import type { LucideIcon } from 'lucide-react';
import Link from 'next/link';
import type { MouseEventHandler, ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261213-canvas-fidelity U1 (contracts C3 and C4; BR2.4, BR2.12; artboards WebNav and AdminNav): an item of the main
 * navigation of both apps. The same code in both apps (parity in apps/admin/src/lib/theme/parity.test.ts).
 *
 * - `icon`: a lucide-react icon of 20 px with a stroke of 1.8, before the text, decorative (aria-hidden); the name of
 *   the link is the text of the item, from the catalog of the app (`label`).
 * - `current`: the item of the screen of today, with aria-current="page".
 * - `badge`: the badge at the right of the item ("REAL" beside "Carteira do bot").
 * - `tone`: the color of the active item. `accent` (apps/web, WebNav) is the light blue of --accent; `neutral`
 *   (apps/admin, AdminNav) is --muted with --foreground, so the graphite brand never paints the item.
 * - `testId` and `onClick` keep the data-testid of today and close the side panel when an item is chosen.
 *
 * A target of 44 px, the focus ring of the theme, no text of its own and no style attribute (BR5.1, BR6.3).
 */
export type NavItemProps = {
  href: string;
  icon: LucideIcon;
  label: ReactNode;
  current: boolean;
  badge?: ReactNode;
  tone?: 'accent' | 'neutral';
  testId?: string;
  onClick?: MouseEventHandler<HTMLAnchorElement>;
};

export function NavItem({
  href,
  icon: Icon,
  label,
  current,
  badge,
  tone = 'accent',
  testId,
  onClick,
}: NavItemProps) {
  return (
    <Link
      href={href}
      aria-current={current ? 'page' : undefined}
      data-testid={testId}
      onClick={onClick}
      className={cn(
        'flex min-h-11 items-center gap-3 rounded-md px-3 py-2 text-base font-normal whitespace-nowrap text-text-secondary no-underline transition-colors duration-150 outline-none hover:bg-muted hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background',
        current &&
          tone === 'accent' &&
          'bg-accent font-semibold text-accent-foreground hover:bg-accent hover:text-accent-foreground',
        current && tone === 'neutral' && 'bg-muted font-semibold text-foreground',
      )}
    >
      <Icon aria-hidden="true" className="size-5 shrink-0" strokeWidth={1.8} />
      {label}
      {badge ? (
        <>
          {' '}
          <span className="ml-auto inline-flex">{badge}</span>
        </>
      ) : null}
    </Link>
  );
}
