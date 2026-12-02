import express, { Router, type Express } from 'express';
import type { UserService } from '../application/user-service.js';
import { errorHandler, notFoundHandler } from './problem.js';
import { UserController } from './user-controller.js';

export interface AppDeps {
  readonly userService: UserService;
}

/** Monta a aplicação sem abrir porta: os testes usam supertest direto nela. */
export function createApp({ userService }: AppDeps): Express {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '10kb' }));

  const users = new UserController(userService);
  const router = Router();
  router.post('/', users.createUser);
  router.get('/', users.getAllUsers);
  router.get('/:id', users.getUser);
  router.delete('/:id', users.deleteUser);

  app.get('/', (_request, response) => {
    response.json({ message: 'DioBank API', users: '/users' });
  });
  app.get('/health', (_request, response) => {
    response.json({ status: 'ok' });
  });
  app.use('/users', router);
  app.use(notFoundHandler);
  app.use(errorHandler);
  return app;
}
