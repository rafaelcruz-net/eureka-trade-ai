import { isValidElement, type ReactElement } from 'react';
import RootLayout, { metadata } from '@/app/layout';
import { SkipLink } from '@/components/SkipLink';

/**
 * 261206-frontend-redesign U4 (BR4.21, NFR9.11; BR4.7): the root layout of the admin loads Inter and JetBrains Mono
 * through next/font with the variables of apps/web that the copied theme.css reads, and keeps the skip link as the
 * first child of the body. next/font is the mock of jest.setup.ts (no network).
 */
type Element = ReactElement<{ className?: string; lang?: string; children?: unknown }>;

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
