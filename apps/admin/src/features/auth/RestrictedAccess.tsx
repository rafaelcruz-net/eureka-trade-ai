'use client';

import { bodyText, pageTitleClasses } from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { AdminEntryHeader } from '@/features/layout/AdminEntryHeader';

/**
 * BR7.4: "Acesso restrito" without any data, and "Sair". The refusal was already audited by the API.
 *
 * 261206-frontend-redesign U4 (BR4.8): the same texts and test ids, in a centered Card of the theme.
 *
 * 261210-restyle-v2 U4 (BR4.4, BR5.2; Q4): no artboard; the style guide of the entry: the header with the brand and
 * "Tema escuro" above the central card of 24 px of radius. The "⛔" of the h1 stays, hidden from assistive technology
 * (mockups.md, section 5).
 */
export function RestrictedAccess() {
  const session = useSession();
  return (
    <div className="flex min-h-screen flex-col">
      <AdminEntryHeader />
      <main
        id="conteudo"
        className="flex flex-1 items-start justify-center px-4 pt-6 pb-16 md:items-center md:px-6"
        data-testid="admin-restricted"
      >
        <Card className="w-full max-w-[27.5rem] gap-5 rounded-xl p-6 md:p-9">
          <h1 className={pageTitleClasses}>
            <span aria-hidden="true">⛔ </span>
            {messages.restricted.title}
          </h1>
          <p className={cn(bodyText, 'text-text-secondary')}>{messages.restricted.body}</p>
          <Button
            type="button"
            variant="outline"
            className="w-fit"
            data-testid="admin-restricted-sign-out"
            onClick={() => void session.signOut()}
          >
            {messages.restricted.signOut}
          </Button>
        </Card>
      </main>
    </div>
  );
}
