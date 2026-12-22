import '@testing-library/jest-dom';
import { webcrypto } from 'node:crypto';

// jsdom has no crypto.randomUUID; the browser API of the site is the one Node implements.
if (typeof globalThis.crypto?.randomUUID !== 'function') {
  Object.defineProperty(globalThis, 'crypto', { value: webcrypto, configurable: true });
}
