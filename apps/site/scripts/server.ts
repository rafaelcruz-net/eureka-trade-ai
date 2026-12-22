import { fileURLToPath } from 'node:url';
import { createSiteServer } from './site-server.ts';

/** 261221-site-comercial U1 (SD-9): `pnpm start`, and the program of the container. By default 127.0.0.1:3002. */
const port = Number(process.env['PORT'] ?? '3002');
const host = process.env['HOST'] ?? '127.0.0.1';

const server = createSiteServer(fileURLToPath(new URL('../out', import.meta.url)));
server.on('error', (failure) => {
  console.error(`site_server_failed ${failure.message}`);
  process.exitCode = 1;
});
server.listen(port, host, () => console.log(`site_server_started host=${host} port=${port}`));

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.on(signal, () => {
    server.close();
    server.closeAllConnections();
  });
}
