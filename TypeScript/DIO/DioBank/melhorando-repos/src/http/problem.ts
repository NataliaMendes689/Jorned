import type { FastifyReply, FastifyRequest } from 'fastify';
import { ZodError } from 'zod';
import { DomainError, type DomainErrorCode } from '../domain/errors.js';

const STATUS_BY_CODE: Record<DomainErrorCode, number> = {
  'invalid-amount': 422,
  'insufficient-funds': 422,
  'inactive-account': 409,
  'loan-limit-exceeded': 422,
  'invalid-document': 422,
  'invalid-account-data': 422,
  'same-account-transfer': 422,
  'account-not-found': 404,
};

const TITLE_BY_STATUS: Record<number, string> = {
  400: 'Requisição inválida',
  404: 'Recurso não encontrado',
  409: 'Conflito de estado',
  422: 'Regra de negócio violada',
  500: 'Erro interno',
};

export interface Problem {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  errors?: { path: string; message: string }[];
}

const send = (reply: FastifyReply, problem: Problem): FastifyReply =>
  reply.status(problem.status).type('application/problem+json').send(problem);

/** Converte qualquer erro em resposta RFC 9457 (application/problem+json). */
export const problemHandler = (
  error: unknown,
  request: FastifyRequest,
  reply: FastifyReply,
): FastifyReply => {
  const instance = request.url;
  if (error instanceof ZodError) {
    return send(reply, {
      type: 'https://dio-bank.example/problems/validation-error',
      title: 'Requisição inválida',
      status: 400,
      detail: 'Um ou mais campos são inválidos.',
      instance,
      errors: error.issues.map((issue) => ({
        path: issue.path.join('.'),
        message: issue.message,
      })),
    });
  }
  if (error instanceof DomainError) {
    const status = STATUS_BY_CODE[error.code];
    return send(reply, {
      type: `https://dio-bank.example/problems/${error.code}`,
      title: TITLE_BY_STATUS[status] ?? 'Erro',
      status,
      detail: error.message,
      instance,
    });
  }
  const status =
    typeof error === 'object' && error !== null && 'statusCode' in error
      ? Number(error.statusCode)
      : 500;
  if (status >= 400 && status < 500) {
    return send(reply, {
      type: 'about:blank',
      title: TITLE_BY_STATUS[status] ?? 'Requisição inválida',
      status,
      detail: error instanceof Error ? error.message : 'Requisição inválida.',
      instance,
    });
  }
  request.log.error(error);
  return send(reply, {
    type: 'about:blank',
    title: 'Erro interno',
    status: 500,
    detail: 'Erro inesperado.',
    instance,
  });
};
