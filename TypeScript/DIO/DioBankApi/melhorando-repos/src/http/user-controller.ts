import type { Request, Response } from 'express';
import type { UserService } from '../application/user-service.js';
import { createUserSchema, userParamsSchema } from './schemas.js';

type Params = { id: string };

/**
 * Controller fino: valida a entrada, delega ao service e escolhe o status HTTP.
 * Erros sobem para o errorHandler, que os traduz em Problem Details.
 */
export class UserController {
  constructor(private readonly service: UserService) {}

  createUser = (request: Request, response: Response): void => {
    const body = createUserSchema.parse(request.body ?? {});
    const user = this.service.createUser(body);
    response.status(201).location(`/users/${user.id}`).json(user);
  };

  getAllUsers = (_request: Request, response: Response): void => {
    response.status(200).json(this.service.getAllUsers());
  };

  getUser = (request: Request<Params>, response: Response): void => {
    const { id } = userParamsSchema.parse(request.params);
    response.status(200).json(this.service.getUser(id));
  };

  deleteUser = (request: Request<Params>, response: Response): void => {
    const { id } = userParamsSchema.parse(request.params);
    this.service.deleteUser(id);
    response.status(204).end();
  };
}
