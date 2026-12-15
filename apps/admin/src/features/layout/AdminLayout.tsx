'use client';

import { Menu } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { SiteFooter } from '@/components/SiteFooter';
import { Button } from '@/components/ui/button';
import { PageHeading } from '@/components/ui/page-heading';
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { BrandMark } from '@/features/layout/AdminEntryHeader';
import { AdminNav } from '@/features/layout/AdminNav';
import { KillSwitchBanner } from '@/features/layout/KillSwitchBanner';
import { KillSwitchProvider } from '@/features/layout/KillSwitchContext';
import { ThemeToggle } from '@/features/layout/ThemeToggle';

const text = messages.app;

/**
 * Frame of every administrative screen (BR7.1, BR1.6): "MemeTrade Admin", the navigation (Estado, Convites, Kill
 * switch, REAL, Feedback and the others), the masked wallet of the administrator and "Sair"; the kill switch banner and
 * the fixed note that the administration has no access to the data of the guests (AC7.4.2).
 *
 * 261206-frontend-redesign U4 (BR4.7; US4.1, AC4.1.2, AC4.1.3), in the design of the AppShell of apps/web:
 * - from 1280 px a fixed sidebar of 240 px holds the name of the app and the navigation, with `aria-current` on the
 *   current item; below it the same block sits on top of the page and the navigation scrolls inside its own row;
 * - the top bar shows "Administração", the wallet of the administrator and "Sair", with the note about the data of the
 *   guests below them; below 1280 px it starts with the menu button, which opens the navigation in a Sheet (the focus
 *   goes to the first item and stays inside, Esc or a click outside close it and the focus returns to the button);
 * - the kill switch banner sits above the content, the content goes up to 1200 px and the footer closes the page;
 * - the admin never shows the desktop notice of apps/web.
 * The sidebar comes first in the DOM, so the keyboard reaches the navigation right after the skip link.
 *
 * 261210-restyle-v2 U4 (BR4.1, BR4.2; Q2; artboards AdminTop and AdminNav; US4.1, AC4.1.1):
 * - the sidebar takes the width of the canvas (232 px), the graphite mark of the brand beside "MemeTrade Admin" and
 *   the area below it;
 * - the top bar is the surface of AdminTop and gains the "Tema escuro" button beside the wallet chip and "Sair";
 * - the h1 stays on each screen (Q2: the h1 of the artboard in the top bar is on the founder's list); "Administração",
 *   admin-no-personal-data, the menu button and its Sheet, the kill switch banner and the footer stay those of today.
 *
 * 261213-canvas-fidelity U1 (contract C4; BR2.1, BR2.3, BR2.9, BR2.10; artboard AdminTop): the h1 of the screen moves
 * to the top bar, drawn here with PageHeading (the screens lose theirs), with "Administração" below it; the main is
 * labelled by it. From 1280 px one sticky row; below it two rows, never sticky: 1 — the menu button and the h1; 2 —
 * "Tema escuro", the wallet and "Sair"; the note about the data of the guests closes the top bar. The menu uses the
 * NavItem of the kit.
 *
 * 261213-canvas-fidelity U5 (Q1; BR1.1, BR1.4; artboards Admin*): "Administração" leaves the top bar and stays only in
 * the sidebar and in the side panel; the note about the data of the guests (13 px, discreet color) sits right below the
 * line of the h1 and describes it (aria-describedby, deviation nº 17); the content goes up to 1180 px.
 */
export const ADMIN_TITLE_ID = 'admin-title';

/** The id of the note about the data of the guests, which describes the h1 of every screen (BR1.4). */
export const NO_PERSONAL_DATA_NOTE_ID = 'admin-no-personal-data-note';

