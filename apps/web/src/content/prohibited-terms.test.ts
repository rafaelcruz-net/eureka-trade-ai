import { readdirSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import catalog from '@/content/prohibited-terms.json';
import {
  catalogTexts,
  findProhibited,
  normalize,
  prohibitedTerms,
} from '@/content/prohibited-terms';
import * as accountBlock from '@/features/account-block/messages';
import * as botClose from '@/features/bots/close-messages';
import * as botDeletion from '@/features/bots/deletion-messages';
import * as botExits from '@/features/bots/exit-messages';
import * as bots from '@/features/bots/messages';
import * as botMode from '@/features/bots/mode-messages';
import * as dashboard from '@/features/dashboard/messages';
import * as dataRequests from '@/features/data-requests/messages';
import * as legal from '@/features/legal/messages';
import * as pnlMode from '@/features/pnl/mode-messages';
import * as reacceptance from '@/features/reacceptance/messages';
import * as real from '@/features/real/messages';
import * as realExits from '@/features/real/exits/messages';
import * as registration from '@/features/registration/messages';
import * as standing from '@/features/standing/messages';
import * as main from '@/lib/i18n/messages';
import { messages } from '@/lib/i18n/messages';

/**
 * 261213-canvas-fidelity U1 (BR5.2; NFR14.2, NFR14.4; decision Q4 of the founder): the closed list of the text
 * catalogs of the app, by path under src: the main catalog and every messages.ts and *-messages.ts of a feature, the
 * seven that were outside the scan included. A guard compares this list with the files of src.
 */
const CATALOGS: Readonly<Record<string, Record<string, unknown>>> = {
  'lib/i18n/messages.ts': main,
  'features/account-block/messages.ts': accountBlock,
  'features/bots/close-messages.ts': botClose,
  'features/bots/deletion-messages.ts': botDeletion,
  'features/bots/exit-messages.ts': botExits,
  'features/bots/messages.ts': bots,
  'features/bots/mode-messages.ts': botMode,
  'features/dashboard/messages.ts': dashboard,
  'features/data-requests/messages.ts': dataRequests,
  'features/legal/messages.ts': legal,
  'features/pnl/mode-messages.ts': pnlMode,
  'features/reacceptance/messages.ts': reacceptance,
  'features/real/exits/messages.ts': realExits,
  'features/real/messages.ts': real,
  'features/registration/messages.ts': registration,
  'features/standing/messages.ts': standing,
};

const SRC = join(__dirname, '..');

/** Every file src/**\/*messages.ts that is not a test, by path under src. */
function catalogFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return catalogFiles(path);
    return /messages\.ts$/.test(name) && !/\.test\.ts$/.test(name)
      ? [relative(SRC, path).split('\\').join('/')]
      : [];
  });
}

