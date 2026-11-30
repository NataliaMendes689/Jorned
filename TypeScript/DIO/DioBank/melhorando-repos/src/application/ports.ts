import type { Account } from '../domain/account.js';

/** Porta de persistência de contas. */
export interface AccountRepository {
  findById(id: string): Promise<Account | undefined>;
  save(account: Account): Promise<void>;
  nextAccountNumber(): Promise<number>;
}

/** Relógio injetável para testes determinísticos. */
export interface Clock {
  now(): Date;
}

export interface IdGenerator {
  next(): string;
}
