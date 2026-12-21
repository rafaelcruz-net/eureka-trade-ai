import type { Metadata } from 'next';
import { LegalPage } from '@/features/legal/LegalPage';
import { legalMessages } from '@/features/legal/messages';

export const metadata: Metadata = { title: legalMessages.title.privacy };

/** /privacidade of the administrator app (FR2.1, FR2.4): public, outside the administrator entry, always the current
 * version (261221-textos-legais). */
export default async function PrivacyPage() {
  const guestAppOrigin = process.env.GUEST_APP_ORIGIN ?? 'http://localhost:3000';
  return <LegalPage kind="privacy" guestAppOrigin={guestAppOrigin} />;
}
