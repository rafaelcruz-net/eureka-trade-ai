/**
 * @jest-environment node
 */
import { NextRequest } from 'next/server';
import { buildCsp, isPrivatePage, middleware, newNonce } from '@/middleware';

describe('middleware CSP', () => {
  const original = process.env.API_ORIGIN;

  afterEach(() => {
    process.env.API_ORIGIN = original;
  });

  // 261213-canvas-fidelity U1 (BR6.3; NFR12.2): the whole policy of today, the nonce replaced by a marker. Any
  // directive tightened, loosened, added or removed fails here; the U1 changes nothing of the CSP.
  it('keeps the whole CSP of today, with the nonce of the request in script-src and style-src', () => {
    process.env.API_ORIGIN = 'http://api.example:8080';
    const csp = middleware(new NextRequest('http://localhost:3000/entrar')).headers.get(
      'Content-Security-Policy',
    );
    const nonce = /'nonce-([^']+)'/.exec(csp ?? '')?.[1] as string;

    expect(csp?.split(nonce).join('NONCE')).toBe(
      "default-src 'self'; script-src 'nonce-NONCE' 'strict-dynamic'; style-src 'self' 'nonce-NONCE'; " +
        "img-src 'self' data:; font-src 'self'; connect-src 'self' http://api.example:8080; " +
        "frame-ancestors 'none'; object-src 'none'; base-uri 'self'; form-action 'self'",
    );
  });

  it('uses a different nonce on every request', () => {
    process.env.API_ORIGIN = 'http://localhost:8080';
    const first = middleware(new NextRequest('http://localhost:3000/scanner'));
    const second = middleware(new NextRequest('http://localhost:3000/scanner'));

    const nonceOf = (csp: string | null) => /'nonce-([^']+)'/.exec(csp ?? '')?.[1];
    expect(nonceOf(first.headers.get('Content-Security-Policy'))).toBeDefined();
    expect(nonceOf(first.headers.get('Content-Security-Policy'))).not.toEqual(
      nonceOf(second.headers.get('Content-Security-Policy')),
    );
  });

  it('allows connections only to the app itself and the API origin', () => {
    process.env.API_ORIGIN = 'http://api.example:8080';
    const csp = middleware(new NextRequest('http://localhost:3000/')).headers.get(
      'Content-Security-Policy',
    );

    expect(csp).toContain("connect-src 'self' http://api.example:8080");
    expect(csp).toContain("frame-ancestors 'none'");
    expect(csp).toContain("object-src 'none'");
    expect(csp).toContain("base-uri 'self'");
  });

  it('sets the security headers', () => {
    const response = middleware(new NextRequest('http://localhost:3000/'));

    expect(response.headers.get('X-Content-Type-Options')).toBe('nosniff');
    expect(response.headers.get('X-Frame-Options')).toBe('DENY');
    expect(response.headers.get('Referrer-Policy')).toBe('no-referrer');
  });

  it('never allows eval outside development', () => {
    expect(buildCsp('n', 'http://api', false)).not.toContain('unsafe-eval');
    expect(buildCsp('n', 'http://api', true)).toContain('unsafe-eval');
    expect(buildCsp('n', 'http://api', false)).toContain("script-src 'nonce-n' 'strict-dynamic'");
  });

  // 261206-frontend-redesign U1 (NFR3.1, AC5.1.3; layer 1 of security-design.md): the policy is pinned. The new look
  // (Tailwind, Radix) never loosens it: a <style> needs the nonce of the request, and inline style stays blocked.
  describe('the style policy pinned by the redesign', () => {
    const directive = (csp: string, name: string) =>
      csp
        .split('; ')
        .find((part) => part.startsWith(`${name} `))
        ?.slice(name.length + 1) ?? '';

    it("keeps style-src exactly 'self' plus the nonce of the request", () => {
      expect(directive(buildCsp('n0nce', 'http://api', false), 'style-src')).toBe(
        "'self' 'nonce-n0nce'",
      );
    });

    it.each([false, true])(
      "never has 'unsafe-inline' in style-src or script-src (development: %s)",
      (development) => {
        const csp = buildCsp('n', 'http://api', development);

        expect(directive(csp, 'style-src')).not.toContain('unsafe-inline');
        expect(directive(csp, 'script-src')).not.toContain('unsafe-inline');
        expect(csp).not.toContain('unsafe-hashes');
      },
    );

    it("keeps 'unsafe-eval' only in development, and only in script-src", () => {
      expect(buildCsp('n', 'http://api', false)).not.toContain('unsafe-eval');
      expect(directive(buildCsp('n', 'http://api', true), 'script-src')).toContain("'unsafe-eval'");
      expect(directive(buildCsp('n', 'http://api', true), 'style-src')).not.toContain(
        'unsafe-eval',
      );
    });

    it('loads fonts only from the app itself (next/font, BR1.4)', () => {
      expect(directive(buildCsp('n', 'http://api', false), 'font-src')).toBe("'self'");
    });

    it('hands the same nonce to the page in x-nonce and in the policy', () => {
      const response = middleware(new NextRequest('http://localhost:3000/'));
      const csp = response.headers.get('Content-Security-Policy') ?? '';
      const nonce = /'nonce-([^']+)'/.exec(directive(csp, 'style-src'))?.[1];

      expect(nonce).toBeDefined();
      expect(response.headers.get('x-middleware-request-x-nonce')).toBe(nonce);
    });
  });

  // U3 (NFR6.5): the invitation page (code in the path) and the Account screen are never cached.
  it.each([
    '/convite/AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8',
    '/convite',
    '/conta',
    '/cadastro',
    '/conta-bloqueada',
  ])('answers %s with Cache-Control no-store and Referrer-Policy no-referrer', (path) => {
    const response = middleware(new NextRequest(`http://localhost:3000${path}`));

    expect(response.headers.get('Cache-Control')).toBe('no-store');
    expect(response.headers.get('Referrer-Policy')).toBe('no-referrer');
  });

  it('leaves the caching of the other pages to Next.js', () => {
    expect(
      middleware(new NextRequest('http://localhost:3000/scanner')).headers.get('Cache-Control'),
    ).toBeNull();
    expect(isPrivatePage('/convites-antigos')).toBe(false);
    expect(isPrivatePage('/contato')).toBe(false);
    expect(isPrivatePage('/cadastros')).toBe(false);
    expect(isPrivatePage('/conta-bloqueadas')).toBe(false);
    expect(isPrivatePage('/conta/termos')).toBe(true);
    // u3-reacceptance: the screen of the new acceptance carries the screen of origin in ?voltar=.
    expect(isPrivatePage('/novo-aceite')).toBe(true);
    expect(isPrivatePage('/novo-aceite-x')).toBe(false);
  });

  it('generates 128-bit nonces', () => {
    expect(Buffer.from(newNonce(), 'base64')).toHaveLength(16);
  });
});
