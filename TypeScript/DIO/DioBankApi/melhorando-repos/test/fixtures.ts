import { UserService } from '../src/application/user-service.js';
import { InMemoryUserRepository } from '../src/infrastructure/in-memory-user-repository.js';

export const FIXED_NOW = new Date('2026-12-01T12:00:00.000Z');

/** Service com ids previsíveis (UUIDs válidos) e relógio fixo. */
export function makeService() {
  let sequence = 0;
  const repository = new InMemoryUserRepository();
  const service = new UserService({
    repository,
    newId: () => `00000000-0000-4000-8000-${String(++sequence).padStart(12, '0')}`,
    now: () => FIXED_NOW,
  });
  return { repository, service };
}

export const idOf = (n: number) => `00000000-0000-4000-8000-${String(n).padStart(12, '0')}`;
