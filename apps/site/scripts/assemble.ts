import { createHash } from 'node:crypto';
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { checkOutput, computeCsp } from './csp.ts';
import { CSP_FILE, readOutput, type OutputFile } from './output.ts';
import type { BuildSettings } from './settings.ts';
import { checkWeight, measure, type Weight } from './weight.ts';

/** What the renderer of the page receives (PageProps of src/Page.tsx). */
export interface PageAssets {
  script: string;
  styles: string[];
  fonts: string[];
  icon: string;
  apiOrigin: string;
  appOrigin: string;
}

/** The weights of the text and of the title: the two fonts of the first screen, asked before the stylesheet is read. */
const FIRST_SCREEN_FONTS = [
  'plus-jakarta-sans-latin-400-normal',
  'plus-jakarta-sans-latin-700-normal',
];

function only(files: OutputFile[], what: string, test: (path: string) => boolean): string {
  const found = files.filter((file) => test(file.path)).map((file) => `/${file.path}`);
  if (found.length !== 1) {
    throw new Error(`The browser build must have exactly one ${what}, it has ${found.length}`);
  }
  return found[0] as string;
}

/**
 * 261221-site-comercial U1 (F6): turns the browser build in `folder` into the finished site: the icon, the page, the
 * policy computed from it, the guard and the weight. Any failure throws, so the build stops.
 */
export function assemble(
  folder: string,
  icon: Buffer,
  settings: BuildSettings,
  render: (assets: PageAssets) => string,
): Weight[] {
  const iconHash = createHash('sha256').update(icon).digest('base64url').slice(0, 8);
  writeFileSync(join(folder, 'assets', `icon-${iconHash}.svg`), icon);

  const built = readOutput(folder);
  const html = render({
    script: only(built, 'script', (path) => path.endsWith('.js')),
    styles: [only(built, 'stylesheet', (path) => path.endsWith('.css'))],
    fonts: FIRST_SCREEN_FONTS.map((name) => only(built, name, (path) => path.includes(name))),
    icon: `/assets/icon-${iconHash}.svg`,
    apiOrigin: settings.apiOrigin,
    appOrigin: settings.appOrigin,
  });
  writeFileSync(join(folder, 'index.html'), html);

  const csp = computeCsp(readOutput(folder), settings.apiOrigin, settings.buildSha);
  writeFileSync(join(folder, CSP_FILE), `${JSON.stringify(csp, null, 2)}\n`);

  // Read again from the disk: the guard checks what will be served, not what this program meant to write.
  const files = readOutput(folder);
  checkOutput(files, csp);
  const weights = measure(files);
  checkWeight(weights);
  return weights;
}
