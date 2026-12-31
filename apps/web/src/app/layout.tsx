import type { Metadata } from 'next';
import localFont from 'next/font/local';
import { headers } from 'next/headers';
import type { ReactNode } from 'react';
import { DesktopOnlyNotice } from '@/components/DesktopOnlyNotice';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { NonceProvider } from '@/lib/csp/NonceProvider';
import { ThemeScript } from '@/lib/theme/ThemeScript';
import { SessionProvider } from '@/features/auth/SessionProvider';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import './globals.css';

// The fonts are served by the app itself (the CSP only accepts font-src 'self'), only the weights in use, with swap so
// the text never waits for them. 261210-restyle-v2 U1 (BR4.1, NFR12.2; C-06): Plus Jakarta Sans takes the place of Inter
// for the text (400, 600, 700); JetBrains Mono stays for the numbers (400, 600). The variable names are those theme.css
// reads in --font-sans and --font-mono. Defect D-U1-1: next/font/google broke the image build when Google Fonts
// returned file URLs without an extension, so the WOFF2 files (Latin subset, SIL OFL 1.1, see fonts/OFL.txt) are kept in
// the repository and loaded by next/font/local; the build no longer needs the network for the fonts.
const plusJakartaSans = localFont({
  src: [
    { path: './fonts/plus-jakarta-sans-latin-400-normal.woff2', weight: '400', style: 'normal' },
    // 261216-web-canvas-fidelity U1 (BR1.6; NFR9.1, NFR9.2): the 500 of the canvas (font-medium). Only apps/web loads it;
    // apps/admin keeps the copy of the file and does not load the weight, so its look does not change.
    { path: './fonts/plus-jakarta-sans-latin-500-normal.woff2', weight: '500', style: 'normal' },
    { path: './fonts/plus-jakarta-sans-latin-600-normal.woff2', weight: '600', style: 'normal' },
    { path: './fonts/plus-jakarta-sans-latin-700-normal.woff2', weight: '700', style: 'normal' },
  ],
  display: 'swap',
  variable: '--font-plus-jakarta-sans',
});
const jetBrainsMono = localFont({
  src: [
    { path: './fonts/jetbrains-mono-latin-400-normal.woff2', weight: '400', style: 'normal' },
    // 261213-canvas-fidelity U1 (BR1.3; NFR13.2): the 500 of the canvas for the numbers (font-mono font-medium).
    { path: './fonts/jetbrains-mono-latin-500-normal.woff2', weight: '500', style: 'normal' },
    { path: './fonts/jetbrains-mono-latin-600-normal.woff2', weight: '600', style: 'normal' },
  ],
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
            <SessionProvider readStanding>
              {/* 261113-trading-real-bot U6: ONE live channel per person, kept across the navigations. */}
              <LiveChannelProvider>
                {/* 261229-cadastro-usuario U5: the wallet and the sale to sign of who can only leave. */}
                <SaleToSignProvider>
                  <DesktopOnlyNotice />
                  {children}
                </SaleToSignProvider>
              </LiveChannelProvider>
            </SessionProvider>
          </ApiProvider>
        </NonceProvider>
      </body>
    </html>
  );
}
