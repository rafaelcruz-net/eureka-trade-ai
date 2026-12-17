/**
 * @jest-environment node
 */
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { normalizeLineEndings } from '@/lib/theme/contrast';

/**
 * 261210-restyle-v2 U4 (BR1.3, BR2.1, BR2.2; contracts C2 and C3; NFR13.1; security-design.md "Tema, contraste e
 * paridade"): the theme runtime, the "Tema escuro" button, the contrast reader and the UI kit of the admin are copies of
 * those of apps/web, byte for byte (line endings normalized). A change in one app that does not reach the other fails
 * here. The theme file itself is compared line by line in src/app/theme.test.ts (it differs in the admin_* rows of C1).
 */
const ADMIN_SRC = join(__dirname, '..', '..');
const WEB_SRC = join(ADMIN_SRC, '..', '..', 'web', 'src');

/** The runtime files: the path in the admin and the path in apps/web. */
const RUNTIME: ReadonlyArray<readonly [string, string]> = [
  ['lib/theme/theme.ts', 'lib/theme/theme.ts'],
  ['lib/theme/useTheme.ts', 'lib/theme/useTheme.ts'],
  ['lib/theme/ThemeScript.tsx', 'lib/theme/ThemeScript.tsx'],
  ['lib/theme/contrast.ts', 'lib/theme/contrast.ts'],
  ['features/layout/ThemeToggle.tsx', 'components/shell/ThemeToggle.tsx'],
  ['lib/utils.ts', 'lib/utils.ts'],
  // 261213-canvas-fidelity U1 (BR5.3; NFR14.3): the pure functions of the scan of prohibited terms.
  ['lib/i18n/prohibited-terms-scan.ts', 'lib/i18n/prohibited-terms-scan.ts'],
];

function text(root: string, path: string): string {
  return normalizeLineEndings(readFileSync(join(root, path), 'utf8'));
}

/**
 * The source files of the kit, its subfolders included, as paths relative to components/ui with forward slashes (tests
 * left out: each app tests its own screens with them).
 */
function kitFiles(root: string, folder = ''): string[] {
  const base = join(root, 'components', 'ui', folder);
  if (!existsSync(base)) {
    return [];
  }
  return readdirSync(base, { withFileTypes: true })
    .flatMap((entry) => {
      const path = folder === '' ? entry.name : `${folder}/${entry.name}`;
      if (entry.isDirectory()) {
        return kitFiles(root, path);
      }
      return /\.tsx?$/.test(entry.name) && !/\.test\.tsx?$/.test(entry.name) ? [path] : [];
    })
    .sort();
}

/**
 * 261216-web-canvas-fidelity U1 (BR1.5; NFR2.1; Q9 of the practices): the files of the kit that exist only in apps/web,
 * the components in the look of the canvas. The admin never has them and its look does not change; a file of apps/web
 * outside this closed list and missing in the admin fails here.
 */
const WEB_ONLY_KIT_FILES = [
  'canvas/button.tsx',
  'canvas/card.tsx',
  'canvas/field.tsx',
  'canvas/notice.tsx',
  // 261216-web-canvas-fidelity U2 (BR2.8, BR2.9, BR2.11, BR2.12): the segmented control, the avatar of a token, the
  // dot of the state of a bot and the relative time of the dashboard and of the scanner.
  'canvas/relative-time.tsx',
  'canvas/segmented-control.tsx',
  'canvas/status-dot.tsx',
  'canvas/token-avatar.tsx',
  // 261216-web-canvas-fidelity U3 (BR3.11 to BR3.14, BR3.17, BR3.19; NFR6.1): the option card, the pills of the steps,
  // the segmented radios, the card of a big number, the chip of a rule, the header without a session and the dialog
  // of the canvas (the shared dialog.tsx does not change).
  'canvas-dialog.tsx',
  'canvas/option-card.tsx',
  'canvas/rule-chip.tsx',
  'canvas/segmented-radio-group.tsx',
  'canvas/simple-header.tsx',
  'canvas/stat-card.tsx',
  'canvas/step-pills.tsx',
];

describe('the parity of the theme runtime and of the kit with apps/web', () => {
  it.each(RUNTIME)('%s is the copy of apps/web %s', (admin, web) => {
    expect(text(ADMIN_SRC, admin)).toBe(text(WEB_SRC, web));
  });

  it('every file of the kit of the admin exists in apps/web', () => {
    const missing = kitFiles(ADMIN_SRC).filter(
      (name) => !existsSync(join(WEB_SRC, 'components', 'ui', name)),
    );
    expect(missing).toEqual([]);
    expect(kitFiles(ADMIN_SRC).length).toBeGreaterThan(10);
  });

  it('every file of the kit of apps/web exists in the admin, except the closed list of files only of apps/web', () => {
    const adminFiles = kitFiles(ADMIN_SRC);
    const webOnly = kitFiles(WEB_SRC).filter((name) => !adminFiles.includes(name));
    expect(webOnly).toEqual([...WEB_ONLY_KIT_FILES].sort());
  });

  it('the admin has none of the files only of apps/web, and walks the subfolders of the kit', () => {
    expect(kitFiles(ADMIN_SRC).filter((name) => WEB_ONLY_KIT_FILES.includes(name))).toEqual([]);
    expect(kitFiles(WEB_SRC)).toEqual(expect.arrayContaining(WEB_ONLY_KIT_FILES));
    expect(kitFiles(WEB_SRC).some((name) => name.includes('/'))).toBe(true);
  });

  it.each(kitFiles(ADMIN_SRC))('components/ui/%s is the copy of apps/web', (name) => {
    expect(text(ADMIN_SRC, join('components', 'ui', name))).toBe(
      text(WEB_SRC, join('components', 'ui', name)),
    );
  });
});
