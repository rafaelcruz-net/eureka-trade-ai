import { legalMessages } from '@/features/legal/messages';

const text = legalMessages.footer;

/**
 * The footer of every screen of the administrator app (FR2.2, BR1.11): links to "Termos de uso" and "Privacidade".
 * An administrator never accepts the guest terms, so there is no "Versão aceita" here.
 *
 * 261206-frontend-redesign U4 (BR4.7): the same links and test ids with the look of the footer of apps/web.
 */
export function SiteFooter() {
  const link =
    'text-sm text-primary underline-offset-4 hover:underline outline-none focus-visible:ring-2 focus-visible:ring-ring rounded-sm';
  return (
    <footer
      className="mx-auto mt-8 flex w-full max-w-[75rem] flex-wrap items-center justify-between gap-4 border-t border-border px-4 py-4 text-sm text-muted-foreground md:px-6"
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
    </footer>
  );
}
