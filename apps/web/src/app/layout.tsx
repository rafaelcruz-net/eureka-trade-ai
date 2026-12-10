import type { Metadata } from 'next';
import { JetBrains_Mono, Plus_Jakarta_Sans } from 'next/font/google';
import { headers } from 'next/headers';
import type { ReactNode } from 'react';
import { DesktopOnlyNotice } from '@/components/DesktopOnlyNotice';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { NonceProvider } from '@/lib/csp/NonceProvider';
import { ThemeScript } from '@/lib/theme/ThemeScript';
import { SessionProvider } from '@/features/auth/SessionProvider';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import './globals.css';

// The fonts are downloaded at build time and served by the app itself (the CSP only accepts font-src 'self'), only the
// weights in use, with swap so the text never waits for them. 261210-restyle-v2 U1 (BR4.1, NFR12.2; C-06): Plus Jakarta
// Sans takes the place of Inter for the text (400, 600, 700); JetBrains Mono stays for the numbers (400, 600). The
// variable names are those theme.css reads in --font-sans and --font-mono.
const plusJakartaSans = Plus_Jakarta_Sans({
  subsets: ['latin'],
  weight: ['400', '600', '700'],
  display: 'swap',
  variable: '--font-plus-jakarta-sans',
});
const jetBrainsMono = JetBrains_Mono({
  subsets: ['latin'],
  weight: ['400', '600'],
  display: 'swap',
  variable: '--font-jetbrains-mono',
});

export const metadata: Metadata = {
  title: messages.app.name,
  // The tab icon is src/app/icon.svg, linked by the file convention of Next.js. 261210-restyle-v2 U1 (BR1.4): a light
  // "M" on graphite, neutral in both themes (the browser draws it outside the page, where the theme does not reach).
};

// Rendered per request so the CSP nonce set by the middleware applies to Next.js scripts.
export const dynamic = 'force-dynamic';

export default async function RootLayout({ children }: { children: ReactNode }) {
  // Runtime (server-side) configuration; never a NEXT_PUBLIC_* variable.
  const apiOrigin = process.env.API_ORIGIN ?? 'http://localhost:8080';
  // C5 (BR1.19): the nonce of this request, set by the middleware; the NonceProvider hands it to the Radix scroll lock.
  const nonce = (await headers()).get('x-nonce');
  return (
    // 261210-restyle-v2 U1 (BR3.1, BR3.4; security-design.md "Hidratação e <head>"): the theme script is the first child
    // of an explicit <head>, before the stylesheets Next.js injects, so it runs before the first paint; it carries the
    // nonce of this request and is not rendered without one. It may put the class `dark` on <html> before React
    // hydrates, hence suppressHydrationWarning on <html> only.
    <html
      lang="pt-BR"
      className={cn(plusJakartaSans.variable, jetBrainsMono.variable)}
      suppressHydrationWarning
    >
      <head>
        <ThemeScript nonce={nonce} />
      </head>
      <body>
        <a
          className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-2 focus:z-50 focus:rounded-md focus:bg-popover focus:px-3 focus:py-2 focus:text-foreground"
          href="#conteudo"
          data-testid="skip-to-content-link"
        >
          {messages.app.skipToContent}
        </a>
        <NonceProvider nonce={nonce}>
          <ApiProvider apiOrigin={apiOrigin} redirectOnTermsReacceptance>
            <SessionProvider>
              {/* 261113-trading-real-bot U6: ONE live channel per person, kept across the navigations. */}
              <LiveChannelProvider>
                <DesktopOnlyNotice />
                {children}
              </LiveChannelProvider>
            </SessionProvider>
          </ApiProvider>
        </NonceProvider>
      </body>
    </html>
  );
}
