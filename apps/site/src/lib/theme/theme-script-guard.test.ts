/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import { renderToStaticMarkup } from 'react-dom/server';
import { createElement } from 'react';
import { THEME_SCRIPT, ThemeScript } from '@/lib/theme/ThemeScript';

/**
 * 261221-site-comercial U1 (BR4.3, BR5.3, BR6.2): the theme script of the site has the approved text, the one of
 * apps/web, and it is the only markup of the site built from text; the theme runtime and cn() are copies of the app.
 */
const SITE = join(__dirname, '..', '..', '..');
const SRC = join(SITE, 'src');
const WEB_SRC = join(SITE, '..', 'web', 'src');
const APPROVED_SCRIPT =
  "(function(){try{if(localStorage.getItem('memetrade.theme')==='dark'){document.documentElement.classList.add('dark');}}catch(_){}})();";

function sources(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) return sources(path);
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

/**
 * The text of THEME_SCRIPT in the source of apps/web. The file is read, not imported: it has JSX, and the job `site` of
 * the CI installs only the packages of apps/site.
 */
function themeScriptOf(source: string): string {
  const literals = [...source.matchAll(/^export const THEME_SCRIPT =\s*("(?:[^"\\\n]|\\.)*");$/gm)];
  const literal = literals[0]?.[1];
  if (literals.length !== 1 || literal === undefined) {
    throw new Error(
      `Expected one THEME_SCRIPT in double quotes in apps/web/src/lib/theme/ThemeScript.tsx, found ${literals.length}`,
    );
  }
  return JSON.parse(literal) as string;
}

const lf = (path: string) => readFileSync(path, 'utf8').replace(/\r\n/g, '\n');

describe('the theme script of the site', () => {
  it('has the approved text, equal to the one of apps/web', () => {
    expect(THEME_SCRIPT).toBe(APPROVED_SCRIPT);
    expect(THEME_SCRIPT).toBe(themeScriptOf(lf(join(WEB_SRC, 'lib/theme/ThemeScript.tsx'))));
  });

  it('is compared with the whole text of apps/web, and a text that is not found fails', () => {
    expect(themeScriptOf('export const THEME_SCRIPT =\n  "a(\'b\');\\"c\\"";\n')).toBe(
      `a('b');"c"`,
    );
    expect(() => themeScriptOf('export const OTHER = "a";\n')).toThrow('found 0');
    expect(() => themeScriptOf('export const THEME_SCRIPT = "a" + value;\n')).toThrow('found 0');
  });

  it('is rendered as it is, with no attribute', () => {
    expect(renderToStaticMarkup(createElement(ThemeScript))).toBe(
      `<script>${APPROVED_SCRIPT}</script>`,
    );
  });

  it('is the only file of src with dangerouslySetInnerHTML, and the only ESLint exception', () => {
    const users = sources(SRC)
      .filter((file) => /dangerouslySetInnerHTML\s*=/.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file).split('\\').join('/'));
    expect(users).toEqual(['lib/theme/ThemeScript.tsx']);

    const config = readFileSync(join(SITE, 'eslint.config.mjs'), 'utf8');
    expect([...config.matchAll(/'react\/no-danger':\s*'off'/g)]).toHaveLength(1);
    expect(config.slice(config.lastIndexOf('files:'))).toMatch(
      /^files:\s*\['src\/lib\/theme\/ThemeScript\.tsx'\]/,
    );
  });

  it.each(['lib/theme/theme.ts', 'lib/theme/useTheme.ts', 'lib/utils.ts', 'app/icon.svg'])(
    '%s is a copy of the file of apps/web',
    (file) => {
      expect(lf(join(SRC, file))).toBe(lf(join(WEB_SRC, file)));
    },
  );
});
