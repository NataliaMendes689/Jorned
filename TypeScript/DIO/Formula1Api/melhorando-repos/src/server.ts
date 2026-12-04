import { buildApp } from './http/app.js';

const app = await buildApp({ logger: true });
const port = Number(process.env.PORT ?? 3333);

await app.listen({ port, host: '0.0.0.0' });

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.once(signal, () => void app.close());
}
