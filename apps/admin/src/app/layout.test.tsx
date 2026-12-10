import { existsSync } from 'node:fs';
import { join } from 'node:path';
import localFont from 'next/font/local';
import { isValidElement, type ReactElement } from 'react';
import RootLayout, { metadata } from '@/app/layout';
import { SkipLink } from '@/components/SkipLink';

/**
 * 261206-frontend-redesign U4 (BR4.21, NFR9.11; BR4.7): the root layout of the admin loads the fonts of apps/web with
 * the variables that the copied theme.css reads, and keeps the skip link as the first child of the body.
 * 261210-restyle-v2 U1 (BR4.1; defect D-U1-1): Plus Jakarta Sans (400, 600, 700) and JetBrains Mono (400) come from the
 * WOFF2 files kept in src/app/fonts through next/font/local, with swap. next/font/local is the mock of jest.setup.ts.
 */
type Element = ReactElement<{ className?: string; lang?: string; children?: unknown }>;
type FontOptions = {
  src: { path: string; weight: string; style: string }[];
  display: string;
  variable: string;
};

const calls = (localFont as unknown as jest.Mock).mock.calls.map(
  ([options]) => options as FontOptions,
);

function fontWith(variable: string): FontOptions {
  const options = calls.find((call) => call.variable === variable);
  if (!options) throw new Error(`no font declared with ${variable}`);
  return options;
}

function children(element: Element): Element[] {
  const value = element.props.children;
  return (Array.isArray(value) ? value : [value]).filter(isValidElement) as Element[];
}

describe('the root layout of the admin', () => {
  const html = RootLayout({ children: null }) as Element;

  it('puts the variables of both fonts on <html>, as apps/web', () => {
    expect(html.type).toBe('html');
    expect(html.props.lang).toBe('pt-BR');
    expect(html.props.className?.split(' ')).toEqual(
      // 261210-restyle-v2 U1 (C-06): Plus Jakarta Sans took the place of Inter.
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

  it('loads Plus Jakarta Sans in 400, 600 and 700 and JetBrains Mono in 400', () => {
    expect(fontWith('--font-plus-jakarta-sans').src.map((file) => file.weight)).toEqual([
      '400',
      '600',
      '700',
    ]);
    expect(fontWith('--font-jetbrains-mono').src.map((file) => file.weight)).toEqual(['400']);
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

  it('starts the body with the skip link to the content', () => {
    const [body] = children(html);
    expect(body?.type).toBe('body');
    const [first] = children(body as Element);
    expect(first?.type).toBe(SkipLink);
  });

  it('keeps the title of the app and stays out of search engines', () => {
    expect(metadata.title).toBe('MemeTrade Admin');
    expect(metadata.robots).toEqual({ index: false, follow: false });
  });
});
