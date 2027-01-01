/**
 * @jest-environment node
 */
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  checkCorrection,
  countryName,
  dayText,
  isoDay,
  refusedFields,
  takesCpf,
  toCorrection,
  valuesOf,
  type CorrectionValues,
} from '@/features/users/correction';
import type { Registration } from '@/lib/api/admin-api';
import { messages } from '@/lib/i18n/messages';

const text = messages.users.dialog.errors;

const CURRENT: Registration = {
  fullName: 'Pessoa de Teste',
  email: 'pessoa@example.test',
  country: 'BR',
  birthDate: '1990-12-31',
  cpfMasked: '***.000.001-**',
  version: 3,
};
const VALUES: CorrectionValues = { ...valuesOf(CURRENT), reason: 'Pedido da pessoa' };

/** 261229-cadastro-usuario U6 (BR3.2, BR3.3, BR3.5, BR6.3): what the browser decides about a correction. */
describe('the correction of a registration', () => {
  it('reads and writes the day without a time zone', () => {
    expect(dayText('1990-12-31')).toBe('31/12/1990');
    expect(isoDay('31/12/1990')).toBe('1990-12-31');
    expect(isoDay('31121990')).toBe('1990-12-31');
    expect(isoDay('1/2/1990')).toBe('1990-02-01');
    for (const wrong of ['', '31/02/1990', '1990-12-31', '99/99/9999', 'ontem']) {
      expect(isoDay(wrong)).toBeNull();
    }
  });

  it('asks for a real day and for a reason of up to 500 characters', () => {
    expect(checkCorrection(VALUES)).toEqual({});
    expect(checkCorrection({ ...VALUES, birthDate: '31/02/1990', reason: '  ' })).toEqual({
      birthDate: text.birthDate,
      reason: text.reasonMissing,
    });
    expect(checkCorrection({ ...VALUES, reason: '😀'.repeat(500) })).toEqual({});
    expect(checkCorrection({ ...VALUES, reason: 'a'.repeat(501) })).toEqual({
      reason: text.reasonTooLong,
    });
  });

  it('does not send an empty CPF, which keeps the stored one', () => {
    expect(toCorrection(VALUES, CURRENT)).toEqual({
      fullName: 'Pessoa de Teste',
      email: 'pessoa@example.test',
      country: 'BR',
      birthDate: '1990-12-31',
      version: 3,
      reason: 'Pedido da pessoa',
    });
    expect(toCorrection({ ...VALUES, cpf: ' 00000000191 ' }, CURRENT)).toHaveProperty(
      'cpf',
      '00000000191',
    );
  });

  it('offers a first CPF only to who lives in Brazil', () => {
    const abroad: Registration = { ...CURRENT, country: 'PT', cpfMasked: null };

    expect(takesCpf(valuesOf(abroad), abroad)).toBe(false);
    expect(takesCpf({ ...valuesOf(abroad), country: 'BR' }, abroad)).toBe(true);
    expect(takesCpf({ ...VALUES, country: 'PT' }, CURRENT)).toBe(true);
    expect(toCorrection({ ...valuesOf(abroad, 'x'), cpf: '1' }, abroad)).not.toHaveProperty('cpf');
  });

  it('puts the refusal of each field in the words of the screen', () => {
    expect(refusedFields([{ field: 'reason' }, { field: 'email' }], VALUES)).toEqual({
      email: text.email,
      reason: text.reasonRefused,
    });
    expect(refusedFields([{ field: 'cpf' }], VALUES)).toEqual({ cpf: text.cpfMissing });
    expect(refusedFields([{ field: 'cpf' }], { ...VALUES, cpf: '1' })).toEqual({ cpf: text.cpf });
    expect(refusedFields([{ field: 'version' }], VALUES)).toEqual({});
  });

  it('has the same list of countries as the form of apps/web', () => {
    const read = (path: string) => readFileSync(path, 'utf8').replace(/\r\n/g, '\n');
    const web = join(__dirname, '..', '..', '..', '..', 'web', 'src', 'features', 'registration');

    expect(read(join(__dirname, 'countries.json'))).toBe(read(join(web, 'countries.json')));
    expect(countryName('BR')).toBe('Brasil');
    expect(countryName('??')).toBe('??');
  });
});
