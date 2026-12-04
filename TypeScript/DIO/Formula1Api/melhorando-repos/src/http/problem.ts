import type { FastifyError, FastifyReply, FastifyRequest } from 'fastify';
import { DomainError } from '../domain/errors.js';

export interface ProblemDetails {
  type: string;
  title: string;
  status: number;
  detail?: string;
  errors?: { field: string; message: string }[];
}

/** Responde no formato RFC 9457 (Problem Details), com o content-type próprio. */
export function sendProblem(reply: FastifyReply, problem: ProblemDetails): FastifyReply {
  return reply.code(problem.status).type('application/problem+json').send(problem);
}

/** Converte qualquer erro em Problem Details sem vazar mensagens internas no 500. */
export function errorHandler(error: FastifyError, _request: FastifyRequest, reply: FastifyReply) {
  if (error instanceof DomainError) {
    return sendProblem(reply, {
      type: 'about:blank',
      title: error.title,
      status: error.status,
      detail: error.message,
    });
  }
  if (error.validation) {
    return sendProblem(reply, {
      type: 'about:blank',
      title: 'Dados inválidos',
      status: 400,
      errors: error.validation.map((issue) => ({
        field: `${String(error.validationContext)}${issue.instancePath.replaceAll('/', '.')}`,
        message: String(issue.message),
      })),
    });
  }
  const status = error.statusCode ?? 500;
  if (status >= 400 && status < 500) {
    return sendProblem(reply, {
      type: 'about:blank',
      title: 'Requisição inválida',
      status,
      detail: error.message,
    });
  }
  reply.log.error(error);
  return sendProblem(reply, { type: 'about:blank', title: 'Erro interno', status: 500 });
}

export function notFoundHandler(request: FastifyRequest, reply: FastifyReply) {
  return sendProblem(reply, {
    type: 'about:blank',
    title: 'Rota não encontrada',
    status: 404,
    detail: `${request.method} ${request.url} não existe.`,
  });
}
