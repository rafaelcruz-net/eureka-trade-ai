import { defineConfig, devices } from '@playwright/test';

/**
 * 261206-frontend-redesign (AC5.2.1, AC5.2.3, BR1.24, BR2.19, BR3.15, BR4.20): the screenshot captures of the
 * checkpoint, in three engines: chromium, firefox and webkit (the engine of Safari). This suite is NOT part of
 * scripts/verify.sh and the default config (testDir ./e2e) never picks it: it runs only with
 * `playwright test -c e2e-captures/playwright.config.ts`, against the environment that run-captures.sh brings up the
 * same way scripts/verify.sh does (by hand, or in the manual GitHub workflow of README.md). No web server is started
 * from here. The projects run one after the other in a single worker, so the smoke account sees one engine at a time.
 */

// One id for the whole run, inherited by the workers: a worker restarted after a failed test adds to the captures.json
// of the same run instead of starting it over (see the Album class of captures.spec.ts).
process.env.CAPTURES_RUN_ID ??= new Date().toISOString();

export default defineConfig({
  testDir: '.',
  testMatch: 'captures.spec.ts',
  fullyParallel: false,
  workers: 1,
  forbidOnly: Boolean(process.env.CI),
  retries: 0,
  timeout: 600_000,
  reporter: [
    ['list'],
    ['html', { open: 'never', outputFolder: '../test-results/captures-report' }],
  ],
  outputDir: '../test-results/e2e-captures',
  use: {
    baseURL: process.env.WEB_BASE_URL ?? 'http://localhost:3000',
    trace: 'retain-on-failure',
    viewport: { width: 1280, height: 900 },
    locale: 'pt-BR',
    timezoneId: 'America/Sao_Paulo',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'], viewport: { width: 1280, height: 900 } },
    },
    {
      name: 'firefox',
      use: { ...devices['Desktop Firefox'], viewport: { width: 1280, height: 900 } },
    },
    {
      name: 'webkit',
      use: { ...devices['Desktop Safari'], viewport: { width: 1280, height: 900 } },
    },
  ],
});
