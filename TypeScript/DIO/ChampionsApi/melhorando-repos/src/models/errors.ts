/** Erro de regra de negócio com o status HTTP que o representa. */
export abstract class DomainError extends Error {
  abstract readonly status: number;
  abstract readonly title: string;
}

export class NotFoundError extends DomainError {
  readonly status = 404;
  readonly title = 'Recurso não encontrado';
}

export class ConflictError extends DomainError {
  readonly status = 409;
  readonly title = 'Conflito';
}

export class UnprocessableError extends DomainError {
  readonly status = 422;
  readonly title = 'Regra de negócio violada';
}
