/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import {
  BADGE_PAIRS,
  CANVAS_VARIABLES,
  TEXT_PAIRS,
  UI_PAIRS,
  contrastRatio,
  luminance,
  normalizeLineEndings,
  paletteColorScheme,
  paletteVariables,
  themeColors,
  themePalettes,
  type PaletteName,
} from '@/lib/theme/contrast';

/**
 * 261206-frontend-redesign U4 (BR4.1; contract C1): the admin takes its theme from src/app/theme.css, a copy of the
 * theme of apps/web.
 *
 * 261210-restyle-v2 U4 (BR1.1, BR1.2; contract C1, rows admin_*; US4.1, AC4.1.2; NFR1.1, NFR2.1): the copy carries
 * the graphite brand of the admin. Both palettes are read: the text pairs of apps/web keep 4.5:1, plus the text on the
 * graphite primary, the active item of the menu (--foreground on --muted), --accent-foreground on --accent, --link on
 * --background and --card and the six badges; the field border and the graphite focus ring keep 3:1. The palettes
 * declare the same variables, and the file differs from the theme of apps/web ONLY in the named admin_* lines below
 * (the same list is in the parity case of apps/web/src/app/theme.test.ts).
 */
const SRC = join(__dirname, '..');
const THEME_PATH = join(__dirname, 'theme.css');
const WEB_THEME_PATH = join(__dirname, '..', '..', '..', 'web', 'src', 'app', 'theme.css');
const CSS = readFileSync(THEME_PATH, 'utf8');
const palettes = themePalettes(CSS);
const PALETTES: PaletteName[] = ['light', 'dark'];

/**
 * The admin_* rows of the contract C1: the only lines in which the theme of the admin differs from the one of apps/web
 * (palette, variable, value in apps/web, value in the admin).
 */
const ADMIN_ROWS: ReadonlyArray<readonly [PaletteName, string, string, string]> = [
  ['light', 'primary', '#3b5bfd', '#0b0d12'],
  ['light', 'ring', '#3b5bfd', '#0b0d12'],
  ['dark', 'primary', '#6f86ff', '#f2f3f5'],
  ['dark', 'muted', '#1e2025', '#24262c'],
  ['dark', 'ring', '#6f86ff', '#f2f3f5'],
];

/** The pairs the graphite brand adds to those of apps/web (BR1.2). */
const ADMIN_TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  // The active item of the menu: --foreground in bold on --muted (BR4.2).
  ['foreground', 'muted'],
  // The text of a primary button on the graphite primary.
  ['primary-foreground', 'primary'],
  // --accent and --link stay blue under the graphite (C1 only accepts the admin_* rows): they still read.
  ['accent-foreground', 'accent'],
  ['link', 'background'],
  ['link', 'card'],
];
const ADMIN_UI_PAIRS: ReadonlyArray<readonly [string, string]> = [
  // The graphite focus ring around the active item of the menu.
  ['ring', 'muted'],
];

const C1_VARIABLES = [
  'background',
  'foreground',
  'card',
  'card-foreground',
  'popover',
  'popover-foreground',
  'sidebar',
  'primary',
  'primary-foreground',
  'secondary',
  'secondary-foreground',
  'muted',
  'muted-foreground',
  'accent',
  'accent-foreground',
  'destructive',
  'border',
  'input',
  'ring',
  'gain',
  'loss',
  'warning',
  'real',
  'unknown',
  'text-secondary',
  'divider',
  'link',
  'warning-background',
  'warning-border',
  'overlay',
];

function color(palette: PaletteName, name: string): string {
  const value = palettes[palette][name];
  if (!value) {
    throw new Error(`theme.css has no color --${name} in the ${palette} palette`);
  }
  return value;
}

const byPalette = <T extends readonly unknown[]>(pairs: ReadonlyArray<T>) =>
  PALETTES.flatMap((palette) => pairs.map((pair) => [palette, ...pair] as const));

