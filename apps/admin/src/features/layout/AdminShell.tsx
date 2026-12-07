'use client';

import type { ReactNode } from 'react';
import { Skeleton } from '@/components/ui/skeleton';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { AdminSignIn } from '@/features/auth/AdminSignIn';
import { RestrictedAccess } from '@/features/auth/RestrictedAccess';
import { AdminLayout } from '@/features/layout/AdminLayout';

/** Each administrative page: the entry while there is no session, "Acesso restrito" after a 403, otherwise the page. */
export function AdminShell({ children }: { children: ReactNode }) {
  const session = useSession();
  if (session.status === 'loading') {
    // 261206-frontend-redesign U4 (BR4.8): the same status text, with a decorative Skeleton beside it.
    return (
      <div className="mx-auto grid w-full max-w-md gap-3 px-4 py-10">
        <p role="status" className="my-0 text-sm text-muted-foreground" data-testid="admin-loading">
          {messages.app.loading}
        </p>
        <Skeleton className="h-24 w-full" />
      </div>
    );
  }
  if (session.status === 'restricted') {
    return <RestrictedAccess />;
  }
  if (session.status === 'anonymous') {
    return <AdminSignIn />;
  }
  return <AdminLayout>{children}</AdminLayout>;
}
