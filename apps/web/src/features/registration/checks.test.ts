import {
  checkField,
  checkRegistration,
  isoBirthDate,
  refusedFields,
  toRegistration,
} from '@/features/registration/checks';
import { PERSON, punctuated, testCpf } from '@/features/registration/test-support';

/** 261229-cadastro-usuario U1 (BR1.1 to BR1.6, BR7.4): the checks of the browser follow the rules of the server. */
describe('checks of the registration', () => {
  it('an invented person passes and is sent with the date of the API and the CPF', () => {
    expect(checkRegistration(PERSON)).toEqual({});
    expect(toRegistration({ ...PERSON, fullName: '  Pessoa de Teste ' })).toEqual({
      fullName: 'Pessoa de Teste',
      email: PERSON.email,
      country: 'BR',
      birthDate: '1990-12-31',
      cpf: PERSON.cpf,
    });
  });

  it('refuses every wrong field at once', () => {
    expect(
      checkRegistration({ fullName: '', email: '', country: '', birthDate: '', cpf: '' }),
    ).toEqual({ fullName: 'error', email: 'error', country: 'error', birthDate: 'error' });
    expect(checkRegistration({ ...PERSON, cpf: '' })).toEqual({ cpf: 'error' });
  });

  it.each([
    ['Pessoa de Teste', true],
    ['Zoë Müller-Teste', true],
    ['山田 太郎', true],
    ['Pessoa', false],
    ['Pessoa 123', false],
    ['Pessoa​ Teste', false],
    [`Pessoa ${'a'.repeat(114)}`, false],
  ])('the name %j is accepted: %s', (fullName, accepted) => {
    expect(checkField('fullName', { ...PERSON, fullName }) === undefined).toBe(accepted);
  });

  it.each([
    [' Pessoa@Example.Test ', true],
    ['pessoa@example', false],
    ['pessoa@@example.test', false],
    ['@example.test', false],
    ['pessoa@.example.test', false],
    ['pes soa@example.test', false],
    [`${'a'.repeat(250)}@example.test`, false],
  ])('the e-mail %j is accepted: %s', (email, accepted) => {
    expect(checkField('email', { ...PERSON, email }) === undefined).toBe(accepted);
  });

  it.each([
    ['31/12/1990', '1990-12-31'],
    ['31121990', '1990-12-31'],
    ['1/2/1990', '1990-02-01'],
    ['31-12-1990', '1990-12-31'],
    ['29/02/2004', '2004-02-29'],
    ['29/02/2003', null],
    ['31/02/1990', null],
    ['00/01/1990', null],
    ['10/13/1990', null],
    ['31/12/90', null],
    ['ontem', null],
  ])('the date %j becomes %j', (typed, iso) => {
    expect(isoBirthDate(typed)).toBe(iso);
  });

  it('the CPF is accepted with and without punctuation, and refused with a wrong digit or repeated digits', () => {
    const digits = testCpf(2);
    const wrong = digits.slice(0, 10) + ((parseInt(digits.charAt(10), 10) + 1) % 10);

    expect(checkField('cpf', { ...PERSON, cpf: digits })).toBeUndefined();
    expect(checkField('cpf', { ...PERSON, cpf: punctuated(digits) })).toBeUndefined();
    for (const cpf of [wrong, '111.111.111-11', '00000000000', digits.slice(1), `${digits}0`]) {
      expect(checkField('cpf', { ...PERSON, cpf })).toBe('error');
    }
  });

  it('outside Brazil the CPF is neither asked nor sent', () => {
    const abroad = { ...PERSON, country: 'PT', cpf: 'anything' };

    expect(checkRegistration(abroad)).toEqual({});
    expect(toRegistration(abroad)).not.toHaveProperty('cpf');
  });

  it('reads the refused fields of the check and, with their prefix, of the creation', () => {
    const fields = [{ field: 'registration.cpf' }, { field: 'birthDate' }, { field: 'other' }];

    expect(refusedFields(fields, 'creation')).toEqual({ cpf: 'error' });
    expect(refusedFields(fields, 'check')).toEqual({ birthDate: 'error' });
  });
});
