import '@testing-library/jest-dom';
import { TextDecoder, TextEncoder } from 'node:util';

// jsdom does not expose the WHATWG encoders that the wallet signing flow uses.
if (typeof globalThis.TextEncoder === 'undefined') {
  Object.assign(globalThis, { TextEncoder, TextDecoder });
}

// 261206-frontend-redesign U4 (BR4.21; unit-test-instructions.md "Mocks e dados"), the same mock as apps/web:
// next/font is resolved at build time; in the tests every font is a fixed class name and CSS variable.
// 261210-restyle-v2 U1, defect D-U1-1: the fonts are local files loaded by next/font/local (no app module imports
// next/font/google any more, and font-guard.test.ts keeps it so).
jest.mock('next/font/local', () => ({
  __esModule: true,
  // A jest.fn so the layout tests can read the options each font was declared with.
  default: jest.fn((options?: { variable?: string }) => ({
    className: 'font-mock',
    variable: options?.variable ?? '--font-mock',
    style: { fontFamily: 'mock' },
  })),
}));

// 261113-trading-real-bot U6 (logical-components.md "Ajustes menores"): jsdom does not implement the modal methods of
// <dialog>. The stubs only toggle the `open` attribute, like a browser does; the focus tests check the initial focus and
// its return, which the components set themselves.
if (typeof HTMLDialogElement !== 'undefined') {
  if (typeof HTMLDialogElement.prototype.showModal !== 'function') {
    HTMLDialogElement.prototype.showModal = function showModal(this: HTMLDialogElement) {
      this.setAttribute('open', '');
    };
  }
  if (typeof HTMLDialogElement.prototype.close !== 'function') {
    HTMLDialogElement.prototype.close = function close(this: HTMLDialogElement) {
      this.removeAttribute('open');
    };
  }
}
