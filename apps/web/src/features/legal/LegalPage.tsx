import Link from 'next/link';
import { Logo } from '@/components/shell/Logo';
import { SiteFooter } from '@/components/shell/SiteFooter';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { noticeClasses, pageTitleClasses } from '@/components/screen-classes';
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

/**
 * `/termos` and `/privacidade` of the guest app (FR2.1, F3): built on the SERVER from L1, without a session, with the
 * header (brand and "Entrar"), the document and the footer. 261221-textos-legais: only the current version, without the
 * history of versions and without `?versao=` (decision of the founder).
 */
export async function LegalPage({
  kind,
  settings,
}: {
  kind: LegalKind;
  settings?: LegalFetchSettings;
}) {
  const data = await loadLegalPage(settings);
  return <LegalPageView kind={kind} data={data} />;
}

export function LegalPageView({ kind, data }: { kind: LegalKind; data: LegalPageData }) {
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
        <LegalContent kind={kind} data={data} />
      </main>
      {/* 261216-web-canvas-fidelity (WebTermos): the footer of the board, without the accepted version. */}
      <SiteFooter />
    </div>
  );
}

function LegalContent({ kind, data }: { kind: LegalKind; data: LegalPageData }) {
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
      requestSlot={<RequestButton dpoEmail={data.document.deployment.dpoEmail} />}
    />
  );
}
