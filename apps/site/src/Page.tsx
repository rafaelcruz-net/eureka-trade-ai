import { ThemeToggle } from '@/components/ThemeToggle';
import { outlinePill, primaryPill } from '@/components/pill';
import { InviteForm } from '@/features/invite/InviteForm';
import { INVITE_ID } from '@/features/invite/ids';
import { FORM_ISLAND, INVITE_LINK, THEME_ISLAND } from '@/islands';
import { messages } from '@/lib/i18n/messages';
import { ThemeScript } from '@/lib/theme/ThemeScript';

/** The files of the browser build and the two addresses fixed by the build (BR4.8). */
export interface PageProps {
  script: string;
  styles: string[];
  /** The two fonts of the first screen: the title and the text. */
  fonts: string[];
  icon: string;
  apiOrigin: string;
  appOrigin: string;
}

const CONTENT_ID = 'conteudo';
const TOP_ID = 'topo';

function Header({ appOrigin }: { appOrigin: string }) {
  return (
    <header id={TOP_ID} className="border-b border-border bg-card">
      <div className="mx-auto flex max-w-site flex-wrap items-center gap-x-7 gap-y-4 px-4 py-3.5 min-[480px]:px-6">
        <a
          href={`#${TOP_ID}`}
          className="inline-flex min-h-11 items-center gap-2.5 text-foreground no-underline"
          data-testid="site-brand"
        >
          <span
            aria-hidden="true"
            className="inline-flex size-9 items-center justify-center rounded-logo bg-primary font-bold text-primary-foreground"
          >
            {messages.app.initial}
          </span>
          <span className="text-[18px] font-bold tracking-[-0.01em]">{messages.app.name}</span>
        </a>
        <div className="ml-auto flex flex-wrap items-center gap-2 min-[480px]:gap-2.5">
          <div data-island={THEME_ISLAND} className="contents noscript:hidden">
            <ThemeToggle />
          </div>
          <a
            href={`${appOrigin}/entrar`}
            className={outlinePill('min-h-11 px-4.5 text-sm')}
            data-testid="site-sign-in"
          >
            {messages.header.signIn}
          </a>
          <a
            href={`#${INVITE_ID}`}
            className={primaryPill('min-h-11 px-5 text-sm')}
            data-testid={INVITE_LINK}
          >
            {messages.header.askInvite}
          </a>
        </div>
      </div>
    </header>
  );
}

function Hero({ apiOrigin, appOrigin }: { apiOrigin: string; appOrigin: string }) {
  return (
    <section aria-labelledby="hero-title" className="bg-hero">
      <div className="mx-auto max-w-site px-4 pt-20 pb-22 min-[480px]:px-6">
        <div className="flex max-w-hero-column flex-col gap-6">
          <h1
            id="hero-title"
            className="m-0 text-[clamp(38px,5vw,60px)] leading-[1.06] font-bold tracking-[-0.035em]"
          >
            {messages.hero.title}
          </h1>
          <p className="m-0 max-w-hero-text text-[18px] text-text-secondary">
            {messages.hero.text}
          </p>
          <div data-island={FORM_ISLAND} data-api-origin={apiOrigin} className="noscript:hidden">
            <InviteForm apiOrigin={apiOrigin} />
          </div>
          <noscript>
            <p className="m-0 max-w-hero-text rounded-inner border border-border bg-card px-4 py-3.5 font-semibold text-text-secondary">
              {messages.invite.noScript}
            </p>
          </noscript>
          <div className="flex max-w-hero-text flex-col gap-2 text-support text-muted-foreground">
            <p className="m-0">
              {messages.hero.policyBefore}
              <a
                href={`${appOrigin}/privacidade`}
                className="text-link underline hover:text-link-hover"
                data-testid="site-privacy-link"
              >
                {messages.hero.policyLink}
              </a>
              {messages.hero.policyAfter}
            </p>
            <p className="m-0">{messages.hero.risk}</p>
          </div>
        </div>
      </div>
    </section>
  );
}

/**
 * 261221-site-comercial U1 (F1, BR4.9 to BR4.12): the whole page, rendered to HTML by the build. Only the two islands
 * (the theme button and the form) come alive in the browser (src/client.tsx); everything else is plain HTML. The
 * sections, their links in the header, the preview of the app and the footer are U4.
 *
 * The theme script comes before the stylesheet, so it runs before the first paint (BR4.1).
 */
export function Page({ script, styles, fonts, icon, apiOrigin, appOrigin }: PageProps) {
  return (
    <html lang="pt-BR">
      <head>
        <meta charSet="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        <ThemeScript />
        <title>{messages.app.title}</title>
        <meta name="description" content={messages.app.description} />
        <link rel="icon" type="image/svg+xml" href={icon} />
        {fonts.map((href) => (
          <link
            key={href}
            rel="preload"
            as="font"
            type="font/woff2"
            crossOrigin="anonymous"
            href={href}
          />
        ))}
        {styles.map((href) => (
          <link key={href} rel="stylesheet" href={href} />
        ))}
        <script type="module" src={script} />
      </head>
      <body>
        <a
          className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-4 focus:z-50 focus:inline-flex focus:min-h-11 focus:items-center focus:rounded-md focus:bg-popover focus:px-3 focus:text-foreground"
          href={`#${CONTENT_ID}`}
          data-testid="skip-to-content-link"
        >
          {messages.app.skipToContent}
        </a>
        <Header appOrigin={appOrigin} />
        <main id={CONTENT_ID} tabIndex={-1} className="outline-none">
          <Hero apiOrigin={apiOrigin} appOrigin={appOrigin} />
        </main>
      </body>
    </html>
  );
}
