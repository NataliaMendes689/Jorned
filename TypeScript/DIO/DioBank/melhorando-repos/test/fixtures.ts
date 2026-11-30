import { BankService, type BankServiceOptions } from '../src/application/bank-service.js';
import type { Clock, IdGenerator } from '../src/application/ports.js';
import { InMemoryAccountRepository } from '../src/infrastructure/in-memory.js';

/** Documentos sintéticos com dígitos verificadores válidos. */
export const VALID_CPF = '529.982.247-25';
export const VALID_CNPJ = '11.222.333/0001-81';

export const FIXED_DATE = new Date('2026-01-15T12:00:00.000Z');
export const fixedClock: Clock = { now: () => new Date(FIXED_DATE) };

export const sequentialIds = (): IdGenerator => {
  let n = 0;
  return {
    next: () => {
      n += 1;
      return `00000000-0000-4000-8000-${String(n).padStart(12, '0')}`;
    },
  };
};

export const makeService = (options: BankServiceOptions = {}): BankService =>
  new BankService(new InMemoryAccountRepository(), fixedClock, sequentialIds(), options);
