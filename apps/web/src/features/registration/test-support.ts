import type { RegistrationValues } from '@/features/registration/checks';

/**
 * TEST CODE ONLY (261229-cadastro-usuario, BR8.2): the CPF number `n` of the test helper of the API
 * (testsupport/TestCpfs.java), with the same fixed seed and step, so both sides use the same invented numbers.
 */
export function testCpf(n: number): string {
  const base = String((261_229_001 + 618_033_989 * n) % 1_000_000_000).padStart(9, '0');
  const first = checkDigit(base);
  return `${base}${first}${checkDigit(`${base}${first}`)}`;
}

function checkDigit(digits: string): number {
  const sum = [...digits].reduce(
    (total, digit, index) => total + parseInt(digit, 10) * (digits.length + 1 - index),
    0,
  );
  const rest = sum % 11;
  return rest < 2 ? 0 : 11 - rest;
}

export function punctuated(cpf: string): string {
  return `${cpf.slice(0, 3)}.${cpf.slice(3, 6)}.${cpf.slice(6, 9)}-${cpf.slice(9)}`;
}

/** An invented person who lives in Brazil. */
export const PERSON: RegistrationValues = {
  fullName: 'Pessoa de Teste',
  email: 'pessoa@example.test',
  country: 'BR',
  birthDate: '31/12/1990',
  cpf: punctuated(testCpf(1)),
};
