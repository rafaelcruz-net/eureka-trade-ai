'use client';

import type { ReactNode } from 'react';
import { NoticesProvider, NoticesRegion } from '@/components/shell/NoticesRegion';
import { Logo } from '@/components/shell/Logo';
import { PrimaryNav, type ShellSection } from '@/components/shell/PrimaryNav';
import { SessionSiteFooter } from '@/components/shell/SiteFooter';
import { TopBar } from '@/components/shell/TopBar';
import { LiveChannelAnnouncer } from '@/features/live/LiveChannelProvider';
import { useSessionReal } from '@/features/real/session-real';
import { SigningBanner } from '@/features/real/components/SigningBanner';
import { cn } from '@/lib/utils';

/**
 * The single shell of the logged screens S2 to S8 (BR6.1 to BR6.4, CT-UX-9): the header with the app name and
 * "MODO PAPER (simulado)", the main navigation, "Feedback" (U8), the abbreviated wallet and "Sair" (U3); the "Avisos"
 * region; and `main#conteudo` (target of the "Pular para o conteúdo" link of the root layout) labelled by the h1 of
 * the screen. The screens only give their title and content.
 *
 * 261206-frontend-redesign U1 (contract C4; BR1.11 to BR1.14; AC1.3.1 to AC1.3.4): the same props and the same parts
 * with the new look. From 1280 px a fixed sidebar of 240 px holds the logo and the navigation; below it the top bar
 * opens the navigation in a Sheet. The content goes up to 1200 px, with margins of 24 px (16 px on a phone).
 *
 * 261210-restyle-v2 U1 (BR5.1, BR5.2; US1.5): the menu of the canvas (WebNav) is 232 px wide from 1280 px, on the
 * surface of the theme; below 1280 px the same Sheet opens it.
 */
export function AppShell({
  current,
  titleId,
  className,
  children,
}: {
  current: ShellSection;
  titleId: string;
  className?: string;
  children: ReactNode;
}) {
  const real = useSessionReal();
  return (
    <NoticesProvider>
      <div data-testid="app-shell" className="min-h-screen xl:pl-58">
        <div
          className="fixed inset-y-0 left-0 z-30 hidden w-58 flex-col gap-7 overflow-y-auto border-r border-border bg-sidebar px-4 py-6 xl:flex"
          data-testid="app-sidebar"
        >
          <Logo className="px-2" testId="app-logo" />
          <PrimaryNav current={current} />
        </div>
        <div className="flex min-h-screen min-w-0 flex-col">
          <TopBar current={current} />
          {/* 261113-trading-real-bot U6 (BR3.5): the signing banner right below the header, on every screen. */}
          {real?.mode === 'SIGNED' && <SigningBanner mode={real.mode} />}
          <NoticesRegion />
          {/* 261113-trading-real-bot U6: the loss and return of the live channel, on every screen with a session. */}
          <LiveChannelAnnouncer />
          <main
            id="conteudo"
            aria-labelledby={titleId}
            className={cn(
              'mx-auto w-full max-w-[75rem] min-w-0 flex-1 px-4 py-6 md:px-8 md:py-8',
              className,
            )}
          >
            {children}
          </main>
          {/* u1-legal-documents (BR1.11): the legal links and the accepted version on every logged screen. */}
          <SessionSiteFooter />
        </div>
      </div>
    </NoticesProvider>
  );
}
