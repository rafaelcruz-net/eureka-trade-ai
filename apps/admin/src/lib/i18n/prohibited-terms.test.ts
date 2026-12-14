/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import * as legal from '@/features/legal/messages';
import * as real from '@/features/real/messages';
import * as main from '@/lib/i18n/messages';
import { catalogTexts, findProhibited } from '@/lib/i18n/prohibited-terms-scan';

/**
 * 261213-canvas-fidelity U1 (BR5.1, BR5.3; NFR14.1 to NFR14.4; decision Q4 of the founder): the admin runs the same
 * scan of prohibited terms as apps/web, with the copied pure functions and the list of apps/web read by its path (the
 * admin keeps no copy of the JSON), over the closed list of its catalogs. A guard fails when a *messages.ts of src is
 * outside the list or one of the list is gone, and a planted term fails the scan.
 */
const SRC = join(__dirname, '..', '..');
const TERMS_PATH = join(SRC, '..', '..', 'web', 'src', 'content', 'prohibited-terms.json');

const CATALOGS: Readonly<Record<string, Record<string, unknown>>> = {
  'lib/i18n/messages.ts': main,
  'features/real/messages.ts': real,
  'features/legal/messages.ts': legal,
};

type TermList = { version: number; terms: string[]; proposedTerms: string[] };

function termList(): TermList {
  return JSON.parse(readFileSync(TERMS_PATH, 'utf8')) as TermList;
}

function terms(): string[] {
  const list = termList();
  return [...list.terms, ...list.proposedTerms];
}

function catalogFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return catalogFiles(path);
    return /messages\.ts$/.test(name) && !/\.test\.ts$/.test(name)
      ? [relative(SRC, path).split('\\').join('/')]
      : [];
  });
}

function texts(catalogs: Readonly<Record<string, Record<string, unknown>>>) {
  return Object.entries(catalogs).flatMap(([path, module]) => catalogTexts(module, path));
}

describe('prohibited terms in the admin', () => {
  it('reads the list of apps/web by its path, with the four terms of BR5.1', () => {
    const list = termList();
    expect(list.version).toBeGreaterThanOrEqual(1);
    expect(list.terms).toEqual(
      expect.arrayContaining(['lucro garantido', 'sem risco', '100% seguro', 'detecta golpes']),
    );
    expect(terms().length).toBeGreaterThan(list.terms.length);
  });

  it('no text of the catalogs of the closed list contains a prohibited term', () => {
    const all = texts(CATALOGS);

    expect(all.length).toBeGreaterThan(100);
    expect(findProhibited(all, terms())).toEqual([]);
  });

  it('the closed list of catalogs is exactly the *messages.ts files of src (a new catalog fails here)', () => {
    expect(catalogFiles(SRC).sort()).toEqual(Object.keys(CATALOGS).sort());
  });

  it('a term planted in a catalog in memory fails the scan, whatever the case and accents', () => {
    const planted = {
      ...CATALOGS,
      'features/planted/messages.ts': { plantedMessages: { note: 'Investimento SEGURO' } },
    };

    expect(findProhibited(texts(planted), terms())).toEqual([
      {
        path: 'features/planted/messages.ts.plantedMessages.note',
        text: 'Investimento SEGURO',
        term: 'investimento seguro',
      },
    ]);
  });

  it('keeps no copy of the list of terms in the admin', () => {
    const copies = (function walk(dir: string): string[] {
      return readdirSync(dir).flatMap((name) => {
        const path = join(dir, name);
        if (statSync(path).isDirectory()) return walk(path);
        return name === 'prohibited-terms.json' ? [path] : [];
      });
    })(SRC);
    expect(copies).toEqual([]);
  });
});
