/**
 * 261206-frontend-redesign U2 (W7, W8; BR2.17; NFR6.2): one switch at 768 px for the lines of the P&L and the prorated
 * shares, as before the redesign. Below it the lines are cards with labels; from it, a table inside its own TableScroll.
 * Both stay in the markup (the specs and the Jest tests read either), and only one shows at a time. A card that takes
 * the focus (tabIndex -1) keeps the global focus outline.
 */
export const lineCardsClasses = 'my-0 grid list-none gap-2 p-0 md:hidden';

export const lineCardClasses =
  'rounded-md border border-border bg-card p-2 text-sm [overflow-wrap:anywhere]';

export const lineCardListClasses =
  'm-0 grid grid-cols-[minmax(0,1fr)_minmax(0,1fr)] gap-x-2 gap-y-0.5 [&>dd]:m-0 [&>dd]:min-w-0 [&>dt]:text-muted-foreground';

export const lineTableClasses = 'hidden md:block';
