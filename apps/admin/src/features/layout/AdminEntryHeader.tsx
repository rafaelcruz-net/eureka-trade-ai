import Link from 'next/link';
import type { ReactNode } from 'react';
import { messages } from '@/lib/i18n/messages';
import { ThemeToggle } from '@/features/layout/ThemeToggle';
import { cn } from '@/lib/utils';

/**
 * 261210-restyle-v2 U4 (BR4.2, BR4.4; artboards AdminEntrar and AdminNav): the mark of the brand, a graphite square
 * with the initial "M". Decorative (aria-hidden): the name of the app is always written beside it.
 */
export function BrandMark({ className }: { className?: string }) {
  return (
    <span
      aria-hidden="true"
      className={cn(
        'inline-flex size-8 shrink-0 items-center justify-center rounded-md bg-primary text-base font-bold text-primary-foreground',
        className,
      )}
      data-testid="admin-brand-mark"
    >
      M
    </span>
  );
}

/**
 * 261210-restyle-v2 U4 (BR4.4; Q4; US4.1, AC4.1.1, AC4.2.2, AC4.3.2): the header of the screens without the frame (the
 * entry, "Acesso restrito", the terms and the privacy policy): the brand "MemeTrade Admin" and the "Tema escuro"
 * button, above the central card or the document. The h1 stays in the card or the document, as today; the header has
 * no heading of its own, so the outline of the page does not change. The legal pages pass the brand as their link to
 * the entry and their "Entrar" beside the button, with the test ids of today.
 */
export function AdminEntryHeader({
  brandLink,
  children,
  className,
}: {
  /** The brand as a link (the legal pages keep their link to the entry and its test id). */
  brandLink?: { href: string; testId: string };
  /** Actions of the screen beside "Tema escuro" (the "Entrar" of the legal pages). */
  children?: ReactNode;
  className?: string;
}) {
  const brand = (
    <>
      <BrandMark />
      <span className="text-base font-bold">{messages.app.name}</span>
    </>
  );
  return (
    <header
      className={cn('flex flex-wrap items-center gap-x-2.5 gap-y-2 px-4 py-5 md:px-8', className)}
      data-testid="admin-entry-header"
    >
      {brandLink ? (
        <Link
          href={brandLink.href}
          className="flex items-center gap-2.5 rounded-sm text-foreground no-underline outline-none focus-visible:ring-2 focus-visible:ring-ring"
          data-testid={brandLink.testId}
        >
          {brand}
        </Link>
      ) : (
        brand
      )}
      <span className="ml-auto flex flex-wrap items-center gap-2">
        <ThemeToggle />
        {children}
      </span>
    </header>
  );
}
