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

/**
 * 261213-canvas-fidelity U2 (BR5.7; board "Main"): the chart of the P&L PAPER beside the card "Do scanner" from
 * 1280 px, the chart wider; one column below it.
 */
export const DASHBOARD_MAIN_ROW_CLASSES =
  'dashboard-main-row grid grid-cols-[minmax(0,1fr)] gap-4 md:gap-6 xl:grid-cols-[minmax(0,2fr)_minmax(0,1fr)] [&>*]:min-w-0';

/**
 * 261206-frontend-redesign U3 (BR3.9; the old `.pnl-modes` of legacy.css): the two blocks of the P&L inside the card of
 * the modes, Simulado (US$) and Real (SOL), never added. One shrinkable column below 768 px; from it, side by side when
 * each fits 320 px. A block never grows past its column, and a long value wraps inside it (261121-paper-real-unico U1,
 * C17; BR9.1, BR9.3; NFR5.2, NFR6.1).
 */
export const DASHBOARD_PNL_MODES_CLASSES =
  'grid grid-cols-[minmax(0,1fr)] gap-4 [overflow-wrap:anywhere] md:grid-cols-[repeat(auto-fit,minmax(min(100%,20rem),1fr))] [&>*]:min-w-0';
