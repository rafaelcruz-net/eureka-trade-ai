'use client';

import Link from 'next/link';
import { ExitShell } from '@/components/shell/ExitShell';
import { canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { useSession } from '@/features/auth/SessionProvider';
import { DataRequestsSection } from '@/features/data-requests/DataRequestsSection';
import { messages } from '@/lib/i18n/messages';

const text = messages.account;

/**
 * 261229-cadastro-usuario U5, screen 22 (F6 item 7; US3.2; board ContaSoPedidos): the account of who can only leave:
 * the requests about the own data and the two documents. The data of the account are a closed route and are not read.
 */
export function ExitAccount({ timeZone }: { timeZone?: string }) {
  const { expire } = useSession();
  return (
    <ExitShell current="account" titleId="exit-account-title" title={text.title}>
      <DataRequestsSection timeZone={timeZone} onSessionEnded={expire} />
      <CanvasCard as="section" aria-labelledby="exit-documents-title" data-testid="exit-documents">
        <h2 id="exit-documents-title" className={canvasCardTitleClasses}>
          {text.documents}
        </h2>
        <p className="my-0">
          <Link href="/termos" className={canvasTextLinkClasses} data-testid="exit-terms-link">
            {text.termsLink}
          </Link>
          {' · '}
          <Link
            href="/privacidade"
            className={canvasTextLinkClasses}
            data-testid="exit-privacy-link"
          >
            {text.privacyLink}
          </Link>
        </p>
      </CanvasCard>
    </ExitShell>
  );
}
