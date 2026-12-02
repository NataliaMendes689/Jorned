import type { UserRepository } from '../application/ports.js';
import type { User } from '../domain/user.js';

/** Repositório em memória com dois índices: por id e por e-mail (unicidade em O(1)). */
export class InMemoryUserRepository implements UserRepository {
  readonly #byId = new Map<string, User>();
  readonly #idByEmail = new Map<string, string>();

  constructor(seed: readonly User[] = []) {
    for (const user of seed) this.save(user);
  }

  list(): User[] {
    return [...this.#byId.values()];
  }

  findById(id: string): User | undefined {
    return this.#byId.get(id);
  }

  findByEmail(email: string): User | undefined {
    const id = this.#idByEmail.get(email);
    return id === undefined ? undefined : this.#byId.get(id);
  }

  save(user: User): void {
    this.#byId.set(user.id, Object.freeze({ ...user }));
    this.#idByEmail.set(user.email, user.id);
  }

  delete(id: string): boolean {
    const user = this.#byId.get(id);
    if (!user) return false;
    this.#byId.delete(id);
    this.#idByEmail.delete(user.email);
    return true;
  }
}
