import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261206-frontend-redesign U4 (BR4.19, NFR7.4; AC5.1.7), the guard of apps/web (U2): no transition or animation of the
 * screens lasts more than 200 ms. jsdom runs no animation, so this guard reads the code: every `duration-<n>` and
 * `duration-[<value>]` class in the .tsx and .ts files of src/features and src/components must be 200 ms or less.
 * Reduced motion is covered by the global rule of theme.css (theme.test.ts).
 */
const SRC = join(__dirname, '..');
const ROOTS = ['features', 'components'].map((folder) => join(SRC, folder));
const LIMIT_MS = 200;
const DURATION = /(?:^|[\s'"`:])duration-(\d+|\[[^\]\s]+\])(?=$|[\s'"`])/g;

function sourceFiles(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) {
      return sourceFiles(path);
    }
    return /\.tsx?$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : [];
  });
}

/** The milliseconds of a duration class value, or NaN when it cannot be read (which fails the guard). */
export function durationMs(value: string): number {
  if (!value.startsWith('[')) {
    return Number(value);
  }
  const inner = value.slice(1, -1);
  const match = /^(\d+(?:\.\d+)?)(ms|s)$/.exec(inner);
  if (!match) {
    return Number.NaN;
  }
  const amount = Number(match[1]);
  return match[2] === 's' ? amount * 1000 : amount;
}

/** Every duration class of a text, with its value in ms. */
export function durationsIn(source: string): { value: string; ms: number }[] {
  return [...source.matchAll(DURATION)].map((match) => {
    const value = match[1] as string;
    return { value, ms: durationMs(value) };
  });
}

describe('the durations of the transitions (NFR7.4)', () => {
  it('reads plain and arbitrary duration classes', () => {
    expect(durationsIn('a transition-colors duration-150 b')).toEqual([{ value: '150', ms: 150 }]);
    expect(durationsIn("x 'duration-[300ms]' y")).toEqual([{ value: '[300ms]', ms: 300 }]);
    expect(durationsIn('hover:duration-[0.5s]')).toEqual([{ value: '[0.5s]', ms: 500 }]);
    expect(durationMs('[var(--x)]')).toBeNaN();
  });

  it('ignores names that only contain the word', () => {
    expect(durationsIn('const durationMs = 1; animation-duration-x')).toEqual([]);
  });

  it('scans the source files of the screens and the components', () => {
    const files = ROOTS.flatMap(sourceFiles);
    expect(files.length).toBeGreaterThan(50);
  });

  it('has no duration above 200 ms in src/features and src/components', () => {
    const offenders = ROOTS.flatMap(sourceFiles).flatMap((file) =>
      durationsIn(readFileSync(file, 'utf8'))
        .filter(({ ms }) => !(ms <= LIMIT_MS))
        .map(({ value }) => `${relative(SRC, file)}: duration-${value}`),
    );

    expect(offenders).toEqual([]);
  });
});
