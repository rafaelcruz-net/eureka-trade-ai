import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

/**
 * Regression of D-U2-2 (red ci 47753054925 and 48165645721, captures 48165672425: two `site-footer-terms-link` on
 * /privacidade, the first one inside `<div hidden id="S:0">`). A `loading.tsx` streams its route behind a Suspense
 * boundary. React 19.2 reveals a streamed boundary in batches, a moment after its content arrives; when the page
 * finished loading in that moment, the hydration took the boundary still pending as a server failure and rendered it
 * on the client, and the server copy stayed hidden in the document next to the client one. The legal pages
 * (/termos, /privacidade) were the only routes with a `loading.tsx`; they now render whole on the server.
 *
 * Same race, D-U2-3 (captures 48189022439, firefox: two `scanner-filters` on /scanner, the first one inside
 * `<div hidden id="S:0">`): the pages that read the address with useSearchParams wrapped their screen in a
 * `<Suspense>`. Nothing in it suspends, but React streams a large boundary on its own (outlined), and the same batched
 * reveal left the server copy hidden. Every route is dynamic (`force-dynamic` in the root layout), so useSearchParams
 * needs no boundary; the six pages (/scanner, /bots, /bots/new, /bots/new/[botId], /pnl, /entrar) render without one.
 *
 * The guard fails when a `loading.tsx` comes back under src/app or a `<Suspense>` comes back anywhere under src. A
 * route that needs one again needs first a way out of that race, proven by the e2e specs, and the owner's decision.
 */
const APP = __dirname;
const SRC = join(APP, '..');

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

/** A source file of the app, not a test: the tests may name Suspense, as this one does. */
function isSourceFile(name: string): boolean {
  return /\.(tsx|ts|jsx|js)$/.test(name) && !/\.test\.(tsx|ts|jsx|js)$/.test(name);
}

/** Whether a source text renders or imports a Suspense boundary of React. */
function usesSuspense(text: string): boolean {
  return /<Suspense\b|\bSuspense\b[^;]*from 'react'|React\.Suspense\b/.test(text);
}

function suspenseFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) {
      return suspenseFiles(path);
    }
    return isSourceFile(name) && usesSuspense(readFileSync(path, 'utf8'))
      ? [relative(SRC, path)]
      : [];
  });
}

describe('no route streams behind a loading.tsx or a Suspense boundary', () => {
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

  it('src has no Suspense boundary outside the tests', () => {
    expect(suspenseFiles(SRC)).toEqual([]);
  });

  it('knows a Suspense boundary when it sees one, and reads only the source files', () => {
    expect(readdirSync(join(SRC, 'features', 'scanner'))).toContain('ScannerScreen.tsx');
    for (const text of [
      "import { Suspense } from 'react';",
      "import { useState, Suspense } from 'react';",
      '<Suspense fallback={null}>',
      '<React.Suspense>',
    ]) {
      expect(usesSuspense(text)).toBe(true);
    }
    for (const text of [
      "import { useState } from 'react';",
      '<SuspenseNotice />',
      'const suspended = true;',
    ]) {
      expect(usesSuspense(text)).toBe(false);
    }
    expect(isSourceFile('page.tsx')).toBe(true);
    expect(isSourceFile('ScannerScreen.test.tsx')).toBe(false);
    expect(isSourceFile('theme.css')).toBe(false);
  });
});
