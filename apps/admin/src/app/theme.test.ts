/**
 * @jest-environment node
 */
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  TEXT_PAIRS,
  UI_PAIRS,
  contrastRatio,
  luminance,
  normalizeLineEndings,
  themeColors,
} from '@/lib/theme/contrast';

/**
 * 261206-frontend-redesign U4 (BR4.1; contract C1; US4.1, AC4.1.1, AC5.1.4; NFR5.2): the admin takes its theme from
 * src/app/theme.css, a copy of the theme of apps/web. Its text pairs keep 4.5:1, the border of a field and the focus
 * ring keep 3:1 on every surface, it carries every variable of C1 and the reduced-motion rule, and it stays equal to
 * the theme of apps/web (the same parity case runs in apps/web).
 */
const THEME_PATH = join(__dirname, 'theme.css');
const WEB_THEME_PATH = join(__dirname, '..', '..', '..', 'web', 'src', 'app', 'theme.css');
const CSS = readFileSync(THEME_PATH, 'utf8');
const colors = themeColors(CSS);

const C1_VARIABLES = [
  'background',
  'foreground',
  'card',
  'card-foreground',
  'popover',
  'popover-foreground',
  'muted',
  'muted-foreground',
  'border',
  'input',
  'primary',
  'primary-foreground',
  'ring',
  'destructive',
  'gain',
  'loss',
  'real',
  'unknown',
];

function color(name: string): string {
  const value = colors[name];
  if (!value) {
    throw new Error(`theme.css has no color --${name}`);
  }
  return value;
}

describe('the theme file of the admin (C1)', () => {
  it.each(TEXT_PAIRS)('text --%s on --%s keeps at least 4.5:1', (text, surface) => {
    expect(contrastRatio(color(text), color(surface))).toBeGreaterThanOrEqual(4.5);
  });

  it.each(UI_PAIRS)('--%s on --%s keeps at least 3:1', (part, surface) => {
    expect(contrastRatio(color(part), color(surface))).toBeGreaterThanOrEqual(3);
  });

  it('declares every variable of the contract C1, with the input border of the refined mockups', () => {
    for (const name of C1_VARIABLES) {
      expect(CSS).toMatch(new RegExp(`--${name}\\s*:`));
    }
    // 261210-restyle-v2 U1 (C1): the copied theme of apps/web has the input border approved by the founder (#868C9C in
    // the light palette, read here from :root) and fixed radii in place of --radius.
    expect(color('input')).toBe('#868c9c');
    expect(CSS).not.toMatch(/--radius\s*:/);
    expect(CSS).toMatch(/--radius-md:\s*12px/);
  });

  it('maps the variables to Tailwind through @theme inline and names the two fonts', () => {
    expect(CSS).toMatch(/@theme inline\s*\{[^}]*--color-background:\s*var\(--background\)/);
    // 261210-restyle-v2 U1 (C-06, BR4.1): Plus Jakarta Sans takes the place of Inter in --font-sans.
    expect(CSS).toMatch(/--font-sans:\s*var\(--font-plus-jakarta-sans\)/);
    expect(CSS).toMatch(/--font-mono:\s*var\(--font-jetbrains-mono\)/);
  });

  it('turns every transition and animation off with prefers-reduced-motion (NFR7.4)', () => {
    const block = /@media \(prefers-reduced-motion: reduce\)\s*\{([\s\S]*?)\n\}/.exec(CSS);
    expect(block).not.toBeNull();
    expect(block?.[1]).toMatch(/animation-duration:\s*0s !important/);
    expect(block?.[1]).toMatch(/transition-duration:\s*0s !important/);
  });

  it('reads colors only from :root and refuses a file without it', () => {
    expect(() => themeColors('body { color: red; }')).toThrow(':root');
    expect(themeColors(':root { --a: #ABCDEF; --radius: 1rem; }')).toEqual({ a: '#abcdef' });
  });

  it('computes the WCAG ratio of black on white as 21:1 and refuses a color that is not #rrggbb', () => {
    expect(contrastRatio('#000000', '#ffffff')).toBeCloseTo(21, 5);
    expect(luminance('#ffffff')).toBeCloseTo(1, 5);
    expect(() => luminance('red')).toThrow('Not a #rrggbb color');
  });

  it('normalizes line endings before comparing theme files', () => {
    expect(normalizeLineEndings('a\r\nb\n')).toBe('a\nb\n');
  });

  // BR4.1: the parity with apps/web is a real case in both apps.
  it('is equal to the theme of apps/web (line endings normalized)', () => {
    expect(normalizeLineEndings(readFileSync(WEB_THEME_PATH, 'utf8'))).toBe(
      normalizeLineEndings(CSS),
    );
  });
});
