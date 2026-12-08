import {
  DASHBOARD_CARD_CLASSES,
  DASHBOARD_GRID_CLASSES,
  DASHBOARD_PNL_MODES_CLASSES,
} from '@/features/dashboard/layout';

/**
 * 261121-paper-real-unico U3 (BR10.1, AC4.5.1; defect of the run 45325572790, smoke "U3 8"): the dashboard "/"
 * scrolled sideways at 360 px. The cards sat in two fixed columns at every width, about 110 px of content each, and a
 * long value or a badge pushed the page. jsdom has no layout, so this guard checks the structure that prevents it; the
 * end-to-end spec measures the page at 360 px.
 *
 * 261206-frontend-redesign U1 (adjusted test, Step 13 of the plan): the rules left the old stylesheet for the Tailwind
 * classes of features/dashboard/layout.ts, which the screen uses. The guard checks the same behaviour on those classes:
 * one shrinkable column below 768 px (md), two only from it, cards that never grow past their column, and no fixed
 * width nor nowrap.
 *
 * 261206-frontend-redesign U3 (adjusted test, Step 4 of the plan): the `.pnl-modes` block left legacy.css for
 * DASHBOARD_PNL_MODES_CLASSES. The guard reads those classes and checks the same behaviour: the two blocks share columns
 * of at least 320 px from 768 px (auto-fit, minmax(min(100%, 320px), 1fr)), one column below it, a block never grows
 * past its column, and no fixed width nor nowrap.
 */
const grid = DASHBOARD_GRID_CLASSES.split(/\s+/);
const card = DASHBOARD_CARD_CLASSES.split(/\s+/);
const modes = DASHBOARD_PNL_MODES_CLASSES.split(/\s+/);

describe('the layout of the dashboard at 360 px', () => {
  it('stacks the cards in one shrinkable column below 768 px and uses two columns only from it', () => {
    expect(grid).toContain('grid-cols-[minmax(0,1fr)]');
    expect(grid).toContain('md:grid-cols-[repeat(2,minmax(0,1fr))]');
    expect(grid.filter((name) => /^grid-cols-/.test(name))).toEqual(['grid-cols-[minmax(0,1fr)]']);
  });

  it('never lets a card grow past its column, and wraps a long value inside it', () => {
    expect(card).toContain('min-w-0');
    expect(card).toContain('[overflow-wrap:anywhere]');
    expect(grid).toContain('[&>*]:min-w-0');
  });

  it('has no fixed width or nowrap on the classes of the dashboard cards', () => {
    for (const name of [...grid, ...card]) {
      expect(name).not.toMatch(/(^|:)w-\[\d+px\]/);
      expect(name).not.toMatch(/whitespace-nowrap/);
    }
  });

  it('stacks the two blocks of the P&L below 768 px and puts them side by side only from it, in columns of 320 px', () => {
    expect(modes).toContain('grid');
    expect(modes.filter((name) => /^grid-cols-/.test(name))).toEqual(['grid-cols-[minmax(0,1fr)]']);
    expect(modes).toContain('md:grid-cols-[repeat(auto-fit,minmax(min(100%,20rem),1fr))]');
  });

  it('never lets a block of the P&L grow past its column, with no fixed width nor nowrap', () => {
    expect(modes).toContain('[&>*]:min-w-0');
    expect(modes).toContain('[overflow-wrap:anywhere]');
    for (const name of modes) {
      expect(name).not.toMatch(/(^|:)w-\[\d+px\]/);
      expect(name).not.toMatch(/whitespace-nowrap/);
    }
  });
});
