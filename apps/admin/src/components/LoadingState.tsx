import type { ReactNode } from 'react';
import { mutedText } from '@/components/screen-classes';
import { Skeleton } from '@/components/ui/skeleton';

/**
 * 261206-frontend-redesign U4 (BR4.10; AC4.2.1): the loading state of an admin screen. The role="status" text and its
 * data-testid are the ones of today; a decorative Skeleton (hidden from screen readers, its pulse stopped with reduced
 * motion) sits next to it, never in its place.
 */
export function LoadingState({ testId, children }: { testId: string; children: ReactNode }) {
  return (
    <div className="grid gap-2">
      <p role="status" className={mutedText} data-testid={testId}>
        {children}
      </p>
      <Skeleton className="h-4 w-full max-w-md" />
      <Skeleton className="h-4 w-2/3 max-w-sm" />
    </div>
  );
}
