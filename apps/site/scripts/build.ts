import { readFileSync, rmSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { assemble, type PageAssets } from './assemble.ts';
import { readSettings } from './settings.ts';

/**
 * 261221-site-comercial U1 (F6, SD-8): builds the site into `out/`. Two builds of Vite, the one of the browser and the
 * one that renders the page, and then the page, the CSP, the guard and the weight (assemble.ts).
 *
 *   SITE_API_ORIGIN=http://localhost:8080 SITE_APP_ORIGIN=http://localhost:3000 pnpm build
 */
const settings = readSettings(process.env);

const root = fileURLToPath(new URL('..', import.meta.url));
const out = join(root, 'out');
const rendererFolder = join(root, 'node_modules', '.site-ssr');
const configFile = join(root, 'vite.config.ts');

const { build } = await import('vite');
await build({
  configFile,
  logLevel: 'warn',
  build: {
    outDir: out,
    emptyOutDir: true,
    rolldownOptions: { input: join(root, 'src/client.tsx') },
  },
});
try {
  await build({
    configFile,
    logLevel: 'warn',
    build: { outDir: rendererFolder, emptyOutDir: true, ssr: join(root, 'src/prerender.tsx') },
  });
  const { renderPage } = (await import(
    pathToFileURL(join(rendererFolder, 'prerender.js')).href
  )) as { renderPage: (assets: PageAssets) => string };
  const weights = assemble(out, readFileSync(join(root, 'src/app/icon.svg')), settings, renderPage);
  for (const { kind, bytes, limit } of weights) {
    console.log(`site_weight kind=${kind} bytes=${bytes} limit=${limit}`);
  }
  console.log('site_build_completed');
} finally {
  rmSync(rendererFolder, { recursive: true, force: true });
}
