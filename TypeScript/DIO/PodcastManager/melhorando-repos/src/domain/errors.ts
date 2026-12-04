/** Problema em um campo de entrada, devolvido no array `errors` do Problem Details. */
export interface FieldIssue {
  readonly field: string;
  readonly message: string;
}

/** Recurso inexistente (vira 404 na camada HTTP). */
export class NotFoundError extends Error {
  override readonly name = 'NotFoundError';
}

/** Conflito com o estado atual, como `videoId` repetido (vira 409). */
export class ConflictError extends Error {
  override readonly name = 'ConflictError';
}

/** Entrada inválida com a lista de campos problemáticos (vira 400). */
export class ValidationError extends Error {
  override readonly name = 'ValidationError';

  constructor(readonly issues: readonly FieldIssue[]) {
    super('Dados inválidos');
  }
}
