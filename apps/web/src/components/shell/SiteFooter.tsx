import { legalMessages } from '@/features/legal/messages';

const text = legalMessages.footer;

const LINK_CLASSES =
  'text-link underline hover:text-link-hover outline-none focus-visible:ring-2 focus-visible:ring-ring rounded-sm';

/**
 * The legal footer (FR2.2, BR1.11): the brand and the links to "Termos de uso" and "Política de privacidade". Plain
 * links, so the legal pages open without a session.
 *
 * 261216-web-canvas-fidelity, manual validation of the founder (2026-12-20; board WebTermos): the footer of the
 * board - a line above it on the surface of the cards, 20 px 32 px, 20 px apart, 14 px in the muted color, the brand
 * "MemeTrade Analytics" first and the two links in the color of the links. Only the public legal pages have it: the
 * screens of the frame have no footer in the canvas, and the account screen has the terms with the accepted version
 * and the privacy link. The accepted version is no longer in the footer.
 */
export function SiteFooter() {
  return (
    <footer
      className="site-footer flex w-full flex-wrap items-center gap-5 border-t border-border bg-card px-4 py-5 text-sm text-muted-foreground md:px-8"
      data-testid="site-footer"
    >
      <span data-testid="site-footer-brand">{legalMessages.brand}</span>
      <nav aria-label={text.label} className="flex flex-wrap gap-5">
        <a href="/termos" className={LINK_CLASSES} data-testid="site-footer-terms-link">
          {text.terms}
        </a>
        <a href="/privacidade" className={LINK_CLASSES} data-testid="site-footer-privacy-link">
          {text.privacy}
        </a>
      </nav>
    </footer>
  );
}
