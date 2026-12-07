/**
 * 261206-frontend-redesign U1 (BR1.1 to BR1.3; contract C1): the theme lives in ONE CSS file (src/app/theme.css). This
 * module reads the color variables of that file and computes the WCAG 2.1 contrast between them, for the contrast and
 * parity tests. It replaces the old tokens.ts, which duplicated the colors in TypeScript.
 */

/** Text variables and the backgrounds they appear on: each pair needs at least 4.5:1 (NFR5, BR1.2). */
export const TEXT_PAIRS: ReadonlyArray<readonly [string, string]> = [
  ...['foreground', 'muted-foreground', 'primary', 'destructive', 'gain', 'loss', 'real'].flatMap(
    (text) => ['background', 'card', 'popover'].map((surface) => [text, surface] as const),
  ),
  ['unknown', 'background'],
  ['unknown', 'card'],
  ['unknown', 'popover'],
  ['warning', 'card'],
  ['card-foreground', 'card'],
  ['popover-foreground', 'popover'],
  ['primary-foreground', 'primary'],
  ['primary-foreground', 'destructive'],
  ['background', 'real'],
];

/** Non-text parts that must stand out at least 3:1: the border of a field and the focus ring (BR1.2). */
export const UI_PAIRS: ReadonlyArray<readonly [string, string]> = ['input', 'ring'].flatMap(
  (part) => ['background', 'card', 'popover'].map((surface) => [part, surface] as const),
);

/**
 * The `--name: #rrggbb` declarations of the first `:root` block of a theme file, by variable name without the dashes.
 * Values that are not a hex color (the radius) are left out.
 */
export function themeColors(css: string): Record<string, string> {
  const root = /:root\s*\{([^}]*)\}/.exec(css);
  if (!root) {
    throw new Error('The theme file has no :root block');
  }
  const colors: Record<string, string> = {};
  for (const match of (root[1] as string).matchAll(/--([a-z-]+)\s*:\s*(#[0-9a-f]{6})\s*;/gi)) {
    colors[match[1] as string] = (match[2] as string).toLowerCase();
  }
  return colors;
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

/** The text of a file with its line endings normalized, so a CRLF checkout compares equal to LF (BR1.3). */
export function normalizeLineEndings(text: string): string {
  return text.replace(/\r\n/g, '\n');
}
