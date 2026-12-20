import {
  DASHBOARD_BALANCES_CLASSES,
  DASHBOARD_CARD_CLASSES,
  DASHBOARD_CHART_CARD_CLASSES,
  DASHBOARD_MAIN_CLASSES,
  DASHBOARD_MAIN_ROW_CLASSES,
  DASHBOARD_SCANNER_CARD_CLASSES,
} from '@/features/dashboard/layout';

/**
 * 261121-paper-real-unico U3 (BR10.1, AC4.5.1; defect of the run 45325572790, smoke "U3 8"): the dashboard "/"
 * scrolled sideways at 360 px. jsdom has no layout, so this guard checks the structure that prevents it; the
 * end-to-end spec measures the page at 360 px.
 *
 * 261216-web-canvas-fidelity U2 (board Main; adjusted test): the layout of the board. The guard checks the same
 * behaviour on the new classes: the balance cards share columns of at least 300 px that never exceed the width of the
 * page (min(100%, 300px)); the chart takes the whole width with "Do scanner" below it (manual validation of the
 * founder, a deviation from the board); a card never grows past its
 * column and wraps a long value; no fixed width nor nowrap; the main is at most 1180 px, on the left, 28/48 px.
 */
const all = [
  DASHBOARD_BALANCES_CLASSES,
  DASHBOARD_CARD_CLASSES,
  DASHBOARD_CHART_CARD_CLASSES,
  DASHBOARD_MAIN_CLASSES,
  DASHBOARD_MAIN_ROW_CLASSES,
  DASHBOARD_SCANNER_CARD_CLASSES,
].flatMap((classes) => classes.split(/\s+/));

describe('the layout of the dashboard at 360 px', () => {
  it('puts the balance cards in columns of at least 300 px that never exceed the page, 20 px apart', () => {
    const balances = DASHBOARD_BALANCES_CLASSES.split(/\s+/);
    expect(balances).toContain('grid');
    expect(balances).toContain('grid-cols-[repeat(auto-fit,minmax(min(100%,300px),1fr))]');
    expect(balances).toContain('gap-5');
    expect(balances).toContain('[&>*]:min-w-0');
  });

  it('puts the chart at the whole width and "Do scanner" below it, 20 px apart, each shrinking to the page', () => {
    expect(DASHBOARD_MAIN_ROW_CLASSES.split(/\s+/)).toEqual(
      expect.arrayContaining(['grid', 'grid-cols-1', 'gap-5', '[&>*]:min-w-0']),
    );
    expect(DASHBOARD_MAIN_ROW_CLASSES.split(/\s+/)).not.toContain('flex');
    expect(DASHBOARD_CHART_CARD_CLASSES.split(/\s+/)).toEqual(['min-w-0']);
    expect(DASHBOARD_SCANNER_CARD_CLASSES.split(/\s+/)).toEqual(['min-w-0']);
  });

  it('never lets a card grow past its column, and wraps a long value inside it', () => {
    const card = DASHBOARD_CARD_CLASSES.split(/\s+/);
    expect(card).toContain('min-w-0');
    expect(card).toContain('[overflow-wrap:anywhere]');
  });

  it('keeps the main of the board at most 1180 px on the left, 28 px above and 48 px below, 24 px between rows', () => {
    expect(DASHBOARD_MAIN_CLASSES.split(/\s+/)).toEqual(
      expect.arrayContaining(['mx-0', 'max-w-content', 'pt-7', 'pb-12', 'gap-6']),
    );
  });

  it('has no fixed width or nowrap on the classes of the dashboard', () => {
    for (const name of all) {
      expect(name).not.toMatch(/(^|:)w-\[\d+px\]/);
      expect(name).not.toMatch(/whitespace-nowrap/);
    }
  });
});
