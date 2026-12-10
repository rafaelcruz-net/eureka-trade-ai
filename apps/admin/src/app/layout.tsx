import type { Metadata } from 'next';
import { JetBrains_Mono, Plus_Jakarta_Sans } from 'next/font/google';
import type { ReactNode } from 'react';
import { SkipLink } from '@/components/SkipLink';
import { ApiProvider } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { AdminSessionProvider } from '@/features/auth/AdminSessionProvider';
import './globals.css';

// 261206-frontend-redesign U4 (BR4.21, NFR9.11): the fonts of the web, with the same variables that the copied
// theme.css reads; they are downloaded once in the build of the image and served by the app itself (font-src 'self'),
// only the weights in use, with swap so the text never waits for them. 261210-restyle-v2 U1 (BR4.1; C-06): Plus Jakarta
// Sans takes the place of Inter, with the variable the copied theme.css reads in --font-sans.
const plusJakartaSans = Plus_Jakarta_Sans({
  subsets: ['latin'],
  weight: ['400', '600', '700'],
  display: 'swap',
  variable: '--font-plus-jakarta-sans',
});
const jetBrainsMono = JetBrains_Mono({
  subsets: ['latin'],
  weight: ['400'],
  display: 'swap',
  variable: '--font-jetbrains-mono',
});

export const metadata: Metadata = {
  title: messages.app.name,
  robots: { index: false, follow: false },
};

// Rendered per request so the CSP nonce set by the middleware applies to the Next.js scripts (security-design.md).
export const dynamic = 'force-dynamic';

export default function RootLayout({ children }: { children: ReactNode }) {
  // Runtime (server-side) configuration; never a NEXT_PUBLIC_* variable (R-04 of the Infrastructure Design).
  const apiOrigin = process.env.API_ORIGIN ?? 'http://localhost:8080';
  return (
    <html lang="pt-BR" className={cn(plusJakartaSans.variable, jetBrainsMono.variable)}>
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
