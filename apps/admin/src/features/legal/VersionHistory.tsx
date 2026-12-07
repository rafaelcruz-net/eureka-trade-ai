import { sectionTitleClasses, textLinkClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';
import type { LegalVersionRef } from '@/features/legal/legal-api';
import { formatEffectiveDate, legalMessages } from '@/features/legal/messages';

/** The history of the published versions (FR8.1, BR1.9): newest first, links to `?versao=`, legacy as provisional. */
export function VersionHistory({
  versions,
  currentVersion,
  basePath,
}: {
  versions: LegalVersionRef[];
  currentVersion: string;
  basePath: string;
}) {
  if (versions.length === 0) {
    return null;
  }
  return (
    // 261206-frontend-redesign U4 (A16, A17): the same list with the classes of the theme, as in apps/web.
    <section aria-labelledby="legal-history-heading" data-testid="legal-history">
      <h2 id="legal-history-heading" className={cn(sectionTitleClasses, 'mt-4')}>
        {legalMessages.historyHeading}
      </h2>
      <ul className="my-0 grid list-none gap-1 p-0 text-sm">
        {versions.map((ref) => (
          <li key={ref.version}>
            <a
              className={textLinkClasses}
              href={
                ref.version === currentVersion
                  ? basePath
                  : `${basePath}?versao=${encodeURIComponent(ref.version)}`
              }
              data-testid={`legal-history-link-${ref.version}`}
            >
              {ref.version}
            </a>{' '}
            {formatEffectiveDate(ref.effectiveAt)}
            {ref.version === currentVersion ? ` ${legalMessages.historyCurrent}` : ''}
            {ref.provisional ? ` ${legalMessages.historyProvisional}` : ''}
          </li>
        ))}
      </ul>
    </section>
  );
}
