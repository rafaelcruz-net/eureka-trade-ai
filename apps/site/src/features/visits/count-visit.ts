/**
 * 261221-site-comercial U6 (US5.1; BR3.1 to BR3.3; SD-8, RD-1; contract C2): one opening of the page is one call to the
 * count of visits, with a new key, no body, no cookie and no address of origin. The page never waits for it and every
 * result is ignored: a refusal, no network or 10 seconds without an answer only lose the visit. It never calls again,
 * writes nothing in the browser and logs nothing.
 */
export const VISITS_PATH = '/api/v1/site/visits';
export const COUNT_TIMEOUT_MS = 10_000;

/** Called once by the script of the page; it never throws. */
export async function countVisit(): Promise<void> {
  try {
    await shown();
    const apiOrigin =
      document.querySelector<HTMLElement>('[data-api-origin]')?.dataset['apiOrigin'];
    if (!apiOrigin) {
      return;
    }
    await call(`${apiOrigin}${VISITS_PATH}`);
  } catch {
    // The count never changes the page, whatever happened (BR3.2).
  }
}

/** A page the browser prepared ahead is only a visit when the person sees it. */
function shown(): Promise<void> {
  if (!(document as Document & { prerendering?: boolean }).prerendering) {
    return Promise.resolve();
  }
  return new Promise((resolve) => {
    document.addEventListener('prerenderingchange', () => resolve(), { once: true });
  });
}

async function call(url: string): Promise<void> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), COUNT_TIMEOUT_MS);
  try {
    await fetch(url, {
      method: 'POST',
      headers: { 'Idempotency-Key': crypto.randomUUID() },
      cache: 'no-store',
      credentials: 'omit',
      redirect: 'error',
      referrerPolicy: 'no-referrer',
      signal: controller.signal,
    });
  } finally {
    clearTimeout(timer);
  }
}
