import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261210-restyle-v2 U2 (BR6.4; NFR10.1): the transitional synonyms of the Badge (`state`, `simulated` and `unknown`)
 * never come back in the screens of the U2. 261210-restyle-v2 U3 (BR1.4): the synonyms left components/ui/badge.tsx,
 * and the guard reads the screens of the REAL (`features/real`) too. It reads the .tsx files (tests excluded) of the
 * folders as text and fails on an old variant written:
 *
 * - as `variant="…"` or `variant='…'`;
 * - as a string literal anywhere inside a `variant={…}` expression;
 * - as the `variant` of a `badgeVariants({ … })` call.
 *
 * Each color has one meaning in the whole site: the mode is `paper`, a state takes the variant of its meaning, an
 * unknown value is `neutral`.
 */
const FEATURES = __dirname;
const UNIT_FOLDERS = [
  'bots',
  'pnl',
  'account',
  'data-requests',
  'legal',
  'reacceptance',
  'auth',
  'real',
];
const OLD_VARIANTS = ['state', 'simulated', 'unknown'];
const OLD = OLD_VARIANTS.join('|');

function sourceFiles(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) {
      return sourceFiles(path);
    }
    return name.endsWith('.tsx') && !/\.test\.tsx$/.test(name) ? [path] : [];
  });
}

/** The text between the brace at `open` and its matching closing brace. */
function braced(source: string, open: number): string {
  let depth = 0;
  for (let index = open; index < source.length; index += 1) {
    const char = source[index];
    if (char === '{') {
      depth += 1;
    } else if (char === '}') {
      depth -= 1;
      if (depth === 0) {
        return source.slice(open + 1, index);
      }
    }
  }
  return source.slice(open + 1);
}

const LITERAL = new RegExp(`(['"\`])(${OLD})\\1`, 'g');

/** Every old variant written in a source text, in the forms listed above (one entry per occurrence). */
export function oldVariantsIn(source: string): string[] {
  const found: string[] = [];
  for (const match of source.matchAll(new RegExp(`variant=(['"])(${OLD})\\1`, 'g'))) {
    found.push(`variant=${match[1]}${match[2]}${match[1]}`);
  }
  for (const match of source.matchAll(/variant=\{/g)) {
    const expression = braced(source, (match.index ?? 0) + 'variant='.length);
    for (const literal of expression.matchAll(LITERAL)) {
      found.push(`variant={… ${literal[0]} …}`);
    }
  }
  for (const match of source.matchAll(/badgeVariants\(\s*\{/g)) {
    const call = braced(source, source.indexOf('{', match.index ?? 0));
    const variant = new RegExp(`variant\\s*:\\s*[^,}]*?(['"\`])(${OLD})\\1`).exec(call);
    if (variant) {
      found.push(`badgeVariants({ variant: ${variant[1]}${variant[2]}${variant[1]} })`);
    }
  }
  return found;
}

describe('the old variants of the Badge stay out of the screens of the U2 and the U3 (BR6.4; U3 BR1.4)', () => {
  it.each([
    ['<Badge variant="state">Ativo</Badge>', 'variant="state"'],
    ["<Badge variant='simulated'>SIMULADO</Badge>", "variant='simulated'"],
    ["<Badge variant={known ? 'neutral' : 'unknown'}>x</Badge>", "variant={… 'unknown' …}"],
    ['<Badge variant={`state`}>x</Badge>', 'variant={… `state` …}'],
    ["className={badgeVariants({ variant: 'state' })}", "badgeVariants({ variant: 'state' })"],
    [
      'className={badgeVariants({ size: \'highlight\', variant: "unknown" })}',
      'badgeVariants({ variant: "unknown" })',
    ],
  ])('finds the old variant in %s', (source, expected) => {
    expect(oldVariantsIn(source)).toEqual([expected]);
  });

  it.each([
    '<Badge variant="paper">SIMULADO</Badge>',
    "<Badge variant={deleted ? 'neutral' : 'success'}>x</Badge>",
    '<PnlModeBlock variant="bot" market="PAPER" />',
    "className={buttonVariants({ variant: 'outline' })}",
    'const state = \'state\'; <Badge variant="neutral">{state}</Badge>',
    "className={badgeVariants({ variant: 'warning' })}",
  ])('accepts %s', (source) => {
    expect(oldVariantsIn(source)).toEqual([]);
  });

  it('reads at least one .tsx file in each folder of the Unit', () => {
    for (const folder of UNIT_FOLDERS) {
      expect(sourceFiles(join(FEATURES, folder)).length).toBeGreaterThan(0);
    }
  });

  it('no .tsx file of the Unit uses an old variant', () => {
    const offenders = UNIT_FOLDERS.flatMap((folder) =>
      sourceFiles(join(FEATURES, folder)).flatMap((path) =>
        oldVariantsIn(readFileSync(path, 'utf8')).map(
          (variant) => `${relative(FEATURES, path).replaceAll('\\', '/')}: ${variant}`,
        ),
      ),
    );

    expect(offenders).toEqual([]);
  });
});
