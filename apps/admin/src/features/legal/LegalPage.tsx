import Link from 'next/link';
import { SiteFooter } from '@/components/SiteFooter';
import { noticeClasses, pageTitleClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import {
  loadLegalPage,
  type LegalFetchSettings,
  type LegalPageData,
} from '@/features/legal/legal-api';
import { LegalDocument } from '@/features/legal/LegalDocument';
import { LEGAL_PATH, legalMessages, type LegalKind } from '@/features/legal/messages';
import { LegalTabs } from '@/features/legal/LegalTabs';
import { RequestButton } from '@/features/legal/RequestButton';
import { AdminEntryHeader } from '@/features/layout/AdminEntryHeader';

/**
 * `/termos` and `/privacidade` of the administrator app (FR2.1): built on the SERVER from L1, without a session and
 * outside the administrator entry; every page of this app stays `no-store` (middleware). 261221-textos-legais: only the
 * current version, without the history of versions and without `?versao=` (decision of the founder).
 */
export async function LegalPage({
  kind,
  guestAppOrigin,
  settings,
}: {
  kind: LegalKind;
  guestAppOrigin: string;
  settings?: LegalFetchSettings;
}) {
  const data = await loadLegalPage(settings);
  return <LegalPageView kind={kind} data={data} guestAppOrigin={guestAppOrigin} />;
}

export function LegalPageView({
  kind,
  data,
  guestAppOrigin,
}: {
  kind: LegalKind;
  data: LegalPageData;
  guestAppOrigin: string;
}) {
  return (
    // 261206-frontend-redesign U4 (A16, A17; BR4.15): a reading page outside the admin frame, as the legal pages of
    // apps/web (U2): the header with the brand and "Entrar", the reading column and the footer, with the classes of the
    // theme; from 320 px without sideways scroll.
    // 261210-restyle-v2 U4 (BR4.4, BR5.1; Q4; artboard AdminTermos, also for A17): the header of the screens without
    // the frame (brand and "Tema escuro"), with the brand link and the "Entrar" of today; still no menu of the frame
    // (admin-navigation absent); the reading column and the legal text do not change.
    <div className="flex min-h-screen flex-col" data-testid={`legal-page-${kind}`}>
      <AdminEntryHeader
        brandLink={{ href: '/', testId: 'legal-brand-link' }}
        className="border-b border-border bg-card"
      >
        <Link
          href="/"
          className={buttonVariants({ variant: 'outline', size: 'sm' })}
          data-testid="legal-sign-in-link"
        >
          {legalMessages.signIn}
        </Link>
      </AdminEntryHeader>
      {/* 261213-canvas-fidelity U5 (BR11.1 to BR11.3; artboards AdminTermos and AdminPrivacidade): the navigation
          "Documentos" between the header and the document, and the reading column up to 960 px. */}
      <main
        id="conteudo"
        aria-labelledby="legal-title"
        className="mx-auto grid w-full max-w-[60rem] min-w-0 flex-1 content-start gap-6 px-4 py-7 [overflow-wrap:anywhere] md:px-8"
      >
        <LegalTabs current={kind} label={legalMessages.tabsLabel} titles={legalMessages.title} />
        <LegalContent kind={kind} data={data} guestAppOrigin={guestAppOrigin} />
      </main>
      <SiteFooter />
    </div>
  );
}

function LegalContent({
  kind,
  data,
  guestAppOrigin,
}: {
  kind: LegalKind;
  data: LegalPageData;
  guestAppOrigin: string;
}) {
  if (data.state === 'error') {
    return (
      <div
        className={noticeClasses('destructive', 'max-w-[70ch]')}
        role="alert"
        data-testid="legal-error"
      >
        <h1 id="legal-title" className={pageTitleClasses}>
          {legalMessages.errorTitle}
        </h1>
        <p>{legalMessages.errorBody}</p>
        <a className={buttonVariants()} href={LEGAL_PATH[kind]} data-testid="legal-retry">
          {legalMessages.retry}
        </a>
      </div>
    );
  }
  return (
    <LegalDocument
      document={data.document}
      kind={kind}
      requestSlot={
        <RequestButton
          dpoEmail={data.document.deployment.dpoEmail}
          guestAppOrigin={guestAppOrigin}
        />
      }
    />
  );
}
