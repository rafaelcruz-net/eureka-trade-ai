import type { CurrentLegalDocuments } from '@/lib/api/guest-api';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import { mutedText, subTitleClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';

const text = reacceptanceMessages.summary;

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
    <section
      aria-label={text.label}
      data-testid={`${idPrefix}-summary`}
      className="grid max-w-[70ch] gap-2 rounded-lg border border-border bg-muted/40 p-4"
    >
      <h2 id={`${idPrefix}-terms-summary-heading`} className={subTitleClasses}>
        {text.termsHeading}
      </h2>
      <SummaryList items={documents.terms.summary ?? null} testId={`${idPrefix}-terms-summary`} />
      <h2 id={`${idPrefix}-privacy-summary-heading`} className={cn(subTitleClasses, 'mt-2')}>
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
      <nav aria-label={text.linksLabel}>
        <ul className="my-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-sm">
          <li>
            <a
              href="/termos"
              target="_blank"
              rel="noopener noreferrer"
              data-testid={`${idPrefix}-terms-link`}
            >
              {text.readTerms}
            </a>
          </li>
          <li>
            <a
              href="/privacidade"
              target="_blank"
              rel="noopener noreferrer"
              data-testid={`${idPrefix}-privacy-link`}
            >
              {text.readPrivacy}
            </a>
          </li>
        </ul>
      </nav>
    </section>
  );
}
