/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import {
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
const sitePalettes = themePalettes(SITE_CSS);
const PALETTES: PaletteName[] = ['light', 'dark'];

/** The texts of the hero, the field with an error, the received message and the buttons. */
const SITE_TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ['muted-foreground', 'hero'],
  ['link', 'hero'],
  ['link-hover', 'hero'],
  ['destructive', 'hero'],
  ['badge-success-fg', 'badge-success-bg'],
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

  it('site-theme.css adds one color, in both palettes, and changes no variable of the theme', () => {
    expect(Object.keys(sitePalettes.light)).toEqual(['field-border']);
    expect(Object.keys(sitePalettes.dark)).toEqual(['field-border']);
    const rules = SITE_CSS.replace(/\/\*[\s\S]*?\*\//g, '');
    expect(rules.match(/#[0-9a-f]{3,8}\b|rgb\(|hsl\(|oklch\(/gi)).toHaveLength(2);
    const own = [...SITE_CSS.matchAll(/^\s*(--[a-z-]+)\s*:/gm)].map((match) => match[1] as string);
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
