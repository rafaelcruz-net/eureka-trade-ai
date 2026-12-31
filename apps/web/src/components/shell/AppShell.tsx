'use client';

import type { ReactNode } from 'react';
import { NoticesProvider, NoticesRegion } from '@/components/shell/NoticesRegion';
import { Logo } from '@/components/shell/Logo';
import { navMessages } from '@/features/dashboard/messages';
import { PrimaryNav, type ShellSection } from '@/components/shell/PrimaryNav';
import { TopBar, type TopActions, type TopBadge } from '@/components/shell/TopBar';
import { LiveChannelAnnouncer } from '@/features/live/LiveChannelProvider';
import { useSessionReal } from '@/features/real/session-real';
import { SigningBanner } from '@/features/real/components/SigningBanner';
import { StandingUnreadNotice } from '@/features/standing/StandingUnreadNotice';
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
 *
 * 261213-canvas-fidelity U1 (contract C3; BR2.1 to BR2.3, BR2.7, BR2.11; artboard WebTop): only the frame draws the h1.
 * The screen gives `title` (the text of its h1 of today), `titleId` and, when the h1 had one, `titleTestId`; the
 * TopBar draws the single h1 with PageHeading and the `main` stays labelled by it. `titleTag` is the single badge
 * inside the h1: undefined draws the mode badge of the account, null draws none, an element is the badge of the
 * screen. `focusTitleKey` focuses the h1 when the screen opens (and when the key changes); `titleFocusable` only gives
 * it tabIndex=-1.
 *
 * 261216-web-canvas-fidelity U1 (BR1.7, BR1.11; artboards WebNav and WebTop): the menu of 232 px (w-nav) with 24 px
 * 16 px and 28 px between the brand and the items; `badge` is the badge of the board of the screen when the screen
 * gives no `titleTag` element (`both` on the dashboard, `paper` on the PAPER screens, `real` on the REAL screens,
 * `none` on the scanner and the account); `actions="compact"` leaves only "Tema escuro" and the wallet in the top bar
 * (the scanner board).
 *
 * 261216-web-canvas-fidelity U2 (BR2.13): `meta` is the area of metadata beside the h1 of the top bar (the time of the
 * last update of the dashboard and of the scanner), with its `metaTestId`; `className` of the main sets the width and
 * the padding of the board of each screen.
 */
export type AppShellProps = {
  current: ShellSection;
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
  className?: string;
  children: ReactNode;
};

export function AppShell({
  current,
  titleId,
  title,
  titleTag,
  badge,
  actions,
  titleTestId,
  focusTitleKey,
  titleFocusable,
  meta,
  metaTestId,
  className,
  children,
}: AppShellProps) {
  const real = useSessionReal();
  return (
    <NoticesProvider>
      <div data-testid="app-shell" className="min-h-screen xl:pl-nav">
        <div
          className="fixed inset-y-0 left-0 z-30 hidden w-nav flex-col gap-7 overflow-y-auto border-r border-border bg-sidebar px-4 py-6 xl:flex"
          data-testid="app-sidebar"
        >
          <Logo className="px-2" testId="app-logo" name={navMessages.brand} />
          <PrimaryNav current={current} />
        </div>
        <div className="flex min-h-screen min-w-0 flex-col">
          <TopBar
            current={current}
            titleId={titleId}
            title={title}
            titleTag={titleTag}
            badge={badge}
            actions={actions}
            titleTestId={titleTestId}
            focusTitleKey={focusTitleKey}
            titleFocusable={titleFocusable}
            meta={meta}
            metaTestId={metaTestId}
          />
          {/* 261113-trading-real-bot U6 (BR3.5): the signing banner right below the header, on every screen. */}
          {real?.mode === 'SIGNED' && <SigningBanner mode={real.mode} />}
          {/* 261229-cadastro-usuario U5 (F8): only when the standing of the account could not be read. */}
          <StandingUnreadNotice />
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
        </div>
      </div>
    </NoticesProvider>
  );
}
