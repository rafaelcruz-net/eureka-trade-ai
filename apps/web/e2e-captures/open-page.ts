import type { Page, Request } from '@playwright/test';

/** No request of the page for this long: the page is quiet. */
const QUIET_MS = 500;
/** The wait never holds the run: after this long the suite opens the next screen anyway, with a warning. */
const QUIET_TIMEOUT_MS = 10_000;

interface Activity {
  readonly pending: Set<Request>;
  lastChange: number;
}

const activities = new WeakMap<Page, Activity>();

/** The live channel of the dashboard stays open for as long as the screen: it is never waited for. */
function isLiveChannel(request: Request): boolean {
  return (request.headers()['accept'] ?? '').includes('text/event-stream');
}

function activityOf(page: Page): Activity {
  const known = activities.get(page);
  if (known) {
    return known;
  }
  const activity: Activity = { pending: new Set(), lastChange: Date.now() };
  const ended = (request: Request): void => {
    if (activity.pending.delete(request)) {
      activity.lastChange = Date.now();
    }
  };
  page.on('request', (request) => {
    if (!isLiveChannel(request)) {
      activity.pending.add(request);
      activity.lastChange = Date.now();
    }
  });
  page.on('requestfinished', ended);
  page.on('requestfailed', ended);
  activities.set(page, activity);
  return activity;
}

async function quiet(page: Page, activity: Activity): Promise<void> {
  const deadline = Date.now() + QUIET_TIMEOUT_MS;
  while (activity.pending.size > 0 || Date.now() - activity.lastChange < QUIET_MS) {
    if (Date.now() > deadline) {
      const urls = [...activity.pending].map((request) => new URL(request.url()).pathname);
      console.warn(`[captures] still busy before the next screen: ${urls.join(', ')}`);
      activity.pending.clear();
      return;
    }
    await page.waitForTimeout(50);
  }
}

/**
 * 261221-site-comercial (captures 51753972238): opens a screen only after the one before is quiet. Every load renews
 * the session and the API replaces the refresh cookie; a page left in the middle of that call loses the new cookie, the
 * next load sends the old one, and the API revokes the session, as designed for a token used twice.
 */
export async function openPage(page: Page, path: string): Promise<void> {
  await quiet(page, activityOf(page));
  await page.goto(path);
}
