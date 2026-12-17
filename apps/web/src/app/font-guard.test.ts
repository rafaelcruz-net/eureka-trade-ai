/**
 * @jest-environment node
 */
import { createHash } from 'node:crypto';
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
  // 261213-canvas-fidelity U1 (BR1.4; NFR13.4): the 500 of the canvas, a decision of the canvas and not a test fix.
  'jetbrains-mono-latin-500-normal.woff2',
  'jetbrains-mono-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-400-normal.woff2',
  // 261216-web-canvas-fidelity U1 (BR1.6; NFR9.1): the 500 of the canvas for the text, a decision of the canvas.
  'plus-jakarta-sans-latin-500-normal.woff2',
  'plus-jakarta-sans-latin-600-normal.woff2',
  'plus-jakarta-sans-latin-700-normal.woff2',
];
/** An import, a re-export, a require or a dynamic import of next/font/google. */
const GOOGLE_FONT_IMPORT =
  /(?:\bfrom\s*|\brequire\s*\(\s*|\bimport\s*\(\s*|\bimport\s+)['"]next\/font\/google['"]/;

/**
 * NFR13.1: the WOFF2 files of each app sum at most 120 KiB. 261216-web-canvas-fidelity U1 (NFR9.1, NFR9.2; Q7 of the
 * practices): the budget goes from 107 520 to 122 880 bytes, decided by the founder, to fit Plus Jakarta Sans 500.
 */
const FONT_BUDGET_BYTES = 122_880;
/** NFR13.5 (security-design.md): the origin line of JetBrains Mono 500 in OFL.txt. */
const ORIGIN_500 =
  /^jetbrains-mono-latin-500-normal\.woff2\s+(\d+) bytes\s+sha256:([0-9a-f]{64})\s+@fontsource\/jetbrains-mono@5\.3\.0\s+integrity:sha512-[A-Za-z0-9+/=]+$/m;
/** 261216-web-canvas-fidelity U1 (NFR9.1): the origin line of Plus Jakarta Sans 500 in OFL.txt. */
const ORIGIN_JAKARTA_500 =
  /^plus-jakarta-sans-latin-500-normal\.woff2\s+(\d+) bytes\s+sha256:([0-9a-f]{64})\s+@fontsource\/plus-jakarta-sans@5\.3\.0\s+integrity:sha512-[A-Za-z0-9+/=]+$/m;

function woff2Files(): string[] {
  return readdirSync(FONTS).filter((name) => name.endsWith('.woff2'));
}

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

  // 261213-canvas-fidelity U1 (NFR13.1): the budget of the fonts of the page.
  it('keeps the WOFF2 files of src/app/fonts at no more than 122 880 bytes in total', () => {
    const total = woff2Files().reduce((sum, name) => sum + statSync(join(FONTS, name)).size, 0);
    expect(total).toBeGreaterThan(0);
    expect(total).toBeLessThanOrEqual(FONT_BUDGET_BYTES);
  });

  // 261213-canvas-fidelity U1 (NFR13.4): the licence names every file it covers.
  it('lists every WOFF2 file of the folder in OFL.txt', () => {
    const licence = readFileSync(join(FONTS, 'OFL.txt'), 'utf8');
    expect(woff2Files().filter((name) => !licence.includes(name))).toEqual([]);
  });

  // 261213-canvas-fidelity U1 (NFR13.5): the origin line of the 500, with the size and the SHA-256 of the file kept here.
  it('records the size and the SHA-256 of JetBrains Mono 500 in OFL.txt, from @fontsource/jetbrains-mono@5.3.0', () => {
    const line = ORIGIN_500.exec(readFileSync(join(FONTS, 'OFL.txt'), 'utf8'));
    expect(line).not.toBeNull();
    const file = readFileSync(join(FONTS, 'jetbrains-mono-latin-500-normal.woff2'));
    expect(Number(line?.[1])).toBe(file.length);
    expect(line?.[2]).toBe(createHash('sha256').update(file).digest('hex'));
  });

  it('records the size and the SHA-256 of Plus Jakarta Sans 500 in OFL.txt, from @fontsource/plus-jakarta-sans@5.3.0', () => {
    const line = ORIGIN_JAKARTA_500.exec(readFileSync(join(FONTS, 'OFL.txt'), 'utf8'));
    expect(line).not.toBeNull();
    const file = readFileSync(join(FONTS, 'plus-jakarta-sans-latin-500-normal.woff2'));
    expect(Number(line?.[1])).toBe(file.length);
    expect(line?.[2]).toBe(createHash('sha256').update(file).digest('hex'));
  });

  it('the budget fits the seven files and would refuse the old budget of 107 520 bytes', () => {
    const total = FONT_FILES.reduce((sum, name) => sum + statSync(join(FONTS, name)).size, 0);
    expect(total).toBeGreaterThan(107_520);
    expect(total).toBeLessThanOrEqual(FONT_BUDGET_BYTES);
  });

  it('the origin rule refuses a line without the integrity of the tarball or with another version', () => {
    const sha = 'a'.repeat(64);
    expect(
      ORIGIN_500.test(
        `jetbrains-mono-latin-500-normal.woff2  1 bytes  sha256:${sha}  @fontsource/jetbrains-mono@5.3.0`,
      ),
    ).toBe(false);
    expect(
      ORIGIN_500.test(
        `jetbrains-mono-latin-500-normal.woff2  1 bytes  sha256:${sha}  @fontsource/jetbrains-mono@5.2.0  integrity:sha512-AA==`,
      ),
    ).toBe(false);
    expect(
      ORIGIN_500.test(
        `jetbrains-mono-latin-500-normal.woff2  1 bytes  sha256:${sha}  @fontsource/jetbrains-mono@5.3.0  integrity:sha512-AA==`,
      ),
    ).toBe(true);
  });

  it('keeps exactly the seven WOFF2 files and the SIL OFL 1.1 licence in src/app/fonts', () => {
    expect(FONT_FILES).toHaveLength(7);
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
