/**
 * 261206-frontend-redesign U1 (contract C1): the theme lives in ONE CSS file (src/app/theme.css). This module reads the
 * color variables of that file and computes the WCAG 2.1 contrast between them, for the contrast and parity tests.
 *
 * 261210-restyle-v2 U1 (BR1.2, BR1.3; contract C1; team.md "Contraste nos dois temas"): the file now holds two
 * palettes, the light one in `:root` and the dark one in `:root.dark`, and both are read, so the dark palette never
 * escapes the contrast tests. The same pairs and the same limits hold in both palettes.
 */

/** The surfaces a text or a control sits on. */
const SURFACES = ['background', 'card', 'popover'] as const;

/** Text variables and the backgrounds they appear on: each pair needs at least 4.5:1 (NFR1, BR1.3). */
export const TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ...[
    'foreground',
    'muted-foreground',
    'text-secondary',
    'primary',
    'link',
    // 261216-web-canvas-fidelity U1 (BR1.2, NFR3.1): the hover of a text link reads like the link itself.
    'link-hover',
    'destructive',
    'gain',
    'loss',
    'real',
    'unknown',
    'warning',
  ].flatMap((text) => SURFACES.map((surface) => [text, surface] as const)),
  ['card-foreground', 'card'],
  ['popover-foreground', 'popover'],
  ['primary-foreground', 'primary'],
  ['primary-foreground', 'destructive'],
  ['secondary-foreground', 'secondary'],
  ['muted-foreground', 'muted'],
  ['accent-foreground', 'accent'],
  ['warning', 'warning-background'],
  // The text of a warning Alert (the desktop-only notice, the expired session) sits on the warning background.
  ['foreground', 'warning-background'],
  ['muted-foreground', 'warning-background'],
  // The REAL badge copy of apps/admin still prints the background color on --real until U4 (transitional).
  ['background', 'real'],
  // 261213-canvas-fidelity U1 (BR6.2; NFR9.1): the text on the new surfaces of the canvas.
  ['foreground', 'hero'],
  ['text-secondary', 'hero'],
  ['foreground', 'row-selected'],
  ['gain', 'row-selected'],
  ['loss', 'row-selected'],
  ['foreground', 'segment-active'],
  ['foreground', 'option-selected'],
  ['text-secondary', 'option-selected'],
  // 261213-canvas-fidelity U4 (NFR9.1): the P&L REAL with its arrow sits on the muted blocks of WebReal.
  ['gain', 'muted'],
  ['loss', 'muted'],
  // 261213-canvas-fidelity U5 (NFR9.1, authorized by the founder): the secondary text on the muted admin surfaces.
  ['text-secondary', 'muted'],
];

/**
 * 261213-canvas-fidelity U1 (BR6.1; contract C5): the six roles of the canvas that had no variable. --hero-border (the
 * border of the pills of the entry) and --trend-flat (the flat trend sparkline) are decorative: the text of the pills
 * is checked on --hero and the trend also has a text and an arrow.
 */
export const CANVAS_VARIABLES = [
  'hero',
  'hero-border',
  'row-selected',
  'segment-active',
  'option-selected',
  'trend-flat',
] as const;

/** The six badge variants of the UI kit (contract C3). */
export const BADGE_VARIANTS = ['paper', 'real', 'success', 'warning', 'error', 'neutral'] as const;

/** Text and background of each badge variant: 4.5:1 in both palettes (BR1.3, BR4.2). */
export const BADGE_PAIRS: ReadonlyArray<readonly [string, string]> = BADGE_VARIANTS.map(
  (variant) => [`badge-${variant}-fg`, `badge-${variant}-bg`] as const,
);

/**
 * Non-text parts that must stand out at least 3:1: the border of a field and the focus ring (BR1.3, BR5.4). --input is
 * the field border of the shared kit and of apps/admin. 261216-web-canvas-fidelity U1 (BR1.4, NFR3.2; Q1 of the
 * functional design): --btn-border, the border of the fields and buttons of the canvas kit of apps/web, is left out of
 * the 3:1 requirement by decision of the founder; the focus ring keeps 3:1.
 */
export const UI_EXEMPT_BY_DECISION = ['btn-border'] as const;

