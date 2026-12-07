import { Skeleton } from '@/components/ui/skeleton';
import { legalMessages } from '@/features/legal/messages';

/**
 * Loading lines of a legal page while the server reads L1 (F3 step 2).
 *
 * 261206-frontend-redesign U2 (W13, W14; BR2.13): the same status with the decorative Skeleton of the UI kit.
 */
export function LegalLoading() {
  return (
    <main
      id="conteudo"
      aria-busy="true"
      data-testid="legal-loading"
      className="mx-auto grid w-full max-w-[70ch] gap-3 px-4 py-6"
    >
      <p role="status" className="my-0 text-sm">
        {legalMessages.loading}
      </p>
      <Skeleton className="h-3.5 w-full" />
      <Skeleton className="h-3.5 w-full" />
      <Skeleton className="h-3.5 w-2/3" />
    </main>
  );
}
