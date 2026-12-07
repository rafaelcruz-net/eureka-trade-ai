import { cn } from '@/lib/utils';

/**
 * 261206-frontend-redesign U4 (BR4.10 to BR4.16; contract C1): the Tailwind classes the admin screens share in place of
 * the old class names of globals.css (`notice`, `note`, `field-error`, `muted`, `unknown`, `pre-wrap`, `status-grid`,
 * `feedback-list`, `dialog-actions`, `goal-indicators`...), in the design of src/components/screen-classes.ts of
 * apps/web. Only the colors of theme.css; no text of their own. A notice keeps the element and the role of today (`p`
 * or `div`, `alert`, `status`, `note` or none) and takes the look of the Alert of the UI kit: a card with a colored
 * side.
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

/** The column of a screen: its parts one below the other, never wider than the page. */
export const pageClasses = 'grid min-w-0 gap-6';

/** The head of a screen: the h1 and its actions side by side, wrapping at 360 px. */
export const screenHeaderClasses = 'flex flex-wrap items-center justify-between gap-3';

/** The h1 of a screen. */
export const pageTitleClasses = 'my-0 text-2xl leading-8 font-semibold';

/** The h2 of a card or of a part of a screen. */
export const sectionTitleClasses = 'my-0 text-lg leading-7 font-semibold';

/** The h3 inside a card. */
export const subTitleClasses = 'my-0 text-base leading-6 font-semibold';

/** A paragraph of a screen. */
export const bodyText = 'my-0 text-sm leading-6';

/** A secondary line of text (help, intro, support code, the old `muted` and `note`). */
export const mutedText = 'my-0 text-sm text-muted-foreground';

/** The error of a field, next to it and linked by aria-describedby (the old `field-error`). */
export const fieldErrorText = 'my-0 text-sm text-destructive';

/** An amber warning in text (the old `notice` of the entry screen); the text always says the same. */
export const warningText = 'my-0 text-sm font-medium text-warning';

/** A label with its field below it. */
export const fieldClasses = 'grid min-w-0 gap-1.5';

/** A form of one column that never widens the page at 360 px (a long native <select> included). */
export const formClasses = 'grid min-w-0 grid-cols-[minmax(0,1fr)] gap-4';

/** A native <textarea> with the look of the Input of the UI kit. */
export const textareaClasses =
  'min-h-20 w-full min-w-0 rounded-md border border-input bg-card px-3 py-2 text-sm text-foreground transition-colors duration-150 outline-none placeholder:text-muted-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-60 aria-invalid:border-destructive';

/** A group of native controls with its visible legend. */
export const fieldsetClasses =
  'm-0 grid min-w-0 gap-3 rounded-lg border border-border px-4 pt-2 pb-4';

export const legendClasses = 'px-1 text-sm font-medium';

/**
 * Label and value pairs: stacked below 768 px, two columns from it; a long value wraps inside its column (NFR6.3).
 */
export const definitionListClasses =
  'my-0 grid grid-cols-[minmax(0,1fr)] gap-0.5 md:grid-cols-[max-content_minmax(0,1fr)] md:gap-x-4 md:gap-y-1.5 [&>dd]:m-0 [&>dd]:mb-2 [&>dd]:min-w-0 [&>dd]:[overflow-wrap:anywhere] [&>dt]:min-w-0 [&>dt]:font-medium [&>dt]:text-muted-foreground md:[&>dd]:mb-0';

/**
 * The cells of a dense table that keeps its native thead/tr/th/td markup inside the Table of the UI kit (the specs and
 * the tests read that structure): padding, the header in small muted text and fixed at the top of its TableScroll
 * region (BR4.10), a line between rows and the caption on top.
 */
export const denseTableClasses =
  '[&_caption]:caption-top [&_caption]:px-3 [&_caption]:pt-2 [&_caption]:pb-1 [&_caption]:text-left [&_caption]:text-sm [&_caption]:text-muted-foreground [&_tbody_tr]:border-b [&_tbody_tr]:border-border [&_tbody_tr]:transition-colors [&_tbody_tr]:duration-150 [&_tbody_tr:hover]:bg-muted/50 [&_td]:px-3 [&_td]:py-2 [&_td]:align-top [&_th]:px-3 [&_th]:py-2 [&_th]:text-left [&_th]:align-top [&_thead]:sticky [&_thead]:top-0 [&_thead]:z-10 [&_thead]:bg-card [&_thead_th]:text-xs [&_thead_th]:font-medium [&_thead_th]:whitespace-nowrap [&_thead_th]:text-muted-foreground [&_thead_tr]:border-b [&_thead_tr]:border-border';

/** A row of actions that wraps at 360 px. */
export const actionsClasses = 'flex flex-wrap items-center gap-2';

/** The buttons at the end of a dialog: they wrap at 360 px and sit on the right from 768 px. */
export const dialogActionsClasses = 'mt-2 flex flex-wrap items-center gap-2 md:justify-end';

/** A list without bullets whose items are separated by a line. */
export const dividedListClasses = 'my-0 grid list-none divide-y divide-border p-0';

/** A list of cards (feedback, goals, state cards): one column at 360 px, more as the width allows. */
export const cardGridClasses =
  'my-0 grid list-none grid-cols-[repeat(auto-fit,minmax(min(100%,16rem),1fr))] gap-4 p-0';

/** A value that is not known: its own color, italic and always with the word (never zero). */
export const unknownValueClasses = 'text-unknown italic';

/** Text that came from a person: line breaks kept, nothing interpreted, long words wrapped (the old `pre-wrap`). */
export const plainTextClasses = 'my-0 whitespace-pre-wrap [overflow-wrap:anywhere]';

/** A text link of a screen, with the focus ring of the theme. */
export const textLinkClasses =
  'rounded-sm text-primary underline-offset-4 outline-none hover:underline focus-visible:ring-2 focus-visible:ring-ring';

/** A list of bullets of a screen (Tailwind removes the default bullets). */
export const bulletListClasses = 'my-0 grid list-disc gap-1 pl-5 text-sm';
