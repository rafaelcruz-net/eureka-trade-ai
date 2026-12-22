/**
 * @jest-environment node
 */
import table from '../../../../api/src/test/resources/waitlist/email-cases.json';
import { MAX_EMAIL_LENGTH, parseEmail } from '@/features/invite/email';

/** 261221-site-comercial U1 (BR1.1, BR1.2, SD-4): the browser reads the same table of cases as the api. */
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

describe('the e-mail of the form, by the table of the api', () => {
  it('has accepted and refused cases', () => {
    expect(cases.filter((item) => item.expected !== null).length).toBeGreaterThan(5);
    expect(cases.filter((item) => item.expected === null).length).toBeGreaterThan(15);
  });

  it.each(cases)('$name', ({ input, expected }) => {
    expect(parseEmail(input)).toBe(expected);
  });

  it('has the limit of the contract', () => {
    expect(MAX_EMAIL_LENGTH).toBe(254);
  });
});
