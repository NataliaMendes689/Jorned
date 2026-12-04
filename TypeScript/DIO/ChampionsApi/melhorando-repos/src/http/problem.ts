import type { ErrorRequestHandler, RequestHandler, Response } from 'express';
import { ZodError } from 'zod';
import { DomainError } from '../models/errors.js';

export interface Problem {
  type: string;
  title: string;
  status: number;
  detail?: string;
  errors?: { field: string; message: string }[];
}

/** Responde no formato RFC 9457 (Problem Details), com o content-type próprio. */
export function sendProblem(response: Response, problem: Problem): void {
  response.status(problem.status).type('application/problem+json').json(problem);
}

export function validationProblem(error: ZodError): Problem {
  return {
    type: 'about:blank',
    title: 'Dados inválidos',
    status: 400,
    errors: error.issues.map((issue) => ({
      field: issue.path.join('.') || '(corpo)',
      message: issue.message,
    })),
  };
}

export const notFoundHandler: RequestHandler = (request, response) => {
  sendProblem(response, {
    type: 'about:blank',
    title: 'Rota não encontrada',
    status: 404,
    detail: `${request.method} ${request.path} não existe.`,
  });
};

export const errorHandler: ErrorRequestHandler = (error: unknown, _request, response, _next) => {
  if (error instanceof ZodError) {
    sendProblem(response, validationProblem(error));
    return;
  }
  if (error instanceof DomainError) {
    sendProblem(response, {
      type: 'about:blank',
      title: error.title,
      status: error.status,
      detail: error.message,
    });
    return;
  }
  if (isBodyParserError(error)) {
    sendProblem(response, {
      type: 'about:blank',
      title: error.status === 413 ? 'Corpo grande demais' : 'JSON malformado',
      status: error.status,
    });
    return;
  }
  sendProblem(response, { type: 'about:blank', title: 'Erro interno', status: 500 });
};

function isBodyParserError(error: unknown): error is { status: 400 | 413; type: string } {
  return (
    typeof error === 'object' &&
    error !== null &&
    'type' in error &&
    (error.type === 'entity.parse.failed' || error.type === 'entity.too.large')
  );
}
