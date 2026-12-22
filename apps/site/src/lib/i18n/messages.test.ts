/**
 * @jest-environment node
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import catalog from '../../../../web/src/content/prohibited-terms.json';
import { catalogTexts, findProhibited } from '../../../../web/src/lib/i18n/prohibited-terms-scan';
import { messages } from '@/lib/i18n/messages';

/**
 * 261221-site-comercial U1 (BR4.12): the texts of the site carry no prohibited term, by the same list and the same scan
 * of the app; the two sentences the law and the policy need are on the page, word for word; and no component writes a
 * text of its own.
 */
const TERMS = [...catalog.terms, ...catalog.proposedTerms];
const SRC = join(__dirname, '..', '..');

function components(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    if (statSync(path).isDirectory()) return components(path);
    return /\.tsx$/.test(name) && !/\.test\.tsx$/.test(name) ? [path] : [];
  });
}

describe('the catalog of the site', () => {
  it('has no prohibited term', () => {
    expect(TERMS.length).toBeGreaterThan(5);
    expect(findProhibited(catalogTexts(messages), TERMS)).toEqual([]);
  });

  it('is caught with a planted term, whatever the case and the accents', () => {
    const planted = { ...messages, hero: { ...messages.hero, text: 'Aqui o LUCRO GARANTIDO.' } };
    expect(findProhibited(catalogTexts(planted), TERMS)).toEqual([
      { path: 'messages.hero.text', text: 'Aqui o LUCRO GARANTIDO.', term: 'lucro garantido' },
    ]);
  });

  it('keeps the sentence of the adults and of the risk, and the one of the purpose of the e-mail', () => {
    expect(messages.hero.risk).toBe(
      'Para maiores de 18 anos. Criptoativos têm alto risco: não há promessa de lucro.',
    );
    expect(messages.hero.policyBefore + messages.hero.policyLink + messages.hero.policyAfter).toBe(
      'Usamos o seu e-mail só para mandar o convite. Veja a Política de privacidade.',
    );
  });

  it('is the only place with a text of the interface', () => {
    // A text between tags, or a label, a title or a placeholder written in the component.
    const written = />\s*[A-Za-zÀ-ú][^<>{}=;()]*<\/|(?:aria-label|title|placeholder|alt)="/;
    expect(written.test('<p>Um texto solto</p>')).toBe(true);
    expect(written.test('<a aria-label="Solto" />')).toBe(true);
    const offenders = components(SRC)
      .filter((file) => written.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file));
    expect(offenders).toEqual([]);
  });
});
