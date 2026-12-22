import { fileURLToPath } from 'node:url';
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

/**
 * 261221-site-comercial U1: the settings shared by the browser build and the build that renders the HTML
 * (scripts/build.ts runs both). `assetsInlineLimit: 0` keeps every font and image a file of the site, never a data:
 * address (font-src and img-src are 'self' only); the module preload helper of Vite is off, because the page has one
 * script and no other inline text may enter it.
 */
export default defineConfig({
  root: fileURLToPath(new URL('.', import.meta.url)),
  plugins: [react()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  build: {
    assetsInlineLimit: 0,
    modulePreload: false,
    target: 'es2022',
  },
});
