import { createServer, type IncomingMessage, type Server, type ServerResponse } from 'node:http';
import { extname } from 'node:path';
import { CSP_FILE, readOutput } from './output.ts';

/**
 * 261221-site-comercial U1 (SD-9, BR5.1): serves the output of the build with the headers the CloudFront of the U5
 * repeats. The policy comes from csp.json, read at the start; without it the server does not start. Only GET and HEAD,
 * only the files listed at the start, never csp.json. It logs no request, so no address of a visitor is ever written.
 */
const TYPES: Record<string, string> = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.woff2': 'font/woff2',
};

const NO_PERMISSIONS = [
  'accelerometer',
  'camera',
  'display-capture',
  'geolocation',
  'gyroscope',
  'magnetometer',
  'microphone',
  'midi',
  'payment',
  'usb',
]
  .map((feature) => `${feature}=()`)
  .join(', ');

interface Entry {
  body: Buffer;
  type: string;
  cache: string;
}

function readPolicy(files: ReturnType<typeof readOutput>): string {
  const file = files.find((item) => item.path === CSP_FILE);
  if (!file) {
    throw new Error(`The folder of the site has no ${CSP_FILE}: build the site first`);
  }
  const { policy } = JSON.parse(file.body.toString('utf8')) as { policy?: unknown };
  if (typeof policy !== 'string' || policy === '') {
    throw new Error(`${CSP_FILE} has no policy`);
  }
  return policy;
}

export function createSiteServer(folder: string): Server {
  const files = readOutput(folder);
  const headers = {
    'Content-Security-Policy': readPolicy(files),
    'Permissions-Policy': NO_PERMISSIONS,
    'Referrer-Policy': 'no-referrer',
    'X-Content-Type-Options': 'nosniff',
  };

  const entries = new Map<string, Entry>();
  for (const { path, body } of files.filter((file) => file.path !== CSP_FILE)) {
    const type = TYPES[extname(path)];
    if (!type) {
      throw new Error(`The site has a file of an unknown type: ${path}`);
    }
    // The name of a file of assets/ carries its hash, so it never changes; the page is always asked again.
    const cache = path.startsWith('assets/') ? 'public, max-age=31536000, immutable' : 'no-cache';
    entries.set(`/${path}`, { body, type, cache });
  }
  const home = entries.get('/index.html');
  if (!home) {
    throw new Error('The folder of the site has no index.html');
  }
  entries.set('/', home);
  entries.set('/healthz', {
    body: Buffer.from('ok\n'),
    type: 'text/plain; charset=utf-8',
    cache: 'no-store',
  });

  return createServer((request: IncomingMessage, response: ServerResponse) => {
    const reply = (status: number, entry: Entry, extra: Record<string, string> = {}) => {
      response.writeHead(status, {
        ...headers,
        ...extra,
        'Cache-Control': entry.cache,
        'Content-Type': entry.type,
        'Content-Length': entry.body.length,
      });
      response.end(request.method === 'HEAD' ? undefined : entry.body);
    };
    const refusal = (text: string): Entry => ({
      body: Buffer.from(`${text}\n`),
      type: 'text/plain; charset=utf-8',
      cache: 'no-store',
    });

    if (request.method !== 'GET' && request.method !== 'HEAD') {
      reply(405, refusal('Method not allowed'), { Allow: 'GET, HEAD' });
      return;
    }
    const entry = entries.get((request.url ?? '').split('?')[0] as string);
    if (entry) {
      reply(200, entry);
    } else {
      reply(404, refusal('Not found'));
    }
  });
}
