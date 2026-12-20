/**
 * 261206-frontend-redesign U1 (W2; BR1.16, BR1.23): the layout classes of the dashboard, in one place so the guard of
 * dashboard-layout.test.ts reads exactly what the screen uses.
 *
 * 261121-paper-real-unico U3 (BR10.1, AC4.5.1): below 768 px the cards stack in one column; a card never grows past its
 * column because of a long value or a badge, and long text wraps inside it (the full value stays, nothing is cut).
 *
 * 261216-web-canvas-fidelity U2 (board Main): the layout of the board. The main of the dashboard is at most 1180 px,
 * on the left, with 28 px above, 32 px on the sides from 768 px and 48 px below, and 24 px between its rows; the two
 * balance cards share columns of at least 300 px (auto-fit, 20 px apart); the chart (flex 999 1 480px) and "Do
 * scanner" (flex 1 1 300px) wrap in one row, 20 px apart. No fixed width and no nowrap: at 360 px every card takes the
 * whole width and the page never scrolls sideways.
 *
 * Manual validation of the founder (deviation from the board Main): the chart took almost the whole row and squeezed
 * "Do scanner" into 300 px; the chart now takes the whole width of the main and "Do scanner" sits below it, also at
 * the whole width, 20 px apart.
 */
export const DASHBOARD_MAIN_CLASSES = 'mx-0 grid max-w-content gap-6 pt-7 pb-12 md:pt-7 md:pb-12';

export const DASHBOARD_CARD_CLASSES = 'dashboard-card min-w-0 [overflow-wrap:anywhere]';

export const DASHBOARD_BALANCES_CLASSES =
  'grid grid-cols-[repeat(auto-fit,minmax(min(100%,300px),1fr))] gap-5 [&>*]:min-w-0';

export const DASHBOARD_MAIN_ROW_CLASSES = 'dashboard-main-row grid grid-cols-1 gap-5 [&>*]:min-w-0';

export const DASHBOARD_CHART_CARD_CLASSES = 'min-w-0';

export const DASHBOARD_SCANNER_CARD_CLASSES = 'min-w-0';
