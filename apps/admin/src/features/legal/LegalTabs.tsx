import Link from 'next/link';
import { cn } from '@/lib/utils';

/**
 * 261213-canvas-fidelity U5 (BR11.2; artboards AdminTermos and AdminPrivacidade; NFR12.4): the navigation between the
 * two public documents, in the rail of pills of the REAL tabs (`bg-muted`, the current one on the card surface). The
 * links always open the version in force, so on an old version the link of the other document leads to the one in
 * force, as today. Stateless and without text of its own: the name of the navigation and the names of the documents
 * come by property (from the legal catalog); no target, no style attribute.
 */
export function LegalTabs({
  current,
  label,
  titles,
}: {
  current: 'terms' | 'privacy';
  label: string;
  titles: { terms: string; privacy: string };
}) {
  const links: ReadonlyArray<['terms' | 'privacy', string]> = [
    ['terms', '/termos'],
    ['privacy', '/privacidade'],
  ];
  return (
    <nav aria-label={label} className="w-fit max-w-full rounded-full bg-muted p-1">
      <ul className="m-0 flex list-none flex-wrap gap-1 p-0">
        {links.map(([kind, href]) => {
          const active = kind === current;
          return (
            <li key={kind}>
              <Link
                href={href}
                aria-current={active ? 'page' : undefined}
                className={cn(
                  'flex min-h-10 items-center rounded-full px-4 text-sm font-semibold text-text-secondary no-underline transition-colors duration-150 outline-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring',
                  active && 'bg-card text-foreground shadow-sm',
                )}
              >
                {titles[kind]}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