export const UI_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ...['input', 'ring'].flatMap((part) => SURFACES.map((surface) => [part, surface] as const)),
  // 261213-canvas-fidelity U1 (BR2.12, BR6.2): the focus ring around a control on the new surfaces of the canvas.
  ...['hero', 'row-selected', 'segment-active', 'option-selected'].map(
    (surface) => ['ring', surface] as const,
  ),
];

/**
 * 261211-canvas-charts U1 (BR5.7; NFR9.3): the lines of the charts on the card, at least 3:1 in both palettes: the line
 * of the series (--primary), the dashed zero line (--muted-foreground) and the dotted gap of the unknown hours
 * (--unknown). The grid (--divider) is decorative and has no limit.
 */
export const CHART_PAIRS: ReadonlyArray<readonly [string, string]> = [
  'primary',
  'muted-foreground',
  'unknown',
].map((line) => [line, 'card'] as const);

/** The names of the two palettes of the theme file. */
export type PaletteName = 'light' | 'dark';

/** The body of the first block of a selector (`:root` or `:root.dark`), or null when the file has none. */
function blockBody(css: string, selector: RegExp): string | null {
  const match = selector.exec(css);
  return match ? (match[1] as string) : null;
}

const LIGHT_BLOCK = /:root\s*\{([^}]*)\}/;
const DARK_BLOCK = /:root\.dark\s*\{([^}]*)\}/;

/** The `--name: #rrggbb` declarations of a block body, by variable name without the dashes. */
function colorsOf(body: string): Record<string, string> {
  const colors: Record<string, string> = {};
  for (const match of body.matchAll(/--([a-z-]+)\s*:\s*(#[0-9a-f]{6})\s*;/gi)) {
    colors[match[1] as string] = (match[2] as string).toLowerCase();
  }
  return colors;
}

/**
 * The `--name: #rrggbb` declarations of the first `:root` block of a theme file (the light palette), by variable name
 * without the dashes. Values that are not a hex color (the overlay) are left out.
 */
export function themeColors(css: string): Record<string, string> {
  const body = blockBody(css, LIGHT_BLOCK);
  if (body === null) {
    throw new Error('The theme file has no :root block');
  }
  return colorsOf(body);
}

/** The colors of both palettes: the light one of `:root` and the dark one of `:root.dark`. */
export function themePalettes(css: string): Record<PaletteName, Record<string, string>> {
  const dark = blockBody(css, DARK_BLOCK);
  if (dark === null) {
    throw new Error('The theme file has no :root.dark block');
  }
  return { light: themeColors(css), dark: colorsOf(dark) };
}

/** Every custom property a palette declares (colors and not), sorted, without the dashes. */
export function paletteVariables(css: string, palette: PaletteName): string[] {
  const body = blockBody(css, palette === 'light' ? LIGHT_BLOCK : DARK_BLOCK);
  if (body === null) {
    throw new Error(`The theme file has no block for the ${palette} palette`);
  }
  return [...body.matchAll(/--([a-z-]+)\s*:/gi)].map((match) => match[1] as string).sort();
}

/** The `color-scheme` a palette declares, or null when it declares none. */
export function paletteColorScheme(css: string, palette: PaletteName): string | null {
  const body = blockBody(css, palette === 'light' ? LIGHT_BLOCK : DARK_BLOCK);
  const match = body === null ? null : /(?:^|[;\s])color-scheme\s*:\s*([a-z]+)\s*;/i.exec(body);
  return match ? (match[1] as string) : null;
}

function channel(value: number): number {
  const c = value / 255;
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
}

/** WCAG 2.1 relative luminance of a #rrggbb color. */
export function luminance(hex: string): number {
  const match = /^#([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})$/i.exec(hex);
  if (!match) {
    throw new Error(`Not a #rrggbb color: ${hex}`);
  }
  const [r, g, b] = [match[1], match[2], match[3]].map((h) => channel(parseInt(h as string, 16)));
  return 0.2126 * (r as number) + 0.7152 * (g as number) + 0.0722 * (b as number);
}

/** WCAG 2.1 contrast ratio between two colors. */
export function contrastRatio(foreground: string, background: string): number {
  const [light, dark] = [luminance(foreground), luminance(background)].sort((a, b) => b - a);
  return ((light as number) + 0.05) / ((dark as number) + 0.05);
}

/** The text of a file with its line endings normalized, so a CRLF checkout compares equal to LF. */
export function normalizeLineEndings(text: string): string {
  return text.replace(/\r\n/g, '\n');
}
