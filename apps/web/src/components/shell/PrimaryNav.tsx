'use client';

import { Bot, ChartLine, House, Search, User, Wallet, type LucideIcon } from 'lucide-react';
import { navMessages } from '@/features/dashboard/messages';
import { RealBadge } from '@/features/real/components/RealBadge';
import { realMessages } from '@/features/real/messages';
import { NavItem } from '@/components/ui/nav-item';

/**
 * The item of the main navigation a screen belongs to (S4 wizard and S5 bot screen belong to "Bots PAPER"). 261113-
 * trading-real-bot U6: the screens of the REAL belong to "Carteira do bot".
 */
export type ShellSection = 'dashboard' | 'scanner' | 'bots' | 'pnl' | 'account' | 'real';

/** 261213-canvas-fidelity U1 (BR2.4; artboard WebNav): each item has the lucide-react icon of the canvas. */
export const NAV_ITEMS: ReadonlyArray<{ section: ShellSection; href: string; icon: LucideIcon }> = [
  { section: 'dashboard', href: '/', icon: House },
  { section: 'scanner', href: '/scanner', icon: Search },
  { section: 'bots', href: '/bots', icon: Bot },
  { section: 'pnl', href: '/pnl', icon: ChartLine },
  { section: 'account', href: '/conta', icon: User },
];

/**
 * U6 (BR1.1): "Carteira do bot" with the REAL label. 261216-web-canvas-fidelity U1 (BR1.7; Q2 of the functional design,
 * decision of the founder; WebNav): the item is always in the menu, as in the canvas; without the REAL available the
 * screen of the REAL says "O REAL ainda não está disponível" and opens no path of operation.
 */
export const REAL_NAV_ITEM = { section: 'real' as const, href: '/real', icon: Wallet };

/** The six items of WebNav, in the order of the board: the bot wallet before "Conta". */
export const ALL_NAV_ITEMS = [...NAV_ITEMS.slice(0, 4), REAL_NAV_ITEM, ...NAV_ITEMS.slice(4)];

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
  const items = ALL_NAV_ITEMS;
  return (
    <nav
      aria-label={navMessages.label}
      className="app-nav"
      data-testid={inPanel ? undefined : 'app-primary-nav'}
    >
      <ul className="m-0 flex list-none flex-col gap-1 p-0">
        {items.map((item) => (
          <li key={item.section}>
            {/* 261213-canvas-fidelity U1 (BR2.4, BR2.5): the NavItem of the kit, with the icon of the canvas. */}
            <NavItem
              href={item.href}
              icon={item.icon}
              current={item.section === current}
              testId={inPanel ? undefined : `app-nav-${item.section}-link`}
              onClick={onNavigate}
              label={
                item.section === 'real' ? realMessages.navItem : navMessages.items[item.section]
              }
              badge={
                item.section === 'real' ? (
                  <RealBadge testId={inPanel ? 'app-nav-real-badge-panel' : 'app-nav-real-badge'} />
                ) : undefined
              }
            />
          </li>
        ))}
      </ul>
    </nav>
  );
}
