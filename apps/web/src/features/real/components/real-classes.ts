import { cn } from '@/lib/utils';
import { pageTitleClasses, plainTableClasses } from '@/components/screen-classes';
import { canvasCardVariants } from '@/components/ui/canvas/card';
import { optionCardClasses } from '@/components/ui/canvas/option-card';
import { segmentedGroupClasses } from '@/components/ui/canvas/segmented-control';
import { nativeControlClasses } from '@/components/ui/native-controls';

/**
 * 261206-frontend-redesign U3 (BR3.1, BR3.7; NFR6.4): the Tailwind classes the REAL screens share in place of the old
 * `real-*` classes of legacy.css. Only the colors of theme.css; no text of their own.
 *
 * 261216-web-canvas-fidelity U4 (BR4.4 to BR4.11; NFR2.3, NFR6.2): the values of the boards WebReal, WebRealAtivacao,
 * WebRealSaque, WebRealModo and WebRealOrdens, composed from the kit of the canvas of apps/web only
 * (`components/ui/canvas/*`); the kit shared with apps/admin is never changed for them.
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
 * in a column with a gap. It can be given to a CardSection (tailwind-merge keeps these values) or to any element that is
 * not a Card (a list item, a cell of a grid).
 *
 * 261216-web-canvas-fidelity U4 (BR4.5 to BR4.8; frontend-components "Medidas comuns"): the large card of the boards
 * (Saldo, Termos, Consentimento, Depositar, Sacar, the form of the mode, the export) is the card of the canvas
 * (`canvasCardVariants`, a file of apps/web only) with 28 px from 768 px.
 */
export const realPanelClasses = cn(canvasCardVariants(), 'md:p-7');

/**
 * 261216-web-canvas-fidelity U4 (BR4.5, BR4.6): the compact card of the boards (Modo, Teto de operação, P&L REAL,
 * Pronto, an order card below 768 px): the card of the canvas as it is, radius 20 and 24 px from 768 px. The screens
 * render it with `CanvasCard`, keeping `data-slot="card"`, the slot the tests of today read.
 */
export const realPanelCompactClasses = canvasCardVariants();

/**
 * The grid of the balance tiles (the old `real-grid`): as many columns as fit, one column at 360 px.
 * 261216-web-canvas-fidelity U4 (BR4.5): the base of 180 px of WebReal (it was 220 px).
 */
export const realGridClasses =
  'my-0 grid grid-cols-[repeat(auto-fit,minmax(min(100%,11.25rem),1fr))] gap-3';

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
 * the radius of 14 px and the padding of 14 px of the artboards. 261216-web-canvas-fidelity U4: the radius is the token
 * of the theme (`rounded-inner`, 14 px).
 */
export const realInsetClasses =
  'grid min-w-0 gap-1 rounded-inner bg-muted p-3.5 [overflow-wrap:anywhere]';

/** 261216-web-canvas-fidelity U4 (BR4.5, BR4.7): the label of a block of WebReal and WebRealSaque, 12 px muted. */
export const realInsetLabelClasses = 'text-xs text-muted-foreground';

/**
 * 261216-web-canvas-fidelity U4 (BR4.5, BR4.7; R-02 of the second review of the NFR design): the value of a block, in
 * JetBrains Mono of 15 px with the weight of the text (no 500), never broken in the middle of the number.
 */
export const realInsetValueClasses = cn(realValueClasses, 'm-0 text-base whitespace-nowrap');

/**
 * 261210-restyle-v2 U3 (W19; BR2.4): one mode of WebRealModo drawn as an option card around its NATIVE radio (the specs
 * drive it with check() and the label): the radio, then its label, then the description below the label. The card of
 * the checked radio takes the border of the primary color; the radio still says which one is checked.
 *
 * 261216-web-canvas-fidelity U4 (BR4.8; NFR3.4, NFR6.2): the classes of the option card of the canvas
 * (`optionCardClasses`: radius 16, padding 16, 14 px between the radio and the texts, the chosen one with the border of
 * the accent and `bg-option-selected`, a disabled one at 60%), over the grid of two columns of today. Only the constant:
 * the component `OptionCard` wraps the description in the label and would change the accessible name of the radio.
 */
export const realOptionCardClasses = cn(
  optionCardClasses,
  'my-0 grid grid-cols-[auto_minmax(0,1fr)] gap-x-3.5 gap-y-1 [&>input]:mt-0.5',
);

/** 261216-web-canvas-fidelity U4 (BR4.8): the native radio of a mode, 18 px with the accent color. */
export const realOptionRadioClasses = cn(nativeControlClasses.radio, 'size-[18px]');

/** The group of the option cards of the modes: no frame of its own, the cards stacked with a gap. */
export const realOptionGroupClasses = 'm-0 grid min-w-0 gap-3.5 border-0 p-0';

/**
 * 261210-restyle-v2 U3 (W20; BR2.5): the segmented rail of WebRealOrdens around the own tabs (role tablist): a pill on
 * the muted surface that wraps at 360 px. 261216-web-canvas-fidelity U4 (BR4.10): the rail of the canvas
 * (`segmentedGroupClasses`, only the constant: its buttons are `aria-pressed`, the tabs stay `role="tab"`).
 */
export const realSegmentRailClasses = cn(segmentedGroupClasses, 'w-fit max-w-full flex-wrap');

/**
 * One tab of the segmented rail (role tab). 261216-web-canvas-fidelity U4 (BR4.10; WebRealOrdens): 40 px high, 0 18 px,
 * 14 px 600, a pill; the other tab transparent in the support color; the selected one (aria-selected) on the active
 * segment of the theme with the text color, without border nor shadow. It is never said by color alone: aria-selected
 * says it. Own classes: the shared buttonVariants (kit of apps/admin) is no longer used here.
 */
export const realSegmentTabClasses =
  'inline-flex min-h-10 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent px-[1.125rem] text-sm font-semibold whitespace-nowrap text-text-secondary transition-colors duration-150 outline-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background aria-selected:bg-segment-active aria-selected:text-foreground';

/**
 * 261216-web-canvas-fidelity U4 (BR4.10, BR4.11; WebRealOrdens): the table of the orders and of the conditionals: the
 * plain table of the theme with the header of the board (upper case, 12 px, 600, muted, 0.04em), 12 px around the
 * cells and the thin lines between the rows.
 */
export const realTableClasses = cn(
  plainTableClasses,
  'my-0 [&_td]:py-3 [&_thead_th]:py-3 [&_thead_th]:text-xs [&_thead_th]:font-semibold [&_thead_th]:tracking-[0.04em] [&_thead_th]:text-muted-foreground [&_thead_th]:uppercase',
);

/** 261216-web-canvas-fidelity U4 (BR4.10, BR4.11): the card around a table of the REAL, radius 20, 8 by 12 px. */
export const realTableCardClasses = 'rounded-lg bg-card px-3 py-2';

/** 261216-web-canvas-fidelity U4 (BR4.5 to BR4.8): the notes of the cards, 13 px in the muted color. */
export const realNoteClasses = 'my-0 text-support text-muted-foreground';

/** 261216-web-canvas-fidelity U4 (BR4.6, BR4.7): the h2 of Termos, Consentimento, Depositar and Sacar, 22 px 700. */
export const realLargeTitleClasses = 'my-0 text-[1.375rem] leading-7 font-bold';
