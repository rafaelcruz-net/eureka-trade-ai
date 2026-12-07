/**
 * @jest-environment node
 */
import { execFileSync } from 'node:child_process';
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative, resolve } from 'node:path';

/**
 * 261113-trading-real-bot U6, Step 1 for apps/admin, written after the configuration (U6-NFR1.1b, U6-NFR1.2, U6-NFR1.3, U6-NFR1.5,
 * U6-NFR1.9, U6-NFR7.3, U6-NFR8.6): the lint block of the REAL folders refuses each forbidden sample, placed (by name
 * only, through stdin) in the folders it guards; the bans that already existed stay; money.ts is the only named
 * exception; the dependencies of the app are an allowed list with no Solana SDK nor transaction library; and no new
 * NEXT_PUBLIC_* variable exists.
 */
const ROOT = resolve(__dirname, '..', '..', '..');
const ESLINT = join(ROOT, 'node_modules', 'eslint', 'bin', 'eslint.js');

interface LintMessage {
  ruleId: string | null;
  message: string;
}

function lint(filePath: string, code: string): LintMessage[] {
  let output: string;
  try {
    output = execFileSync(
      process.execPath,
      [ESLINT, '--stdin', '--stdin-filename', filePath, '--format', 'json'],
      {
        cwd: ROOT,
        input: code,
        encoding: 'utf8',
      },
    );
  } catch (failure) {
    output = (failure as { stdout?: string }).stdout ?? '';
    if (!output) {
      throw failure;
    }
  }
  const [report] = JSON.parse(output) as Array<{ messages: LintMessage[] }>;
  return report?.messages ?? [];
}

function rules(messages: LintMessage[]): string[] {
  return messages.map((entry) => entry.ruleId ?? '').filter((id) => id !== '');
}

const SAMPLES: Record<string, { code: string; rule: string }> = {
  'transaction library': {
    code: "import { Transaction } from '@solana/web3.js';\nexport const t = Transaction;\n",
    rule: 'no-restricted-imports',
  },
  'kit library': {
    code: "import * as kit from '@solana/kit';\nexport const k = kit;\n",
    rule: 'no-restricted-imports',
  },
  sendTransaction: {
    code: 'export async function go(c: { sendTransaction(): void }) {\n  c.sendTransaction();\n}\n',
    rule: 'no-restricted-syntax',
  },
  'Number(': { code: "export const n = Number('1.5');\n", rule: 'no-restricted-syntax' },
  parseInt: { code: "export const n = parseInt('15', 10);\n", rule: 'no-restricted-globals' },
  'Math.round': { code: 'export const n = Math.round(1.5);\n', rule: 'no-restricted-properties' },
  localStorage: {
    code: "localStorage.setItem('k', 'v');\nexport {};\n",
    rule: 'no-restricted-globals',
  },
  'document.cookie': {
    code: "document.cookie = 'k=v';\nexport {};\n",
    rule: 'no-restricted-properties',
  },
  console: { code: "console.warn('x');\nexport {};\n", rule: 'no-restricted-globals' },
  dangerouslySetInnerHTML: {
    code: 'export const C = ({ t }: { t: string }) => <p dangerouslySetInnerHTML={{ __html: t }} />;\n',
    rule: 'react/no-danger',
  },
};

