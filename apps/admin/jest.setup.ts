import '@testing-library/jest-dom';
import { TextDecoder, TextEncoder } from 'node:util';

// jsdom does not expose the WHATWG encoders that the wallet signing flow uses.
if (typeof globalThis.TextEncoder === 'undefined') {
  Object.assign(globalThis, { TextEncoder, TextDecoder });
}

// 261206-frontend-redesign U4 (BR4.21; unit-test-instructions.md "Mocks e dados"), the same mock as apps/web:
// next/font downloads the fonts at build time; in the tests every font is a fixed class name and CSS variable, so no
// test depends on the network.
jest.mock('next/font/google', () => {
  const font = (options?: { variable?: string }) => ({
    className: 'font-mock',
    variable: options?.variable ?? '--font-mock',
    style: { fontFamily: 'mock' },
  });
  // 261210-restyle-v2 U1 (C-06; team.md "Fontes nos testes"): Plus Jakarta Sans took the place of Inter.
  return { Plus_Jakarta_Sans: font, JetBrains_Mono: font };
});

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
