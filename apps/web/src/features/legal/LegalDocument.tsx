'use client';

import { useState, type MouseEvent, type ReactNode } from 'react';
import { DeploymentFields, DpoEmail } from '@/features/legal/DeploymentFields';
import type { LegalDocuments, LegalText } from '@/features/legal/legal-api';
import {
  formatEffectiveDate,
  LEGAL_PATH,
  legalMessages,
  type LegalKind,
} from '@/features/legal/messages';
import { RetentionTable } from '@/features/legal/RetentionTable';
import {
  mutedText,
  noticeClasses,
  pageTitleClasses,
  sectionTitleClasses,
  subTitleClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { canvasCardVariants } from '@/components/ui/canvas/card';
import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U2 (W13, W14; BR2.10, BR2.17): one column of about 70 characters below 1280 px; from it,
 * the text column and the side column of the contents (the only nav child), which spans every row of the text. The rows
 * have no gap of their own (the empty rows of the span stay 0 tall); each child keeps its space with a bottom margin.
 */
const ARTICLE_CLASSES =
  // 261213-canvas-fidelity U3 (BR8.2; WebTermos): from 1280 px the contents are the LEFT column and the text the right
  // one, as in the canvas, by the grid only (the HTML order stays: the h1 first).
  // 261216-web-canvas-fidelity U3 (F10; BR3.19; Q11, D3-9; board WebTermos): the index "Nesta página" of 220 px beside
  // the article of 760 px from 1280 px; every section of the article in a box of the canvas (radius 20, 24 px).
  'grid min-w-0 max-w-[760px] gap-x-10 text-base leading-relaxed [overflow-wrap:anywhere] [&>*]:mb-4 [&_p]:my-0 xl:max-w-none xl:grid-cols-[220px_minmax(0,760px)] xl:[&>:not(nav)]:col-start-2';
/** 261216-web-canvas-fidelity U3 (BR3.19; WebTermos): the h2 of a section box, 20 px 700. */
const SECTION_TITLE = cn(sectionTitleClasses, 'm-0 text-[1.25rem] font-bold');
/** 261216-web-canvas-fidelity U3 (BR3.19; WebTermos): one section of the document in a box of the canvas. */
const SECTION_BOX = cn(canvasCardVariants(), 'grid gap-3');

/**
 * One legal page (T1 and T2 of the mockups, BR1.13 to BR1.15): title, version and effective date, the banner of an old
 * version, the "not published" notice, the PAPER notice, the summary, the table of contents (collapsed below 768 px)
 * and the sections; on the privacy page also the retention table, the deployment fields and the request button. Every
 * text is rendered as TEXT, never as HTML (NFR6.4). Each link of the contents moves the focus to its section heading.
 */
export function LegalDocument({
  document,
  kind,
  isCurrent,
  requestSlot,
  historySlot,
}: {
  document: LegalDocuments;
  kind: LegalKind;
  isCurrent: boolean;
  requestSlot?: ReactNode;
  historySlot?: ReactNode;
}) {
  const text = kind === 'terms' ? document.terms : document.privacy;
  return (
    // 261206-frontend-redesign U2 (W13, W14; BR2.10): a reading column of about 70 characters; from 1280 px the
    // contents sit in a side column that stays in view while the text scrolls, and below it they stay above the
    // sections, in the same place of the reading order as today (the DOM order does not change).
    <article className={ARTICLE_CLASSES} data-testid="legal-document">
      <h1
        id="legal-title"
        data-testid="legal-title"
        className={cn(
          pageTitleClasses,
          'm-0 text-[2.25rem] leading-tight font-bold tracking-title',
        )}
      >
        {legalMessages.title[kind]}
      </h1>
      <p data-testid="legal-version" className={mutedText}>
        {legalMessages.version(document.version, formatEffectiveDate(document.effectiveAt))}
        {document.provisional ? ` ${legalMessages.provisional}` : ''}
      </p>
      {!isCurrent && (
        <p
          className={noticeClasses('warning', 'block')}
          role="note"
          data-testid="legal-old-version-banner"
        >
          {legalMessages.notCurrent}{' '}
          <a href={LEGAL_PATH[kind]} className={textLinkClasses} data-testid="legal-current-link">
            {legalMessages.seeCurrent}
          </a>
        </p>
      )}
      {!document.publishable && (
        <p className={noticeClasses('warning')} role="note" data-testid="legal-not-publishable">
          {legalMessages.notPublishable}
        </p>
      )}
      {/* 261216-web-canvas-fidelity U3 (Q11, D3-9): the notice of the PAPER mode is the first box. */}
      <p className={cn(SECTION_BOX, 'block')} role="note" data-testid="legal-paper-notice">
        {legalMessages.paperNotice}
      </p>
      {text ? (
        <LegalTextBody
          text={text}
          afterSummary={kind === 'terms' ? <RiskNotice text={document.riskNotice} /> : null}
        />
      ) : (
        <MissingPolicy dpoEmail={document.deployment.dpoEmail} />
      )}
      {kind === 'terms' && !text && <RiskNotice text={document.riskNotice} />}
      {kind === 'privacy' && text && (
        <>
          <section
            aria-labelledby="legal-retention-heading"
            data-testid="legal-retention"
            className={SECTION_BOX}
          >
            <h2 id="legal-retention-heading" className={SECTION_TITLE}>
              {legalMessages.retentionHeading}
            </h2>
            <RetentionTable items={document.retention} />
          </section>
          <section aria-labelledby="legal-deployment-heading" className={SECTION_BOX}>
            <h2 id="legal-deployment-heading" className={SECTION_TITLE}>
              {legalMessages.deploymentHeading}
            </h2>
            <DeploymentFields
              storageLocation={document.deployment.storageLocation}
              internationalTransfer={document.deployment.internationalTransfer}
              dpoEmail={document.deployment.dpoEmail}
            />
          </section>
        </>
      )}
      {kind === 'privacy' && requestSlot && (
        <section aria-labelledby="legal-request-heading" className={SECTION_BOX}>
          <h2 id="legal-request-heading" className={SECTION_TITLE}>
            {legalMessages.requestHeading}
          </h2>
          {requestSlot}
        </section>
      )}
      {historySlot}
    </article>
  );
}

/**
 * Summary, contents and sections of one text. 261216-web-canvas-fidelity U3 (BR3.19; Q11; WebTermos): each one in a
 * box of the canvas, the risk notice of the terms right after the summary.
 */
function LegalTextBody({ text, afterSummary }: { text: LegalText; afterSummary?: ReactNode }) {
  return (
    <>
      {text.summary && text.summary.length > 0 && (
        <section
          aria-labelledby="legal-summary-heading"
          data-testid="legal-summary"
          className={SECTION_BOX}
        >
          <h2 id="legal-summary-heading" className={SECTION_TITLE}>
            {legalMessages.summaryHeading}
          </h2>
          <ul className="my-0 grid list-disc gap-1 pl-5">
            {text.summary.map((topic) => (
              <li key={topic}>{topic}</li>
            ))}
          </ul>
        </section>
      )}
      {afterSummary}
      {text.sections.length > 1 && <TableOfContents text={text} />}
      {text.sections.map((section) => (
        <section
          key={section.id}
          aria-labelledby={section.id}
          data-testid="legal-section"
          className={SECTION_BOX}
        >
          <h2
            id={section.id}
            tabIndex={-1}
            className={cn(
              SECTION_TITLE,
              'scroll-mt-6 focus:outline-2 focus:outline-offset-4 focus:outline-ring',
            )}
          >
            {section.title}
          </h2>
          {section.paragraphs.map((paragraph, index) => (
            <p key={`${section.id}-${index}`}>{paragraph}</p>
          ))}
        </section>
      ))}
    </>
  );
}

/** "Nesta página": a nav with one link per section; below 768 px it starts collapsed behind a toggle (CSS). */
function TableOfContents({ text }: { text: LegalText }) {
  const [open, setOpen] = useState(false);

  function focusSection(event: MouseEvent<HTMLAnchorElement>, id: string) {
    const heading = window.document.getElementById(id);
    if (!heading) {
      return;
    }
    event.preventDefault();
    window.history.replaceState(null, '', `#${id}`);
    heading.focus();
    heading.scrollIntoView?.();
  }

  return (
    // 261206-frontend-redesign U2 (BR2.10): below 768 px it starts collapsed behind the toggle, as today; from 1280 px it
    // is the side column, sticky while the text scrolls.
    <nav
      aria-label={legalMessages.tocLabel}
      className="group grid gap-2 rounded-lg border border-border bg-card px-4 py-3 text-sm xl:sticky xl:top-6 xl:col-start-1 xl:row-span-[99] xl:row-start-1 xl:max-h-[calc(100dvh-3rem)] xl:self-start xl:overflow-y-auto"
      data-open={open ? 'true' : 'false'}
      data-testid="legal-toc"
    >
      <button
        type="button"
        className={cn(
          buttonVariants({ variant: 'outline', size: 'sm' }),
          'justify-self-start md:hidden',
        )}
        aria-expanded={open}
        aria-controls="legal-toc-list"
        data-testid="legal-toc-toggle"
        onClick={() => setOpen((value) => !value)}
      >
        {open ? legalMessages.tocToggleClose : legalMessages.tocToggleOpen}
      </button>
      <p className="my-0 font-semibold max-md:group-data-[open=false]:hidden">
        {legalMessages.tocLabel}
      </p>
      <ol
        id="legal-toc-list"
        className="my-0 grid list-decimal gap-1 pl-5 max-md:group-data-[open=false]:hidden"
      >
        {text.sections.map((section) => (
          <li key={section.id}>
            <a
              href={`#${section.id}`}
              className={textLinkClasses}
              data-testid={`legal-toc-link-${section.id}`}
              onClick={(event) => focusSection(event, section.id)}
            >
              {section.title}
            </a>
          </li>
        ))}
      </ol>
    </nav>
  );
}

/** The risk notice of the version, after the terms. */
function RiskNotice({ text }: { text: LegalText }) {
  return (
    <section
      aria-labelledby="legal-risk-heading"
      data-testid="legal-risk-notice"
      className={SECTION_BOX}
    >
      <h2 id="legal-risk-heading" className={SECTION_TITLE}>
        {legalMessages.riskNoticeHeading}
      </h2>
      {text.sections.map((section) => (
        <div key={section.id} className="grid gap-3">
          {text.sections.length > 1 && <h3 className={subTitleClasses}>{section.title}</h3>}
          {section.paragraphs.map((paragraph, index) => (
            <p key={`${section.id}-${index}`}>{paragraph}</p>
          ))}
        </div>
      ))}
    </section>
  );
}

/** BR1.15: a legacy current version without a privacy policy. */
function MissingPolicy({ dpoEmail }: { dpoEmail: string | null }) {
  return (
    <section data-testid="legal-privacy-missing">
      <p className={noticeClasses('warning')}>{legalMessages.privacyMissing}</p>
      <p>
        {legalMessages.deployment.dpoEmail}:{' '}
        <DpoEmail email={dpoEmail} testId="legal-missing-dpo" />
      </p>
    </section>
  );
}
