'use client';

import { bodyText, pageTitleClasses } from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/AdminSessionProvider';

/**
 * BR7.4: "Acesso restrito" without any data, and "Sair". The refusal was already audited by the API.
 *
 * 261206-frontend-redesign U4 (BR4.8): the same texts and test ids, in a centered Card of the theme.
 */
export function RestrictedAccess() {
  const session = useSession();
  return (
    <main
      id="conteudo"
      className="flex min-h-screen items-start justify-center px-4 py-10 md:items-center"
      data-testid="admin-restricted"
    >
      <Card className="w-full max-w-md">
        <h1 className={pageTitleClasses}>
          <span aria-hidden="true">⛔ </span>
          {messages.restricted.title}
        </h1>
        <p className={bodyText}>{messages.restricted.body}</p>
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
  );
}
