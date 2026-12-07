import { messages } from '@/lib/i18n/messages';

/**
 * The first focus of every page of the administrator app: "Pular para o conteúdo" leads to `main#conteudo`.
 *
 * 261206-frontend-redesign U4 (BR4.7): hidden until it receives the focus, then shown on top of the page with the
 * surface of the theme; the global focus outline of the base layer stays visible on it. Its rule of the old
 * globals.css became these Tailwind classes.
 */
export function SkipLink() {
  return (
    <a
      className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-2 focus:z-50 focus:rounded-md focus:bg-popover focus:px-3 focus:py-2 focus:text-foreground"
      href="#conteudo"
      data-testid="admin-skip-to-content"
    >
      {messages.app.skipToContent}
    </a>
  );
}
