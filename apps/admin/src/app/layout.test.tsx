import { existsSync } from 'node:fs';
import { join } from 'node:path';
import localFont from 'next/font/local';
import { isValidElement, type ReactElement } from 'react';
import RootLayout, { metadata } from '@/app/layout';
import { SkipLink } from '@/components/SkipLink';
import { ThemeScript } from '@/lib/theme/ThemeScript';

// 261210-restyle-v2 U4 (BR1.4): the nonce the middleware hands over in `x-nonce`, as in the test of the web layout.
let mockNonce: string | null = 'nonce-of-the-request';
jest.mock('next/headers', () => ({
  headers: async () => new Headers(mockNonce === null ? {} : { 'x-nonce': mockNonce }),
}));

/**
 * 261206-frontend-redesign U4 (BR4.21, NFR9.11; BR4.7): the root layout of the admin loads the fonts of apps/web with
 * the variables that the copied theme.css reads, and keeps the skip link as the first child of the body.
 * 261210-restyle-v2 U1 (BR4.1; defect D-U1-1): Plus Jakarta Sans (400, 600, 700) and JetBrains Mono (400) come from the
 * WOFF2 files kept in src/app/fonts through next/font/local, with swap. next/font/local is the mock of jest.setup.ts.
 */
type Element = ReactElement<{
  className?: string;
  lang?: string;
  nonce?: string | null;
  suppressHydrationWarning?: boolean;
  children?: unknown;
}>;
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
  // 261210-restyle-v2 U4 (BR1.4): the layout became async to read the nonce of the request; it is awaited here.
  let html: Element;

  beforeAll(async () => {
    html = (await RootLayout({ children: null })) as Element;
  });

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

  // 261213-canvas-fidelity U1 (BR1.3, BR1.4; NFR13.2): JetBrains Mono in the weights of apps/web, the 500 included.
  it('loads Plus Jakarta Sans in 400, 600 and 700 and JetBrains Mono in 400, 500 and 600', () => {
    expect(fontWith('--font-plus-jakarta-sans').src.map((file) => file.weight)).toEqual([
      '400',
      '600',
      '700',
    ]);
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

  it('starts the body with the skip link to the content', () => {
    // 261210-restyle-v2 U4: the explicit <head> of the theme script comes first, so the body is the second child.
    const body = children(html).find((child) => child.type === 'body');
    expect(body?.type).toBe('body');
    const [first] = children(body as Element);
    expect(first?.type).toBe(SkipLink);
  });

  it('puts the theme script with the nonce of the request as the first child of an explicit <head> (BR1.4)', () => {
    const [head, body] = children(html);
    expect(head?.type).toBe('head');
    expect(body?.type).toBe('body');
    const [first] = children(head as Element);
    expect(first?.type).toBe(ThemeScript);
    expect(first?.props.nonce).toBe('nonce-of-the-request');
  });

  it('suppresses the hydration warning on <html> only, where the script may put the class dark', () => {
    expect(html.props.suppressHydrationWarning).toBe(true);
    const body = children(html).find((child) => child.type === 'body');
    expect(body?.props.suppressHydrationWarning).toBeUndefined();
  });

  it('hands no nonce to the script when the request has none, so the script is not rendered', async () => {
    mockNonce = null;
    try {
      const other = (await RootLayout({ children: null })) as Element;
      const [head] = children(other);
      const [first] = children(head as Element);
      expect(first?.type).toBe(ThemeScript);
      expect(first?.props.nonce).toBeNull();
    } finally {
      mockNonce = 'nonce-of-the-request';
    }
  });

  it('keeps the title of the app and stays out of search engines', () => {
    expect(metadata.title).toBe('MemeTrade Admin');
    expect(metadata.robots).toEqual({ index: false, follow: false });
  });
});
