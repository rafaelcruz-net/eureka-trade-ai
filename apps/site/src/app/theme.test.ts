/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import {
  BADGE_PAIRS,
  TEXT_PAIRS,
  UI_PAIRS,
  contrastRatio,
  normalizeLineEndings,
  paletteVariables,
  themePalettes,
  type PaletteName,
} from '../../../web/src/lib/theme/contrast';

/**
 * 261221-site-comercial U1 (BR4.3, BR4.11, BR6.2): the theme of the site is the one of apps/web, line by line, and both
 * palettes keep the limits of the other apps (4.5:1 for text, 3:1 for the border of a field and the focus ring), plus
 * the pairs only the page of the site has. The reader of the palettes is the one of apps/web, so the rule is the same.
 */
const SRC = join(__dirname, '..');
const WEB = join(__dirname, '..', '..', '..', 'web', 'src');
const CSS = normalizeLineEndings(readFileSync(join(__dirname, 'theme.css'), 'utf8'));
const SITE_CSS = readFileSync(join(__dirname, 'site-theme.css'), 'utf8');
const palettes = themePalettes(CSS);
const PALETTES: PaletteName[] = ['light', 'dark'];

/** The variables of a palette of site-theme.css. The reader of apps/web skips a name with a digit (--site-dot-1). */
function siteVariables(palette: PaletteName): Record<string, string> {
  const block = palette === 'light' ? /:root\s*\{([^}]*)\}/ : /:root\.dark\s*\{([^}]*)\}/;
  const body = block.exec(SITE_CSS)?.[1] ?? '';
  return Object.fromEntries(
    [...body.matchAll(/--([a-z0-9-]+)\s*:\s*([^;]+);/g)].map((match) => [match[1], match[2]]),
  );
}
const sitePalettes = { light: siteVariables('light'), dark: siteVariables('dark') };

/** The closed list of what the palettes of the site add to the theme of the app (design-system-mapping.md). */
const SITE_COLORS = [
  'field-border',
  'site-chip',
  'site-band',
  'site-band-text',
  'site-band-text-2',
  'site-band-line',
  'site-band-accent',
  'site-dot-1',
  'site-dot-2',
  'site-dot-3',
  'site-dot-4',
];
const SITE_SHADOW = 'site-preview-shadow';

/** The texts of the hero, the field with an error, the received message and the buttons. */
const SITE_TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ['muted-foreground', 'hero'],
  ['link', 'hero'],
  ['link-hover', 'hero'],
  ['destructive', 'hero'],
  // U4 (R-04 of the review of the design): the six kinds of badge, which the shared list of texts does not have.
  ...BADGE_PAIRS,
  // The rows of the preview of the app.
  ...['foreground', 'text-secondary', 'muted-foreground', 'gain', 'loss'].map(
    (text) => [text, 'site-chip'] as const,
  ),
  // The three texts of the band of "Segurança".
  ...['site-band-text', 'site-band-text-2', 'site-band-accent'].map(
    (text) => [text, 'site-band'] as const,
  ),
  // The number of the fourth step, on the color of REAL.
  ['primary-foreground', 'badge-real-fg'],
];
/**
 * Pairs of the R-04 that the list of apps/web already checks; they stay named here, so a change of that list never
 * takes them out of the site: the label of a section on each background, the texts of the footer and of the questions.
 */
const SHARED_TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ['primary', 'background'],
  ['primary', 'card'],
  ['foreground', 'card'],
  ['text-secondary', 'card'],
  ['muted-foreground', 'card'],
  ['text-secondary', 'background'],
  ['text-secondary', 'hero'],
];
/** The border of the field, inside (card) and outside (hero), also when it is marked invalid. */
const SITE_UI_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ['field-border', 'card'],
  ['field-border', 'hero'],
  ['destructive', 'card'],
  ['destructive', 'hero'],
];

const byPalette = (pairs: ReadonlyArray<readonly [string, string]>) =>
  PALETTES.flatMap((palette) => pairs.map(([a, b]) => [palette, a, b] as const));

function color(palette: PaletteName, name: string): string {
  const value = palettes[palette][name] ?? sitePalettes[palette][name];
  if (!value) {
    throw new Error(`theme.css has no color --${name} in the ${palette} palette`);
  }
  return value;
}

function sources(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) return sources(path);
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

describe('the theme of the site', () => {
  it('is the theme.css of apps/web, line by line', () => {
    expect(CSS).toBe(normalizeLineEndings(readFileSync(join(WEB, 'app', 'theme.css'), 'utf8')));
  });

  it.each(byPalette([...TEXT_PAIRS, ...SITE_TEXT_PAIRS]))(
    '%s: text --%s on --%s keeps at least 4.5:1',
    (palette, text, surface) => {
      expect(contrastRatio(color(palette, text), color(palette, surface))).toBeGreaterThanOrEqual(
        4.5,
      );
    },
  );

  it.each(byPalette([...UI_PAIRS, ...SITE_UI_PAIRS]))(
    '%s: --%s on --%s keeps at least 3:1',
    (palette, part, surface) => {
      expect(contrastRatio(color(palette, part), color(palette, surface))).toBeGreaterThanOrEqual(
        3,
      );
    },
  );

  it('declares the same variables in both palettes', () => {
    expect(paletteVariables(CSS, 'dark')).toEqual(paletteVariables(CSS, 'light'));
  });

  it('keeps in the list of the site the pairs of the page that the list of apps/web has (R-04)', () => {
    const shared = TEXT_PAIRS.map((pair) => pair.join(' on '));
    expect(shared).toEqual(expect.arrayContaining(SHARED_TEXT_PAIRS.map((p) => p.join(' on '))));
  });

  it('site-theme.css adds only the closed list, in both palettes, and changes no variable of the theme', () => {
    const fonts = ['font-plus-jakarta-sans', 'font-jetbrains-mono'];
    expect(Object.keys(sitePalettes.light)).toEqual([...fonts, ...SITE_COLORS, SITE_SHADOW]);
    expect(Object.keys(sitePalettes.dark)).toEqual([...SITE_COLORS, SITE_SHADOW]);
    const rules = SITE_CSS.replace(/\/\*[\s\S]*?\*\//g, '');
    // One value per variable and palette: no color outside the two blocks.
    expect(rules.match(/#[0-9a-f]{3,8}\b|rgb\(|hsl\(|oklch\(/gi)).toHaveLength(
      2 * (SITE_COLORS.length + 1),
    );
    const own = [...SITE_CSS.matchAll(/^\s*(--[a-z0-9-]+)\s*:/gm)].map(
      (match) => match[1] as string,
    );
    expect(own.length).toBeGreaterThan(0);
    expect(own.filter((name) => new RegExp(`^\\s*${name}\\s*:`, 'm').test(CSS))).toEqual([]);
  });

  it('no component uses a loose color or a shadow instead of the theme', () => {
    const loose =
      /(?:^|[\s'"`:])(?:bg|text|border|ring|fill|stroke|outline)-(?:black|white|\[#|\[rgb)|\bshadow-(?:\[|2xs|xs|sm|md|lg|xl)/;
    const offenders = sources(SRC)
      .filter((file) => loose.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file));
    expect(offenders).toEqual([]);
  });
});
