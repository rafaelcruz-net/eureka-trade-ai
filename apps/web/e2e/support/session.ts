import { expect, type Page, type Response } from '@playwright/test';

const GUEST_RENEWAL = '/api/v1/auth/refresh';
/** The renewal of the admin app, for a page whose baseURL is the admin. */
export const ADMIN_RENEWAL = '/api/v1/admin/auth/refresh';

/**
 * Opens a screen of a signed-in page and waits for the renewal of the session of that load. The access token lives in
 * the memory of the page, so each load renews the session once; the refresh token rotates at each renewal, and one
 * already exchanged revokes the whole session (U3 BR1.15). Leaving the page while the renewal is in flight loses the
 * new cookie, and the next screen goes to the entry (red ci 52650093107, zz-paper-real-unico "U3 8").
 */
export async function openRenewingSession(
  page: Page,
  path: string,
  renewalPath = GUEST_RENEWAL,
): Promise<Response | null> {
  const [renewal, response] = await Promise.all([
    page.waitForResponse(
      (candidate) =>
        candidate.request().method() === 'POST' &&
        new URL(candidate.url()).pathname === renewalPath,
      { timeout: 30_000 },
    ),
    page.goto(path),
  ]);
  expect(renewal.status(), `the session was not renewed on ${path}`).toBe(200);
  return response;
}
