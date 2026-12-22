import { gzipSync } from 'node:zlib';
import type { OutputFile } from './output.ts';

/**
 * 261221-site-comercial U1 (NFR7.4 to NFR7.6): the weight of the whole output. The scripts and the styles count
 * compressed, as the browser receives them; the fonts, already compressed, count as they are.
 */
export interface Weight {
  kind: 'scripts' | 'styles' | 'fonts';
  bytes: number;
  limit: number;
}

const gzip = (file: OutputFile) => gzipSync(file.body, { level: 9 }).length;

export function measure(files: OutputFile[]): Weight[] {
  const sum = (extension: string, size: (file: OutputFile) => number) =>
    files.filter((file) => file.path.endsWith(extension)).reduce((all, f) => all + size(f), 0);
  return [
    { kind: 'scripts', bytes: sum('.js', gzip), limit: 100_000 },
    { kind: 'styles', bytes: sum('.css', gzip), limit: 20_000 },
    { kind: 'fonts', bytes: sum('.woff2', (file) => file.body.length), limit: 122_880 },
  ];
}

export function checkWeight(weights: Weight[]): void {
  const heavy = weights.filter((weight) => weight.bytes > weight.limit);
  if (heavy.length > 0) {
    const list = heavy.map((w) => `${w.kind} ${w.bytes} bytes, over the limit of ${w.limit}`);
    throw new Error(`The site is too heavy: ${list.join('; ')}`);
  }
}
