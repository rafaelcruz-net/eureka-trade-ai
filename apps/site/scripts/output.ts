import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

/** One file of the output of the build, by its path from the folder, always with "/". */
export interface OutputFile {
  path: string;
  body: Buffer;
}

export const CSP_FILE = 'csp.json';

/** Every file of the folder, in a fixed order. */
export function readOutput(folder: string, prefix = ''): OutputFile[] {
  return readdirSync(folder)
    .sort()
    .flatMap((name) => {
      const full = join(folder, name);
      const path = `${prefix}${name}`;
      return statSync(full).isDirectory()
        ? readOutput(full, `${path}/`)
        : [{ path, body: readFileSync(full) }];
    });
}
