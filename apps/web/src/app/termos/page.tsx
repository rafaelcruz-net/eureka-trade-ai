import type { Metadata } from 'next';
import { LegalPage } from '@/features/legal/LegalPage';
import { legalMessages } from '@/features/legal/messages';

export const metadata: Metadata = { title: legalMessages.title.terms };

/** /termos (FR2.1, US2.1): public, rendered on the server from L1, always the current version (261221-textos-legais). */
export default async function TermsPage() {
  return <LegalPage kind="terms" />;
}
