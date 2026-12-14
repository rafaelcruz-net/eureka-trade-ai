'use client';

import { useSessionAccount } from '@/components/shell/session-account';
import { legalMessages } from '@/features/legal/messages';

const text = legalMessages.footer;

/**
 * The footer of every screen (FR2.2, BR1.11): links to "Termos de uso" and "Privacidade"; with a session also
 * "Versão aceita: vX". Plain links, so the legal pages open without a session.
 */
export function SiteFooter({
  acceptedVersion,
  brand = false,
}: {
  acceptedVersion?: string | null;
  /** 261213-canvas-fidelity U1 (BR2.6): the brand "MemeTrade Analytics" at the end of the legal footer of the frame. */
  brand?: boolean;
}) {
  const link =
    'text-sm text-primary underline-offset-4 hover:underline outline-none focus-visible:ring-2 focus-visible:ring-ring rounded-sm';
  return (
    <footer
      className="site-footer mx-auto mt-8 flex w-full max-w-[75rem] flex-wrap items-center justify-between gap-4 border-t border-border px-4 py-4 text-sm text-muted-foreground md:px-6"
      data-testid="site-footer"
    >
      <nav aria-label={text.label} className="flex flex-wrap gap-4">
        <a href="/termos" className={link} data-testid="site-footer-terms-link">
          {text.terms}
        </a>
        <a href="/privacidade" className={link} data-testid="site-footer-privacy-link">
          {text.privacy}
        </a>
      </nav>
      {acceptedVersion ? (
        <span data-testid="site-footer-accepted-version">
          {text.acceptedVersion(acceptedVersion)}
        </span>
      ) : null}
      {brand ? <span data-testid="site-footer-brand">{legalMessages.brand}</span> : null}
    </footer>
  );
}

/**
 * The footer with the accepted version of the session, read once per session with the masked wallet. 261213-canvas-
 * fidelity U1 (BR2.6): the last block of the frame, a <footer> with the legal links, the version and the brand.
 */
export function SessionSiteFooter() {
  const account = useSessionAccount();
  return <SiteFooter acceptedVersion={account?.acceptedVersion ?? null} brand />;
}
