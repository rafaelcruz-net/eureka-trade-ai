import { defineConfig, devices } from '@playwright/test';

/**
 * 261221-site-comercial U1 (BR6.5; cicd-pipeline.md "Capturas do site"): the pictures of the page for the review
 * against the canvas, in three engines. It is not part of scripts/verify.sh: it runs with `pnpm captures`, by hand or
 * in the manual workflow. It builds nothing: run `pnpm build` first. Only the local file server comes up, and the
 * answers of the api are simulated in the browser.
 */
const SITE = 'http://localhost:3002';

export default defineConfig({
  testDir: '.',
  testMatch: 'captures.spec.ts',
  fullyParallel: false,
  workers: 1,
  forbidOnly: Boolean(process.env['CI']),
  retries: 0,
  timeout: 60_000,
  reporter: [['list']],
  outputDir: '../test-results/captures-run',
  webServer: {
    command: 'node scripts/server.ts',
    cwd: '..',
    url: `${SITE}/healthz`,
    // A server of this run always serves the last build; an old one on the port must not pass for it.
    reuseExistingServer: false,
    timeout: 30_000,
  },
  use: {
    baseURL: SITE,
    locale: 'pt-BR',
    timezoneId: 'America/Sao_Paulo',
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    { name: 'webkit', use: { ...devices['Desktop Safari'] } },
  ],
});
