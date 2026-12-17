import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261206-frontend-redesign U3 (BR3.9, BR3.10; NFR9.15; security-design.md section 2): the guard that keeps the
 * hand-written CSS from coming back. It fails when:
 *
 * 1. src/app/legacy.css exists again;
 * 2. globals.css holds anything but comments, the layer order `theme, base, components, utilities` (no `legacy`
 *    layer), the imports of Tailwind and of the theme, and `@layer base` rules made only of `@apply`;
 * 3. an old class name of legacy.css appears as a WHOLE class token in a string literal of a `className`, of the
 *    arguments of `cn()` or `cva()`, or of a classes helper (`*-classes.ts`). data-testid and id values are not read,
 *    and a theme class such as `bg-muted` or `border-l-real` never matches, because only whole tokens count. A class
 *    built at run time (a template with an expression, a concatenation) escapes this guard; the code review and the
 *    width specs cover that case.
 *
 * jsdom has no stylesheet, so the guard reads the files with fs, without network.
 */
const SRC = join(__dirname, '..');
const APP = __dirname;

/** The old class names of legacy.css (BR3.10). Every token that starts with `real-` was an old REAL class too. */
export const OLD_CLASSES = [
  'notice',
  'notice-warning',
  'notice-error',
  'muted',
  'field-error',
  'visually-hidden',
  'value-unknown',
  'tag',
  'pnl-modes',
  'secondary',
  'dialog-actions',
  'table-scroll',
] as const;

export function isOldClass(token: string): boolean {
  return (OLD_CLASSES as readonly string[]).includes(token) || /^real-/.test(token);
}

const LITERAL = /'(?:[^'\\\n]|\\.)*'|"(?:[^"\\\n]|\\.)*"|`(?:[^`\\]|\\.)*`/g;

/** The text of each string literal of a piece of code; the expressions of a template become a space. */
export function literalsIn(code: string): string[] {
  const found: string[] = [];
  for (const match of code.matchAll(LITERAL)) {
    const before = code.slice(Math.max(0, (match.index ?? 0) - 12), match.index);
    // The value of a variant or a size of the UI kit (`variant: 'outline'`) names a variant, not a class.
    if (/\b(?:variant|size)\s*:\s*$/.test(before)) {
      continue;
    }
    found.push(match[0].slice(1, -1).replace(/\$\{[^}]*\}/g, ' '));
  }
  return found;
}

/** The code between the bracket at `open` and its pair, skipping the brackets inside string literals. */
function balanced(source: string, open: number): string {
  const pairs: Record<string, string> = { '{': '}', '(': ')' };
  const first = source[open] as string;
  const close = pairs[first];
  let depth = 0;
  for (let index = open; index < source.length; index += 1) {
    const char = source[index] as string;
    if (char === "'" || char === '"' || char === '`') {
      const literal = new RegExp(LITERAL.source, 'y');
      literal.lastIndex = index;
      const match = literal.exec(source);
      if (match) {
        index += match[0].length - 1;
        continue;
      }
    }
    if (char === first) {
      depth += 1;
    } else if (char === close) {
      depth -= 1;
      if (depth === 0) {
        return source.slice(open + 1, index);
      }
    }
  }
  return source.slice(open + 1);
}

