import type { Metadata } from 'next';
import { LegalPage } from '@/features/legal/LegalPage';
import { legalMessages } from '@/features/legal/messages';

export const metadata: Metadata = { title: legalMessages.title.terms };

/** /termos of the administrator app (FR2.1): public, outside the administrator entry, rendered on the server, always
 * the current version (261221-textos-legais). */
export default async function TermsPage() {
  const guestAppOrigin = process.env.GUEST_APP_ORIGIN ?? 'http://localhost:3000';
  return <LegalPage kind="terms" guestAppOrigin={guestAppOrigin} />;
}