export function AdminLayout({
  title,
  titleId = ADMIN_TITLE_ID,
  titleTag,
  focusTitleKey,
  children,
}: {
  title: ReactNode;
  titleId?: string;
  titleTag?: ReactNode | null;
  focusTitleKey?: string;
  children: ReactNode;
}) {
  const session = useSession();
  const [menuOpen, setMenuOpen] = useState(false);
  return (
    <KillSwitchProvider>
      <div className="min-h-screen xl:pl-58" data-testid="admin-shell">
        <div
          className="flex min-w-0 flex-col gap-2 border-b border-border bg-sidebar px-4 py-3 xl:fixed xl:inset-y-0 xl:left-0 xl:z-30 xl:w-58 xl:gap-7 xl:overflow-y-auto xl:border-r xl:border-b-0 xl:px-4 xl:py-6"
          data-testid="admin-sidebar"
        >
          <div className="flex min-w-0 items-center gap-2.5 xl:px-2">
            <BrandMark />
            <span className="flex min-w-0 flex-col leading-tight">
              <strong className="text-base font-bold" data-testid="admin-app-name">
                {text.name}
              </strong>
              <span className="text-xs text-muted-foreground">{text.area}</span>
            </span>
          </div>
          <AdminNav />
        </div>
        <div className="flex min-h-screen min-w-0 flex-col">
          <header
            className="z-40 flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-border bg-card px-4 py-3 md:px-8 xl:sticky xl:top-0 xl:min-h-[4.5rem]"
            data-testid="admin-top-bar"
          >
            <div
              className="flex min-w-0 basis-full items-center gap-3 xl:flex-1 xl:basis-auto"
              data-testid="admin-top-title-row"
            >
              <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
                <SheetTrigger asChild>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="shrink-0 xl:hidden"
                    data-testid="admin-menu-button"
                  >
                    <Menu aria-hidden="true" />
                    {text.menu}
                  </Button>
                </SheetTrigger>
                <SheetContent
                  aria-describedby={undefined}
                  data-testid="admin-menu-sheet"
                  onOpenAutoFocus={(event) => {
                    // The focus goes to the first item of the navigation (Radix would skip links).
                    event.preventDefault();
                    (event.currentTarget as HTMLElement | null)
                      ?.querySelector<HTMLElement>('a[href]')
                      ?.focus();
                  }}
                >
                  <SheetTitle className="sr-only">{text.navigation}</SheetTitle>
                  <span className="flex items-center gap-2.5 px-2">
                    <BrandMark />
                    <strong className="text-base font-bold">{text.name}</strong>
                  </span>
                  <AdminNav inPanel onNavigate={() => setMenuOpen(false)} />
                </SheetContent>
              </Sheet>
              <PageHeading
                id={titleId}
                tag={titleTag ?? undefined}
                focusKey={focusTitleKey}
                describedBy={NO_PERSONAL_DATA_NOTE_ID}
              >
                {title}
              </PageHeading>
            </div>
            <span
              className="flex min-w-0 flex-wrap items-center gap-3 xl:ml-auto"
              data-testid="admin-top-actions"
            >
              <ThemeToggle />
              <span
                className={cn(
                  'text-sm text-text-secondary [overflow-wrap:anywhere]',
                  session.wallet && 'rounded-full bg-muted px-3.5 py-2',
                )}
                data-testid="admin-wallet"
              >
                {session.wallet ? text.signedAs(session.wallet) : ''}
              </span>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                data-testid="admin-sign-out"
                onClick={() => void session.signOut()}
              >
                {text.signOut}
              </Button>
            </span>
            <p
              id={NO_PERSONAL_DATA_NOTE_ID}
              className="my-0 basis-full text-[0.8125rem] leading-5 text-muted-foreground"
              data-testid="admin-no-personal-data"
            >
              {text.noPersonalData}
            </p>
          </header>
          <KillSwitchBanner />
          <main
            id="conteudo"
            aria-labelledby={titleId}
            className="mx-auto w-full max-w-[73.75rem] min-w-0 flex-1 px-4 py-6 md:px-6"
          >
            {children}
          </main>
          {/* u1-legal-documents (BR1.11): the legal links on every administrative screen. */}
          <SiteFooter />
        </div>
      </div>
    </KillSwitchProvider>
  );
}
