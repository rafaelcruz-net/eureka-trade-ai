'use client';

import { Menu } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { SiteFooter } from '@/components/SiteFooter';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { AdminNav } from '@/features/layout/AdminNav';
import { KillSwitchBanner } from '@/features/layout/KillSwitchBanner';
import { KillSwitchProvider } from '@/features/layout/KillSwitchContext';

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
 */
export function AdminLayout({ children }: { children: ReactNode }) {
  const session = useSession();
  const [menuOpen, setMenuOpen] = useState(false);
  return (
    <KillSwitchProvider>
      <div className="min-h-screen xl:pl-60" data-testid="admin-shell">
        <div
          className="flex min-w-0 flex-col gap-2 border-b border-border bg-sidebar px-4 py-3 xl:fixed xl:inset-y-0 xl:left-0 xl:z-30 xl:w-60 xl:gap-4 xl:overflow-y-auto xl:border-r xl:border-b-0 xl:px-3 xl:py-4"
          data-testid="admin-sidebar"
        >
          <strong className="text-base font-semibold xl:px-3" data-testid="admin-app-name">
            {text.name}
          </strong>
          <Separator className="hidden xl:block" />
          <AdminNav />
        </div>
        <div className="flex min-h-screen min-w-0 flex-col">
          <header className="z-40 flex min-h-14 flex-wrap items-center gap-x-3 gap-y-2 border-b border-border bg-background/95 px-4 py-2 md:px-6 xl:sticky xl:top-0">
            <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
              <SheetTrigger asChild>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="xl:hidden"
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
                <strong className="px-3 text-base font-semibold">{text.name}</strong>
                <AdminNav inPanel onNavigate={() => setMenuOpen(false)} />
              </SheetContent>
            </Sheet>
            <span className="text-sm font-semibold" data-testid="admin-area">
              {text.area}
            </span>
            <span className="ml-auto flex min-w-0 flex-wrap items-center gap-2">
              <span
                className="text-sm text-muted-foreground [overflow-wrap:anywhere]"
                data-testid="admin-wallet"
              >
                {session.wallet ? text.signedAs(session.wallet) : ''}
              </span>
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="admin-sign-out"
                onClick={() => void session.signOut()}
              >
                {text.signOut}
              </Button>
            </span>
            <p
              className="my-0 basis-full text-xs text-muted-foreground"
              data-testid="admin-no-personal-data"
            >
              {text.noPersonalData}
            </p>
          </header>
          <KillSwitchBanner />
          <main
            id="conteudo"
            className="mx-auto w-full max-w-[75rem] min-w-0 flex-1 px-4 py-6 md:px-6"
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
