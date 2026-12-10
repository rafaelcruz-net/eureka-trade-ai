'use client';

import Link from 'next/link';
import { navMessages } from '@/features/dashboard/messages';
import { RealBadge } from '@/features/real/components/RealBadge';
import { realMessages } from '@/features/real/messages';
import { useSessionReal } from '@/features/real/session-real';
import { cn } from '@/lib/utils';

/**
 * The item of the main navigation a screen belongs to (S4 wizard and S5 bot screen belong to "Bots PAPER"). 261113-
 * trading-real-bot U6: the screens of the REAL belong to "Carteira do bot".
 */
export type ShellSection = 'dashboard' | 'scanner' | 'bots' | 'pnl' | 'account' | 'real';

export const NAV_ITEMS: ReadonlyArray<{ section: ShellSection; href: string }> = [
  { section: 'dashboard', href: '/' },
  { section: 'scanner', href: '/scanner' },
  { section: 'bots', href: '/bots' },
  { section: 'pnl', href: '/pnl' },
  { section: 'account', href: '/conta' },
];

/** U6 (BR1.1): "Carteira do bot" with the REAL label, only while the REAL is on in the server. */
export const REAL_NAV_ITEM = { section: 'real' as const, href: '/real' };

/**
 * "Navegação principal" (BR6.1, BR6.2; mockups "navegação principal"): Painel, Scanner, Bots PAPER, P&L PAPER and
 * Conta, in this order, with `aria-current="page"` on the item of the current screen. U6 (BR1.1, BR7.1): "Carteira do
 * bot" with the REAL label before "Conta", only with the REAL on.
 *
 * 261206-frontend-redesign U1 (C4; BR1.11, BR1.13): the same items in a vertical list, in the sidebar from 1280 px and
 * in the side panel below it. The copy inside the panel (`inPanel`) exists only while the panel is open and carries no
 * data-testid, so every test id of today stays unique; choosing an item there closes the panel (`onNavigate`).
 *
 * 261210-restyle-v2 U1 (BR5.1; US1.5): the items of the canvas (44 px, radius of 12 px), the active one in the light
 * blue of --accent with its text in --accent-foreground; the item of the bot wallet keeps the REAL badge.
 */
export function PrimaryNav({
  current,
  inPanel = false,
  onNavigate,
}: {
  current: ShellSection;
  inPanel?: boolean;
  onNavigate?: () => void;
}) {
  const real = useSessionReal();
  const items = real?.available
    ? [...NAV_ITEMS.slice(0, 4), REAL_NAV_ITEM, ...NAV_ITEMS.slice(4)]
    : NAV_ITEMS;
  return (
    <nav
      aria-label={navMessages.label}
      className="app-nav"
      data-testid={inPanel ? undefined : 'app-primary-nav'}
    >
      <ul className="m-0 flex list-none flex-col gap-1 p-0">
        {items.map((item) => {
          const active = item.section === current;
          return (
            <li key={item.section}>
              <Link
                href={item.href}
                aria-current={active ? 'page' : undefined}
                data-testid={inPanel ? undefined : `app-nav-${item.section}-link`}
                onClick={onNavigate}
                className={cn(
                  'flex min-h-11 items-center gap-3 rounded-md px-3 py-2 text-[0.9375rem] font-normal text-text-secondary no-underline transition-colors duration-150 outline-none hover:bg-muted hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-sidebar',
                  active &&
                    'bg-accent font-semibold text-accent-foreground hover:bg-accent hover:text-accent-foreground',
                )}
              >
                {item.section === 'real' ? (
                  <>
                    {realMessages.navItem}{' '}
                    <RealBadge
                      testId={inPanel ? 'app-nav-real-badge-panel' : 'app-nav-real-badge'}
                    />
                  </>
                ) : (
                  navMessages.items[item.section]
                )}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
