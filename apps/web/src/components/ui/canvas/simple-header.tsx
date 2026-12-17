import type { ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.17, BR3.19; boards WebConvite and WebTermos): the header of the screens without a
 * session, a file of apps/web only: the brand at the start and the actions at the end ("Tema escuro" and, when the
 * screen asks, "Entrar"), on the surface with a 1 px border of the line below; 16 px 32 px from 768 px. The screen
 * passes the brand and the actions (the kit does not depend on the shell); no text of its own, no inline style.
 */
export function SimpleHeader({
  brand,
  actions,
  className,
  testId,
}: {
  brand: ReactNode;
  actions: ReactNode;
  className?: string;
  testId?: string;
}) {
  return (
    <header
      data-slot="simple-header"
      data-testid={testId}
      className={cn(
        'flex flex-wrap items-center justify-between gap-3 border-b border-border bg-card px-4 py-4 md:px-8',
        className,
      )}
    >
      {brand}
      <div className="flex flex-wrap items-center gap-2.5">{actions}</div>
    </header>
  );
}
