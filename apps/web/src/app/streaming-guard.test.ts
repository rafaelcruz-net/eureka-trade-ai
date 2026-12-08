import { readdirSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * Regression of D-U2-2 (red ci 47753054925 and 48165645721, captures 48165672425: two `site-footer-terms-link` on
 * /privacidade, the first one inside `<div hidden id="S:0">`). A `loading.tsx` streams its route behind a Suspense
 * boundary. React 19.2 reveals a streamed boundary in batches, a moment after its content arrives; when the page
 * finished loading in that moment, the hydration took the boundary still pending as a server failure and rendered it
 * on the client, and the server copy stayed hidden in the document next to the client one. The legal pages
 * (/termos, /privacidade) were the only routes with a `loading.tsx`; they now render whole on the server.
 *
 * The guard fails when a `loading.tsx` comes back under src/app. A route that needs one again needs first a way out
 * of that race, proven by the e2e specs, and the owner's decision.
 */
const APP = __dirname;

/** A Next.js loading file of a route, in any of the extensions Next.js reads. */
function isLoadingFile(name: string): boolean {
  return /^loading\.(tsx|ts|jsx|js)$/.test(name);
}

function loadingFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) {
      return loadingFiles(path);
    }
    return isLoadingFile(name) ? [relative(APP, path)] : [];
  });
}

describe('no route streams behind a loading.tsx', () => {
  it('src/app has no loading.tsx', () => {
    expect(loadingFiles(APP)).toEqual([]);
  });

  it('reads the route tree and knows every loading file name of Next.js', () => {
    expect(readdirSync(join(APP, 'privacidade'))).toContain('page.tsx');
    for (const name of ['loading.tsx', 'loading.ts', 'loading.jsx', 'loading.js']) {
      expect(isLoadingFile(name)).toBe(true);
    }
    for (const name of ['page.tsx', 'LegalLoading.tsx', 'loading.test.tsx', 'layout.tsx']) {
      expect(isLoadingFile(name)).toBe(false);
    }
  });
});
