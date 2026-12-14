/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * 261213-canvas-fidelity U1 (contract C4; BR2.1, BR2.2, BR2.10): only the frame of the admin (the AdminLayout, through
 * the AdminShell) draws the h1 of an administrative screen. A screen that mounts the frame (the AdminShell, or the
 * RealSection that wraps it), or that a route delivers inside it, never writes an h1 of its own. The entry, "Acesso
 * restrito" and the public legal pages stay outside the frame with their own h1. Read with fs, without network.
 */
const SRC = join(__dirname, '..', '..');

/** The modules that mount the frame of the admin. */
const FRAME_MODULES = ['@/features/layout/AdminShell', '@/features/real/components/RealSection'];

/** The screens outside the frame, with their own h1 (BR2.1). */
const OUTSIDE_THE_FRAME = [
  'features/auth/AdminSignIn.tsx',
  'features/auth/RestrictedAccess.tsx',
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

/** Whether a file mounts the frame of the admin. */
export function mountsTheFrame(code: string): boolean {
  return FRAME_MODULES.some((module) =>
    new RegExp(`from\\s*['"]${module.replace(/[/@]/g, '\\$&')}['"]`).test(code),
  );
}

/** The imports of `@/features/...` components of a route file: the screens it delivers inside the frame. */
function deliveredScreens(code: string): string[] {
  return [...code.matchAll(/from\s*['"]@\/(features\/[^'"]+)['"]/g)]
    .map((match) => `${match[1] as string}.tsx`)
    .filter((path) => !path.startsWith('features/layout/'));
}

/** The files inside the frame that write an h1 of their own (the AdminLayout draws it through PageHeading). */
export function h1Offenders(files: Source[]): string[] {
  const routes = files.filter((file) => /^app\/.*page\.tsx$/.test(file.path));
  const delivered = new Set(
    routes
      .filter((file) => mountsTheFrame(file.code))
      .flatMap((file) => deliveredScreens(file.code)),
  );
  return files
    .filter((file) => !file.path.startsWith('components/'))
    .filter((file) => mountsTheFrame(file.code) || delivered.has(file.path))
    .filter((file) => /<h1[\s>]/.test(file.code))
    .map((file) => file.path);
}

const ALL = sources(SRC);

describe('only the frame of the admin draws the h1 of a screen', () => {
  it('no screen that mounts the frame, or that a route delivers inside it, writes an <h1', () => {
    expect(
      ALL.filter((file) => /^app\/.*page\.tsx$/.test(file.path)).length,
    ).toBeGreaterThanOrEqual(15);
    expect(h1Offenders(ALL)).toEqual([]);
  });

  it('the entry, "Acesso restrito" and the legal pages keep their own h1, outside the frame', () => {
    for (const path of OUTSIDE_THE_FRAME) {
      const file = ALL.find((candidate) => candidate.path === path);
      expect(file).toBeDefined();
      expect(file?.code).toMatch(/<h1[\s>]/);
      expect(mountsTheFrame(file?.code ?? '')).toBe(false);
    }
  });

  it('a planted screen with an h1 delivered by a route inside the frame fails the guard', () => {
    const route: Source = {
      path: 'app/planted/page.tsx',
      code: "import { AdminShell } from '@/features/layout/AdminShell';\nimport { Planted } from '@/features/planted/Planted';",
    };
    const screenFile: Source = {
      path: 'features/planted/Planted.tsx',
      code: 'export const Planted = () => <section><h1 id="p">P</h1></section>;',
    };
    expect(h1Offenders([route, screenFile])).toEqual(['features/planted/Planted.tsx']);
    expect(h1Offenders([route, { ...screenFile, code: '<section><h2>P</h2></section>' }])).toEqual(
      [],
    );
  });

  it('the RealSection mounts its own AdminShell with the REAL label inside the h1', () => {
    const section = ALL.find((file) => file.path === 'features/real/components/RealSection.tsx');
    expect(section?.code).not.toMatch(/<h1[\s>]/);
    expect(section?.code).toMatch(
      /<AdminShell title=\{title\} titleId=\{`\$\{testId\}-title`\} titleTag=\{<RealLabel \/>\}>/,
    );
    const realScreens = ALL.filter(
      (file) => file.path.startsWith('features/real/screens/') && mountsTheFrame(file.code),
    );
    expect(realScreens.length).toBeGreaterThanOrEqual(6);
  });

  it('the detail of a data request mounts its own AdminShell, with the focus key of the loaded request', () => {
    const detail = ALL.find(
      (file) => file.path === 'features/data-requests/AdminDataRequestDetail.tsx',
    );
    expect(detail?.code).not.toMatch(/<h1[\s>]/);
    expect(detail?.code).toMatch(/<AdminShell/);
    expect(detail?.code).toMatch(/titleId="data-request-title"/);
    expect(detail?.code).toMatch(/focusTitleKey=/);
    const route = ALL.find((file) => file.path === 'app/pedidos/[id]/page.tsx');
    expect(route?.code).toMatch(/<AdminSessionGate>/);
  });
});
