import { canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U2 (BR2.12, BR2.13; contract C1): the Tailwind classes the PAPER screens share in place of
 * the old class names of legacy.css (`notice`, `muted`, `field-error`, `hypotheses`, `totals`, fieldsets). Only the
 * colors of theme.css; no text of their own. A notice keeps the element and the role of today (`p` or `div`, `alert`,
 * `status`, `note` or none) and takes the look of the Alert of the UI kit: a card with a colored side.
 */
export type NoticeTone = 'default' | 'destructive' | 'warning' | 'real';

const NOTICE_BASE =
  'my-0 grid justify-items-start gap-2 rounded-lg border border-l-4 border-border bg-card px-4 py-3 text-sm text-card-foreground [overflow-wrap:anywhere] [&_p]:m-0';

const NOTICE_SIDE: Record<NoticeTone, string> = {
  default: 'border-l-primary',
  destructive: 'border-l-destructive',
  warning: 'border-l-warning',
  real: 'border-l-real',
};

/** The notice of a screen, with the colored side of its tone (never the only signal: the text says the same). */
export function noticeClasses(tone: NoticeTone = 'default', className?: string): string {
  return cn(NOTICE_BASE, NOTICE_SIDE[tone], className);
}

/** A secondary line of text (help, intro, support code). */
export const mutedText = 'my-0 text-sm text-muted-foreground';

/** The error of a field, next to it and linked by aria-describedby. */
export const fieldErrorText = 'my-0 text-sm text-destructive';

/** A group of native controls with its visible legend. */
export const fieldsetClasses =
  'm-0 grid min-w-0 gap-3 rounded-lg border border-border px-4 pt-2 pb-4';

export const legendClasses = 'px-1 text-sm font-medium';

/** A label with its field below it. */
export const fieldClasses = 'grid min-w-0 gap-1.5';

/** The h2 of a card or of a part of a screen. */
export const sectionTitleClasses = 'my-0 text-lg leading-7 font-semibold';

/** The h3 inside a card. */
export const subTitleClasses = 'my-0 text-base leading-6 font-semibold';

/** The h1 of a screen outside BotsShell (account, invite, re-acceptance, legal pages). */
export const pageTitleClasses = 'my-0 text-2xl leading-8 font-semibold';

/**
 * Label and value pairs (the old `totals` and `hypotheses`): stacked below 768 px, two columns from it; a long value
 * wraps inside its column (NFR6.2).
 */
export const definitionListClasses =
  'my-0 grid grid-cols-[minmax(0,1fr)] gap-0.5 md:grid-cols-[max-content_minmax(0,1fr)] md:gap-x-4 md:gap-y-1.5 [&>dd]:m-0 [&>dd]:mb-2 [&>dd]:min-w-0 [&>dd]:[overflow-wrap:anywhere] [&>dt]:min-w-0 [&>dt]:font-medium [&>dt]:text-muted-foreground md:[&>dd]:mb-0';

/**
 * The cells of a table that keeps its native thead/tr/th/td markup inside the Table of the UI kit (the specs read that
 * structure): padding, the header in small muted text, a line between rows and the caption on top.
 */
export const plainTableClasses =
  '[&_caption]:caption-top [&_caption]:px-3 [&_caption]:pt-2 [&_caption]:pb-1 [&_caption]:text-left [&_caption]:text-sm [&_caption]:text-muted-foreground [&_tbody_tr]:border-b [&_tbody_tr]:border-border [&_td]:px-3 [&_td]:py-2 [&_td]:align-top [&_th]:px-3 [&_th]:py-2 [&_th]:text-left [&_th]:align-top [&_thead_th]:text-xs [&_thead_th]:font-medium [&_thead_th]:whitespace-nowrap [&_thead_th]:text-muted-foreground [&_thead_tr]:border-b [&_thead_tr]:border-border';

/**
 * 261210-restyle-v2 U2 (W5, W6; BR2.1, BR2.2): one option of a group of native radios drawn as the option card of
 * WebBotNovo: a bordered card that takes the accent surface when its radio is checked (the radio still says it).
 */
export const optionCardClasses =
  'grid grid-cols-[auto_minmax(0,1fr)] items-center gap-x-3 gap-y-1 rounded-md border border-border bg-card p-3 [&>p]:col-start-2 has-[:checked]:border-primary has-[:checked]:bg-accent';

/**
 * 261210-restyle-v2 U2 (W4, W8; BR2.1, BR2.4): the label of one native radio drawn as a pill of a rail of the canvas
 * (the filter by mode of WebBots, the periods of WebPnl), 44 px tall; the checked pill takes the accent surface (the
 * radio still says which one is checked). The rail around them is `pillRailClasses`, which wraps at 360 px.
 */
export const pillRadioClasses =
  'inline-flex min-h-11 cursor-pointer items-center gap-2 rounded-full border border-border px-4 text-sm font-medium has-[:checked]:border-primary has-[:checked]:bg-accent has-[:checked]:text-accent-foreground';

export const pillRailClasses = 'flex flex-wrap gap-2';

/**
 * 261213-canvas-fidelity U3 (BR5.3, W8; WebPnl): the segmented control of the periods of the canvas, one native radio
 * per segment; the checked segment takes the surface `--segment-active` (the radio still says which one is checked).
 * The rail wraps at 360 px.
 */
export const segmentRailClasses = 'flex flex-wrap gap-1 rounded-lg bg-muted p-1';

export const segmentRadioClasses =
  'inline-flex min-h-11 cursor-pointer items-center gap-2 rounded-md px-3 text-sm font-medium text-muted-foreground has-[:checked]:bg-segment-active has-[:checked]:text-foreground';

/**
 * 261216-web-canvas-fidelity U1 (BR1.2; team.md "Links"): a link of text, in the link color of the theme, underlined
 * and darker on hover (the hover color is in the theme too). The base rule of `a` is gone from globals.css, so every
 * text link of a screen carries these classes; a link with the look of a button uses buttonVariants instead.
 */
export const textLinkClasses = canvasTextLinkClasses;

/**
 * 261216-web-canvas-fidelity U1 (BR1.1): a list with its bullets, now that the base rules of ul and ol are gone.
 */
export const bulletListClasses = 'my-0 grid list-disc gap-1 pl-5';

/** A row of actions that wraps at 360 px. */
export const actionsClasses = 'flex flex-wrap items-center gap-2';

/** The buttons at the end of a dialog: they wrap at 360 px and sit on the right from 768 px. */
export const dialogActionsClasses = 'mt-2 flex flex-wrap items-center gap-2 md:justify-end';

/** A list without bullets whose items are separated by a line. */
export const dividedListClasses = 'my-0 grid list-none divide-y divide-border p-0';

/**
 * 261210-restyle-v2 U2 (BR4.1, BR6.2): the extra classes of the neutral Badge that shows an unknown value with its
 * reason (always with the word, never zero): it wraps, even inside a long identifier, so it never widens the page at
 * 360 px. It replaces the italic `unknownValueClasses` of the previous look, which no screen uses any more.
 */
export const unknownBadgeClasses = 'whitespace-normal [overflow-wrap:anywhere]';

/** The color of a signed amount; the sign and the word always come with it (BR2.8). */
export function signColorClasses(sign: 'gain' | 'loss' | 'zero' | string): string {
  if (sign === 'gain') {
    return 'text-gain';
  }
  if (sign === 'loss') {
    return 'text-loss';
  }
  return 'text-foreground';
}
