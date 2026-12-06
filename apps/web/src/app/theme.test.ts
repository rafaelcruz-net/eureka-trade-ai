/**
 * @jest-environment node
 */
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  TEXT_PAIRS,
  UI_PAIRS,
  contrastRatio,
  normalizeLineEndings,
  themeColors,
} from '@/lib/theme/contrast';

/**
 * 261206-frontend-redesign U1 (BR1.1 to BR1.3, BR1.22; contract C1; US1.1, AC5.1.4): theme.css is the single theme of
 * the app. Its text pairs keep 4.5:1, the border of a field and the focus ring keep 3:1 on every surface, it carries
 * every variable of C1 and the reduced-motion rule, and it stays equal to the theme of apps/admin once U4 adds it.
 */
const THEME_PATH = join(__dirname, 'theme.css');
const ADMIN_THEME_PATH = join(__dirname, '..', '..', '..', 'admin', 'src', 'app', 'theme.css');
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
  'radius',
];

function color(name: string): string {
  const value = colors[name];
  if (!value) {
    throw new Error(`theme.css has no color --${name}`);
  }
  return value;
}

describe('the theme file (C1)', () => {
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
    expect(color('input')).toBe('#66728a');
    expect(CSS).toMatch(/--radius:\s*0\.5rem/);
  });

  it('maps the variables to Tailwind through @theme inline and names the two fonts', () => {
    expect(CSS).toMatch(/@theme inline\s*\{[^}]*--color-background:\s*var\(--background\)/);
    expect(CSS).toMatch(/--font-sans:\s*var\(--font-inter\)/);
    expect(CSS).toMatch(/--font-mono:\s*var\(--font-jetbrains-mono\)/);
  });

  it('turns every transition and animation off with prefers-reduced-motion (BR1.22, NFR7.2)', () => {
    const block = /@media \(prefers-reduced-motion: reduce\)\s*\{([\s\S]*?)\n\}/.exec(CSS);
    expect(block).not.toBeNull();
    expect(block?.[1]).toMatch(/animation-duration:\s*0s !important/);
    expect(block?.[1]).toMatch(/transition-duration:\s*0s !important/);
  });

  it('reads colors only from :root and refuses a file without it', () => {
    expect(() => themeColors('body { color: red; }')).toThrow(':root');
    expect(themeColors(':root { --a: #ABCDEF; --radius: 1rem; }')).toEqual({ a: '#abcdef' });
  });

  it('normalizes line endings before comparing theme files', () => {
    expect(normalizeLineEndings('a\r\nb\n')).toBe('a\nb\n');
  });

  // BR1.3: the parity with apps/admin turns on when U4 creates its theme.css; until then it is an explicit pending case.
  if (existsSync(ADMIN_THEME_PATH)) {
    it('is equal to the theme of apps/admin (line endings normalized)', () => {
      expect(normalizeLineEndings(readFileSync(ADMIN_THEME_PATH, 'utf8'))).toBe(
        normalizeLineEndings(CSS),
      );
    });
  } else {
    it.todo('liga na U4: theme.css igual ao do apps/admin');
  }
});
