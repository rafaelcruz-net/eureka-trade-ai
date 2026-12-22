import a11y from 'eslint-plugin-jsx-a11y';
import react from 'eslint-plugin-react';
import hooks from 'eslint-plugin-react-hooks';
import tseslint from 'typescript-eslint';

const config = tseslint.config(
  {
    ignores: ['node_modules/**', 'out/**', 'coverage/**', 'test-results/**'],
  },
  ...tseslint.configs.recommended,
  {
    files: ['**/*.{ts,tsx}'],
    plugins: { react, 'react-hooks': hooks, 'jsx-a11y': a11y },
    settings: { react: { version: '19.2' } },
    rules: {
      ...react.configs.recommended.rules,
      ...react.configs['jsx-runtime'].rules,
      ...hooks.configs.recommended.rules,
      ...a11y.configs.recommended.rules,
      'no-console': ['error', { allow: ['warn', 'error'] }],
      'no-empty': ['error', { allowEmptyCatch: false }],
      '@typescript-eslint/no-explicit-any': 'error',
    },
  },
  {
    // 261221-site-comercial U1 (BR5.1; team.md "Site estático com CSP por hash"): the CSP of the site blocks inline
    // style and authorizes scripts by hash only, so no element nor component gets a `style` property and no markup is
    // built from text. The same rules of apps/web and apps/admin.
    files: ['src/**/*.{ts,tsx}'],
    rules: {
      'react/forbid-dom-props': ['error', { forbid: ['style'] }],
      'react/forbid-component-props': ['error', { forbid: ['style'] }],
      'react/no-danger': 'error',
    },
  },
  {
    // The build programs and the local server report to the terminal.
    files: ['scripts/**/*.ts'],
    rules: { 'no-console': 'off' },
  },
  {
    // The named exception of react/no-danger: the fixed theme script of the <head>, authorized by its hash.
    // src/lib/theme/theme-script-guard.test.ts checks that it is the only one. This block stays the LAST one.
    files: ['src/lib/theme/ThemeScript.tsx'],
    rules: {
      'react/no-danger': 'off',
    },
  },
);

export default config;
