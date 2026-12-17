/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import {
  BADGE_PAIRS,
  CANVAS_VARIABLES,
  CHART_PAIRS,
  TEXT_PAIRS,
  UI_EXEMPT_BY_DECISION,
  UI_PAIRS,
  contrastRatio,
  normalizeLineEndings,
  paletteColorScheme,
  paletteVariables,
  themeColors,
  themePalettes,
  type PaletteName,
} from '@/lib/theme/contrast';

/**
 * 261210-restyle-v2 U1 (BR1.1 to BR1.5, BR4.1; contract C1; US1.1, US1.4): theme.css is the single theme of the app,
 * with the light palette by default and the dark one under the class `dark`. Both palettes keep 4.5:1 for text and for
 * the six badges, 3:1 for the border of a field and the focus ring, declare the same variables, each its own
 * color-scheme; the file names Plus Jakarta Sans and JetBrains Mono, keeps the reduced-motion rule, and stays equal to
 * the theme of apps/admin (the graphite brand of the admin comes in U4).
 */
const SRC = join(__dirname, '..');
const THEME_PATH = join(__dirname, 'theme.css');
const ADMIN_THEME_PATH = join(__dirname, '..', '..', '..', 'admin', 'src', 'app', 'theme.css');
const CSS = readFileSync(THEME_PATH, 'utf8');
const palettes = themePalettes(CSS);
const PALETTES: PaletteName[] = ['light', 'dark'];

/** The variables of the contract C1: the names of today and the additions. */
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

