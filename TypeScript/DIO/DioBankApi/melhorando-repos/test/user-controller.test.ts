import type { Request, Response } from 'express';
import { describe, expect, it, vi } from 'vitest';
import { ZodError } from 'zod';
import type { UserService } from '../src/application/user-service.js';
import { UserController } from '../src/http/user-controller.js';
import { idOf } from './fixtures.js';

/** Response falsa que registra status, corpo e cabeçalho Location. */
function makeResponse() {
  const state: { status?: number; json?: unknown; location?: string; ended?: boolean } = {};
  const response = {
    status: (code: number) => ((state.status = code), response),
    json: (body: unknown) => ((state.json = body), response),
    location: (url: string) => ((state.location = url), response),
    end: () => ((state.ended = true), response),
  };
  return { response: response as unknown as Response, state };
}

const asRequest = (partial: object) => partial as Request<{ id: string }>;

function makeController() {
  const service = {
    createUser: vi.fn(),
    getAllUsers: vi.fn(),
    getUser: vi.fn(),
    deleteUser: vi.fn(),
  };
  return { service, controller: new UserController(service as unknown as UserService) };
}

describe('UserController (unitário, service mockado)', () => {
  it('cria usuário: 201, Location e corpo vindo do service', () => {
    const { service, controller } = makeController();
    const user = { id: idOf(1), name: 'Nath', email: 'nath@test.com', createdAt: 'x' };
    service.createUser.mockReturnValue(user);
    const { response, state } = makeResponse();
    controller.createUser(asRequest({ body: { name: 'Nath', email: 'nath@test.com' } }), response);
    expect(service.createUser).toHaveBeenCalledWith({ name: 'Nath', email: 'nath@test.com' });
    expect(state).toMatchObject({ status: 201, location: `/users/${idOf(1)}`, json: user });
  });

  it.each([
    ['sem name', { email: 'nath@test.com' }, 'name'],
    ['sem email', { name: 'Nath' }, 'email'],
    ['email inválido', { name: 'Nath', email: 'nath' }, 'email'],
  ])('não cria usuário %s e não chama o service', (_case, body, field) => {
    const { service, controller } = makeController();
    const { response } = makeResponse();
    const call = () => {
      controller.createUser(asRequest({ body }), response);
    };
    expect(call).toThrow(ZodError);
    try {
      call();
    } catch (error) {
      expect((error as ZodError).issues[0]?.path).toEqual([field]);
    }
    expect(service.createUser).not.toHaveBeenCalled();
  });

  it('getAllUsers chama o service uma vez e devolve 200', () => {
    const { service, controller } = makeController();
    service.getAllUsers.mockReturnValue([]);
    const { response, state } = makeResponse();
    controller.getAllUsers(asRequest({}), response);
    expect(service.getAllUsers).toHaveBeenCalledTimes(1);
    expect(state).toMatchObject({ status: 200, json: [] });
  });

  it('deleteUser valida o id, chama o service e devolve 204', () => {
    const { service, controller } = makeController();
    const { response, state } = makeResponse();
    controller.deleteUser(asRequest({ params: { id: idOf(1) } }), response);
    expect(service.deleteUser).toHaveBeenCalledWith(idOf(1));
    expect(state).toMatchObject({ status: 204, ended: true });
  });

  it('deleteUser com id malformado não chega ao service', () => {
    const { service, controller } = makeController();
    const { response } = makeResponse();
    expect(() => {
      controller.deleteUser(asRequest({ params: { id: '1' } }), response);
    }).toThrow(ZodError);
    expect(service.deleteUser).not.toHaveBeenCalled();
  });
});
