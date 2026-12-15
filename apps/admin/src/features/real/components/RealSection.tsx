'use client';

import Link from 'next/link';
import type { ReactNode } from 'react';
import { mutedText, noticeClasses, pageClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import type { AdminRealError } from '@/features/real/errors';
import { adminRealMessages as text } from '@/features/real/messages';
import { useCurrentPath } from '@/features/layout/AdminNav';
import { AdminShell } from '@/features/layout/AdminShell';

/** BR9.1: the parts of the REAL section; "Kill switch REAL" is apart from the "Kill switch" of the PAPER (BR9.4). */
const LINKS: ReadonlyArray<[string, string, string]> = [
  ['/real', text.sections.users, 'admin-real-nav-users'],
  ['/real/tokens', text.sections.tokens, 'admin-real-nav-tokens'],
  ['/real/kill-switch', text.sections.killSwitch, 'admin-real-nav-kill-switch'],
  ['/real/divergencias', text.sections.divergences, 'admin-real-nav-divergences'],
  ['/real/restauracao', text.sections.restore, 'admin-real-nav-restore'],
];

/**
 * The REAL label: text, never the color alone (BR7.1). 261206-frontend-redesign U4: the `real` Badge of the UI kit,
 * with the same text and test id. 261210-restyle-v2 U4 (BR2.1, BR3.9): the `real` variant of the six-variant badge
 * (the pair --badge-real-fg/bg). 261213-canvas-fidelity U5 (BR1.2; artboards AdminReal*): the hidden "◆" leaves; the
 * badge says only "REAL", as the badge of the kit says every state in text.
 */
export function RealLabel() {
  return (
    <Badge variant="real" data-testid="admin-real-badge">
      {text.badge}
    </Badge>
  );
}

/** 261213-canvas-fidelity U5 (BR1.3): "Usuários" is the current part on the list and on the detail of a person. */
export function isCurrentPart(href: string, pathname: string | null): boolean {
  if (href === '/real') {
    return pathname === '/real' || (pathname?.startsWith('/real/usuarios/') ?? false);
  }
  return pathname === href;
}

/**
 * 261113-trading-real-bot U6 (A1, BR9.1): the frame of every screen of the REAL section: the title with the REAL label
 * and the navigation of its parts.
 *
 * 261206-frontend-redesign U4 (BR4.7, BR4.10): the title and the navigation of the parts with the look of the theme;
 * the navigation is a row of tabs that wraps at 360 px, with `aria-current` on the part of the current route.
 *
 * 261213-canvas-fidelity U1 (contract C4; BR2.1, BR2.7, BR2.10): the section mounts its own AdminShell, which draws
 * the h1 (`<testId>-title`, the id of today) in the top bar with the REAL label inside it; the route delivers the screen
 * inside the session gate.
 */
export function RealSection({
  title,
  testId,
  actions,
  children,
}: {
  title: string;
  testId: string;
  /** 261213-canvas-fidelity U5 (BR1.3, BR10.5): the action of the screen, on the right of the tabs, same line. */
  actions?: ReactNode;
  children: ReactNode;
}) {
  const pathname = useCurrentPath();
  return (
    <AdminShell title={title} titleId={`${testId}-title`} titleTag={<RealLabel />}>
      <RealSectionBody testId={testId} pathname={pathname} actions={actions}>
        {children}
      </RealSectionBody>
    </AdminShell>
  );
}

function RealSectionBody({
  testId,
  pathname,
  actions,
  children,
}: {
  testId: string;
  pathname: string | null;
  actions?: ReactNode;
  children: ReactNode;
}) {
  return (
    <section aria-labelledby={`${testId}-title`} className={pageClasses} data-testid={testId}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        {/* 261210-restyle-v2 U4 (BR4.3; artboard AdminRealTabs): a rail of pills on --muted, the current part on the card
          surface; the labels, the order, the aria-current and the admin-real-nav-* stay those of today.
          261213-canvas-fidelity U5 (BR1.3): the rail is named "Áreas do REAL". */}
        <nav
          aria-label={text.tabsLabel}
          className="w-fit max-w-full rounded-full bg-muted p-1"
          data-testid="admin-real-nav"
        >
          <ul className="m-0 flex list-none flex-wrap gap-1 p-0">
            {LINKS.map(([href, label, id]) => {
              const active = isCurrentPart(href, pathname);
              return (
                <li key={href}>
                  <Link
                    href={href}
                    aria-current={active ? 'page' : undefined}
                    className={cn(
                      'flex min-h-10 items-center rounded-full px-4 text-sm font-semibold text-text-secondary no-underline transition-colors duration-150 outline-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring',
                      active && 'bg-card text-foreground shadow-sm',
                    )}
                    data-testid={id}
                  >
                    {label}
                  </Link>{' '}
                </li>
              );
            })}
          </ul>
        </nav>
        {actions ?? null}
      </div>
      {children}
    </section>
  );
}

/** An error of a read of the REAL section, in text, with the id for support and "Tentar de novo". */
export function RealLoadError({
  error,
  message,
  onRetry,
  testId,
}: {
  error: AdminRealError;
  message: string;
  onRetry: () => void;
  testId: string;
}) {
  return (
    <div role="alert" className={noticeClasses('destructive')} data-testid={testId}>
      <p>{message}</p>
      <p>{error.text}</p>
      {error.correlationId && <p className={mutedText}>{text.supportCode(error.correlationId)}</p>}
      <Button type="button" size="sm" onClick={onRetry} data-testid={`${testId}-retry`}>
        {text.retry}
      </Button>
    </div>
  );
}

/** "AbCd…WxYz" (U6-NFR1.8). */
export function abbreviate(value: string | undefined): string {
  if (!value) {
    return text.noData;
  }
  return value.length <= 10 ? value : `${value.slice(0, 4)}…${value.slice(-4)}`;
}