/** BR5.1, NFR6.8, AC3.2.3: no text of the guest app contains a prohibited term. */
describe('prohibited terms', () => {
  it('the versioned catalog names its version, its reviewer and the four terms of BR5.1', () => {
    expect(catalog.version).toBeGreaterThanOrEqual(1);
    expect(catalog.reviewedBy).toBeTruthy();
    expect(catalog.terms).toEqual(
      expect.arrayContaining(['lucro garantido', 'sem risco', '100% seguro', 'detecta golpes']),
    );
  });

  it('no text of the guest app catalog contains a prohibited term, whatever the case and accents', () => {
    const texts = catalogTexts(messages);

    expect(texts.length).toBeGreaterThan(100);
    expect(findProhibited(texts)).toEqual([]);
  });

  // 261213-canvas-fidelity U1 (BR5.2; NFR14.2): every catalog of the closed list, the feature ones included.
  it('no text of any catalog of the closed list contains a prohibited term', () => {
    const texts = Object.entries(CATALOGS).flatMap(([path, module]) => catalogTexts(module, path));

    expect(texts.length).toBeGreaterThan(catalogTexts(messages).length);
    expect(findProhibited(texts)).toEqual([]);
  });

  it('the closed list of catalogs is exactly the *messages.ts files of src (a new catalog fails here)', () => {
    expect(catalogFiles(SRC).sort()).toEqual(Object.keys(CATALOGS).sort());
  });

  it('a planted text with a term in another case and with accents is found, naming the text and the term', () => {
    const planted = [{ path: 'messages.planted', text: 'Indicador SEM RÍSCO para você' }];

    expect(findProhibited(planted)).toEqual([
      { path: 'messages.planted', text: 'Indicador SEM RÍSCO para você', term: 'sem risco' },
    ]);
  });

  // 261213-canvas-fidelity U1 (NFR14.4): a term planted in a catalog in memory fails the scan of the closed list.
  it('a term planted in a feature catalog in memory fails the scan', () => {
    const plantedCatalogs = {
      ...CATALOGS,
      'features/planted/messages.ts': {
        plantedMessages: { banner: 'Retorno garantido em 7 dias' },
      },
    };
    const texts = Object.entries(plantedCatalogs).flatMap(([path, module]) =>
      catalogTexts(module, path),
    );

    expect(findProhibited(texts)).toEqual([
      {
        path: 'features/planted/messages.ts.plantedMessages.banner',
        text: 'Retorno garantido em 7 dias',
        term: 'retorno garantido',
      },
    ]);
  });

  // U3 (BR6.2, NFR6.13): the texts of the invitation entry and of the Account screen, and the versioned terms and
  // risk notice served by the api (apps/api/src/main/resources/terms), contain no prohibited term.
  it('the invitation entry, the Account screen and the versioned terms contain no prohibited term', () => {
    const fs = jest.requireActual<typeof import('node:fs')>('node:fs');
    const path = jest.requireActual<typeof import('node:path')>('node:path');
    const termsRoot = path.join(
      __dirname,
      '..',
      '..',
      '..',
      'api',
      'src',
      'main',
      'resources',
      'terms',
    );
    const versions = fs.readdirSync(termsRoot);
    // u1-legal-documents: every text file of every version (privacy policy, summaries and retention table too).
    const names = [
      'terms.txt',
      'risk-notice.txt',
      'privacy.txt',
      'terms-summary.txt',
      'privacy-summary.txt',
      'retention.tsv',
    ];
    const files = versions.flatMap((version) =>
      names
        .filter((name) => fs.existsSync(path.join(termsRoot, version, name)))
        .map((name) => ({
          path: `terms/${version}/${name}`,
          text: fs.readFileSync(path.join(termsRoot, version, name), 'utf8'),
        })),
    );
    const u3Texts = [
      ...catalogTexts(messages.invite, 'messages.invite'),
      ...catalogTexts(messages.account, 'messages.account'),
    ];

    expect(versions).toEqual(expect.arrayContaining(['v1', 'v2', 'v3']));
    // 261113-trading-real-bot U6, Step 19: v3 (the REAL text, in effect) has all six text files, none of them a draft.
    const v3Files = files.filter(({ path: file }) => file.startsWith('terms/v3/'));
    expect(v3Files.map(({ path: file }) => file).sort()).toEqual(
      names.map((name) => `terms/v3/${name}`).sort(),
    );
    expect(v3Files.every(({ text }) => !text.startsWith('## Versão em rascunho'))).toBe(true);
    // The legacy v1 is provisional; the draft v2 opens with its "Versão em rascunho" section until the legal review.
    expect(
      files
        .filter(({ path: file }) => file.startsWith('terms/v1/'))
        .every(({ text }) => text.startsWith('Versão provisória')),
    ).toBe(true);
    expect(
      files
        .filter(({ path: file }) => /^terms\/v2\/(terms|privacy|risk-notice)\.txt$/.test(file))
        .every(({ text }) => text.startsWith('## Versão em rascunho')),
    ).toBe(true);
    expect(u3Texts.length).toBeGreaterThan(40);
    expect(findProhibited([...files, ...u3Texts])).toEqual([]);
  });

  it('the level of risk never uses the word "seguro"', () => {
    const levels = catalogTexts(messages.scanner.riskBand, 'riskBand');

    expect(levels.every(({ text }) => !normalize(text).includes('seguro'))).toBe(true);
    expect(prohibitedTerms().length).toBeGreaterThanOrEqual(4);
  });
});
