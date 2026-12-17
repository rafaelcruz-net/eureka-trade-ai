import { cn } from '@/lib/utils';
import { cardClasses } from '@/components/ui/card';
import { pageTitleClasses } from '@/components/screen-classes';

/**
 * 261206-frontend-redesign U3 (BR3.1, BR3.7; NFR6.4): the Tailwind classes the REAL screens share in place of the old
 * `real-*` classes of legacy.css. Only the colors of theme.css; no text of their own.
 */

/**
 * The main of the REAL area: its parts stacked with a gap, long values wrapping. 261213-canvas-fidelity U4 (BR6.4): the
 * 1180 px of the WebReal artboards (it was 1080 px). 261216-web-canvas-fidelity U1 (BR1.3): the width is the token of
 * the theme (max-w-content).
 */
export const realMainClasses = 'grid max-w-content content-start gap-6 [overflow-wrap:anywhere]';

/**
 * 261213-canvas-fidelity U4 (BR2.1, BR6.4): the narrower main of the activation (WebRealAtivacao), 880 px, the token of
 * the theme (max-w-form).
 */
export const realNarrowMainClasses = cn(realMainClasses, 'max-w-form');

/** The h1 of a REAL screen with the REAL badge next to its text. */
export const realTitleClasses = cn(pageTitleClasses, 'flex flex-wrap items-center gap-x-2 gap-y-1');

/**
 * 261213-canvas-fidelity U4 (BR6.3; founder Q1): the card of the WebReal artboards: the card surface and the line of the
 * theme, a radius of 20 px and a padding of 28 px (20 px below 768 px, so the 360 px screen keeps its width), its items
 * in a column with a gap. It replaces `realCardClasses` and `realTileClasses`: the violet side of the REAL leaves the
 * cards (the notices and the `real` Alert keep it). It can be given to a CardSection (tailwind-merge keeps these values)
 * or to any element that is not a Card (a list item, a cell of a grid).
 */
export const realPanelClasses = cn(cardClasses, 'rounded-[1.25rem] p-5 md:p-7');

/** The variant of 24 px of the same card (the "Pronto" step, the order cards below 768 px). */
export const realPanelCompactClasses = cn(cardClasses, 'rounded-[1.25rem] p-5 md:p-6');

/** The grid of the balance tiles (the old `real-grid`): as many 220 px columns as fit, one column at 360 px. */
export const realGridClasses =
  'my-0 grid grid-cols-[repeat(auto-fit,minmax(min(100%,13.75rem),1fr))] gap-3';

/** A label and its field stacked (the old `field`). */
export const realFieldClasses = 'grid min-w-0 gap-1.5';

/** A radio or a checkbox with its label on one line, wrapping its description below. */
export const realChoiceClasses = 'my-0 flex flex-wrap items-center gap-x-2 gap-y-1';

/**
 * 261210-restyle-v2 U3 (BR2.1, BR3.1): an amount in SOL or an address of the REAL in JetBrains Mono, with digits of the
 * same width (the `--font-mono` of theme.css). The text still comes only from money.ts.
 */
export const realValueClasses = 'font-mono tabular-nums';

/**
 * 261210-restyle-v2 U3 (BR2.1): a part of a REAL card on the muted surface of the theme (the parts of the balance and of
 * the P&L of WebReal, the address of WebRealSaque); it wraps a long value inside it. 261213-canvas-fidelity U4 (BR6.4):
 * the radius of 14 px and the padding of 14 px of the artboards.
 */
export const realInsetClasses =
  'grid min-w-0 gap-1 rounded-[0.875rem] bg-muted p-3.5 [overflow-wrap:anywhere]';

/**
 * 261210-restyle-v2 U3 (W19; BR2.4): one mode of WebRealModo drawn as an option card around its NATIVE radio (the specs
 * drive it with check() and the label): the radio, then its label, then the description below the label. The card of
 * the checked radio takes the border of the primary color and the accent surface of the theme; the radio still says
 * which one is checked. A disabled option keeps the muted cursor of the radio. Own classes of the REAL: the option card
 * of the U2 (`optionCardClasses`) is not used here. 261213-canvas-fidelity U4 (BR6.4): the radius of 16 px and the
 * padding of 16 px of the artboard.
 */
export const realOptionCardClasses =
  'my-0 grid grid-cols-[auto_minmax(0,1fr)] items-start gap-x-3 gap-y-1 rounded-2xl border border-border bg-card p-4 [&>input]:mt-1 has-[:checked]:border-primary has-[:checked]:bg-accent has-[:disabled]:cursor-not-allowed';

/** The group of the option cards of the modes: no frame of its own, the cards stacked with a gap. */
export const realOptionGroupClasses = 'm-0 grid min-w-0 gap-3 border-0 p-0';

/**
 * 261210-restyle-v2 U3 (W20; BR2.5): the segmented rail of WebRealOrdens around the own tabs (role tablist): a pill on
 * the muted surface that wraps at 360 px.
 */
export const realSegmentRailClasses =
  'flex w-fit max-w-full flex-wrap gap-1 rounded-full bg-muted p-1';

/**
 * One tab of the segmented rail (role tab): muted text on the rail; the selected one (aria-selected) takes the card
 * surface, a border and the text color, so it is never said by color alone. The classes of buttonVariants come first
 * (focus ring, pill); these replace its height, colors and hover.
 */
export const realSegmentTabClasses =
  'h-10 border border-transparent bg-transparent px-4 text-muted-foreground hover:bg-card hover:text-foreground aria-selected:border-border aria-selected:bg-card aria-selected:text-foreground';
