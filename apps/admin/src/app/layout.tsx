import type { Metadata } from 'next';
import localFont from 'next/font/local';
import { headers } from 'next/headers';
import type { ReactNode } from 'react';
import { SkipLink } from '@/components/SkipLink';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { ThemeScript } from '@/lib/theme/ThemeScript';
import { cn } from '@/lib/utils';
import { AdminSessionProvider } from '@/features/auth/AdminSessionProvider';
import './globals.css';

// 261206-frontend-redesign U4 (BR4.21, NFR9.11): the fonts of the web, with the same variables that the copied
// theme.css reads; they are downloaded once in the build of the image and served by the app itself (font-src 'self'),
// only the weights in use, with swap so the text never waits for them. 261210-restyle-v2 U1 (BR4.1; C-06): Plus Jakarta
// Sans takes the place of Inter, with the variable the copied theme.css reads in --font-sans. Defect D-U1-1:
// next/font/google broke the image build when Google Fonts returned file URLs without an extension, so the WOFF2 files
// (the same copies as apps/web, Latin subset, SIL OFL 1.1, see fonts/OFL.txt) are kept in the repository and loaded by
// next/font/local; the build no longer needs the network for the fonts.
const plusJakartaSans = localFont({
  src: [
    { path: './fonts/plus-jakarta-sans-latin-400-normal.woff2', weight: '400', style: 'normal' },
    { path: './fonts/plus-jakarta-sans-latin-600-normal.woff2', weight: '600', style: 'normal' },
    { path: './fonts/plus-jakarta-sans-latin-700-normal.woff2', weight: '700', style: 'normal' },
  ],
  display: 'swap',
  variable: '--font-plus-jakarta-sans',
});
const jetBrainsMono = localFont({
  // 261213-canvas-fidelity U1 (BR1.3; NFR13.2): the same weights as apps/web, the 500 of the canvas for the numbers.
  src: [
    { path: './fonts/jetbrains-mono-latin-400-normal.woff2', weight: '400', style: 'normal' },
    { path: './fonts/jetbrains-mono-latin-500-normal.woff2', weight: '500', style: 'normal' },
    { path: './fonts/jetbrains-mono-latin-600-normal.woff2', weight: '600', style: 'normal' },
  ],
  display: 'swap',
  variable: '--font-jetbrains-mono',
});

export const metadata: Metadata = {
  title: messages.app.name,
  robots: { index: false, follow: false },
};

// Rendered per request so the CSP nonce set by the middleware applies to the Next.js scripts (security-design.md).
export const dynamic = 'force-dynamic';

export default async function RootLayout({ children }: { children: ReactNode }) {
  // Runtime (server-side) configuration; never a NEXT_PUBLIC_* variable (R-04 of the Infrastructure Design).
  const apiOrigin = process.env.API_ORIGIN ?? 'http://localhost:8080';
  // 261210-restyle-v2 U4 (BR1.4; NFR3.1, NFR11.1): the nonce of this request, which the middleware of the admin already
  // hands over in `x-nonce` and puts in script-src. The middleware itself does not change.
  const nonce = (await headers()).get('x-nonce');
  return (
    // 261210-restyle-v2 U4 (BR1.4, as in apps/web): the theme script is the first child of an explicit <head>, before
    // the stylesheets Next.js injects, so it runs before the first paint; it carries the nonce of this request and is
    // not rendered without one. It may put the class `dark` on <html> before React hydrates, hence
    // suppressHydrationWarning on <html> only.
    <html
      lang="pt-BR"
      className={cn(plusJakartaSans.variable, jetBrainsMono.variable)}
      suppressHydrationWarning
    >
      <head>
        <ThemeScript nonce={nonce} />
      </head>
      <body>
        {/* 261206-frontend-redesign U4 (BR4.7): still the first focus, now with Tailwind classes. */}
        <SkipLink />
        <ApiProvider apiOrigin={apiOrigin}>
          <AdminSessionProvider>{children}</AdminSessionProvider>
        </ApiProvider>
      </body>
    </html>
  );
}
