import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { DASHBOARD_CARD_CLASSES, DASHBOARD_GRID_CLASSES } from '@/features/dashboard/layout';

/**
 * 261121-paper-real-unico U3 (BR10.1, AC4.5.1; defect of the run 45325572790, smoke "U3 8"): the dashboard "/"
 * scrolled sideways at 360 px. The cards sat in two fixed columns at every width, about 110 px of content each, and a
 * long value or a badge pushed the page. jsdom has no layout, so this guard checks the structure that prevents it; the
 * end-to-end spec measures the page at 360 px.
 *
 * 261206-frontend-redesign U1 (adjusted test, Step 13 of the plan): the rules left the old stylesheet for the Tailwind
 * classes of features/dashboard/layout.ts, which the screen uses. The guard checks the same behaviour on those classes:
 * one shrinkable column below 768 px (md), two only from it, cards that never grow past their column, and no fixed
 * width nor nowrap. The `.pnl-modes` block inside the card still lives in legacy.css until U3 migrates the P&L.
 */
const LEGACY = readFileSync(join(__dirname, '../../app/legacy.css'), 'utf8');
const grid = DASHBOARD_GRID_CLASSES.split(/\s+/);
const card = DASHBOARD_CARD_CLASSES.split(/\s+/);

/** The declarations of a rule whose selector list is exactly `selector`, outside the media blocks. */
function declarationsOf(css: string, selector: string): string {
  const base = css.replace(/@media[^{]*\{(?:[^{}]*\{[^}]*\})*[^{}]*\}/g, '');
  const escaped = selector.replace(/[.*+?^${}()|[\]\\>]/g, '\\$&');
  const match = new RegExp(`(?:^|\\})\\s*${escaped}\\s*\\{([^}]*)\\}`, 'm').exec(base);
  return match?.[1] ?? '';
}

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
    const blocks = declarationsOf(LEGACY, '.pnl-modes');
    expect(blocks).toMatch(
      /grid-template-columns:\s*repeat\(auto-fit, minmax\(min\(100%, 320px\), 1fr\)\)/,
    );
    expect(blocks).not.toMatch(/(^|[^-])width:\s*\d+px/);
    expect(blocks).not.toMatch(/white-space:\s*nowrap/);
  });
});
