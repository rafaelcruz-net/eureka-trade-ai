'use client';

import { ArrowUpRight, Bot, House, ListOrdered, User, type LucideIcon } from 'lucide-react';
import { NavItem } from '@/components/ui/nav-item';
import { navMessages } from '@/features/dashboard/messages';
import type { ExitWallet } from '@/features/real/exits/useExitWallet';
import { useSession } from '@/features/auth/SessionProvider';
import { standingMessages } from '@/features/standing/messages';
import { exitHome } from '@/features/standing/standing';

export type ExitSection = 'start' | 'bots' | 'withdraw' | 'orders' | 'account';

const ITEMS: ReadonlyArray<{
  section: ExitSection;
  /** null: the page that says why this account can only leave. */
  href: string | null;
  icon: LucideIcon;
  /** Only with a bot wallet, or when it could not be read. */
  money?: true;
}> = [
  { section: 'start', href: null, icon: House },
  { section: 'bots', href: '/bots', icon: Bot },
  { section: 'withdraw', href: '/real/deposito-saque', icon: ArrowUpRight, money: true },
  { section: 'orders', href: '/real/ordens', icon: ListOrdered, money: true },
  { section: 'account', href: '/conta', icon: User },
];

/**
 * 261229-cadastro-usuario U5 (SD-5; NFR5.1): the menu of who can only leave. "Saque" and "Ordens" are hidden ONLY when
 * the API answered that there is no bot wallet; while it is read, and after a failure, they stay.
 */
export function ExitNav({
  current,
  wallet,
  inPanel = false,
  onNavigate,
}: {
  current: ExitSection;
  wallet: ExitWallet;
  inPanel?: boolean;
  onNavigate?: () => void;
}) {
  const { standing } = useSession();
  const items = ITEMS.filter((item) => !item.money || wallet.kind !== 'none');
  return (
    <nav aria-label={navMessages.label} data-testid={inPanel ? undefined : 'exit-nav'}>
      <ul className="m-0 flex list-none flex-col gap-1 p-0">
        {items.map((item) => (
          <li key={item.section}>
            <NavItem
              href={item.href ?? exitHome(standing)}
              icon={item.icon}
              current={item.section === current}
              testId={inPanel ? undefined : `exit-nav-${item.section}-link`}
              onClick={onNavigate}
              label={standingMessages.nav[item.section]}
            />
          </li>
        ))}
      </ul>
    </nav>
  );
}
