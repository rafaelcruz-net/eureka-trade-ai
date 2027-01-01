/**
 * @jest-environment node
 */
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ALL_CAPTURE_NAMES, CAPTURE_GROUPS, parseScreenFilter, wants, wantsAny } from './screens';

/**
 * 261216-web-canvas-fidelity U1 (BR1.9; US1.6; team.md "Capturas por parte"): the filter of screens of the capture
 * suite. Empty takes every screen; a list takes only its screens; an unknown name fails before the run starts.
 */
describe('the filter of screens of the capture suite (CAPTURE_SCREENS)', () => {
  it.each([undefined, '', '   ', ',', ' , ,, '])('takes every screen with %p', (raw) => {
    const filter = parseScreenFilter(raw);

    expect(filter).toEqual({ all: true });
    for (const name of ALL_CAPTURE_NAMES) {
      expect(wants(filter, name)).toBe(true);
    }
  });

  it('takes only the screens of a valid list', () => {
    const filter = parseScreenFilter('W01-entrar,W02-painel');

    expect(filter.all).toBe(false);
    expect(wants(filter, 'W01-entrar')).toBe(true);
    expect(wants(filter, 'W02-painel')).toBe(true);
    expect(wants(filter, 'W03-scanner')).toBe(false);
    expect(wants(filter, 'A01-estado')).toBe(false);
  });

  it('ignores spaces around a name, empty entries and a repeated name', () => {
    const filter = parseScreenFilter('  W03-scanner , ,W03-scanner,,A01-estado ,');

    expect(filter).toEqual({ all: false, names: new Set(['W03-scanner', 'A01-estado']) });
  });

  it('fails before the run with every unknown name and the list of the known ones', () => {
    expect(() => parseScreenFilter('W02-painel,W99-inexistente,Painel')).toThrow(
      /does not know: W99-inexistente, Painel\. Known screens: W01-entrar, /,
    );
    expect(() => parseScreenFilter('w01-entrar')).toThrow(/w01-entrar/);
  });

  it('accepts a custom list of known names', () => {
    expect(parseScreenFilter('a,b', ['a', 'b', 'c'])).toEqual({
      all: false,
      names: new Set(['a', 'b']),
    });
    expect(() => parseScreenFilter('d', ['a'])).toThrow(/does not know: d\./);
  });

  it('tells whether a test of the suite has any screen to take, U3 with its screens taken again', () => {
    const scanner = parseScreenFilter('W03-scanner');
    expect(wantsAny(scanner, 'U1')).toBe(true);
    expect(wantsAny(scanner, 'U2')).toBe(false);
    expect(wantsAny(scanner, 'U3')).toBe(true);
    expect(wantsAny(scanner, 'U4')).toBe(false);

    const admin = parseScreenFilter('A17-privacidade');
    expect((['U1', 'U2', 'U3', 'U4'] as const).filter((group) => wantsAny(admin, group))).toEqual([
      'U4',
    ]);
    expect(wantsAny(parseScreenFilter(''), 'U2')).toBe(true);
  });

  it('takes the waitlist of the administrator app alone (261221-site-comercial U3)', () => {
    const waitlist = parseScreenFilter('A18-lista-de-espera');

    expect(ALL_CAPTURE_NAMES.filter((name) => wants(waitlist, name))).toEqual([
      'A18-lista-de-espera',
    ]);
    expect(
      (['U1', 'U2', 'U3', 'U4'] as const).filter((group) => wantsAny(waitlist, group)),
    ).toEqual(['U4']);
  });

  it('takes the screens of an account that can only leave alone (261229-cadastro-usuario U5)', () => {
    const exits = parseScreenFilter(CAPTURE_GROUPS.U5.join(','));

    expect(ALL_CAPTURE_NAMES.filter((name) => wants(exits, name))).toEqual([...CAPTURE_GROUPS.U5]);
    expect(
      (['U1', 'U2', 'U3', 'U4', 'U5'] as const).filter((group) => wantsAny(exits, group)),
    ).toEqual(['U5']);
  });

  it('takes the screens of the registration in the account and in the administration (261229-cadastro-usuario U6)', () => {
    const account = parseScreenFilter(CAPTURE_GROUPS.U6.join(','));
    const users = parseScreenFilter('A19-usuarios,A23-usuarios-corrigir');
    const groups = ['U1', 'U2', 'U3', 'U4', 'U5', 'U6'] as const;

    expect(ALL_CAPTURE_NAMES.filter((name) => wants(account, name))).toEqual([
      ...CAPTURE_GROUPS.U6,
    ]);
    expect(groups.filter((group) => wantsAny(account, group))).toEqual(['U6']);
    expect(groups.filter((group) => wantsAny(users, group))).toEqual(['U4']);
  });

  it('takes the screens of the block alone, the page with the exits and the rest with the administration (261229-cadastro-usuario U7)', () => {
    const block = parseScreenFilter(
      'W33-conta-bloqueada,A19-usuarios,A27-usuarios-bloquear,A28-usuarios-bloqueado,A29-usuarios-desbloquear',
    );

    expect(
      (['U1', 'U2', 'U3', 'U4', 'U5', 'U6'] as const).filter((group) => wantsAny(block, group)),
    ).toEqual(['U4', 'U5']);
  });

  it('lists every capture name of captures.spec.ts once, and no other', () => {
    const spec = readFileSync(join(__dirname, 'captures.spec.ts'), 'utf8');
    const inSpec = [
      ...spec.matchAll(
        /\b(?:capture|captureTokenDetail|captureIssueInvite|captureMenu)\(\s*\w+,\s*album,\s*'([AW]\d{2}[a-z0-9-]*)'/g,
      ),
    ].map((match) => match[1] as string);
    expect(new Set(inSpec)).toEqual(new Set(ALL_CAPTURE_NAMES));
    expect(new Set(ALL_CAPTURE_NAMES).size).toBe(ALL_CAPTURE_NAMES.length);
    expect(Object.values(CAPTURE_GROUPS).flat()).toHaveLength(ALL_CAPTURE_NAMES.length);
  });
});
