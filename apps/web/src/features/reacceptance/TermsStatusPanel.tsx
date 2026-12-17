import type { TermsStatus } from '@/lib/api/guest-api';
import { formatInstant } from '@/lib/format/format';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import { reacceptanceHref } from '@/features/reacceptance/return-path';
import { noticeClasses, sectionTitleClasses, textLinkClasses } from '@/components/screen-classes';
import { cardClasses } from '@/components/ui/card';
import { cn } from '@/lib/utils';

const text = reacceptanceMessages.status;

/**
 * u3-reacceptance (BR3.10, F5, L2): the situation of the person before the effective current terms on the Account.
 * Up to date: the accepted version and its date. Not up to date (or no acceptance at all, `terms` absent): the text
 * that says so and the link "Aceitar a nova versão" to `/novo-aceite`, back to the Account afterwards. The state is
 * always in text, never only in a color.
 */
export function TermsStatusPanel({
  terms,
  timeZone,
}: {
  terms: TermsStatus | undefined;
  timeZone?: string;
}) {
  const upToDate = terms?.upToDate === true;
  return (
    // 261206-frontend-redesign U2 (W9): the situation of the terms in a Card of the Account.
    <section
      aria-labelledby="terms-status-heading"
      data-testid="terms-status-panel"
      className={cn(cardClasses, 'max-w-3xl [&_p]:my-0')}
    >
      <h2 id="terms-status-heading" className={sectionTitleClasses}>
        {text.heading}
      </h2>
      {terms && (
        <p data-testid="terms-status-accepted" className="text-sm">
          {text.accepted(terms.acceptedVersion, formatInstant(terms.acceptedAt, timeZone))}
        </p>
      )}
      {upToDate ? (
        <p data-testid="terms-status-up-to-date" className="text-sm">
          {text.upToDate}
        </p>
      ) : (
        <>
          <p className={noticeClasses('warning')} data-testid="terms-status-outdated">
            {terms ? text.outdated(terms.currentVersion) : text.none}
          </p>
          <a
            href={reacceptanceHref('/conta')}
            className={textLinkClasses}
            data-testid="terms-status-accept-link"
          >
            {text.acceptNew}
          </a>
        </>
      )}
    </section>
  );
}
