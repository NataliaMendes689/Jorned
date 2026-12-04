import { createServer } from 'node:http';
import { fileURLToPath } from 'node:url';
import { createApp } from './app.js';
import { createServices } from './container.js';
import { InMemoryCatalogRepository } from './repositories/in-memory.js';
import { JsonFileCatalogRepository, loadCatalogFile } from './repositories/json-file.js';

const port = Number(process.env.PORT ?? 3333);
const publicBaseUrl = process.env.PUBLIC_BASE_URL ?? `http://localhost:${port}`;
const bundled = fileURLToPath(new URL('../data/catalog.json', import.meta.url));

/** Com `CATALOG_FILE`, os episódios cadastrados são gravados no arquivo; sem ela, ficam em memória. */
const catalog = process.env.CATALOG_FILE
  ? new JsonFileCatalogRepository(process.env.CATALOG_FILE)
  : new InMemoryCatalogRepository(loadCatalogFile(bundled));

const app = createApp({
  services: createServices({ catalog, publicBaseUrl }),
  corsOrigin: process.env.CORS_ORIGIN ?? '*',
});

const server = createServer(app).listen(port, () => {
  console.log(`Podcast Manager em ${publicBaseUrl}`);
});

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.once(signal, () => {
    server.close(() => process.exit(0));
  });
}
