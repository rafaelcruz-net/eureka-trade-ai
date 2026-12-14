import { catalogTexts, findProhibited, normalize } from '@/lib/i18n/prohibited-terms-scan';

/**
 * 261213-canvas-fidelity U1 (BR5.2, BR5.3; NFR14.3, NFR14.4): the pure functions of the scan of prohibited terms, the
 * same in both apps. The same file is in apps/admin.
 */
describe('the pure scan of prohibited terms', () => {
  it('normalize drops the case and the accents', () => {
    expect(normalize('Ação SEM Risco')).toBe('acao sem risco');
    expect(normalize('ÍÑÇ')).toBe('inc');
  });

  it('catalogTexts walks the catalog, calling each text function with sample arguments', () => {
    const texts = catalogTexts({
      title: 'Título',
      nested: { count: (n: number) => `${n} itens`, list: ['a'] },
      flag: true,
      notText: () => 42,
    });

    expect(texts).toEqual([
      { path: 'messages.title', text: 'Título' },
      { path: 'messages.nested.count', text: '1 itens' },
      { path: 'messages.nested.list.0', text: 'a' },
    ]);
    // A function that formats a text it receives gets sample strings; one that accepts nothing fails loudly.
    expect(catalogTexts({ ofCap: (p: string) => `${p.replace('.', ',')}%` }, 'c')).toEqual([
      { path: 'c.ofCap', text: '1%' },
    ]);
    expect(() =>
      catalogTexts({
        broken: () => {
          throw new Error('no');
        },
      }),
    ).toThrow('messages.broken accepts no sample arguments');
  });

  it('findProhibited names the text and the term of each hit', () => {
    expect(
      findProhibited(
        [
          { path: 'a', text: 'Lucro garantido aqui' },
          { path: 'b', text: 'nada' },
        ],
        ['lucro garantido'],
      ),
    ).toEqual([{ path: 'a', text: 'Lucro garantido aqui', term: 'lucro garantido' }]);
  });

  it('findProhibited returns nothing for clean texts or an empty list of terms', () => {
    expect(findProhibited([{ path: 'a', text: 'Resultado simulado' }], ['sem risco'])).toEqual([]);
    expect(findProhibited([{ path: 'a', text: 'Sem risco' }], [])).toEqual([]);
  });

  it('finds a term written with other accents and case, both in the text and in the term', () => {
    expect(
      findProhibited([{ path: 'x', text: 'Token SÉGURO de verdade' }], ['token seguro']),
    ).toEqual([{ path: 'x', text: 'Token SÉGURO de verdade', term: 'token seguro' }]);
    expect(findProhibited([{ path: 'y', text: 'sem risco' }], ['SEM RÍSCO'])).toEqual([
      { path: 'y', text: 'sem risco', term: 'SEM RÍSCO' },
    ]);
  });
});
