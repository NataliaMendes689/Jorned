import { UserService } from './application/user-service.js';
import { InMemoryUserRepository } from './infrastructure/in-memory-user-repository.js';
import { createApp } from './http/app.js';

const port = Number(process.env.PORT ?? 5000);

const repository = new InMemoryUserRepository();
const userService = new UserService({ repository });
userService.createUser({ name: 'Joana', email: 'joana@dio.com' });

const server = createApp({ userService }).listen(port, () => {
  console.log(`DioBank API em http://localhost:${port}`);
});

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.once(signal, () => {
    server.close(() => process.exit(0));
  });
}
