import { resolve } from 'node:path';
import { createApp } from './app.js';
import { JsonFileLeagueRepository } from './repositories/json-file-league-repository.js';
import { SEED } from './repositories/seed.js';
import { LeagueService } from './services/league-service.js';

const port = Number(process.env.PORT ?? 3333);
const dataFile = resolve(process.env.DATA_FILE ?? 'data/league.json');

const service = new LeagueService(new JsonFileLeagueRepository(dataFile, SEED));

const server = createApp(service).listen(port, () => {
  const address = server.address();
  const actual = typeof address === 'object' && address ? address.port : port;
  console.log(
    `Champions API em http://localhost:${String(actual)}/api (porta ${String(actual)}, dados em ${dataFile})`,
  );
});

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.once(signal, () => {
    server.close(() => process.exit(0));
  });
}
