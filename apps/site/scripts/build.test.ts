/**
 * @jest-environment node
 */
import { spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { renderPage } from '@/prerender';
import { assemble } from './assemble';
import { readOutput } from './output';
import { readSettings, type BuildSettings } from './settings';
import { checkWeight, measure } from './weight';

/**
 * 261221-site-comercial U1 (BR4.8, BR5.1; NFR7.4 to NFR7.6): the steps of the build after the bundler, with the real
 * page, the addresses it demands and the weight it refuses.
 */
const SITE = join(__dirname, '..');
const API = 'http://localhost:8080';
const APP = 'http://localhost:3000';
const settings: BuildSettings = { apiOrigin: API, appOrigin: APP, buildSha: 'abc' };
let folder: string;

beforeEach(() => {
  mkdirSync(join(SITE, 'test-results'), { recursive: true });
  folder = mkdtempSync(join(SITE, 'test-results', 'build-'));
  mkdirSync(join(folder, 'assets'));
  writeFileSync(join(folder, 'assets', 'client-1.js'), 'let a = 1;');
  writeFileSync(join(folder, 'assets', 'client-1.css'), 'body{margin:0}');
  for (const weight of ['400', '700']) {
    writeFileSync(join(folder, 'assets', `plus-jakarta-sans-latin-${weight}-normal-1.woff2`), 'f');
  }
});

afterEach(() => rmSync(folder, { recursive: true, force: true }));

describe('the settings of the build', () => {
  it('reads the two origins and the commit, which may be empty', () => {
    expect(readSettings({ SITE_API_ORIGIN: API, SITE_APP_ORIGIN: APP } as never)).toEqual({
      apiOrigin: API,
      appOrigin: APP,
      buildSha: '',
    });
  });

  it.each([
    ['SITE_API_ORIGIN', undefined, 'is required'],
    ['SITE_APP_ORIGIN', undefined, 'is required'],
    ['SITE_API_ORIGIN', 'http://localhost:8080/', 'must be an origin'],
    ['SITE_API_ORIGIN', 'https://api.example.com/api', 'must be an origin'],
    ['SITE_API_ORIGIN', 'https://a.example.com https://b.example.com', 'must be an origin'],
    ['SITE_APP_ORIGIN', 'app.example.com', 'must be an origin'],
    ['SITE_APP_ORIGIN', 'javascript:alert(1)', 'must be an origin'],
    ['SITE_APP_ORIGIN', '*', 'must be an origin'],
  ])('refuses %s = %p', (name, value, reason) => {
    const env = { SITE_API_ORIGIN: API, SITE_APP_ORIGIN: APP, [name]: value };
    expect(() => readSettings(env as never)).toThrow(`${name} ${reason}`);
  });

  it('stops the program of the build before it writes anything', () => {
    const env = { ...process.env, SITE_APP_ORIGIN: APP };
    delete (env as NodeJS.ProcessEnv)['SITE_API_ORIGIN'];
    const run = spawnSync(process.execPath, ['scripts/build.ts'], { cwd: SITE, env });
    expect(run.status).not.toBe(0);
    expect(run.stderr.toString()).toContain('SITE_API_ORIGIN is required');
  });
});

describe('the finished site', () => {
  it('has the page, the icon and the policy, and passes the guard', () => {
    const weights = assemble(folder, Buffer.from('<svg/>'), settings, renderPage);
    const paths = readOutput(folder).map((file) => file.path);
    expect(paths).toEqual(expect.arrayContaining(['index.html', 'csp.json']));
    expect(paths.filter((path) => /^assets\/icon-[\w-]{8}\.svg$/.test(path))).toHaveLength(1);

    const csp = JSON.parse(readFileSync(join(folder, 'csp.json'), 'utf8'));
    expect(Object.keys(csp).sort()).toEqual(['apiOrigin', 'buildSha', 'policy', 'scriptHashes']);
    expect(csp.scriptHashes).toHaveLength(1);
    expect(csp.buildSha).toBe('abc');
    expect(weights.map((weight) => weight.kind)).toEqual(['scripts', 'styles', 'fonts']);

    const html = readFileSync(join(folder, 'index.html'), 'utf8');
    expect(html.match(/rel="preload"/g)).toHaveLength(2);
  });

  it('stops when the browser build has more than one script', () => {
    writeFileSync(join(folder, 'assets', 'other-1.js'), 'let b = 1;');
    expect(() => assemble(folder, Buffer.from('<svg/>'), settings, renderPage)).toThrow(
      'exactly one script, it has 2',
    );
  });

  it('stops when the page breaks the policy', () => {
    const render = (assets: Parameters<typeof renderPage>[0]) =>
      renderPage(assets).replace('<body>', '<body style="color:red">');
    expect(() => assemble(folder, Buffer.from('<svg/>'), settings, render)).toThrow(
      'index.html: style attribute in <body>',
    );
  });
});

describe('the weight', () => {
  const file = (path: string, body: Buffer) => ({ path, body });

  it('counts the scripts and the styles compressed and the fonts as they are', () => {
    const text = Buffer.from('a'.repeat(50_000));
    const [scripts, styles, fonts] = measure([
      file('a.js', text),
      file('a.css', text),
      file('a.woff2', text),
    ]);
    expect(scripts?.bytes).toBeLessThan(1_000);
    expect(styles?.bytes).toBeLessThan(1_000);
    expect(fonts?.bytes).toBe(50_000);
  });

  it.each([
    ['scripts', 'a.js', 100_001],
    ['styles', 'a.css', 20_001],
    ['fonts', 'a.woff2', 122_881],
  ])('refuses %s over the limit', (kind, path, bytes) => {
    // Random bytes do not get smaller with gzip.
    expect(() => checkWeight(measure([file(path, randomBytes(bytes))]))).toThrow(
      new RegExp(`The site is too heavy: ${kind} \\d+ bytes, over the limit`),
    );
  });

  it('accepts exactly the limit', () => {
    expect(() => checkWeight(measure([file('a.woff2', randomBytes(122_880))]))).not.toThrow();
  });
});
