import { randomUUID } from 'node:crypto';
import { EmailAlreadyUsedError, UserNotFoundError } from '../domain/errors.js';
import { normalizeEmail, normalizeName, type NewUser, type User } from '../domain/user.js';
import type { Clock, IdGenerator, UserRepository } from './ports.js';

export interface UserServiceDeps {
  readonly repository: UserRepository;
  readonly newId?: IdGenerator;
  readonly now?: Clock;
}

export class UserService {
  readonly #repository: UserRepository;
  readonly #newId: IdGenerator;
  readonly #now: Clock;

  constructor({ repository, newId = randomUUID, now = () => new Date() }: UserServiceDeps) {
    this.#repository = repository;
    this.#newId = newId;
    this.#now = now;
  }

  createUser(input: NewUser): User {
    const email = normalizeEmail(input.email);
    if (this.#repository.findByEmail(email)) throw new EmailAlreadyUsedError(email);

    const user: User = {
      id: this.#newId(),
      name: normalizeName(input.name),
      email,
      createdAt: this.#now().toISOString(),
    };
    this.#repository.save(user);
    return user;
  }

  getAllUsers(): User[] {
    return this.#repository.list();
  }

  getUser(id: string): User {
    const user = this.#repository.findById(id);
    if (!user) throw new UserNotFoundError(id);
    return user;
  }

  deleteUser(id: string): void {
    if (!this.#repository.delete(id)) throw new UserNotFoundError(id);
  }
}