describe('the theme file (C1)', () => {
  it.each(byPalette(TEXT_PAIRS))(
    '%s: text --%s on --%s keeps at least 4.5:1',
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

  it.each(byPalette(UI_PAIRS))('%s: --%s on --%s keeps at least 3:1', (palette, part, surface) => {
    expect(contrastRatio(color(palette, part), color(palette, surface))).toBeGreaterThanOrEqual(3);
  });

  // 261211-canvas-charts U1 (BR5.7; NFR9.3): the line, the zero line and the gap of the charts on the card.
  it.each(byPalette(CHART_PAIRS))(
    '%s: the chart line --%s on --%s keeps at least 3:1',
    (palette, line, surface) => {
      expect(contrastRatio(color(palette, line), color(palette, surface))).toBeGreaterThanOrEqual(
        3,
      );
    },
  );

  it('declares every variable of C1 and the twelve badge colors in both palettes', () => {
    for (const palette of PALETTES) {
      const names = paletteVariables(CSS, palette);
      expect(names).toEqual(expect.arrayContaining(C1_VARIABLES));
      expect(names).toEqual(expect.arrayContaining(BADGE_PAIRS.flatMap(([fg, bg]) => [fg, bg])));
    }
  });

  it('declares the same set of variables in the light and in the dark palette (BR1.2)', () => {
    expect(paletteVariables(CSS, 'dark')).toEqual(paletteVariables(CSS, 'light'));
    expect(paletteVariables(CSS, 'light').length).toBeGreaterThan(40);
  });

  it('each palette declares its own color-scheme, and the dark one follows the class on <html>', () => {
    expect(paletteColorScheme(CSS, 'light')).toBe('light');
    expect(paletteColorScheme(CSS, 'dark')).toBe('dark');
    expect(CSS).toMatch(/@custom-variant dark \(&:where\(\.dark, \.dark \*\)\);/);
    expect(CSS).not.toMatch(/prefers-color-scheme/);
  });

  it('keeps the field border approved by the founder and the values of the canvas', () => {
    expect(color('light', 'input')).toBe('#868c9c');
    expect(color('dark', 'input')).toBe('#666c7a');
    expect(color('light', 'background')).toBe('#f6f7f9');
    expect(color('dark', 'background')).toBe('#0a0b0d');
    expect(color('light', 'primary')).toBe('#3b5bfd');
    expect(color('dark', 'primary')).toBe('#6f86ff');
  });

  // 261213-canvas-fidelity U1 (BR6.1, BR6.2; contract C5; NFR9.1, NFR9.2): the six roles of the canvas.
  it('declares the six new variables of the canvas in both palettes, with the values of the boards', () => {
    for (const palette of PALETTES) {
      expect(paletteVariables(CSS, palette)).toEqual(expect.arrayContaining([...CANVAS_VARIABLES]));
    }
    expect(CANVAS_VARIABLES.map((name) => color('light', name))).toEqual([
      '#eef1ff',
      '#c9d2ff',
      '#f7f8ff',
      '#ffffff',
      '#f5f7ff',
      '#9aa0ad',
    ]);
    expect(CANVAS_VARIABLES.map((name) => color('dark', name))).toEqual([
      '#11131a',
      '#33363d',
      '#181b24',
      '#2a2d34',
      '#161b2e',
      '#6b7180',
    ]);
  });

  it('maps the six new variables to Tailwind colors (bg-hero, bg-row-selected...)', () => {
    for (const name of CANVAS_VARIABLES) {
      expect(CSS).toContain(`--color-${name}: var(--${name});`);
    }
  });

  it('checks the text and the focus ring on every new surface with a text on it, in both palettes', () => {
    const surfaces = ['hero', 'row-selected', 'segment-active', 'option-selected'];
    for (const surface of surfaces) {
      expect(TEXT_PAIRS).toContainEqual(['foreground', surface]);
      expect(UI_PAIRS).toContainEqual(['ring', surface]);
    }
    expect(TEXT_PAIRS).toContainEqual(['text-secondary', 'hero']);
    expect(TEXT_PAIRS).toContainEqual(['text-secondary', 'option-selected']);
  });

  // 261213-canvas-fidelity U4 (NFR9.1): the realized and the unrealized P&L REAL, with their arrow, sit on the muted
  // blocks of WebReal; the pairs run in both palettes through the it.each of TEXT_PAIRS, with the limit of 4.5:1.
  it('checks the gain and the loss on the muted surface of the REAL blocks, in both palettes', () => {
    expect(TEXT_PAIRS).toContainEqual(['gain', 'muted']);
    expect(TEXT_PAIRS).toContainEqual(['loss', 'muted']);
  });

  // 261213-canvas-fidelity U5 (NFR9.1, authorized by the founder): the secondary text of the admin cards and rows
  // (counts, dates, the anonymization sentence) sits on the muted surface; it runs in both palettes, limit 4.5:1.
  it('checks the secondary text on the muted surface of the admin, in both palettes', () => {
    expect(TEXT_PAIRS).toContainEqual(['text-secondary', 'muted']);
  });

  // 261213-canvas-fidelity U1 (BR1.1, BR1.2): the typography of the canvas.
  it('sets the base text at 15 px with a line height of 1.5 and the -0.02em tracking of the titles', () => {
    expect(CSS).toMatch(/@theme\s*\{[^}]*--text-base:\s*0\.9375rem;/);
    expect(CSS).toMatch(/--text-base--line-height:\s*1\.5;/);
    expect(CSS).toMatch(/--tracking-title:\s*-0\.02em;/);
    const globals = readFileSync(join(__dirname, 'globals.css'), 'utf8');
    expect(globals).toMatch(/body\s*\{\s*@apply[^;]*\btext-base\b[^;]*\bleading-normal\b/);
    expect(globals).toMatch(/h1\s*\{\s*@apply[^;]*\bfont-bold\b[^;]*\btracking-title\b/);
    expect(globals).not.toMatch(/h1\s*\{\s*@apply[^;]*\bfont-semibold\b/);
  });

  it('drops --radius and fixes the radii of the canvas (6, 12, 20 and 24 px)', () => {
    expect(CSS).not.toMatch(/--radius\s*:/);
    expect(CSS).toMatch(/--radius-sm:\s*6px/);
    expect(CSS).toMatch(/--radius-md:\s*12px/);
    expect(CSS).toMatch(/--radius-lg:\s*20px/);
    expect(CSS).toMatch(/--radius-xl:\s*24px/);
  });

  it('maps the variables to Tailwind through @theme inline, the badge pairs and the overlay included', () => {
    expect(CSS).toMatch(/@theme inline\s*\{[^}]*--color-background:\s*var\(--background\)/);
    for (const [fg, bg] of BADGE_PAIRS) {
      expect(CSS).toContain(`--color-${fg}: var(--${fg});`);
      expect(CSS).toContain(`--color-${bg}: var(--${bg});`);
    }
    expect(CSS).toContain('--color-overlay: var(--overlay);');
  });

  it('names Plus Jakarta Sans for the text and JetBrains Mono for the numbers (BR4.1)', () => {
    expect(CSS).toMatch(/--font-sans:\s*var\(--font-plus-jakarta-sans\)/);
    expect(CSS).toMatch(/--font-mono:\s*var\(--font-jetbrains-mono\)/);
    expect(CSS).not.toMatch(/--font-inter/);
  });

  it('turns every transition and animation off with prefers-reduced-motion', () => {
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
    expect(themePalettes(':root { --a: #abcdef; } :root.dark { --a: #123456; }').dark).toEqual({
      a: '#123456',
    });
  });

  it('normalizes line endings before comparing theme files', () => {
    expect(normalizeLineEndings('a\r\nb\n')).toBe('a\nb\n');
  });

  // BR1.4: a color outside theme.css would not follow the theme (the old overlay bg-black/60, for instance).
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

  // 261216-web-canvas-fidelity U1 (BR1.3, BR1.4; NFR1.2, NFR3.1, NFR3.2): the values of the canvas in the theme.
  describe('the values of the canvas (261216-web-canvas-fidelity U1)', () => {
    const NEW_COLORS: ReadonlyArray<readonly [string, string, string]> = [
      ['link-hover', '#1f33b0', '#c9d2ff'],
      ['btn-border', '#d5d9e2', '#33363d'],
    ];
    const SHADOWS: ReadonlyArray<readonly [string, string]> = [
      ['shadow-card-lg', '0 12px 32px rgb(11 13 18 / 0.06)'],
      ['shadow-dialog', '0 24px 48px rgb(11 13 18 / 0.14)'],
    ];

    it.each(NEW_COLORS)(
      'declares --%s with the value of the canvas in both palettes',
      (name, light, dark) => {
        expect(color('light', name)).toBe(light);
        expect(color('dark', name)).toBe(dark);
        expect(CSS).toContain(`--color-${name}: var(--${name});`);
      },
    );

    it.each(SHADOWS)(
      'declares --%s, the same in both palettes, without a loose color in a class',
      (name, value) => {
        for (const palette of PALETTES) {
          expect(paletteVariables(CSS, palette)).toContain(name);
        }
        const declarations = CSS.split('\n').filter((line) => line.trim().startsWith(`--${name}:`));
        expect(declarations.map((line) => line.trim())).toEqual([
          `--${name}: ${value};`,
          `--${name}: ${value};`,
        ]);
      },
    );

    it('checks the link and its hover at 4.5:1 on every surface, in both palettes', () => {
      for (const surface of ['background', 'card', 'popover']) {
        expect(TEXT_PAIRS).toContainEqual(['link', surface]);
        expect(TEXT_PAIRS).toContainEqual(['link-hover', surface]);
      }
      for (const palette of PALETTES) {
        expect(
          contrastRatio(color(palette, 'link-hover'), color(palette, 'card')),
        ).toBeGreaterThanOrEqual(4.5);
      }
    });

    it('keeps --input and the focus ring at 3:1 and leaves --btn-border out by decision of the founder (Q1)', () => {
      expect(UI_EXEMPT_BY_DECISION).toEqual(['btn-border']);
      expect(UI_PAIRS.map(([part]) => part)).not.toContain('btn-border');
      expect(UI_PAIRS).toContainEqual(['input', 'card']);
      expect(UI_PAIRS).toContainEqual(['ring', 'card']);
      for (const palette of PALETTES) {
        expect(
          contrastRatio(color(palette, 'ring'), color(palette, 'background')),
        ).toBeGreaterThanOrEqual(3);
      }
    });

    it('puts the radii, the type scale and the measures of the canvas in @theme', () => {
      const expected = [
        '--radius-inner: 14px;',
        '--radius-option: 16px;',
        '--text-title: 2.5rem;',
        '--text-title--letter-spacing: -0.03em;',
        '--text-section: 1.5rem;',
        '--text-subtitle: 1.0625rem;',
        '--text-card-title: 1.0625rem;',
        '--text-support: 0.8125rem;',
        '--text-section-label: 0.75rem;',
        '--text-section-label--letter-spacing: 0.05em;',
        '--spacing-nav: 232px;',
        '--spacing-topbar: 73px;',
        '--container-content: 1180px;',
        '--container-form: 880px;',
        '--container-account: 960px;',
      ];
      for (const line of expected) {
        expect(CSS).toContain(line);
      }
    });

    it('says in the header that --input keeps 3:1 for the shared kit and the admin and the app uses --btn-border', () => {
      expect(CSS).toMatch(/--input[\s\S]*keeps 3:1[\s\S]*--btn-border/);
    });
  });

  /**
   * 261216-web-canvas-fidelity U1 (NFR1.2; team.md "Valores do canvas no tema"): no shadow of the Tailwind defaults
   * (shadow-sm, shadow-lg...), no arbitrary shadow (shadow-[...]) and no [box-shadow:...] in the classes of the app;
   * a shadow comes from a variable of the theme (shadow-(--shadow-card-lg)). The closed list holds the shared kit
   * (equal to apps/admin, which must not change) and the files that used a default shadow before this Unit; it only
   * shrinks in the next Units, and each file in it must still need the exception.
   */
  describe('the guard of the shadows', () => {
    const SHADOW_EXCEPTIONS = [
      'components/ui/dialog.tsx',
      'components/ui/sheet.tsx',
      'features/bots/Dialog.tsx',
      // 261216-web-canvas-fidelity U3 (BR3.10): features/bots/UndoToast.tsx left the list: the notice of the canvas has
      // no shadow.
      'features/scanner/MarketValueCell.tsx',
    ];
    const DEFAULT_OR_LOOSE_SHADOW =
      /(?:^|[\s'"`:])(?:shadow-(?:2xs|xs|sm|md|lg|xl|2xl)\b|shadow-\[|\[box-shadow:)/;
    const sources = (function walk(folder: string): string[] {
      return readdirSync(folder).flatMap((name) => {
        const path = join(folder, name);
        if (statSync(path).isDirectory()) {
          return walk(path);
        }
        return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
      });
    })(SRC).map(
      (file) => [relative(SRC, file).split('\\').join('/'), readFileSync(file, 'utf8')] as const,
    );

    it('finds no default, arbitrary or loose shadow outside the closed list', () => {
      const offenders = sources
        .filter(
          ([path, source]) =>
            DEFAULT_OR_LOOSE_SHADOW.test(source) && !SHADOW_EXCEPTIONS.includes(path),
        )
        .map(([path]) => path);
      expect(offenders).toEqual([]);
    });

    it('keeps in the closed list only files that still need it', () => {
      const needed = sources
        .filter(
          ([path, source]) =>
            SHADOW_EXCEPTIONS.includes(path) && DEFAULT_OR_LOOSE_SHADOW.test(source),
        )
        .map(([path]) => path)
        .sort();
      expect(needed).toEqual([...SHADOW_EXCEPTIONS].sort());
    });

    it('catches each form it bars and lets a shadow of the theme through', () => {
      for (const bad of [
        'shadow-lg',
        'x shadow-md',
        "'shadow-[0_1px_2px_red]'",
        'a [box-shadow:0_0_0_1px]',
      ]) {
        expect(DEFAULT_OR_LOOSE_SHADOW.test(bad)).toBe(true);
      }
      for (const good of [
        'shadow-(--shadow-card-lg)',
        'shadow-none',
        'x shadow-(--shadow-dialog)',
      ]) {
        expect(DEFAULT_OR_LOOSE_SHADOW.test(good)).toBe(false);
      }
    });
  });

  // 261210-restyle-v2 U4 (BR1.1; contract C1, rows admin_*; NFR2.1): the theme of apps/admin is this file with the
  // graphite brand. Line by line, the two files differ ONLY in these named lines (palette, variable, value here, value
  // in the admin); any other difference, a value, a comment or a line more, fails. The same list is in the parity case
  // of apps/admin/src/app/theme.test.ts.
  it('differs from the theme of apps/admin only in the admin_* lines of C1', () => {
    const ADMIN_ROWS = [
      ['light', 'primary', '#3b5bfd', '#0b0d12'],
      ['light', 'ring', '#3b5bfd', '#0b0d12'],
      ['dark', 'primary', '#6f86ff', '#f2f3f5'],
      ['dark', 'muted', '#1e2025', '#24262c'],
      ['dark', 'ring', '#6f86ff', '#f2f3f5'],
    ];
    const webLines = normalizeLineEndings(CSS).split('\n');
    const adminLines = normalizeLineEndings(readFileSync(ADMIN_THEME_PATH, 'utf8')).split('\n');
    expect(adminLines).toHaveLength(webLines.length);

    let block = 'outside';
    const found: string[][] = [];
    webLines.forEach((line, index) => {
      if (/^:root\.dark\s*\{/.test(line)) block = 'dark';
      else if (/^:root\s*\{/.test(line)) block = 'light';
      else if (/^\}/.test(line)) block = 'outside';
      const other = adminLines[index] as string;
      if (line === other) return;
      const here = /^\s*--([a-z-]+)\s*:\s*([^;]+);\s*$/.exec(line);
      const there = /^\s*--([a-z-]+)\s*:\s*([^;]+);\s*$/.exec(other);
      found.push(
        here && there && here[1] === there[1]
          ? [
              block,
              here[1] as string,
              (here[2] as string).toLowerCase(),
              (there[2] as string).toLowerCase(),
            ]
          : [block, `line ${index + 1}`, line, other],
      );
    });
    expect(found).toEqual(ADMIN_ROWS);
  });
});
