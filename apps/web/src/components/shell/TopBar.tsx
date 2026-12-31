'use client';

import { Menu } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { navMessages } from '@/features/dashboard/messages';
import { SignOutButton } from '@/features/auth/SignOutButton';
import { FeedbackButton } from '@/features/feedback/FeedbackButton';
import { RealBadge } from '@/features/real/components/RealBadge';
import { realMessages } from '@/features/real/messages';
import { Logo } from '@/components/shell/Logo';
import { PrimaryNav, type ShellSection } from '@/components/shell/PrimaryNav';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { WalletBadge } from '@/components/shell/WalletBadge';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { PageHeading } from '@/components/ui/page-heading';
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet';

/**
 * 261206-frontend-redesign U1 (C4; BR1.12, BR1.13; AC1.3.2, AC1.3.3): the top bar of the logged screens. Below 1280 px
 * it starts with the menu button, which opens the main navigation in a Sheet from the left: the focus goes to the first
 * item and stays inside, Esc or a click outside close it, and the focus returns to the button. Then the mode badge of
 * today ("MODO PAPER (simulado)", or "PAPER" beside the REAL label with an active bot wallet), "Feedback", the
 * abbreviated wallet (a badge without a menu) and "Sair".
 *
 * 261210-restyle-v2 U1 (BR2.4, BR5.1; US1.2, US1.5): the top of the canvas (WebTop): a surface with a line below, the
 * mode badge in the PAPER (or REAL) pair of the theme, then "Tema escuro", "Feedback", the wallet and "Sair".
 *
 * 261213-canvas-fidelity U1 (contract C3; BR2.1, BR2.3, BR2.7, BR2.9, BR2.11; artboard WebTop):
 * - the top bar draws the single h1 of the screen (PageHeading), with the id and the data-testid of today;
 * - the single badge of the title sits INSIDE the h1: the badge of the screen (`titleTag` element), none (`null`), or
 *   the mode badge of the account (`undefined`), with the test ids of today (app-simulated-badge, app-mode-tags);
 * - from 1280 px one sticky row; below it two rows, never sticky: 1 — the menu button and the h1 with its badge; 2 —
 *   "Tema escuro", "Feedback", the wallet and "Sair". Each control is once in the DOM, in this Tab order.
 *
 * 261216-web-canvas-fidelity U1 (BR1.7, BR1.11; artboard WebTop):
 * - 16 px 32 px from 1280 px, 73 px high (h-topbar); the h1 of 24 px, 700, -0.02em, with the badge inside it;
 * - the badge of the board of each screen (`badge`, used when the screen gives no `titleTag` element): `both` (the
 *   dashboard: PAPER and REAL side by side), `paper` ("MODO PAPER (simulado)"), `real` ("REAL") and `none` (scanner and
 *   account). The test ids of today stay (app-mode-tags, app-simulated-badge, app-real-badge);
 * - the actions of the canvas, 12 px apart: "Tema escuro" (40 px, 0 14 px, the border of the canvas), "Enviar
 *   feedback" (40 px, 0 16 px, the border of the canvas), the wallet (a chip, mono 13 px) and "Sair" (40 px, quiet).
 *   With `actions="compact"` (the scanner board) the top bar has only "Tema escuro" and the wallet.
 *
 * 261216-web-canvas-fidelity U2 (BR2.13; boards Main and Scanner):
 * - `meta`: the area of metadata beside the h1, the time of the last update of the screen, 13 px in the muted color,
 *   a polite live region (`metaTestId` keeps the data-testid the specs read);
 * - on the dashboard (`badge="both"`) the badges PAPER and REAL sit beside the h1, siblings of it, as the board Main
 *   draws them; the other badges stay inside the h1, where the specs read them.
 */
export type TopBadge = 'both' | 'paper' | 'real' | 'none';

export type TopActions = 'full' | 'compact';