/** The lines in which two theme files differ: the palette block, the variable and both values. */
function differences(
  web: string,
  admin: string,
): Array<readonly [PaletteName | 'outside', string, string, string]> {
  const webLines = normalizeLineEndings(web).split('\n');
  const adminLines = normalizeLineEndings(admin).split('\n');
  if (webLines.length !== adminLines.length) {
    throw new Error(
      `the theme files have ${webLines.length} and ${adminLines.length} lines; only values may differ`,
    );
  }
  let block: PaletteName | 'outside' = 'outside';
  const found: Array<readonly [PaletteName | 'outside', string, string, string]> = [];
  webLines.forEach((line, index) => {
    if (/^:root\.dark\s*\{/.test(line)) block = 'dark';
    else if (/^:root\s*\{/.test(line)) block = 'light';
    else if (/^\}/.test(line)) block = 'outside';
    const other = adminLines[index] as string;
    if (line === other) return;
    const webDeclaration = /^\s*--([a-z-]+)\s*:\s*([^;]+);\s*$/.exec(line);
    const adminDeclaration = /^\s*--([a-z-]+)\s*:\s*([^;]+);\s*$/.exec(other);
    if (!webDeclaration || !adminDeclaration || webDeclaration[1] !== adminDeclaration[1]) {
      found.push([block, `line ${index + 1}`, line, other]);
      return;
    }
    found.push([
      block,
      webDeclaration[1] as string,
      (webDeclaration[2] as string).toLowerCase(),
      (adminDeclaration[2] as string).toLowerCase(),
    ]);
  });
  return found;
}

describe('the theme file of the admin (C1)', () => {
  it.each(byPalette(TEXT_PAIRS))(
    '%s: text --%s on --%s keeps at least 4.5:1',
    (palette, text, surface) => {
      expect(contrastRatio(color(palette, text), color(palette, surface))).toBeGreaterThanOrEqual(
        4.5,
      );
    },
  );

  it.each(byPalette(ADMIN_TEXT_PAIRS))(
    '%s: graphite brand, text --%s on --%s keeps at least 4.5:1',
    (palette, text, surface) => {
      expect(contrastRatio(color(palette, text), color(palette, surface))).toBeGreaterThanOrEqual(
        4.5,
      );
    },
  );

  it.each(byPalette(BADGE_PAIRS))(
    '%s: badge --%s on --%s keeps at least 4.5:1',
    (palette, text, surface) => {
      expect(contrastRatio(color(palette, text), color(palette, surface))).toBeGreaterThanOrEqual(
        4.5,
      );
    },
  );

  it.each(byPalette([...UI_PAIRS, ...ADMIN_UI_PAIRS]))(
    '%s: --%s on --%s keeps at least 3:1',
    (palette, part, surface) => {
      expect(contrastRatio(color(palette, part), color(palette, surface))).toBeGreaterThanOrEqual(
        3,
      );
    },
  );

  it('carries the graphite of the contract C1 in --primary and --ring, and --muted #24262C in the dark', () => {
    for (const [palette, name, , admin] of ADMIN_ROWS) {
      expect(color(palette, name)).toBe(admin);
    }
    // The rest of the brand stays the one of apps/web (C1): the field border approved by the founder, the backgrounds.
    expect(color('light', 'input')).toBe('#868c9c');
    expect(color('dark', 'input')).toBe('#666c7a');
    expect(color('light', 'muted')).toBe('#f1f3f7');
    expect(color('light', 'background')).toBe('#f6f7f9');
    expect(color('dark', 'background')).toBe('#0a0b0d');
  });

  it('declares every variable of C1 and the twelve badge colors in both palettes', () => {
    for (const palette of PALETTES) {
      const names = paletteVariables(CSS, palette);
      expect(names).toEqual(expect.arrayContaining(C1_VARIABLES));
      expect(names).toEqual(expect.arrayContaining(BADGE_PAIRS.flatMap(([fg, bg]) => [fg, bg])));
    }
  });

  it('declares the same set of variables in the light and in the dark palette', () => {
    expect(paletteVariables(CSS, 'dark')).toEqual(paletteVariables(CSS, 'light'));
    expect(paletteVariables(CSS, 'light').length).toBeGreaterThan(40);
  });

  it('each palette declares its own color-scheme, and the dark one follows the class on <html>', () => {
    expect(paletteColorScheme(CSS, 'light')).toBe('light');
    expect(paletteColorScheme(CSS, 'dark')).toBe('dark');
    expect(CSS).toMatch(/@custom-variant dark \(&:where\(\.dark, \.dark \*\)\);/);
    expect(CSS).not.toMatch(/prefers-color-scheme/);
  });

  // 261213-canvas-fidelity U1 (BR6.1, BR6.2; contract C5; NFR9.1, NFR9.2): the six roles of the canvas, the same
  // values as in apps/web (the parity case below accepts only the admin_* lines).
  it('declares the six new variables of the canvas in both palettes and maps them to Tailwind', () => {
    for (const palette of PALETTES) {
      expect(paletteVariables(CSS, palette)).toEqual(expect.arrayContaining([...CANVAS_VARIABLES]));
    }
    for (const name of CANVAS_VARIABLES) {
      expect(CSS).toContain(`--color-${name}: var(--${name});`);
    }
    expect(color('light', 'hero')).toBe('#eef1ff');
    expect(color('dark', 'hero')).toBe('#11131a');
  });

  it('the graphite focus ring keeps 3:1 on every new surface of the canvas, in both palettes', () => {
    for (const palette of PALETTES) {
      for (const surface of ['hero', 'row-selected', 'segment-active', 'option-selected']) {
        expect(UI_PAIRS).toContainEqual(['ring', surface]);
        expect(
          contrastRatio(color(palette, 'ring'), color(palette, surface)),
        ).toBeGreaterThanOrEqual(3);
      }
    }
    expect(color('light', 'ring')).toBe('#0b0d12');
    expect(color('dark', 'ring')).toBe('#f2f3f5');
  });

  // 261213-canvas-fidelity U1 (BR1.1, BR1.2): the typography of the canvas, the same as in apps/web.
  it('sets the base text at 15 px with a line height of 1.5 and every h1 bold with -0.02em', () => {
    expect(CSS).toMatch(/--text-base:\s*0\.9375rem;/);
    expect(CSS).toMatch(/--text-base--line-height:\s*1\.5;/);
    expect(CSS).toMatch(/--tracking-title:\s*-0\.02em;/);
    const globals = readFileSync(join(__dirname, 'globals.css'), 'utf8');
    expect(globals).toMatch(/body\s*\{\s*@apply[^;]*\btext-base\b[^;]*\bleading-normal\b/);
    expect(globals).toMatch(/h1\s*\{\s*@apply[^;]*\bfont-bold\b[^;]*\btracking-title\b/);
  });

  it('keeps fixed radii in place of --radius', () => {
    expect(CSS).not.toMatch(/--radius\s*:/);
    expect(CSS).toMatch(/--radius-sm:\s*6px/);
    expect(CSS).toMatch(/--radius-md:\s*12px/);
    expect(CSS).toMatch(/--radius-lg:\s*20px/);
  });

  it('maps the variables to Tailwind through @theme inline, the badges and the overlay included, and names the fonts', () => {
    expect(CSS).toMatch(/@theme inline\s*\{[^}]*--color-background:\s*var\(--background\)/);
    for (const [fg, bg] of BADGE_PAIRS) {
      expect(CSS).toContain(`--color-${fg}: var(--${fg});`);
      expect(CSS).toContain(`--color-${bg}: var(--${bg});`);
    }
    expect(CSS).toContain('--color-overlay: var(--overlay);');
    expect(CSS).toMatch(/--font-sans:\s*var\(--font-plus-jakarta-sans\)/);
    expect(CSS).toMatch(/--font-mono:\s*var\(--font-jetbrains-mono\)/);
  });

  it('turns every transition and animation off with prefers-reduced-motion (NFR7.4)', () => {
    const block = /@media \(prefers-reduced-motion: reduce\)\s*\{([\s\S]*?)\n\}/.exec(CSS);
    expect(block).not.toBeNull();
    expect(block?.[1]).toMatch(/animation-duration:\s*0s !important/);
    expect(block?.[1]).toMatch(/transition-duration:\s*0s !important/);
  });

  it('reads the light colors from :root and refuses a file without it or without the dark block', () => {
    expect(() => themeColors('body { color: red; }')).toThrow(':root');
    expect(themeColors(':root { --a: #ABCDEF; --b: 1rem; } :root.dark { --a: #000000; }')).toEqual({
      a: '#abcdef',
    });
    expect(() => themePalettes(':root { --a: #abcdef; }')).toThrow(':root.dark');
  });

  it('computes the WCAG ratio of black on white as 21:1 and refuses a color that is not #rrggbb', () => {
    expect(contrastRatio('#000000', '#ffffff')).toBeCloseTo(21, 5);
    expect(luminance('#ffffff')).toBeCloseTo(1, 5);
    expect(() => luminance('red')).toThrow('Not a #rrggbb color');
  });

  it('normalizes line endings before comparing theme files', () => {
    expect(normalizeLineEndings('a\r\nb\n')).toBe('a\nb\n');
  });

  // BR1.1: the parity with apps/web accepts only the named admin_* lines; the same case runs in apps/web.
  it('differs from the theme of apps/web only in the admin_* lines of C1', () => {
    expect(differences(readFileSync(WEB_THEME_PATH, 'utf8'), CSS)).toEqual(ADMIN_ROWS);
  });

  it('the parity check names any other difference, a value, a line or a block', () => {
    const web = ':root {\n  --primary: #3b5bfd;\n  --card: #ffffff;\n}\n/* a */\n';
    expect(
      differences(web, ':root {\n  --primary: #0b0d12;\n  --card: #000000;\n}\n/* b */\n'),
    ).toEqual([
      ['light', 'primary', '#3b5bfd', '#0b0d12'],
      ['light', 'card', '#ffffff', '#000000'],
      ['outside', 'line 5', '/* a */', '/* b */'],
    ]);
    expect(() => differences(web, ':root {\n}\n')).toThrow('only values may differ');
  });

  // BR2.3, NFR10.1: a color outside theme.css would not follow the theme (the old overlay bg-black/60, for instance).
  it('no class of src uses a loose color instead of a variable of the theme', () => {
    const files = (function walk(folder: string): string[] {
      return readdirSync(folder).flatMap((name) => {
        const path = join(folder, name);
        if (statSync(path).isDirectory()) {
          return walk(path);
        }
        return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
      });
    })(SRC);
    const loose =
      /(?:^|[\s'"`:])(?:bg|text|border|ring|fill|stroke|outline|shadow|divide|from|via|to)-(?:black|white|\[#[^\]]*\]|\[rgb[^\]]*\])/;
    const offenders = files
      .filter((file) => loose.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file).split('\\').join('/'));
    expect(offenders).toEqual([]);
  });
});
