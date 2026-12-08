import { cn } from '@/lib/utils';
import { cardClasses } from '@/components/ui/card';
import { pageTitleClasses } from '@/components/screen-classes';

/**
 * 261206-frontend-redesign U3 (BR3.1, BR3.7; NFR6.4): the Tailwind classes the REAL screens share in place of the old
 * `real-*` classes of legacy.css. Only the colors of theme.css; no text of their own.
 */

/** The main of the REAL area: the width of today (1080 px), its parts stacked with a gap, long values wrapping. */
export const realMainClasses = 'grid max-w-[67.5rem] content-start gap-6 [overflow-wrap:anywhere]';

/** The h1 of a REAL screen with the REAL badge next to its text. */
export const realTitleClasses = cn(pageTitleClasses, 'flex flex-wrap items-center gap-x-2 gap-y-1');

/** The amber side of a REAL card (the old `real-card`), added to a Card of the UI kit. */
export const realCardClasses = 'border-l-4 border-l-real';

/** A REAL card as plain classes, for an element that is not a Card (a list item, a cell of a grid). */
export const realTileClasses = cn(cardClasses, realCardClasses, 'gap-1 md:p-4');

/** The grid of the balance tiles (the old `real-grid`): as many 220 px columns as fit, one column at 360 px. */
export const realGridClasses =
  'my-0 grid grid-cols-[repeat(auto-fit,minmax(min(100%,13.75rem),1fr))] gap-3';

/** A label and its field stacked (the old `field`). */
export const realFieldClasses = 'grid min-w-0 gap-1.5';

/** A radio or a checkbox with its label on one line, wrapping its description below. */
export const realChoiceClasses = 'my-0 flex flex-wrap items-center gap-x-2 gap-y-1';
