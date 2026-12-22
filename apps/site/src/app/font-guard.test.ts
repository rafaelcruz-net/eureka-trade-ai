/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

/**
 * 261221-site-comercial U1 (BR6.2; C-06): the fonts of the site are the seven WOFF2 files of apps/web with their
 * licence, a closed list, byte for byte equal, within the same budget and declared with font-display: swap.
 */
const FONTS = join(__dirname, 'fonts');
const WEB_FONTS = join(__dirname, '..', '..', '..', 'web', 'src', 'app', 'fonts');
const SITE_CSS = readFileSync(join(__dirname, 'site-theme.css'), 'utf8');
const FONT_FILES = [
  'jetbrains-mono-latin-400-normal.woff2',
  'jetbrains-mono-latin-500-normal.woff2',
  'jetbrains-mono-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-400-normal.woff2',
  'plus-jakarta-sans-latin-500-normal.woff2',
  'plus-jakarta-sans-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-700-normal.woff2',
];
const FONT_BUDGET_BYTES = 122_880;

describe('the fonts of the site', () => {
  it('are exactly the seven WOFF2 files and the licence', () => {
    expect(readdirSync(FONTS).sort()).toEqual([...FONT_FILES, 'OFL.txt'].sort());
    const licence = readFileSync(join(FONTS, 'OFL.txt'), 'utf8');
    expect(licence).toContain('SIL OPEN FONT LICENSE Version 1.1');
    for (const name of FONT_FILES) {
      expect(licence).toContain(name);
      expect(readFileSync(join(FONTS, name)).subarray(0, 4).toString('latin1')).toBe('wOF2');
    }
  });

  it('are byte for byte the files of apps/web', () => {
    expect(readdirSync(FONTS).sort()).toEqual(readdirSync(WEB_FONTS).sort());
    for (const name of readdirSync(FONTS)) {
      expect(readFileSync(join(FONTS, name)).equals(readFileSync(join(WEB_FONTS, name)))).toBe(
        true,
      );
    }
  });

  it('sum at most 122 880 bytes', () => {
    const total = FONT_FILES.reduce((sum, name) => sum + statSync(join(FONTS, name)).size, 0);
    expect(total).toBeLessThanOrEqual(FONT_BUDGET_BYTES);
  });

  it('are declared one by one, from the own site, with swap', () => {
    const faces = SITE_CSS.match(/@font-face\s*\{[^}]*\}/g) ?? [];
    expect(faces).toHaveLength(FONT_FILES.length);
    for (const face of faces) {
      expect(face).toContain('font-display: swap;');
      expect(face).toMatch(/src: url\('\.\/fonts\/[a-z0-9-]+\.woff2'\) format\('woff2'\);/);
    }
    for (const name of FONT_FILES) {
      expect(SITE_CSS).toContain(`url('./fonts/${name}')`);
    }
    expect(SITE_CSS).not.toMatch(/https?:|\/\/fonts/);
  });
});
