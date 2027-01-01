import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { FlatCompat } from '@eslint/eslintrc';

const compat = new FlatCompat({ baseDirectory: dirname(fileURLToPath(import.meta.url)) });

// 261113-trading-real-bot U6 (U6-NFR1.1b, U6-NFR1.2, U6-NFR1.3, U6-NFR1.9, U6-NFR7.3, U6-NFR8.6): the REAL folders
// never import a transaction library, never send a transaction, never convert money to a JavaScript number, never write
// to the browser storage or the console, and never build markup from received text. The administrator app had no
// float or EventSource ban before; the block only adds the REAL bans to the global rules of the app.
const REAL_FILES = ['src/features/real/**/*.{ts,tsx}', 'src/app/real/**/*.{ts,tsx}'];
const REAL_TESTS = [
  'src/features/real/**/*.test.{ts,tsx}',
  'src/app/real/**/*.test.{ts,tsx}',
  'src/features/real/test-support.tsx',
];
const NO_TRANSACTION_LIBRARIES = {
  paths: ['@solana/web3.js', '@solana/kit', '@solana/spl-token', '@coral-xyz/anchor'].map(
    (name) => ({
      name,
      message: 'The browser never builds nor sends a transaction (ADR-008, U6-NFR1.1b).',
    }),
  ),
  patterns: [
    {
      group: ['@solana/web3.js/*', '@solana/kit/*', '@solana/spl-token/*', '@coral-xyz/anchor/*'],
      message: 'The browser never builds nor sends a transaction (ADR-008, U6-NFR1.1b).',
    },
  ],
};
const REAL_SEND_MESSAGE = 'The browser only signs; the server sends (ADR-008, U6-NFR1.1b).';
const REAL_SYNTAX = [
  { selector: "Identifier[name='sendTransaction']", message: REAL_SEND_MESSAGE },
  { selector: "Identifier[name='sendRawTransaction']", message: REAL_SEND_MESSAGE },
  { selector: "Literal[value='sendTransaction']", message: REAL_SEND_MESSAGE },
  { selector: "Literal[value='sendRawTransaction']", message: REAL_SEND_MESSAGE },
  {
    selector: "CallExpression[callee.name='Number']",
    message: 'Money is bigint in the REAL screens; money.ts is the only conversion (U6-NFR7.3).',
  },
  {
    selector: "UnaryExpression[operator='+'][argument.type!='Literal']",
    message: 'Unary plus converts money to a floating point number (U6-NFR7.3).',
  },
  {
    selector: "CallExpression[callee.property.name='toFixed']",
    message: 'toFixed works on floating point numbers (U6-NFR7.3).',
  },
];
const REAL_GLOBALS = [
  { name: 'parseFloat', message: 'Money is bigint in the REAL screens (U6-NFR7.3).' },
  { name: 'parseInt', message: 'Money is bigint in the REAL screens (U6-NFR7.3).' },
  { name: 'localStorage', message: 'Nothing of the REAL goes to the browser storage (U6-NFR1.2).' },
  {
    name: 'sessionStorage',
    message: 'Nothing of the REAL goes to the browser storage (U6-NFR1.2).',
  },
  { name: 'console', message: 'Nothing of the REAL goes to the console (U6-NFR1.2).' },
];
const REAL_PROPERTIES = [
  ...['parseFloat', 'parseInt'].map((property) => ({
    object: 'Number',
    property,
    message: 'Money is bigint in the REAL screens (U6-NFR7.3).',
  })),
  ...['round', 'floor', 'ceil'].map((property) => ({
    object: 'Math',
    property,
    message: 'Money is bigint and never rounded in the REAL screens (U6-NFR7.3).',
  })),
  ...['window', 'globalThis', 'self'].flatMap((object) =>
    ['localStorage', 'sessionStorage', 'console'].map((property) => ({
      object,
      property,
      message: 'Nothing of the REAL goes to the browser storage or the console (U6-NFR1.2).',
    })),
  ),
  {
    object: 'document',
    property: 'cookie',
    message: 'Nothing of the REAL goes to a cookie (U6-NFR1.2).',
  },
];

