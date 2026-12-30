/**
 * @jest-environment node
 */
import { execFileSync } from 'node:child_process';
import { join, resolve } from 'node:path';

/**
 * 261229-cadastro-usuario U1 (SD-8, NFR3.1, NFR3.3): the lint of the folder of the registration refuses every way the
 * data could stay in the browser or reach the console; the bans of the whole app stay.
 */
const ROOT = resolve(__dirname, '..', '..', '..');
const ESLINT = join(ROOT, 'node_modules', 'eslint', 'bin', 'eslint.js');

function rules(code: string): string[] {
  let output: string;
  try {
    output = execFileSync(
      process.execPath,
      [
        ESLINT,
        '--stdin',
        '--stdin-filename',
        'src/features/registration/sample.tsx',
        '--format',
        'json',
      ],
      { cwd: ROOT, input: code, encoding: 'utf8' },
    );
  } catch (failure) {
    output = (failure as { stdout?: string }).stdout ?? '';
    if (!output) {
      throw failure;
    }
  }
  const [report] = JSON.parse(output) as Array<{ messages: Array<{ ruleId: string | null }> }>;
  return (report?.messages ?? []).map((message) => message.ruleId ?? '');
}

describe('lint of the folder of the registration', () => {
  it('refuses the storage, the cookie and the console', () => {
    const found = rules(
      [
        "localStorage.setItem('k', 'v');",
        "sessionStorage.setItem('k', 'v');",
        "window.localStorage.setItem('k', 'v');",
        "document.cookie = 'k=v';",
        "console.warn('x');",
        'export {};',
        '',
      ].join('\n'),
    );

    expect(found.filter((rule) => rule === 'no-restricted-globals')).toHaveLength(3);
    expect(found.filter((rule) => rule === 'no-restricted-properties')).toHaveLength(2);
  }, 60_000);

  it('accepts plain code and still refuses the inline style of the whole app', () => {
    expect(rules('export const answer = 1;\n')).toEqual([]);
    expect(rules("export const C = () => <p style={{ color: 'red' }}>x</p>;\n")).toContain(
      'react/forbid-dom-props',
    );
  }, 60_000);
});
