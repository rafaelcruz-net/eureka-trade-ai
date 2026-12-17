import { existsSync } from 'node:fs';
import { join } from 'node:path';
import localFont from 'next/font/local';
import { isValidElement, type ReactElement } from 'react';
import RootLayout from '@/app/layout';
import { ThemeScript } from '@/lib/theme/ThemeScript';

/**
 * 261210-restyle-v2 U1 (BR4.1, BR3.1; defect D-U1-1): the root layout loads Plus Jakarta Sans (400, 600, 700) and
 * JetBrains Mono (400, 600) from the WOFF2 files kept in src/app/fonts through next/font/local, with swap and the
 * variables that theme.css reads, and puts both variables on <html>. next/font/local is the mock of jest.setup.ts.
 */
jest.mock('next/headers', () => ({
  headers: async () => new Headers({ 'x-nonce': 'nonce-of-the-request' }),
}));

type Element = ReactElement<{
  className?: string;
  lang?: string;
  nonce?: string | null;
  children?: unknown;
}>;
type FontOptions = {
  src: { path: string; weight: string; style: string }[];
  display: string;
  variable: string;
};

function children(element: Element): Element[] {
  const value = element.props.children;
  return (Array.isArray(value) ? value : [value]).filter(isValidElement) as Element[];
}

const calls = (localFont as unknown as jest.Mock).mock.calls.map(
  ([options]) => options as FontOptions,
);

function fontWith(variable: string): FontOptions {
  const options = calls.find((call) => call.variable === variable);
  if (!options) throw new Error(`no font declared with ${variable}`);
  return options;
}

describe('the root layout of the web', () => {
  let html: Element;

  beforeAll(async () => {
    html = (await RootLayout({ children: null })) as Element;
  });

  it('puts the variables of both fonts on <html>', () => {
    expect(html.type).toBe('html');
    expect(html.props.lang).toBe('pt-BR');
    expect(html.props.className?.split(' ')).toEqual(
      expect.arrayContaining(['--font-plus-jakarta-sans', '--font-jetbrains-mono']),
    );
  });

  it('declares exactly the two local fonts, both with swap', () => {
    expect(calls.map((call) => call.variable).sort()).toEqual([
      '--font-jetbrains-mono',
      '--font-plus-jakarta-sans',
    ]);
    calls.forEach((call) => expect(call.display).toBe('swap'));
  });

  // 261213-canvas-fidelity U1 (BR1.3, BR1.4; NFR13.2): JetBrains Mono gains the 500 of the canvas, a decided change.
  // 261216-web-canvas-fidelity U1 (BR1.6; NFR9.1): Plus Jakarta Sans gains the 500 of the canvas, a decided change.
  it('loads Plus Jakarta Sans in 400, 500, 600 and 700 and JetBrains Mono in 400, 500 and 600', () => {
    expect(fontWith('--font-plus-jakarta-sans').src.map((file) => file.weight)).toEqual([
      '400',
      '500',
      '600',
      '700',
    ]);
    expect(fontWith('--font-plus-jakarta-sans').src[1]).toEqual({
      path: './fonts/plus-jakarta-sans-latin-500-normal.woff2',
      weight: '500',
      style: 'normal',
    });
    expect(fontWith('--font-jetbrains-mono').src.map((file) => file.weight)).toEqual([
      '400',
      '500',
      '600',
    ]);
    expect(fontWith('--font-jetbrains-mono').src[1]).toEqual({
      path: './fonts/jetbrains-mono-latin-500-normal.woff2',
      weight: '500',
      style: 'normal',
    });
  });

  it('points every font source at a WOFF2 file that exists in src/app/fonts', () => {
    calls
      .flatMap((call) => call.src)
      .forEach((file) => {
        expect(file.path).toMatch(/^\.\/fonts\/[a-z0-9-]+\.woff2$/);
        expect(file.style).toBe('normal');
        expect(existsSync(join(__dirname, file.path))).toBe(true);
      });
  });

  it('keeps the theme script with the nonce of the request as the first child of <head>', () => {
    const [head] = children(html);
    expect(head?.type).toBe('head');
    const [first] = children(head as Element);
    expect(first?.type).toBe(ThemeScript);
    expect(first?.props.nonce).toBe('nonce-of-the-request');
  });
});
