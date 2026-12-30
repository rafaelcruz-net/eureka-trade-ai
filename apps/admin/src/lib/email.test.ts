/**
 * @jest-environment node
 */
import table from '../../../api/src/test/resources/waitlist/email-cases.json';
import { MAX_EMAIL_LENGTH, parseEmail } from '@/lib/email';

/** 261229-cadastro-usuario U2 (BR5.1): the admin reads the same table of cases as the api and the site. */
interface EmailCase {
  name: string;
  input: string;
  normalized?: string;
  prefix?: { text: string; times: number };
}

const cases = (table.cases as EmailCase[]).map((item) => {
  const prefix = item.prefix ? item.prefix.text.repeat(item.prefix.times) : '';
  return {
    name: item.name,
    input: prefix + item.input,
    expected: item.normalized === undefined ? null : prefix + item.normalized,
  };
});

describe('the e-mail of an invitation, by the table of the api', () => {
  it('has accepted and refused cases and the limit of the contract', () => {
    expect(cases.filter((item) => item.expected !== null).length).toBeGreaterThan(5);
    expect(cases.filter((item) => item.expected === null).length).toBeGreaterThan(15);
    expect(MAX_EMAIL_LENGTH).toBe(254);
  });

  it.each(cases)('$name', ({ input, expected }) => {
    expect(parseEmail(input)).toBe(expected);
  });
});
