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
 * text of its own. U4 (T3, T4): the sections have the texts of the canvas, word for word, but the one of the P&L.
 */
const TERMS = [...catalog.terms, ...catalog.proposedTerms];
const SRC = join(__dirname, '..', '..');
const CANVAS = readFileSync(
  join(SRC, '..', '..', '..', 'docs', 'design', 'site-comercial', 'canvas', 'Main.dc.html'),
  'utf8',
).replaceAll('&amp;', '&');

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

  it('is scanned in the new sections too, down to the answers of the questions (U4)', () => {
    const [first, ...others] = messages.faq.items;
    const planted = {
      ...messages,
      faq: { ...messages.faq, items: [{ ...first, answer: 'É um token seguro.' }, ...others] },
    };
    expect(findProhibited(catalogTexts(planted), TERMS)).toEqual([
      { path: 'messages.faq.items.0.answer', text: 'É um token seguro.', term: 'token seguro' },
    ]);
  });

  it('has the texts of the canvas, word for word, in every section (T3)', () => {
    // Out: the texts of the form (`invite`), and the title and the description of the page, which the canvas has not.
    const { app, header, links, hero, preview, summary, features, how } = messages;
    const { modes, security, ease, faq, finalCall, footer } = messages;
    const heroOfCanvas = { title: hero.title, text: hero.text, risk: hero.risk };
    const texts = catalogTexts([
      ...[app.name, header, links, heroOfCanvas, preview, summary, features, how],
      ...[modes, security, ease, faq, finalCall, footer],
    ]);
    const own = texts.filter(({ text }) => !CANVAS.includes(text)).map(({ text }) => text);
    // Only the names for the screen reader, the real tokens of the preview (founder decision,
    // 2026-12-29) and the text of the P&L (D9).
    expect(own).toEqual([
      messages.preview.region,
      messages.preview.image,
      messages.preview.balances,
      messages.preview.source,
      ...Object.values(messages.preview.tokens).flatMap(({ symbol, price, change }) => [
        symbol,
        price,
        change,
      ]),
      messages.features.pnl.text,
      messages.modes.results.image,
    ]);
    expect(texts.length).toBeGreaterThan(100);
  });

  it('says of the P&L only what the app does, without a chart per bot (T4)', () => {
    expect(messages.features.pnl.text).toBe(
      'Resultado de cada bot em números e um gráfico do total do simulado em 1 dia, 7 dias e 30 dias. Simulado e real aparecem em blocos separados, cada um na própria moeda.',
    );
  });

  it('keeps the risk notice of the footer (T3)', () => {
    expect(messages.footer.risk).toBe(
      'Criptoativos têm alto risco e você pode perder todo o valor depositado. Os indicadores do MemeTrade são estimativas a partir de dados públicos, não são recomendação de investimento e não identificam todas as fraudes. Não há promessa de lucro.',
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
