import { navMessages } from '@/features/dashboard/messages';
import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U1 (BR1.5): the logo is the text "MemeTrade Analytics" next to an "M" on the primary color
 * (the same mark as the tab icon, src/app/icon.svg). The mark is decorative; the name is plain text, as in the header of
 * today.
 */
export function Logo({ className, testId }: { className?: string; testId?: string }) {
  return (
    <span
      className={cn('inline-flex items-center gap-2 font-semibold text-foreground', className)}
      data-testid={testId}
    >
      <span
        aria-hidden="true"
        className="inline-flex size-7 items-center justify-center rounded-md bg-primary text-sm font-semibold text-primary-foreground"
      >
        M
      </span>
      <span className="app-name">{navMessages.appName}</span>
    </span>
  );
}
