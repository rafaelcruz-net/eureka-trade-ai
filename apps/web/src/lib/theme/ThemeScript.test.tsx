import { renderToStaticMarkup } from 'react-dom/server';
import { THEME_SCRIPT, ThemeScript } from '@/lib/theme/ThemeScript';
import { THEME_STORAGE_KEY } from '@/lib/theme/theme';

/**
 * 261210-restyle-v2 U1 (contract C2; BR3.1 to BR3.4; US1.3): the theme script of the <head>. It carries the nonce of the
 * request, is not rendered without one, and its fixed text puts the class `dark` on <html> only when the stored choice
 * is `dark`, leaving the light theme on any other value or on a blocked storage. The browser side (first paint, no CSP
 * violation) is the spec e2e/theme-first-paint.
 */
function runScript(): void {
  // The same text the browser runs, executed here against the storage and the <html> of jsdom.
  new Function(THEME_SCRIPT)();
}

describe('ThemeScript', () => {
  afterEach(() => {
    jest.restoreAllMocks();
    window.localStorage.clear();
    document.documentElement.classList.remove('dark');
  });

  it('renders a script with the nonce of the request and the fixed text', () => {
    const html = renderToStaticMarkup(<ThemeScript nonce="n0nce-abc" />);

    expect(html).toBe(`<script nonce="n0nce-abc">${THEME_SCRIPT}</script>`);
  });

  it.each([undefined, null, ''])('renders nothing without a nonce (%p)', (nonce) => {
    expect(renderToStaticMarkup(<ThemeScript nonce={nonce} />)).toBe('');
  });

  it('the script reads the key of the theme runtime and only compares the value with dark', () => {
    expect(THEME_SCRIPT).toContain(`localStorage.getItem('${THEME_STORAGE_KEY}')==='dark'`);
  });

  it('puts the class dark on <html> when the stored choice is dark', () => {
    window.localStorage.setItem(THEME_STORAGE_KEY, 'dark');
    runScript();
    expect(document.documentElement).toHaveClass('dark');
  });

  it('leaves the light theme with nothing stored or an invalid value', () => {
    runScript();
    expect(document.documentElement).not.toHaveClass('dark');

    window.localStorage.setItem(THEME_STORAGE_KEY, 'Dark');
    runScript();
    expect(document.documentElement).not.toHaveClass('dark');
  });

  it('leaves the light theme without an error when the storage is blocked', () => {
    jest.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError');
    });
    expect(() => runScript()).not.toThrow();
    expect(document.documentElement).not.toHaveClass('dark');
  });
});