function modeBadge(badge: TopBadge): ReactNode {
  if (badge === 'both') {
    return (
      <span className="inline-flex items-center gap-2" data-testid="app-mode-tags">
        <Badge variant="paper">{realMessages.paperTag}</Badge> <RealBadge testId="app-real-badge" />
      </span>
    );
  }
  if (badge === 'paper') {
    return (
      <Badge variant="paper" data-testid="app-simulated-badge">
        {navMessages.paperMode}
      </Badge>
    );
  }
  if (badge === 'real') {
    return <RealBadge testId="app-real-badge" />;
  }
  return null;
}

export function TopBar({
  current,
  titleId,
  title,
  titleTag,
  badge = 'none',
  actions = 'full',
  titleTestId,
  focusTitleKey,
  titleFocusable,
  meta,
  metaTestId,
  navigation,
  actionArea,
}: {
  current?: ShellSection;
  titleId: string;
  title: ReactNode;
  titleTag?: ReactNode | null;
  badge?: TopBadge;
  actions?: TopActions;
  titleTestId?: string;
  focusTitleKey?: string;
  titleFocusable?: boolean;
  meta?: ReactNode;
  metaTestId?: string;
  /** 261229-cadastro-usuario U5: the menu of the panel of another frame, in place of the main navigation. */
  navigation?: (onNavigate: () => void) => ReactNode;
  /** 261229-cadastro-usuario U5: what follows "Tema escuro" in another frame, in place of the actions of `actions`. */
  actionArea?: ReactNode;
}) {
  const [open, setOpen] = useState(false);
  // BR2.7, BR1.11: an element is the badge of the screen; null is "no badge"; undefined is the badge of the board.
  // 261216-web-canvas-fidelity U2 (board Main): the pair PAPER and REAL of the dashboard goes beside the h1.
  const besideTitle = titleTag === undefined && badge === 'both';
  const tag = titleTag !== undefined ? titleTag : besideTitle ? null : modeBadge(badge);
  return (
    <header
      className="z-40 flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-border bg-card px-4 py-3 md:px-8 xl:sticky xl:top-0 xl:min-h-topbar xl:py-4"
      data-testid="app-top-bar"
    >
      <div
        className="flex min-w-0 basis-full flex-wrap items-center gap-3 xl:flex-1 xl:basis-auto"
        data-testid="app-top-title-row"
      >
        <Sheet open={open} onOpenChange={setOpen}>
          <SheetTrigger asChild>
            <Button
              type="button"
              variant="ghost"
              size="sm"
              className="shrink-0 xl:hidden"
              data-testid="app-menu-button"
            >
              <Menu aria-hidden="true" />
              {navMessages.menu}
            </Button>
          </SheetTrigger>
          <SheetContent
            aria-describedby={undefined}
            data-testid="app-menu-sheet"
            onOpenAutoFocus={(event) => {
              // F2: the focus goes to the first item of the navigation (Radix would skip links).
              event.preventDefault();
              (event.currentTarget as HTMLElement | null)
                ?.querySelector<HTMLElement>('a[href]')
                ?.focus();
            }}
          >
            <SheetTitle className="sr-only">{navMessages.label}</SheetTitle>
            <Logo name={navMessages.brand} />
            {navigation ? (
              navigation(() => setOpen(false))
            ) : (
              <PrimaryNav current={current} inPanel onNavigate={() => setOpen(false)} />
            )}
          </SheetContent>
        </Sheet>
        <PageHeading
          id={titleId}
          testId={titleTestId}
          tag={tag}
          focusKey={focusTitleKey}
          focusable={titleFocusable}
        >
          {title}
        </PageHeading>
        {besideTitle ? modeBadge(badge) : null}
        {meta !== undefined ? (
          <span
            aria-live="polite"
            className="text-support text-muted-foreground tabular-nums"
            data-testid={metaTestId}
          >
            {meta}
          </span>
        ) : null}
      </div>
      <span className="flex flex-wrap items-center gap-3 xl:ml-auto" data-testid="app-top-actions">
        <ThemeToggle className={canvasButtonVariants({ variant: 'secondary', size: 'toggle' })} />{' '}
        {actionArea ?? (
          <>
            {actions === 'full' && <FeedbackButton />} <WalletBadge />{' '}
            {actions === 'full' && <SignOutButton />}
          </>
        )}
      </span>
    </header>
  );
}
