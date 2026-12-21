import type { Metadata } from 'next';
import { LegalPage } from '@/features/legal/LegalPage';
import { legalMessages } from '@/features/legal/messages';

export const metadata: Metadata = { title: legalMessages.title.privacy };

/** /privacidade (FR2.1, US2.1, US2.4, US2.5): public, rendered on the server from L1, always the current version
 * (261221-textos-legais). */
export default async function PrivacyPage() {
  return <LegalPage kind="privacy" />;
}
