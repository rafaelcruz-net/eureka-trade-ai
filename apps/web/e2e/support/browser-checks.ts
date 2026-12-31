import { expect, type Locator, type Page } from '@playwright/test';

/** 261229-cadastro-usuario U5: what a spec about personal data checks in the browser itself. */

/** Records every CSP violation: the events of each load and the errors of the console. */
export async function recordCsp(page: Page): Promise<string[]> {
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /Content Security Policy/i.test(message.text())) {
      violations.push(message.text());
    }
  });
  await page.exposeFunction('__cspViolation', (violation: string) => {
    violations.push(violation);
  });
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (event) => {
      (window as unknown as { __cspViolation: (text: string) => void }).__cspViolation(
        `${event.violatedDirective} ${event.blockedURI}`,
      );
    });
  });
  return violations;
}

/** Fails when one of the values is in anything the browser keeps outside the memory of the page, or in the address. */
export async function expectNothingKept(page: Page, values: Record<string, string>) {
  const stored = await page.evaluate(async () => ({
    local: { ...localStorage },
    session: { ...sessionStorage },
    cookie: document.cookie,
    databases: (await indexedDB.databases()).map((database) => database.name),
    caches: 'caches' in window ? await caches.keys() : [],
    history: JSON.stringify(history.state),
  }));
  const kept = JSON.stringify({
    ...stored,
    url: page.url(),
    cookies: await page.context().cookies(),
  });
  for (const [field, value] of Object.entries(values)) {
    // The message names the field, never the value.
    expect(kept.includes(value), `${field} was kept by the browser`).toBe(false);
  }
}

/** How far the page scrolls sideways; 0 or less means it does not (project.md "Code Style"). */
export function sideScroll(page: Page): Promise<number> {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

/** Walks with Tab until the element has the focus, so a step of a spec works with the keyboard only (NFR9.1). */
export async function tabTo(page: Page, target: Locator): Promise<void> {
  await expect(target).toBeVisible();
  for (let step = 0; step < 60; step++) {
    if (await target.evaluate((element) => element === document.activeElement)) {
      return;
    }
    await page.keyboard.press('Tab');
  }
  await expect(target, 'reached with Tab').toBeFocused();
}