/** A source without its comments (block, JSX and line comments), which may name the old classes in prose. */
export function withoutComments(source: string): string {
  return source.replace(/\/\*[\s\S]*?\*\//g, ' ').replace(/(^|\s)\/\/.*$/gm, '$1');
}

/** Every class text of a source file: className values, cn() and cva() arguments, and all of a classes helper. */
export function classTextsOf(code: string, helper = false): string[] {
  const source = withoutComments(code);
  if (helper) {
    return literalsIn(source);
  }
  const texts: string[] = [];
  for (const match of source.matchAll(/className=(["'])((?:(?!\1)[^\\]|\\.)*)\1/g)) {
    texts.push(match[2] as string);
  }
  for (const match of source.matchAll(/className=\{/g)) {
    texts.push(...literalsIn(balanced(source, (match.index ?? 0) + match[0].length - 1)));
  }
  for (const match of source.matchAll(/\b(?:cn|cva)\(/g)) {
    texts.push(...literalsIn(balanced(source, (match.index ?? 0) + match[0].length - 1)));
  }
  return texts;
}

/** The old class tokens found in the class texts of a source file, each once. */
export function oldClassesIn(source: string, helper = false): string[] {
  const tokens = classTextsOf(source, helper)
    .flatMap((text) => text.split(/\s+/))
    .filter((token) => token !== '' && isOldClass(token));
  return [...new Set(tokens)];
}

function sourceFiles(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) {
      return sourceFiles(path);
    }
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

/** globals.css without its comments. */
function globalsWithoutComments(): string {
  return readFileSync(join(APP, 'globals.css'), 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
}

/** The rules of the `@layer base` blocks of a stylesheet, as [selector, body]. */
export function baseRules(css: string): Array<[string, string]> {
  const rules: Array<[string, string]> = [];
  for (const match of css.matchAll(/@layer\s+base\s*\{/g)) {
    const body = balanced(css, (match.index ?? 0) + match[0].length - 1);
    for (const rule of body.matchAll(/([^{}]+)\{([^{}]*)\}/g)) {
      rules.push([(rule[1] as string).trim(), rule[2] as string]);
    }
  }
  return rules;
}

/** What is left of a stylesheet once the allowed statements of globals.css are taken out. */
export function leftover(css: string): string {
  let rest = css
    .replace(/@layer\s+theme\s*,\s*base\s*,\s*components\s*,\s*utilities\s*;/, '')
    .replace(/@import\s+'tailwindcss'\s*;/, '')
    .replace(/@import\s+'\.\/theme\.css'\s*;/, '');
  for (;;) {
    const match = /@layer\s+base\s*\{/.exec(rest);
    if (!match) {
      break;
    }
    const open = match.index + match[0].length - 1;
    const body = balanced(rest, open);
    rest = rest.slice(0, match.index) + rest.slice(open + body.length + 2);
  }
  return rest.trim();
}

/** Whether every declaration of a rule body is an @apply. */
export function onlyApply(body: string): boolean {
  return body
    .split(';')
    .map((part) => part.trim())
    .filter((part) => part !== '')
    .every((part) => /^@apply\s+\S/.test(part));
}

describe('the guard of the hand-written CSS (BR3.9, BR3.10)', () => {
  it('legacy.css is gone and globals.css imports only Tailwind and the theme', () => {
    expect(existsSync(join(APP, 'legacy.css'))).toBe(false);
    const css = globalsWithoutComments();
    expect(css).not.toMatch(/legacy/);
    expect([...css.matchAll(/@import\s+([^;]+);/g)].map((match) => match[1])).toEqual([
      "'tailwindcss'",
      "'./theme.css'",
    ]);
    expect(css).toMatch(/@layer\s+theme\s*,\s*base\s*,\s*components\s*,\s*utilities\s*;/);
  });

  it('globals.css holds nothing but the layer order, the imports and @layer base', () => {
    expect(leftover(globalsWithoutComments())).toBe('');
  });

  it('every rule of the base layer is made only of @apply', () => {
    const rules = baseRules(globalsWithoutComments());
    expect(rules.length).toBeGreaterThan(0);
    for (const [selector, body] of rules) {
      expect({ selector, onlyApply: onlyApply(body) }).toEqual({ selector, onlyApply: true });
    }
  });

  /**
   * 261216-web-canvas-fidelity U1 (BR1.1; team.md "Guardas de estilo, tema e fontes que mudam neste intent"): the base
   * keeps only html, body, :focus-visible and the h1 (bold, with the tracking of the title), as in apps/admin. The
   * rules by element that gave a look to an element without classes are gone; the screens and the kit give it.
   */
  describe('the minimal base (261216-web-canvas-fidelity U1)', () => {
    const REMOVED = [
      'a',
      'p',
      'ul',
      'ol',
      'dl',
      'dd',
      'table',
      'strong',
      'b',
      'th',
      'h2',
      'h3',
      'select',
      'textarea',
      'fieldset',
      'fieldset label',
    ];
    /** Each selector of the base, split on the commas and without a :not(...) or other pseudo-class. */
    const parts = (): string[] =>
      baseRules(globalsWithoutComments()).flatMap(([selector]) =>
        selector.split(',').map((part) =>
          part
            .replace(/\s+/g, ' ')
            .replace(/:not\([^)]*\)/g, '')
            .trim(),
        ),
      );

    it('keeps exactly html, body, :focus-visible and h1', () => {
      expect(parts().sort()).toEqual([':focus-visible', 'body', 'h1', 'html']);
    });

    it.each(REMOVED)('has no base rule for %s any more', (element) => {
      expect(parts()).not.toContain(element);
    });

    it('gives the h1 only the bold weight and the tracking of the title, no size, line height or margin', () => {
      const h1 = baseRules(globalsWithoutComments()).find(([selector]) => selector === 'h1');
      expect(h1?.[1].replace(/\s+/g, ' ').trim()).toBe('@apply font-bold tracking-title;');
    });

    it('keeps the background, the color and the font of html and body and the visible focus', () => {
      const rules = Object.fromEntries(
        baseRules(globalsWithoutComments()).map(([selector, body]) => [selector, body]),
      );
      expect(rules.html).toMatch(/bg-background/);
      expect(rules.html).toMatch(/font-sans/);
      expect(rules.body).toMatch(/text-foreground/);
      expect(rules.body).toMatch(/\btext-base\b/);
      expect(rules[':focus-visible']).toMatch(/outline-ring/);
    });

    it('is the same base as apps/admin', () => {
      const admin = readFileSync(
        join(SRC, '..', '..', 'admin', 'src', 'app', 'globals.css'),
        'utf8',
      ).replace(/\/\*[\s\S]*?\*\//g, '');
      const normalize = (rules: Array<[string, string]>) =>
        rules.map(([selector, body]) => [selector, body.replace(/\s+/g, ' ').trim()]).sort();
      expect(normalize(baseRules(globalsWithoutComments()))).toEqual(normalize(baseRules(admin)));
    });
  });

  it('refuses a hand-written declaration in a stylesheet like globals.css', () => {
    const bad = `@layer theme, base, components, utilities;
@import 'tailwindcss';
@layer base { body { @apply bg-background; color: red; } }`;
    expect(baseRules(bad).every(([, body]) => onlyApply(body))).toBe(false);
    expect(leftover(`${bad}\n.notice { padding: 4px; }`)).toBe('.notice { padding: 4px; }');
    expect(leftover('@layer theme, base, legacy, components, utilities;')).not.toBe('');
  });

  it('finds an old class as a whole token in className, cn(), cva() and a classes helper, and nowhere else', () => {
    expect(oldClassesIn('<p className="muted m-0">')).toEqual(['muted']);
    expect(oldClassesIn("<p className={cn('grid', ok ? 'notice' : 'x')}>")).toEqual(['notice']);
    expect(oldClassesIn('<li className={`real-card ${extra}`}>')).toEqual(['real-card']);
    expect(oldClassesIn("const c = cva('a visually-hidden', { variants: {} });")).toEqual([
      'visually-hidden',
    ]);
    expect(oldClassesIn("export const x = 'flex dialog-actions';", true)).toEqual([
      'dialog-actions',
    ]);
  });

  it('ignores theme classes, data-testid and id values, and variant names', () => {
    expect(
      oldClassesIn(
        '<p className="text-muted-foreground bg-muted border-l-real" data-testid="real-orders-table" id="real-mode-unchanged">',
      ),
    ).toEqual([]);
    expect(oldClassesIn("<b className={buttonVariants({ variant: 'secondary' })} />")).toEqual([]);
    expect(oldClassesIn("const label = 'notice'; render(<p data-testid='muted' />);")).toEqual([]);
    expect(
      oldClassesIn("/** the old `notice` */\n// the old 'muted'\nexport const x = 'flex';", true),
    ).toEqual([]);
  });

  it('no file of src uses an old class name of legacy.css', () => {
    const offenders = sourceFiles(SRC).flatMap((path) => {
      const helper = /-classes\.ts$/.test(path);
      return oldClassesIn(readFileSync(path, 'utf8'), helper).map(
        (token) => `${relative(SRC, path).split('\\').join('/')}: ${token}`,
      );
    });
    expect(offenders).toEqual([]);
  });
});