describe('lint of the REAL folders', () => {
  jest.setTimeout(180_000);

  it.each(Object.entries(SAMPLES))('refuses %s in src/features/real', (_name, sample) => {
    const file = sample.code.includes('<p')
      ? 'src/features/real/sample.tsx'
      : 'src/features/real/sample.ts';

    expect(rules(lint(file, sample.code))).toContain(sample.rule);
  });

  it('refuses the same in src/app/real and leaves the other folders of the app alone', () => {
    const conversion = "export const a = Number('1');\n";

    expect(rules(lint('src/app/real/sample.ts', conversion))).toContain('no-restricted-syntax');
    expect(rules(lint('src/features/killswitch/sample.ts', conversion))).toHaveLength(0);
  });

  it('money.ts is the named exception for the conversion only; the storage ban still applies to it', () => {
    const conversion = lint('src/features/real/money.ts', "export const n = Number('1');\n");
    const storage = lint(
      'src/features/real/money.ts',
      "localStorage.setItem('k', 'v');\nexport {};\n",
    );

    expect(rules(conversion)).not.toContain('no-restricted-syntax');
    expect(rules(storage)).toContain('no-restricted-globals');
  });

  // 261206-frontend-redesign U4 (NFR3.9, BR4.5; AC5.1.3): the admin gets the same guard as apps/web: no `style`
  // property on an element or a component, and no markup built from text, anywhere in src.
  it.each([
    ['a style on an element', 'src/features/invites/sample.tsx', 'react/forbid-dom-props'],
    [
      'a style on an element of the UI kit',
      'src/components/ui/sample.tsx',
      'react/forbid-dom-props',
    ],
  ])('refuses %s (%s)', (_name, file, rule) => {
    const code = 'export const C = () => <div style={{ color: "red" }}>x</div>;\n';

    expect(rules(lint(file, code))).toContain(rule);
  });

  it('refuses a style on a component anywhere in src', () => {
    const code =
      'const Box = (p: { children?: unknown }) => <div>{String(p.children)}</div>;\n' +
      'export const C = () => <Box style={{ color: "red" }}>x</Box>;\n';

    expect(rules(lint('src/features/layout/sample.tsx', code))).toContain(
      'react/forbid-component-props',
    );
  });

  it('refuses dangerouslySetInnerHTML in the shell and the UI kit', () => {
    const code =
      'export const C = ({ t }: { t: string }) => <p dangerouslySetInnerHTML={{ __html: t }} />;\n';

    expect(rules(lint('src/components/ui/sample.tsx', code))).toContain('react/no-danger');
    expect(rules(lint('src/app/sample.tsx', code))).toContain('react/no-danger');
  });

  it('accepts a className, the way every component gets its look', () => {
    const code = 'export const C = () => <div className="bg-card text-foreground">x</div>;\n';

    expect(rules(lint('src/components/ui/sample.tsx', code))).toEqual([]);
  });

  it('the dependencies of the app are the allowed list: no Solana SDK nor transaction library (U6-NFR1.3)', () => {
    const manifest = JSON.parse(readFileSync(join(ROOT, 'package.json'), 'utf8')) as {
      dependencies: Record<string, string>;
    };

    // 261206-frontend-redesign U4 (team.md "Lista fechada de dependências", NFR4.7, NFR4.8, BR4.4): the UI packages
    // the admin uses enter by their exact name, the same versions as apps/web. No get-nonce: the admin has no
    // NonceProvider, because its CSP accepts inline style (BR4.6).
    expect(Object.keys(manifest.dependencies).sort()).toEqual([
      '@radix-ui/react-alert-dialog',
      '@radix-ui/react-dialog',
      '@radix-ui/react-label',
      '@radix-ui/react-separator',
      '@radix-ui/react-slot',
      '@solana/wallet-standard-features',
      '@wallet-standard/app',
      '@wallet-standard/base',
      '@wallet-standard/features',
      'class-variance-authority',
      'clsx',
      'lucide-react',
      'next',
      'react',
      'react-dom',
      'tailwind-merge',
    ]);
  });

  it('the UI packages have the exact versions of apps/web (NFR4.7)', () => {
    const read = (path: string) =>
      JSON.parse(readFileSync(path, 'utf8')) as {
        dependencies: Record<string, string>;
        devDependencies: Record<string, string>;
      };
    const admin = read(join(ROOT, 'package.json'));
    const web = read(join(ROOT, '..', 'web', 'package.json'));

    for (const name of Object.keys(admin.dependencies)) {
      expect([name, admin.dependencies[name]]).toEqual([name, web.dependencies[name]]);
    }
    for (const name of ['tailwindcss', '@tailwindcss/postcss']) {
      expect([name, admin.devDependencies[name]]).toEqual([name, web.devDependencies[name]]);
    }
  });

  it('build-only packages stay in devDependencies with exact versions (NFR4.9, BR4.2)', () => {
    const manifest = JSON.parse(readFileSync(join(ROOT, 'package.json'), 'utf8')) as {
      dependencies: Record<string, string>;
      devDependencies: Record<string, string>;
      pnpm: { overrides: Record<string, string> };
    };

    expect(manifest.dependencies).not.toHaveProperty('tailwindcss');
    expect(manifest.dependencies).not.toHaveProperty('@tailwindcss/postcss');
    expect(manifest.devDependencies.tailwindcss).toMatch(/^4\.\d+\.\d+$/);
    expect(manifest.devDependencies['@tailwindcss/postcss']).toBe(
      manifest.devDependencies.tailwindcss,
    );
    expect(manifest.pnpm.overrides.postcss).toBe('8.5.28');
    for (const version of Object.values(manifest.dependencies)) {
      expect(version).toMatch(/^\d+\.\d+\.\d+$/);
    }
  });

  it('the closed list still refuses the Solana SDK and the transaction libraries (NFR4.8)', () => {
    const manifest = JSON.parse(readFileSync(join(ROOT, 'package.json'), 'utf8')) as {
      dependencies: Record<string, string>;
      devDependencies: Record<string, string>;
    };
    const all = [...Object.keys(manifest.dependencies), ...Object.keys(manifest.devDependencies)];

    for (const forbidden of [
      '@solana/web3.js',
      '@solana/kit',
      '@solana/spl-token',
      '@coral-xyz/anchor',
    ]) {
      expect(all).not.toContain(forbidden);
    }
  });

  it('no source of the app reads a NEXT_PUBLIC_* variable, and the REAL code sends no transaction (U6-NFR1.5)', () => {
    const files = (function walk(dir: string): string[] {
      return readdirSync(dir).flatMap((name) => {
        const path = join(dir, name);
        return statSync(path).isDirectory() ? walk(path) : [path];
      });
    })(join(ROOT, 'src')).filter((file) => /\.(ts|tsx)$/.test(file) && !/\.test\.tsx?$/.test(file));
    const publicUse = /process\.env(\.|\[['"])NEXT_PUBLIC_/;
    const sends = /sendTransaction|sendRawTransaction|signAndSendTransaction/;

    expect(
      files
        .filter((file) => publicUse.test(readFileSync(file, 'utf8')))
        .map((file) => relative(ROOT, file)),
    ).toEqual([]);
    expect(
      files
        .filter((file) => sends.test(readFileSync(file, 'utf8')))
        .map((file) => relative(ROOT, file)),
    ).toEqual([]);
  });
});
