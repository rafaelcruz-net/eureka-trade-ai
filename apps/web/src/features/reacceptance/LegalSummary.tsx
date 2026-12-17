import type { CurrentLegalDocuments } from '@/lib/api/guest-api';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import { mutedText } from '@/components/screen-classes';
import { canvasTextLinkClasses as textLinkClasses } from '@/components/ui/canvas/button';
import { canvasCardTitleClasses, canvasCardVariants } from '@/components/ui/canvas/card';
import { cn } from '@/lib/utils';

const text = reacceptanceMessages.summary;

/** 261216-web-canvas-fidelity U3: one summary in a card of the canvas (radius 20, 24 px, gap 12 px). */
const SUMMARY_CARD = cn(canvasCardVariants(), 'gap-3');

/** The summary items as plain text: the documents are never rendered as HTML. */
function SummaryList({ items, testId }: { items: string[] | null; testId: string }) {
  if (!items || items.length === 0) {
    return (
      <p className={mutedText} data-testid={testId}>
        {text.unavailable}
      </p>
    );
  }
  return (
    <ul data-testid={testId} className="my-0 grid list-disc gap-1 pl-5 text-sm leading-relaxed">
      {items.map((item, index) => (
        <li key={index}>{item}</li>
      ))}
    </ul>
  );
}

/**
 * u3-reacceptance (BR3.7, BR3.8; US2.3, US4.1): the summary of the effective current terms and privacy policy (L1)
 * with the links to the full pages. The links open in ANOTHER tab (`target="_blank"`, `rel="noopener noreferrer"`), so
 * the marks of the boxes stay where they are. Headings are h2 under the h1 of the screen.
 */
export function LegalSummary({
  documents,
  idPrefix,
}: {
  documents: CurrentLegalDocuments;
  idPrefix: string;
}) {
  return (
    // 261206-frontend-redesign U2 (W11, W12; BR2.9): the summary as a reading block, at most about 70 characters wide.
    <section aria-label={text.label} data-testid={`${idPrefix}-summary`} className="grid gap-4">
      {/* 261213-canvas-fidelity U3 (BR7.4, BR7.5; deviation 30; WebNovoAceite): each summary in its own article with
          its h2 and the link to the full document, in another tab. The texts come from the API, as text.
          261216-web-canvas-fidelity U3 (BR3.17, BR3.18; Q10; WebNovoAceite, WebConvite): each article is a card of the
          canvas (h2 17 px 700, the list and the text link). */}
      <article aria-labelledby={`${idPrefix}-terms-summary-heading`} className={SUMMARY_CARD}>
        <h2 id={`${idPrefix}-terms-summary-heading`} className={canvasCardTitleClasses}>
          {text.termsHeading}
        </h2>
        <SummaryList items={documents.terms.summary ?? null} testId={`${idPrefix}-terms-summary`} />
        <a
          href="/termos"
          target="_blank"
          rel="noopener noreferrer"
          className={cn(textLinkClasses, 'text-sm')}
          data-testid={`${idPrefix}-terms-link`}
        >
          {text.readTerms} <span className="sr-only">{text.newTab}</span>
        </a>
      </article>
      <article aria-labelledby={`${idPrefix}-privacy-summary-heading`} className={SUMMARY_CARD}>
        <h2 id={`${idPrefix}-privacy-summary-heading`} className={canvasCardTitleClasses}>
          {text.privacyHeading}
        </h2>
        {documents.privacy ? (
          <SummaryList
            items={documents.privacy.summary ?? null}
            testId={`${idPrefix}-privacy-summary`}
          />
        ) : (
          <p className={mutedText} data-testid={`${idPrefix}-privacy-summary`}>
            {text.privacyMissing}
          </p>
        )}
        <a
          href="/privacidade"
          target="_blank"
          rel="noopener noreferrer"
          className={cn(textLinkClasses, 'text-sm')}
          data-testid={`${idPrefix}-privacy-link`}
        >
          {text.readPrivacy} <span className="sr-only">{text.newTab}</span>
        </a>
      </article>
    </section>
  );
}
