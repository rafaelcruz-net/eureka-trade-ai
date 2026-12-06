import type { Metadata } from 'next';
import { Inter, JetBrains_Mono } from 'next/font/google';
import { headers } from 'next/headers';
import type { ReactNode } from 'react';
import { DesktopOnlyNotice } from '@/components/DesktopOnlyNotice';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { NonceProvider } from '@/lib/csp/NonceProvider';
import { SessionProvider } from '@/features/auth/SessionProvider';
import { LiveChannelProvider } from '@/features/live/LiveChannelProvider';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import './globals.css';

// 261206-frontend-redesign U1 (BR1.4, NFR9.4): the fonts are downloaded at build time and served by the app itself
// (the CSP only accepts font-src 'self'), only the weights in use, with swap so the text never waits for them.
const inter = Inter({
  subsets: ['latin'],
  weight: ['400', '500', '600'],
  display: 'swap',
  variable: '--font-inter',
});
const jetBrainsMono = JetBrains_Mono({
  subsets: ['latin'],
  weight: ['400'],
  display: 'swap',
  variable: '--font-jetbrains-mono',
});

export const metadata: Metadata = {
  title: messages.app.name,
  // BR1.5: the tab icon is src/app/icon.svg (an "M" on the primary color), linked by the file convention of Next.js.
};

// Rendered per request so the CSP nonce set by the middleware applies to Next.js scripts.
export const dynamic = 'force-dynamic';

export default async function RootLayout({ children }: { children: ReactNode }) {
  // Runtime (server-side) configuration; never a NEXT_PUBLIC_* variable.
  const apiOrigin = process.env.API_ORIGIN ?? 'http://localhost:8080';
  // C5 (BR1.19): the nonce of this request, set by the middleware; the NonceProvider hands it to the Radix scroll lock.
  const nonce = (await headers()).get('x-nonce');
  return (
    <html lang="pt-BR" className={cn(inter.variable, jetBrainsMono.variable)}>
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
