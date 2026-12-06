/**
 * 261206-frontend-redesign U1 (W2; BR1.16, BR1.23): the layout classes of the dashboard, in one place so the guard of
 * dashboard-layout.test.ts reads exactly what the screen uses.
 *
 * 261121-paper-real-unico U3 (BR10.1, AC4.5.1): below 768 px the cards stack in one column; a card never grows past its
 * column because of a long value or a badge, and long text wraps inside it (the full value stays, nothing is cut).
 */
export const DASHBOARD_GRID_CLASSES =
  'dashboard-cards grid grid-cols-[minmax(0,1fr)] gap-4 md:grid-cols-[repeat(2,minmax(0,1fr))] md:gap-6 [&>*]:min-w-0';

export const DASHBOARD_CARD_CLASSES = 'dashboard-card min-w-0 [overflow-wrap:anywhere]';
