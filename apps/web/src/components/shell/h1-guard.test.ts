/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261213-canvas-fidelity U1 (contract C3; BR2.1, BR2.2): only the frame draws the h1 of a screen with a session. A
 * screen that mounts the frame (the AppShell itself, or the BotsShell and the RealArea that wrap it) never writes an
 * h1 of its own: it gives its title to the frame. The screens without the frame (the entry, the invite, the new
 * acceptance and the public legal pages) keep their own h1. The guard reads the files with fs, without network.
 */
const SRC = join(__dirname, '..', '..');

/** The modules that mount the frame of apps/web: a file that imports one of them is a screen inside the frame. */
const FRAME_MODULES = [
  '@/components/shell/AppShell',
  '@/features/bots/BotsShell',
  '@/features/real/components/RealArea',
];

/** The screens without the frame with a session, which keep their own h1 (BR2.1). */
const OUTSIDE_THE_FRAME = [
  'features/auth/LoginScreen.tsx',
  'features/auth/InviteScreen.tsx',
  'features/reacceptance/ReacceptanceScreen.tsx',
  'features/legal/LegalPage.tsx',
];

type Source = { path: string; code: string };

function sources(dir: string): Source[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return sources(path);
    if (!/\.tsx$/.test(name) || /\.test\.tsx$/.test(name)) return [];
    return [{ path: relative(SRC, path).split('\\').join('/'), code: readFileSync(path, 'utf8') }];
  });
}

/** Whether a file mounts the frame: it imports the AppShell, the BotsShell or the RealArea. */
export function mountsTheFrame(code: string): boolean {
  return FRAME_MODULES.some((module) =>
    new RegExp(`from\\s*['"]${module.replace(/[/@]/g, '\\$&')}['"]`).test(code),
  );
}

/** The files inside the frame that write an h1 of their own (the frame files themselves draw it on purpose). */
export function h1Offenders(files: Source[]): string[] {
  return files
    .filter((file) => !file.path.startsWith('components/'))
    .filter((file) => mountsTheFrame(file.code) && /<h1[\s>]/.test(file.code))
    .map((file) => file.path);
}

const ALL = sources(SRC);

describe('only the frame draws the h1 of a screen with a session', () => {
  it('no screen that mounts the frame writes an <h1', () => {
    const inside = ALL.filter((file) => mountsTheFrame(file.code));
    expect(inside.length).toBeGreaterThan(10);
    expect(h1Offenders(ALL)).toEqual([]);
  });

  it('the screens without the frame keep their own h1 and never mount the frame', () => {
    for (const path of OUTSIDE_THE_FRAME) {
      const file = ALL.find((candidate) => candidate.path === path);
      expect(file).toBeDefined();
      expect(file?.code).toMatch(/<h1[\s>]/);
      expect(mountsTheFrame(file?.code ?? '')).toBe(false);
    }
  });

  it('a planted screen with an h1 inside the frame fails the guard', () => {
    const planted: Source = {
      path: 'features/planted/PlantedScreen.tsx',
      code: 'import { AppShell } from \'@/components/shell/AppShell\';\nexport const X = () => <AppShell><h1 id="x">X</h1></AppShell>;',
    };
    expect(h1Offenders([planted])).toEqual(['features/planted/PlantedScreen.tsx']);
    expect(
      h1Offenders([{ ...planted, code: planted.code.replace('<h1 id="x">X</h1>', '<h2>X</h2>') }]),
    ).toEqual([]);
  });

  it('the screens of the REAL give their title and their REAL badge to the frame', () => {
    const real = ALL.filter(
      (file) => file.path.startsWith('features/real/') && mountsTheFrame(file.code),
    ).map((file) => file.path);
    expect(real).toEqual(
      expect.arrayContaining([
        'features/real/components/RealArea.tsx',
        'features/real/screens/ActivationScreen.tsx',
        'features/real/screens/OverviewScreen.tsx',
      ]),
    );
    expect(h1Offenders(ALL.filter((file) => real.includes(file.path)))).toEqual([]);
    expect(ALL.find((file) => file.path.endsWith('RealArea.tsx'))?.code).toMatch(/titleTag=\{/);
  });

  it('the BotsShell passes its title and its tag to the frame, with the focus on the h1', () => {
    const shell = ALL.find((file) => file.path === 'features/bots/BotsShell.tsx');
    expect(shell?.code).not.toMatch(/<h1[\s>]/);
    expect(shell?.code).toMatch(/titleTag=\{tag \?\? null\}/);
    expect(shell?.code).toMatch(/focusTitleKey=\{testId\}/);
  });
});
