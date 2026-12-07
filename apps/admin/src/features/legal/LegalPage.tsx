import Link from 'next/link';
import { SiteFooter } from '@/components/SiteFooter';
import { noticeClasses, pageTitleClasses, textLinkClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import {
  loadLegalPage,
  type LegalFetchSettings,
  type LegalPageData,
} from '@/features/legal/legal-api';
import { LegalDocument } from '@/features/legal/LegalDocument';
import { LEGAL_PATH, legalMessages, type LegalKind } from '@/features/legal/messages';
import { RequestButton } from '@/features/legal/RequestButton';
import { VersionHistory } from '@/features/legal/VersionHistory';

/**
 * `/termos` and `/privacidade` of the administrator app (FR2.1): built on the SERVER from L1, without a session and
 * outside the administrator entry; every page of this app stays `no-store` (middleware).
 */
export async function LegalPage({
  kind,
  requestedVersion,
  guestAppOrigin,
  settings,
}: {
  kind: LegalKind;
  requestedVersion?: string;
  guestAppOrigin: string;
  settings?: LegalFetchSettings;
}) {
  const data = await loadLegalPage(requestedVersion, settings);
  return (
    <LegalPageView
      kind={kind}
      data={data}
      requestedVersion={requestedVersion}
      guestAppOrigin={guestAppOrigin}
    />
  );
}

export function LegalPageView({
  kind,
  data,
  requestedVersion,
  guestAppOrigin,
}: {
  kind: LegalKind;
  data: LegalPageData;
  requestedVersion?: string;
  guestAppOrigin: string;
}) {
  return (
    // 261206-frontend-redesign U4 (A16, A17; BR4.15): a reading page outside the admin frame, as the legal pages of
    // apps/web (U2): the header with the brand and "Entrar", the reading column and the footer, with the classes of the
    // theme; from 320 px without sideways scroll.
    <div className="flex min-h-screen flex-col" data-testid={`legal-page-${kind}`}>
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-border bg-card px-4 py-3 md:px-6">
        <Link href="/" className="text-foreground no-underline" data-testid="legal-brand-link">
          <strong>{legalMessages.brand}</strong>
        </Link>
        <Link
          href="/"
          className={buttonVariants({ variant: 'outline', size: 'sm' })}
          data-testid="legal-sign-in-link"
        >
          {legalMessages.signIn}
        </Link>
      </header>
      <main
        id="conteudo"
        aria-labelledby="legal-title"
        className="mx-auto w-full max-w-6xl min-w-0 flex-1 px-4 py-6 [overflow-wrap:anywhere] md:px-6"
      >
        <LegalContent
          kind={kind}
          data={data}
          requestedVersion={requestedVersion}
          guestAppOrigin={guestAppOrigin}
        />
      </main>
      <SiteFooter />
    </div>
  );
}

function LegalContent({
  kind,
  data,
  requestedVersion,
  guestAppOrigin,
}: {
  kind: LegalKind;
  data: LegalPageData;
  requestedVersion?: string;
  guestAppOrigin: string;
}) {
  const path = LEGAL_PATH[kind];
  if (data.state === 'error') {
    const retryHref = requestedVersion
      ? `${path}?versao=${encodeURIComponent(requestedVersion)}`
      : path;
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
        <a className={buttonVariants()} href={retryHref} data-testid="legal-retry">
          {legalMessages.retry}
        </a>
      </div>
    );
  }
  if (data.state === 'not-found') {
    return (
      <div
        className={noticeClasses('warning', 'max-w-[70ch]')}
        role="alert"
        data-testid="legal-not-found"
      >
        <h1 id="legal-title" className={pageTitleClasses}>
          {legalMessages.notFoundTitle}
        </h1>
        <p>{legalMessages.notFoundBody}</p>
        <a href={path} className={textLinkClasses} data-testid="legal-current-link">
          {legalMessages.seeCurrent}
        </a>
      </div>
    );
  }
  return (
    <LegalDocument
      document={data.document}
      kind={kind}
      isCurrent={data.document.version === data.currentVersion}
      requestSlot={
        <RequestButton
          dpoEmail={data.document.deployment.dpoEmail}
          guestAppOrigin={guestAppOrigin}
        />
      }
      historySlot={
        data.history ? (
          <VersionHistory
            versions={data.history}
            currentVersion={data.currentVersion}
            basePath={path}
          />
        ) : null
      }
    />
  );
}

/** The single value of `?versao=` (the first one when repeated). */
export function versionParam(value: string | string[] | undefined): string | undefined {
  return Array.isArray(value) ? value[0] : value;
}
