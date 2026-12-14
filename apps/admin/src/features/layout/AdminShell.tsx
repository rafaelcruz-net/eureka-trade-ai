'use client';

import type { ReactNode } from 'react';
import { Skeleton } from '@/components/ui/skeleton';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { AdminSignIn } from '@/features/auth/AdminSignIn';
import { RestrictedAccess } from '@/features/auth/RestrictedAccess';
import { AdminLayout } from '@/features/layout/AdminLayout';

/**
 * The gate of every administrative page: the entry while there is no session, "Acesso restrito" after a 403, otherwise
 * the page. 261213-canvas-fidelity U1 (BR2.10): a screen that mounts its own AdminShell (the detail of a data request,
 * the screens of the REAL section) is delivered by its route inside this gate, so its reads never start without a
 * session; the AdminShell inside it passes the same gate at once.
 */
export function AdminSessionGate({ children }: { children: ReactNode }) {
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
  return <>{children}</>;
}

/**
 * Each administrative page (contract C4): the gate above, then the frame of the admin. 261213-canvas-fidelity U1
 * (BR2.1, BR2.3, BR2.7, BR2.10, BR2.11): the page gives its `title` (the text of its h1 of today) and the frame draws
 * the single h1 in the top bar; `titleId` keeps the id of today, `titleTag` the badge inside the h1 (the RealLabel of
 * the REAL section; the admin has no mode badge of the account, so undefined and null both draw none) and
 * `focusTitleKey` focuses the h1 when it is set and every time it changes.
 */
export type AdminShellProps = {
  title: ReactNode;
  titleId?: string;
  titleTag?: ReactNode | null;
  focusTitleKey?: string;
  children: ReactNode;
};

export function AdminShell({ title, titleId, titleTag, focusTitleKey, children }: AdminShellProps) {
  return (
    <AdminSessionGate>
      <AdminLayout
        title={title}
        titleId={titleId}
        titleTag={titleTag}
        focusTitleKey={focusTitleKey}
      >
        {children}
      </AdminLayout>
    </AdminSessionGate>
  );
}
