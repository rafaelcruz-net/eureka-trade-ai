/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261206-frontend-redesign U4 (BR4.16, BR4.19; US4.4, AC4.4.1): the end of the CSS written by hand in apps/admin.
 * globals.css keeps only the entry of Tailwind, the theme and the base layer; no class name of the old globals.css is
 * left in the code; and no focusable element drops its outline without the focus ring of the theme.
 */
const SRC = join(__dirname, '..');
const GLOBALS = readFileSync(join(__dirname, 'globals.css'), 'utf8');

function sourceFiles(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) {
      return sourceFiles(path);
    }
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

/** The CSS without its comments, so only the rules are read. */
function withoutComments(css: string): string {
  return css.replace(/\/\*[\s\S]*?\*\//g, '');
}

/** The code without its comments, so a comment that names an old class is not read as a class. */
function withoutCodeComments(source: string): string {
  return source.replace(/\/\*[\s\S]*?\*\//g, '').replace(/(^|[^:])\/\/.*$/gm, '$1');
}

/**
 * The class lists written in the code: the value of className="...", the strings inside className={...} and cn(...),
 * and the strings of the shared class constants (`...Classes = '...'`, `...Text = '...'`). Test ids and texts are not
 * read.
 */
function classLists(source: string): string[] {
  const code = withoutCodeComments(source);
  const strings = (text: string) =>
    [...text.matchAll(/(["'`])((?:(?!\1)[^\n])*)\1/g)].map((match) => match[2] as string);
  return [
    ...[...code.matchAll(/className="([^"]*)"/g)].map((match) => match[1] as string),
    ...[...code.matchAll(/className=\{([^}]*)\}/g)].flatMap((match) => strings(match[1] as string)),
    ...[...code.matchAll(/\bcn\(([^)]*)\)/g)].flatMap((match) => strings(match[1] as string)),
    ...[...code.matchAll(/(?:Classes|Text|_CLASSES|_TITLE)\s*=\s*\n?\s*(['"`])([^'"`]*)\1/g)].map(
      (match) => match[2] as string,
    ),
  ];
}

const OLD_CLASSES = [
  'secondary',
  'danger',
  'note',
  'notice',
  'field-error',
  'pre-wrap',
  'plain-text',
  'visually-hidden',
  'skip-link',
  'app-header',
  'status-grid',
  'feedback-list',
  'dialog-backdrop',
  'dialog-actions',
  'kill-switch-banner',
  'real-badge',
  'table-scroll',
  'goal-indicators',
  'filter-current',
  'filter-form',
  'legal-page',
  'legal-header',
  'legal-notice',
  'legal-toc',
  'retention-table',
  'button-link',
  'site-footer',
  'account-anonymized',
  'deadline-alert',
];

describe('the styles of apps/admin (BR4.16)', () => {
  it('globals.css has only the entry of Tailwind, the theme and the base layer', () => {
    const css = withoutComments(GLOBALS);
    const imports = [...css.matchAll(/@import\s+'([^']+)';/g)].map((match) => match[1]);
    expect(imports).toEqual(['tailwindcss', './theme.css']);

    const rest = css.replace(/@import\s+'[^']+';/g, '').trim();
    expect(rest.startsWith('@layer base {')).toBe(true);
    expect(rest.endsWith('}')).toBe(true);
    // Nothing outside the base layer: the only top-level block is @layer base.
    expect(rest.match(/^@layer base \{[\s\S]*\}$/)).not.toBeNull();
    expect(css).not.toMatch(/:root\s*\{/);
  });

  it('no class name of the old globals.css is left in the code', () => {
    const offenders = sourceFiles(SRC).flatMap((file) =>
      classLists(readFileSync(file, 'utf8')).flatMap((list) =>
        list
          .split(/\s+/)
          .filter((name) => OLD_CLASSES.includes(name))
          .map((name) => `${relative(SRC, file)}: ${name}`),
      ),
    );

    expect(offenders).toEqual([]);
  });

  it('reads the class lists of the code and not its comments nor test ids', () => {
    const sample = [
      '// the old `notice` of the entry',
      "const titleClasses = 'text-lg font-semibold';",
      '<p className="notice" data-testid="site-footer" />',
      "<p className={cn('field-error', x)} />",
    ].join('\n');

    expect(new Set(classLists(sample))).toEqual(
      new Set(['notice', 'field-error', 'text-lg font-semibold']),
    );
    expect(classLists(sample)).not.toContain('site-footer');
    expect(classLists(sample).join(' ')).not.toContain('the old');
  });

  it('never drops the outline of a focusable element without the focus ring (BR4.19)', () => {
    const offenders = sourceFiles(SRC).flatMap((file) =>
      classLists(readFileSync(file, 'utf8'))
        .filter((list) => /(^|\s)outline-none(\s|$)/.test(list))
        .filter((list) => !/focus-visible:ring-2|focus:outline-2/.test(list))
        .map((list) => `${relative(SRC, file)}: ${list.slice(0, 60)}`),
    );

    // The Dialog, AlertDialog and Sheet contents of the UI kit take the focus only to hand it to their first control.
    expect(
      offenders.filter((entry) => !/components[\\/]ui[\\/](dialog|sheet)\.tsx/.test(entry)),
    ).toEqual([]);
  });
});
