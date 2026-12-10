/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261210-restyle-v2 U1 (BR4.1; defect D-U1-1): the CI image build broke in next/font/google when Google Fonts returned
 * file URLs without an extension (run 48634664937). The fonts are now WOFF2 files kept in src/app/fonts and loaded by
 * next/font/local, so the build does not need the network for them. This guard fails if any module of the app (a
 * layout.tsx or any other) imports next/font/google again, if a font file or its licence is missing, and if the copies
 * of apps/admin drift from these.
 */
const SRC = join(__dirname, '..');
const FONTS = join(__dirname, 'fonts');
const ADMIN_FONTS = join(__dirname, '..', '..', '..', 'admin', 'src', 'app', 'fonts');
const FONT_FILES = [
  'jetbrains-mono-latin-400-normal.woff2',
  'jetbrains-mono-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-400-normal.woff2',
  'plus-jakarta-sans-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-700-normal.woff2',
];
/** An import, a re-export, a require or a dynamic import of next/font/google. */
const GOOGLE_FONT_IMPORT =
  /(?:\bfrom\s*|\brequire\s*\(\s*|\bimport\s*\(\s*|\bimport\s+)['"]next\/font\/google['"]/;

function sourceFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return sourceFiles(path);
    return /\.(ts|tsx|js|jsx|mjs)$/.test(name) && !/\.test\.[jt]sx?$/.test(name) ? [path] : [];
  });
}

describe('the fonts of the web are local files', () => {
  it('recognises every form of importing next/font/google (the guard is not vacuous)', () => {
    expect(GOOGLE_FONT_IMPORT.test("import { Inter } from 'next/font/google';")).toBe(true);
    expect(GOOGLE_FONT_IMPORT.test('export { Inter } from "next/font/google";')).toBe(true);
    expect(GOOGLE_FONT_IMPORT.test("const f = require('next/font/google');")).toBe(true);
    expect(GOOGLE_FONT_IMPORT.test("await import('next/font/google')")).toBe(true);
    expect(GOOGLE_FONT_IMPORT.test("import localFont from 'next/font/local';")).toBe(false);
  });

  it('has no module that imports next/font/google, the layout included', () => {
    const files = sourceFiles(SRC);
    expect(files.map((file) => relative(SRC, file).replaceAll('\\', '/'))).toContain(
      'app/layout.tsx',
    );
    const offenders = files
      .filter((file) => GOOGLE_FONT_IMPORT.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file).replaceAll('\\', '/'));
    expect(offenders).toEqual([]);
  });

  it('loads the layout fonts with next/font/local', () => {
    expect(readFileSync(join(__dirname, 'layout.tsx'), 'utf8')).toMatch(
      /from\s*'next\/font\/local'/,
    );
  });

  it('keeps exactly the five WOFF2 files and the SIL OFL 1.1 licence in src/app/fonts', () => {
    expect(readdirSync(FONTS).sort()).toEqual([...FONT_FILES, 'OFL.txt'].sort());
    FONT_FILES.forEach((name) => {
      expect(readFileSync(join(FONTS, name)).subarray(0, 4).toString('latin1')).toBe('wOF2');
    });
    const licence = readFileSync(join(FONTS, 'OFL.txt'), 'utf8');
    expect(licence).toContain('SIL OPEN FONT LICENSE Version 1.1');
    expect(licence).toContain('The Plus Jakarta Sans Project Authors');
    expect(licence).toContain('The JetBrains Mono Project Authors');
  });

  it('keeps the font files and the licence of apps/admin byte for byte equal to these', () => {
    expect(readdirSync(ADMIN_FONTS).sort()).toEqual(readdirSync(FONTS).sort());
    readdirSync(FONTS).forEach((name) => {
      expect(readFileSync(join(ADMIN_FONTS, name)).equals(readFileSync(join(FONTS, name)))).toBe(
        true,
      );
    });
  });
});