const USERS_MESSAGE =
  'The data of a person live only in the state of the screen: no storage, cookie nor console (U6 SD-9).';
const USERS_NAMES = ['localStorage', 'sessionStorage', 'indexedDB', 'console'];
const USERS_GLOBALS = USERS_NAMES.map((name) => ({ name, message: USERS_MESSAGE }));
const USERS_PROPERTIES = [
  ...['window', 'globalThis', 'self'].flatMap((object) =>
    USERS_NAMES.map((property) => ({ object, property, message: USERS_MESSAGE })),
  ),
  { object: 'document', property: 'cookie', message: USERS_MESSAGE },
];

const config = [
  {
    ignores: [
      '.next/**',
      'node_modules/**',
      'coverage/**',
      'next-env.d.ts',
      'src/lib/api/schema.d.ts',
    ],
  },
  ...compat.extends('next/core-web-vitals', 'next/typescript'),
  {
    rules: {
      'no-console': ['error', { allow: ['warn', 'error'] }],
      '@typescript-eslint/no-explicit-any': 'error',
      // BR6.6: comments, reasons and names come from people; every screen renders them as text, never as HTML.
      'react/no-danger': 'error',
    },
  },
  {
    // 261206-frontend-redesign U4 (NFR3.9, BR4.5; layer 2 of security-design.md), as in apps/web: no element nor
    // component gets a `style` property (a computed value becomes a class, a data-* attribute or a property set by
    // JavaScript in the browser), and no markup is built from text (dangerouslySetInnerHTML). The admin CSP itself does
    // not change (BR4.6).
    files: ['src/**/*.{ts,tsx}'],
    rules: {
      'react/forbid-dom-props': ['error', { forbid: ['style'] }],
      'react/forbid-component-props': ['error', { forbid: ['style'] }],
      'react/no-danger': 'error',
    },
  },
  {
    // 261113-trading-real-bot U6: the REAL folders (see REAL_FILES above). The tests of these folders are outside the
    // block: they read the storage to prove it stays empty (U6-NFR1.2, U6-NFR1.10).
    files: REAL_FILES,
    ignores: REAL_TESTS,
    rules: {
      'react/no-danger': 'error',
      'no-console': 'error',
      'no-restricted-imports': ['error', NO_TRANSACTION_LIBRARIES],
      'no-restricted-globals': ['error', ...REAL_GLOBALS],
      'no-restricted-properties': ['error', ...REAL_PROPERTIES],
      'no-restricted-syntax': ['error', ...REAL_SYNTAX],
    },
  },
  {
    // U6 (U6-NFR8.6): the named exception, the same as apps/web. money.ts is the single parser and formatter of SOL
    // and token amounts, on bigint only; every other ban of the REAL block still applies to it.
    files: ['src/features/real/money.ts'],
    rules: {
      'no-restricted-syntax': [
        'error',
        ...REAL_SYNTAX.filter((entry) => !entry.selector.includes("callee.name='Number'")),
      ],
    },
  },
  {
    // 261229-cadastro-usuario U6 (SD-9, NFR2.3): the folder of the people never touches the storage, a cookie nor the
    // console. Its tests are outside the block: they read the storage to prove it stays empty.
    files: ['src/features/users/**/*.{ts,tsx}'],
    ignores: ['src/features/users/**/*.test.{ts,tsx}'],
    rules: {
      'react/no-danger': 'error',
      'no-console': 'error',
      'no-restricted-globals': ['error', ...USERS_GLOBALS],
      'no-restricted-properties': ['error', ...USERS_PROPERTIES],
    },
  },
  {
    // 261210-restyle-v2 U4 (BR1.4; NFR3.1, NFR11.1; security-design.md), the same as apps/web: the named exception of
    // react/no-danger. ThemeScript.tsx is the single file of the admin that renders a fixed script text (the theme
    // script of the <head>, with the nonce of the request); src/lib/theme/theme-script-guard.test.ts checks that it is
    // the only one and that its text did not change. A new exception in another file needs a recorded decision of the
    // founder. This block stays the LAST one.
    files: ['src/lib/theme/ThemeScript.tsx'],
    rules: {
      'react/no-danger': 'off',
    },
  },
];

export default config;
