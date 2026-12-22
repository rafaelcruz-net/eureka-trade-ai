import { messages } from '@/lib/i18n/messages';
import { ThemeScript } from '@/lib/theme/ThemeScript';
import { FinalCall, Questions } from '@/sections/Closing';
import { Footer } from '@/sections/Footer';
import { Header } from '@/sections/Header';
import { Hero } from '@/sections/Hero';
import { Modes } from '@/sections/Modes';
import { Features, HowItWorks, Summary } from '@/sections/Product';
import { Ease, Security } from '@/sections/Trust';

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

/**
 * 261221-site-comercial U1 (F1, BR4.9 to BR4.12) and U4 (T1, T9): the whole page, in the order of the canvas, rendered
 * to HTML by the build. Only the three islands (the theme button, the form and the questions) come alive in the browser
 * (src/client.tsx); everything else is plain HTML, all of it visible without JavaScript.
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
          <Summary />
          <Features />
          <HowItWorks />
          <Modes />
          <Security />
          <Ease />
          <Questions />
          <FinalCall />
        </main>
        <Footer appOrigin={appOrigin} />
      </body>
    </html>
  );
}
