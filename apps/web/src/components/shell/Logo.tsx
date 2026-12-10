import { navMessages } from '@/features/dashboard/messages';
import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U1 (BR1.5): the logo is the text "MemeTrade Analytics" next to an "M" on the primary color
 * (the same mark as the tab icon, src/app/icon.svg). The mark is decorative; the name is plain text, as in the header of
 * today.
 *
 * 261210-restyle-v2 U1 (BR5.1; US1.5): the mark of the canvas (32 px, rounded) and the name in bold.
 */
export function Logo({ className, testId }: { className?: string; testId?: string }) {
  return (
    <span
      className={cn('inline-flex items-center gap-2.5 font-bold text-foreground', className)}
      data-testid={testId}
    >
      <span
        aria-hidden="true"
        className="inline-flex size-8 items-center justify-center rounded-[10px] bg-primary text-sm font-bold text-primary-foreground"
      >
        M
      </span>
      <span className="app-name tracking-tight">{navMessages.appName}</span>
    </span>
  );
}
