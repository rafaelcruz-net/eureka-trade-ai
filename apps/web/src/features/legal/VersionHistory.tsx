import type { LegalVersionRef } from '@/features/legal/legal-api';
import { formatEffectiveDate, legalMessages } from '@/features/legal/messages';
import { sectionTitleClasses, textLinkClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';

/**
 * The history of the published versions (FR8.1, BR1.9, Could): newest first, each one a link to `?versao=`; the
 * current version is marked, and a legacy version reads as provisional.
 */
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
    // 261206-frontend-redesign U2 (W13, W14): the same list with the classes of the theme.
    <section aria-labelledby="legal-history-heading" data-testid="legal-history">
      <h2 id="legal-history-heading" className={cn(sectionTitleClasses, 'mt-4')}>
        {legalMessages.historyHeading}
      </h2>
      <ul className="my-0 grid list-none gap-1 p-0 text-sm">
        {versions.map((ref) => (
          <li key={ref.version}>
            <a
              href={
                ref.version === currentVersion
                  ? basePath
                  : `${basePath}?versao=${encodeURIComponent(ref.version)}`
              }
              className={textLinkClasses}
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
