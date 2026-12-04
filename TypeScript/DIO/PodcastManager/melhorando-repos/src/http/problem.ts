import {
  ConflictError,
  NotFoundError,
  ValidationError,
  type FieldIssue,
} from '../domain/errors.js';

/** Erro já com status HTTP, para falhas do próprio protocolo (404 de rota, 405, 413, 415). */
export class HttpError extends Error {
  override readonly name = 'HttpError';

  constructor(
    readonly status: number,
    readonly title: string,
    readonly detail: string,
    readonly headers: Readonly<Record<string, string>> = {},
  ) {
    super(detail);
  }
}

/** Corpo RFC 9457 (Problem Details) mais os cabeçalhos extras da resposta. */
export interface Problem {
  readonly status: number;
  readonly title: string;
  readonly detail: string;
  readonly errors?: readonly FieldIssue[];
  readonly headers: Readonly<Record<string, string>>;
}

/** Converte qualquer erro em Problem Details. Erros inesperados viram 500 sem vazar detalhes. */
export function toProblem(error: unknown): Problem {
  if (error instanceof HttpError) {
    const { status, title, detail, headers } = error;
    return { status, title, detail, headers };
  }
  if (error instanceof ValidationError) {
    return {
      status: 400,
      title: 'Dados inválidos',
      detail: 'Um ou mais campos não passaram na validação.',
      errors: error.issues,
      headers: {},
    };
  }
  if (error instanceof NotFoundError) {
    return { status: 404, title: 'Recurso não encontrado', detail: error.message, headers: {} };
  }
  if (error instanceof ConflictError) {
    return { status: 409, title: 'Conflito', detail: error.message, headers: {} };
  }
  return {
    status: 500,
    title: 'Erro interno',
    detail: 'Algo deu errado. Tente novamente mais tarde.',
    headers: {},
  };
}
