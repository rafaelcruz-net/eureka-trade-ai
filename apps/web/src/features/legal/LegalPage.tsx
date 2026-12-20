import Link from 'next/link';
import { Logo } from '@/components/shell/Logo';
import { SiteFooter } from '@/components/shell/SiteFooter';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { noticeClasses, pageTitleClasses, textLinkClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';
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
 * `/termos` and `/privacidade` of the guest app (FR2.1, F3): built on the SERVER from L1, without a session, with the
 * header (brand and "Entrar"), the document and the footer. `?versao=` shows an older version of the history.
 */
export async function LegalPage({
  kind,
  requestedVersion,
  settings,
}: {
  kind: LegalKind;
  requestedVersion?: string;
  settings?: LegalFetchSettings;
}) {
  const data = await loadLegalPage(requestedVersion, settings);
  return <LegalPageView kind={kind} data={data} requestedVersion={requestedVersion} />;
}

export function LegalPageView({
  kind,
  data,
  requestedVersion,
}: {
  kind: LegalKind;
  data: LegalPageData;
  requestedVersion?: string;
}) {
  return (
    // 261206-frontend-redesign U2 (W13, W14; BR2.10): the header with the brand and "Entrar", the reading page and the
    // footer, with the classes of the theme; from 320 px without sideways scroll.
    <div className="flex min-h-screen flex-col" data-testid={`legal-page-${kind}`}>
      {/* 261210-restyle-v2 U2 (W13, W14; BR5.1): the header of today with the mark of the canvas in the brand link and
          the "Tema escuro" button next to "Entrar", before the h1 (the Tab order from the title is unchanged). */}
      {/* 261216-web-canvas-fidelity U3 (BR3.19; WebTermos): the simple header of the canvas with "Entrar". */}
      <SimpleHeader
        brand={
          <Link href="/" className="text-foreground no-underline" data-testid="legal-brand-link">
            <Logo />
          </Link>
        }
        actions={
          <>
            <ThemeToggle />
            <Link
              href="/entrar"
              data-testid="legal-sign-in-link"
              className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            >
              {legalMessages.signIn}
            </Link>
          </>
        }
      />
      <main
        id="conteudo"
        aria-labelledby="legal-title"
        className="mx-auto w-full max-w-6xl min-w-0 flex-1 px-4 py-6 [overflow-wrap:anywhere] md:px-6"
      >
        <LegalContent kind={kind} data={data} requestedVersion={requestedVersion} />
      </main>
      {/* 261216-web-canvas-fidelity (WebTermos): the footer of the board, without the accepted version. */}
      <SiteFooter />
    </div>
  );
}

function LegalContent({
  kind,
  data,
  requestedVersion,
}: {
  kind: LegalKind;
  data: LegalPageData;
  requestedVersion?: string;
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
      requestSlot={<RequestButton dpoEmail={data.document.deployment.dpoEmail} />}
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
