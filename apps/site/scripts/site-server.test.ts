/**
 * @jest-environment node
 */
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { request, type Server } from 'node:http';
import type { AddressInfo } from 'node:net';
import { join } from 'node:path';
import { createSiteServer } from './site-server';

/** 261221-site-comercial U1 (SD-9): the headers, the closed list of files and the methods of the local server. */
const SITE = join(__dirname, '..');
const POLICY = "default-src 'self'";
let folder: string;
let server: Server | undefined;

beforeEach(() => {
  mkdirSync(join(SITE, 'test-results'), { recursive: true });
  folder = mkdtempSync(join(SITE, 'test-results', 'server-'));
  mkdirSync(join(folder, 'assets'));
  writeFileSync(join(folder, 'index.html'), '<!doctype html><p>olá</p>');
  writeFileSync(join(folder, 'assets', 'a-1.js'), 'let a;');
  writeFileSync(join(folder, 'csp.json'), JSON.stringify({ policy: POLICY }));
});

afterEach(async () => {
  await new Promise((done) => (server ? server.close(done) : done(undefined)));
  server = undefined;
  rmSync(folder, { recursive: true, force: true });
});

async function start(): Promise<void> {
  const started = createSiteServer(folder);
  server = started;
  await new Promise<void>((done) => started.listen(0, '127.0.0.1', done));
}

/** A raw request: fetch would clean a path such as /../csp.json before it leaves. */
function call(path: string, method = 'GET') {
  const { port } = server?.address() as AddressInfo;
  return new Promise<{ status?: number; headers: Record<string, unknown>; body: string }>(
    (resolve, reject) => {
      const sent = request({ host: '127.0.0.1', port, path, method, agent: false }, (answer) => {
        let body = '';
        answer.setEncoding('utf8');
        answer.on('data', (part: string) => (body += part));
        answer.on('end', () =>
          resolve({ status: answer.statusCode, headers: answer.headers, body }),
        );
      });
      sent.on('error', reject);
      sent.end();
    },
  );
}

describe('the local server of the site', () => {
  it('serves the page with the policy of the file and the other headers', async () => {
    await start();
    const { status, headers, body } = await call('/?utm=1');
    expect(status).toBe(200);
    expect(body).toContain('olá');
    expect(headers).toMatchObject({
      'content-security-policy': POLICY,
      'content-type': 'text/html; charset=utf-8',
      'referrer-policy': 'no-referrer',
      'x-content-type-options': 'nosniff',
      'cache-control': 'no-cache',
    });
    expect(headers['permissions-policy']).toContain('camera=()');
    expect(headers['set-cookie']).toBeUndefined();
  });

  it('serves a file of assets/ for a long time and answers HEAD without a body', async () => {
    await start();
    const file = await call('/assets/a-1.js', 'HEAD');
    expect(file.status).toBe(200);
    expect(file.body).toBe('');
    expect(file.headers['content-length']).toBe('6');
    expect(file.headers['cache-control']).toContain('immutable');
  });

  it.each([
    '/csp.json',
    '/../csp.json',
    '/assets/../csp.json',
    '/%63sp.json',
    '/assets/',
    '/server.ts',
    '/../package.json',
  ])('never serves %s', async (path) => {
    await start();
    const { status, headers, body } = await call(path);
    expect(status).toBe(404);
    expect(body).toBe('Not found\n');
    expect(headers['content-security-policy']).toBe(POLICY);
  });

  it('does not serve a file that came after the start', async () => {
    await start();
    writeFileSync(join(folder, 'late.html'), 'x');
    expect((await call('/late.html')).status).toBe(404);
  });

  it.each(['POST', 'PUT', 'DELETE', 'OPTIONS'])('refuses %s', async (method) => {
    await start();
    const { status, headers } = await call('/', method);
    expect(status).toBe(405);
    expect(headers['allow']).toBe('GET, HEAD');
  });

  it('answers the health check', async () => {
    await start();
    expect(await call('/healthz')).toMatchObject({ status: 200, body: 'ok\n' });
  });

  it('does not start without the policy, without the page or with an unknown file', () => {
    writeFileSync(join(folder, 'csp.json'), '{}');
    expect(() => createSiteServer(folder)).toThrow('csp.json has no policy');
    rmSync(join(folder, 'csp.json'));
    expect(() => createSiteServer(folder)).toThrow('has no csp.json');
    writeFileSync(join(folder, 'csp.json'), JSON.stringify({ policy: POLICY }));
    writeFileSync(join(folder, 'notes.txt'), 'x');
    expect(() => createSiteServer(folder)).toThrow('unknown type: notes.txt');
    rmSync(join(folder, 'notes.txt'));
    rmSync(join(folder, 'index.html'));
    expect(() => createSiteServer(folder)).toThrow('has no index.html');
  });
});
