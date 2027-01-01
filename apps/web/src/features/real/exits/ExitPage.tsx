'use client';

import type { ReactNode, RefObject } from 'react';
import { pageTitleClasses } from '@/components/screen-classes';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { CanvasCard } from '@/components/ui/canvas/card';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';
import { SignOutButton } from '@/features/auth/SignOutButton';
import { navMessages } from '@/features/dashboard/messages';
import { ExitActions } from '@/features/real/exits/ExitActions';
import { SaleBanner } from '@/features/real/exits/SaleToSignProvider';
import { cn } from '@/lib/utils';

/**
 * 261229-cadastro-usuario U5 and U7 (boards 8 to 10): the page that says why the account can only leave, without the
 * menu, and below it everything the person can still do. Taken out of RegistrationPage, unchanged, for the page of a
 * blocked account.
 */
export function ExitPage({
  titleId,
  title,
  headingRef,
  pending = false,
  children,
}: {
  titleId: string;
  title: string;
  headingRef: RefObject<HTMLHeadingElement | null>;
  /** The list of what is available says that it is so while the registration is missing. */
  pending?: boolean;
  children: ReactNode;
}) {
  return (
    <div className="flex min-h-screen flex-col">
      <SimpleHeader
        brand={<Logo name={navMessages.brand} />}
        actions={
          <>
            <ThemeToggle /> <SignOutButton />
          </>
        }
      />
      <SaleBanner />
      <main
        id="conteudo"
        aria-labelledby={titleId}
        className="mx-auto grid w-full max-w-[35rem] min-w-0 flex-1 content-start gap-5 px-4 py-6 md:py-10"
      >
        <CanvasCard size="large" className="w-full p-5 md:p-8 [&_p]:my-0">
          <h1
            id={titleId}
            ref={headingRef}
            tabIndex={-1}
            data-testid={titleId}
            className={cn(pageTitleClasses, 'text-[1.75rem] leading-9 font-bold tracking-tight')}
          >
            {title}
          </h1>
          {children}
        </CanvasCard>
        <ExitActions pending={pending} />
      </main>
    </div>
  );
}
