'use client';

import { Menu } from 'lucide-react';
import { useState } from 'react';
import { navMessages } from '@/features/dashboard/messages';
import { SignOutButton } from '@/features/auth/SignOutButton';
import { FeedbackButton } from '@/features/feedback/FeedbackButton';
import { RealBadge } from '@/features/real/components/RealBadge';
import { realMessages } from '@/features/real/messages';
import { useSessionReal } from '@/features/real/session-real';
import { Logo } from '@/components/shell/Logo';
import { PrimaryNav, type ShellSection } from '@/components/shell/PrimaryNav';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { WalletBadge } from '@/components/shell/WalletBadge';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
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
 */
export function TopBar({ current }: { current: ShellSection }) {
  const real = useSessionReal();
  const [open, setOpen] = useState(false);
  return (
    <header className="sticky top-0 z-40 flex min-h-16 flex-wrap items-center gap-x-3 gap-y-2 border-b border-border bg-card px-4 py-3 md:px-8">
      <Sheet open={open} onOpenChange={setOpen}>
        <SheetTrigger asChild>
          <Button
            type="button"
            variant="ghost"
            size="sm"
            className="xl:hidden"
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
          <Logo />
          <PrimaryNav current={current} inPanel onNavigate={() => setOpen(false)} />
        </SheetContent>
      </Sheet>
      <Logo className="xl:hidden" />
      {/* 261113-trading-real-bot U6 (BR7.1): with an active bot wallet the tag is "PAPER" beside the REAL label. */}
      {real?.mode ? (
        <span className="inline-flex items-center gap-2" data-testid="app-mode-tags">
          <Badge variant="paper">{realMessages.paperTag}</Badge>{' '}
          <RealBadge testId="app-real-badge" />
        </span>
      ) : (
        <Badge variant="paper" data-testid="app-simulated-badge">
          {navMessages.paperMode}
        </Badge>
      )}
      <span className="ml-auto flex flex-wrap items-center gap-3">
        <ThemeToggle /> <FeedbackButton /> <WalletBadge /> <SignOutButton />
      </span>
    </header>
  );
}
