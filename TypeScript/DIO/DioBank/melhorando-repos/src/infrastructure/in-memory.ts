import { randomUUID } from 'node:crypto';
import type { Account } from '../domain/account.js';
import type { AccountRepository, Clock, IdGenerator } from '../application/ports.js';

/** Repositório em memória: adequado para demonstração e testes. */
export class InMemoryAccountRepository implements AccountRepository {
  readonly #accounts = new Map<string, Account>();
  #sequence = 1000;

  findById(id: string): Promise<Account | undefined> {
    return Promise.resolve(this.#accounts.get(id));
  }

  save(account: Account): Promise<void> {
    this.#accounts.set(account.id, account);
    return Promise.resolve();
  }

  nextAccountNumber(): Promise<number> {
    this.#sequence += 1;
    return Promise.resolve(this.#sequence);
  }
}

export const systemClock: Clock = { now: () => new Date() };

export const uuidGenerator: IdGenerator = { next: () => randomUUID() };
