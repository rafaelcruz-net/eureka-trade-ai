'use client';

import {
  Activity,
  FileText,
  Filter,
  Mail,
  MessageSquare,
  Power,
  Target,
  Wallet,
  type LucideIcon,
} from 'lucide-react';
import Link from 'next/link';
import * as navigation from 'next/navigation';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';

const text = messages.app;

/**
 * The items of the administration, in the order of today (BR7.1, BR1.6; 261113-trading-real-bot U6 BR9.4: "REAL" is
 * apart from "Kill switch", which is the one of the PAPER; 261201-bot-delete-discovery U5: the default filter and the
 * goals of the beta). 261210-restyle-v2 U4 (BR4.2): each item has the icon of the artboard AdminNav, decorative only.
 */
export const ADMIN_NAV_ITEMS: ReadonlyArray<{
  href: string;
  label: string;
  testId: string;
  icon: LucideIcon;
}> = [
  { href: '/', label: text.status, testId: 'admin-nav-status', icon: Activity },
  { href: '/convites', label: text.invites, testId: 'admin-nav-invites', icon: Mail },
  { href: '/kill-switch', label: text.killSwitch, testId: 'admin-nav-kill-switch', icon: Power },
  { href: '/real', label: text.real, testId: 'admin-nav-real', icon: Wallet },
  { href: '/feedback', label: text.feedback, testId: 'admin-nav-feedback', icon: MessageSquare },
  {
    href: '/pedidos',
    label: text.dataRequests,
    testId: 'admin-nav-data-requests',
    icon: FileText,
  },
  {
    href: '/filtro-padrao',
    label: text.defaultFilter,
    testId: 'admin-nav-default-filter',
    icon: Filter,
  },
  { href: '/metas', label: text.betaGoals, testId: 'admin-nav-beta-goals', icon: Target },
];

/** The item of the current route: the home only on "/", any other item also on its sub-routes (/real/tokens). */
export function isCurrent(href: string, pathname: string | null): boolean {
  if (!pathname) {
    return false;
  }
  return href === '/' ? pathname === '/' : pathname === href || pathname.startsWith(`${href}/`);
}

// The route of today comes from the App Router. Some tests mock next/navigation without usePathname; the navigation
// then shows no current item instead of failing.
export const useCurrentPath: () => string | null =
  typeof navigation.usePathname === 'function' ? navigation.usePathname : () => null;

/**
 * 261206-frontend-redesign U4 (BR4.7; AC4.1.2): the navigation of the administration with `aria-current="page"` on the
 * item of the current route. In the shell it is a vertical list in the sidebar from 1280 px and a row that scrolls
 * inside itself below it, so the page never scrolls sideways and the admin e2e specs still reach every item at 360 px
 * (zz-admin-default-filter clicks admin-nav-* at that width). The copy inside the side panel (`inPanel`) exists only
 * while the panel is open and carries no data-testid, so every test id of today stays unique; choosing an item there
 * closes the panel (`onNavigate`).
 *
 * 261210-restyle-v2 U4 (BR4.2; artboard AdminNav): items of 44 px with a radius of 12 px; the active item is --muted
 * with --foreground in bold (the graphite brand never paints the item); the others are --text-secondary. Each item has
 * a lucide-react icon with aria-hidden and no text, so the textContent of the links, the order, the test ids and the
 * aria-current stay those of today.
 */
export function AdminNav({
  inPanel = false,
  onNavigate,
}: {
  inPanel?: boolean;
  onNavigate?: () => void;
}) {
  const pathname = useCurrentPath();
  return (
    <nav
      aria-label={text.navigation}
      className="min-w-0"
      data-testid={inPanel ? undefined : 'admin-navigation'}
    >
      <ul
        className={cn(
          'm-0 flex list-none gap-1 p-0',
          inPanel ? 'flex-col' : 'overflow-x-auto pb-1 xl:flex-col xl:overflow-visible xl:pb-0',
        )}
      >
        {ADMIN_NAV_ITEMS.map((item) => {
          const active = isCurrent(item.href, pathname);
          const Icon = item.icon;
          return (
            <li key={item.href} className="shrink-0">
              <Link
                href={item.href}
                aria-current={active ? 'page' : undefined}
                data-testid={inPanel ? undefined : item.testId}
                onClick={onNavigate}
                className={cn(
                  'flex min-h-11 items-center gap-3 rounded-md px-3 py-2 text-sm font-normal whitespace-nowrap text-text-secondary no-underline transition-colors duration-150 outline-none hover:bg-muted hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring',
                  active && 'bg-muted font-semibold text-foreground',
                )}
              >
                <Icon aria-hidden="true" className="size-5 shrink-0" />
                {item.label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
