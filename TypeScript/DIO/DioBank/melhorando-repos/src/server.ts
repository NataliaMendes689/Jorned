import { BankService } from './application/bank-service.js';
import { buildApp } from './http/app.js';
import {
  InMemoryAccountRepository,
  systemClock,
  uuidGenerator,
} from './infrastructure/in-memory.js';

const port = Number(process.env.PORT ?? 3000);
const service = new BankService(new InMemoryAccountRepository(), systemClock, uuidGenerator);
const app = await buildApp(service);

await app.listen({ port, host: '0.0.0.0' });
console.log(`Dio Bank API em http://localhost:${port} (Swagger em /docs)`);
