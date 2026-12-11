/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import { THEME_SCRIPT } from '@/lib/theme/ThemeScript';

/**
 * 261210-restyle-v2 U4 (BR1.4; NFR3.1, NFR11.1; security-design.md "Script do tema sob a CSP"): the guard of the theme
 * script of the admin, the same as in apps/web. ThemeScript.tsx is the ONLY source file of src of the admin with the JSX
 * attribute dangerouslySetInnerHTML (the test files are left out: they quote the text as data), its text is the
 * approved one, smaller than 1 KB, and it loads or fetches nothing. The ESLint exception of react/no-danger names that
 * file alone, as the last block of the config.
 *
 * Changing the script means changing APPROVED_SCRIPT here, which shows in the diff and needs the founder.
 */
const SRC = join(__dirname, '..', '..');
const ADMIN = join(SRC, '..');
const THEME_SCRIPT_FILE = 'lib/theme/ThemeScript.tsx';

const APPROVED_SCRIPT =
  "(function(){try{if(localStorage.getItem('memetrade.theme')==='dark'){document.documentElement.classList.add('dark');}}catch(_){}})();";

function sourceFiles(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) {
      return sourceFiles(path);
    }
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

/** Whether a source uses the JSX attribute (not the word in prose or in a string). */
function usesDangerousHtml(source: string): boolean {
  return /dangerouslySetInnerHTML\s*=/.test(source);
}

describe('the guard of the theme script of the admin (BR1.4)', () => {
  it('finds the JSX attribute and not the word alone', () => {
    expect(usesDangerousHtml('<div dangerouslySetInnerHTML={{ __html: x }} />')).toBe(true);
    expect(usesDangerousHtml('// the old dangerouslySetInnerHTML is gone')).toBe(false);
  });

  it('ThemeScript.tsx is the only source file of src with dangerouslySetInnerHTML', () => {
    const users = sourceFiles(SRC)
      .filter((file) => usesDangerousHtml(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file).split('\\').join('/'));

    expect(users).toEqual([THEME_SCRIPT_FILE]);
  });

  it('the text of the script is the approved one', () => {
    expect(THEME_SCRIPT).toBe(APPROVED_SCRIPT);
  });

  it('the text is smaller than 1 KB and loads, imports or fetches nothing', () => {
    expect(Buffer.byteLength(THEME_SCRIPT, 'utf8')).toBeLessThan(1024);
    expect(THEME_SCRIPT).not.toMatch(/\bsrc\b|\bimport\b|\bfetch\b|XMLHttpRequest|eval/);
  });

  it('the ESLint exception of react/no-danger names ThemeScript.tsx alone, in the last block', () => {
    const config = readFileSync(join(ADMIN, 'eslint.config.mjs'), 'utf8');
    const offs = [...config.matchAll(/'react\/no-danger':\s*'off'/g)];
    expect(offs).toHaveLength(1);
    const lastBlock = config.slice(config.lastIndexOf('files:'));
    expect(lastBlock).toMatch(/^files:\s*\['src\/lib\/theme\/ThemeScript\.tsx'\]/);
    expect(lastBlock).toMatch(/'react\/no-danger':\s*'off'/);
  });
});
