import type { BrowserContext, Page } from '@playwright/test';

/**
 * D-BT-3 (captures 48189022439, webkit: every screen back on "Entrar" after the first load, while chromium and firefox
 * passed). The refresh cookies of both apps (RefreshCookie and AdminRefreshCookie of the API) are Secure, and they
 * must stay so. Chromium and Firefox treat http://localhost as a secure origin and keep them; WebKit (the engine of
 * Safari) on Linux does not, so the session lives only until the next page load. Production runs on HTTPS, where the
 * three engines keep the cookie.
 *
 * In webkit only, this suite fetches the answers of the auth routes itself (route.fetch) and writes their cookies
 * into the browser context without the Secure flag before the page receives the answer, so no load can race the
 * write. Only this test browser is touched: the API, its cookies and the e2e specs do not change. The capture suite
 * itself is the regression test: in webkit each screen must reach its ready data-testid.
 */
const AUTH_ROUTES = /\/api\/v1\/(admin\/)?auth\//;

type SameSite = 'Strict' | 'Lax' | 'None';

interface ParsedCookie {
  name: string;
  value: string;
  path: string;
  httpOnly: boolean;
  sameSite: SameSite;
  /** Seconds from now, or undefined for a session cookie. */
  maxAge: number | undefined;
}

/** A Set-Cookie header value (`name=value; Path=...; Max-Age=...; Secure; HttpOnly; SameSite=Strict`). */
export function parseSetCookie(header: string): ParsedCookie | null {
  const [pair = '', ...attributes] = header.split(';').map((part) => part.trim());
  const equals = pair.indexOf('=');
  if (equals <= 0) {
    return null;
  }
  const attribute = new Map(
    attributes.map((part) => {
      const at = part.indexOf('=');
      return at < 0
        ? [part.toLowerCase(), '']
        : [part.slice(0, at).toLowerCase(), part.slice(at + 1)];
    }),
  );
  const sameSite = (attribute.get('samesite') ?? 'Lax').toLowerCase();
  const maxAge = attribute.get('max-age');
  return {
    name: pair.slice(0, equals),
    value: pair.slice(equals + 1),
    path: attribute.get('path') || '/',
    httpOnly: attribute.has('httponly'),
    sameSite: sameSite === 'strict' ? 'Strict' : sameSite === 'none' ? 'None' : 'Lax',
    maxAge: maxAge === undefined ? undefined : Number(maxAge),
  };
}

async function writeCookie(context: BrowserContext, host: string, header: string): Promise<void> {
  const cookie = parseSetCookie(header);
  if (!cookie) {
    throw new Error(`a Set-Cookie of the auth routes could not be read: ${header.split('=')[0]}`);
  }
  if (cookie.maxAge !== undefined && cookie.maxAge <= 0) {
    await context.clearCookies({ name: cookie.name, domain: host, path: cookie.path });
    return;
  }
  await context.addCookies([
    {
      name: cookie.name,
      value: cookie.value,
      domain: host,
      path: cookie.path,
      httpOnly: cookie.httpOnly,
      secure: false,
      sameSite: cookie.sameSite,
      expires: cookie.maxAge === undefined ? -1 : Math.floor(Date.now() / 1000) + cookie.maxAge,
    },
  ]);
}

/** In webkit, keeps the Secure refresh cookies of the auth routes over http://localhost (see the header). */
export async function keepAuthCookiesOverHttp(page: Page, browserName: string): Promise<void> {
  if (browserName !== 'webkit') {
    return;
  }
  await page.route(AUTH_ROUTES, async (route) => {
    const response = await route.fetch();
    const headers = response.headersArray();
    const host = new URL(route.request().url()).hostname;
    for (const header of headers) {
      if (header.name.toLowerCase() === 'set-cookie') {
        for (const line of header.value.split('\n')) {
          await writeCookie(page.context(), host, line);
        }
      }
    }
    await route.fulfill({
      response,
      headers: Object.fromEntries(
        headers
          .filter((header) => header.name.toLowerCase() !== 'set-cookie')
          .map((header) => [header.name, header.value]),
      ),
    });
  });
}
