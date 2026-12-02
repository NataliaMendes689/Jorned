import { describe, expect, it } from 'vitest';
import { UserService } from '../src/application/user-service.js';
import { EmailAlreadyUsedError, UserNotFoundError } from '../src/domain/errors.js';
import { normalizeEmail, normalizeName } from '../src/domain/user.js';
import { InMemoryUserRepository } from '../src/infrastructure/in-memory-user-repository.js';
import { FIXED_NOW, idOf, makeService } from './fixtures.js';

describe('normalização', () => {
  it('e-mail vira minúsculo e sem espaços nas pontas', () => {
    expect(normalizeEmail('  Nath@Test.COM ')).toBe('nath@test.com');
  });

  it('nome perde espaços repetidos', () => {
    expect(normalizeName('  Ana   Lima ')).toBe('Ana Lima');
  });
});

describe('UserService', () => {
  it('cria usuário com id, data e dados normalizados', () => {
    const { service, repository } = makeService();
    const user = service.createUser({ name: ' Nath  Souza ', email: 'Nath@Test.com' });
    expect(user).toEqual({
      id: idOf(1),
      name: 'Nath Souza',
      email: 'nath@test.com',
      createdAt: FIXED_NOW.toISOString(),
    });
    expect(repository.findById(idOf(1))).toEqual(user);
  });

  it('recusa e-mail repetido mesmo com outra caixa', () => {
    const { service } = makeService();
    service.createUser({ name: 'Nath', email: 'nath@test.com' });
    expect(() => service.createUser({ name: 'Outra', email: 'NATH@test.com' })).toThrow(
      EmailAlreadyUsedError,
    );
    expect(service.getAllUsers()).toHaveLength(1);
  });

  it('lista na ordem de criação', () => {
    const { service } = makeService();
    service.createUser({ name: 'Ana', email: 'ana@dio.com' });
    service.createUser({ name: 'Bia', email: 'bia@dio.com' });
    expect(service.getAllUsers().map((u) => u.name)).toEqual(['Ana', 'Bia']);
  });

  it('busca por id e falha com UserNotFoundError', () => {
    const { service } = makeService();
    const user = service.createUser({ name: 'Ana', email: 'ana@dio.com' });
    expect(service.getUser(user.id)).toEqual(user);
    expect(() => service.getUser(idOf(99))).toThrow(UserNotFoundError);
  });

  it('deleta pelo id e libera o e-mail para novo cadastro', () => {
    const { service } = makeService();
    const user = service.createUser({ name: 'Ana', email: 'ana@dio.com' });
    service.deleteUser(user.id);
    expect(service.getAllUsers()).toEqual([]);
    expect(() => {
      service.deleteUser(user.id);
    }).toThrow(UserNotFoundError);
    expect(service.createUser({ name: 'Ana', email: 'ana@dio.com' }).id).toBe(idOf(2));
  });

  it('usa UUID e relógio reais quando não recebe dependências', () => {
    const service = new UserService({ repository: new InMemoryUserRepository() });
    const user = service.createUser({ name: 'Ana', email: 'ana@dio.com' });
    expect(user.id).toMatch(/^[0-9a-f-]{36}$/);
    expect(Number.isNaN(Date.parse(user.createdAt))).toBe(false);
  });
});

describe('InMemoryUserRepository', () => {
  it('aceita seed, congela os registros e ignora e-mail desconhecido', () => {
    const seed = {
      id: idOf(1),
      name: 'Ana',
      email: 'ana@dio.com',
      createdAt: FIXED_NOW.toISOString(),
    };
    const repository = new InMemoryUserRepository([seed]);
    expect(repository.findByEmail('ana@dio.com')).toEqual(seed);
    expect(repository.findByEmail('nao@dio.com')).toBeUndefined();
    expect(Object.isFrozen(repository.findById(idOf(1)))).toBe(true);
    expect(repository.delete(idOf(2))).toBe(false);
  });
});
