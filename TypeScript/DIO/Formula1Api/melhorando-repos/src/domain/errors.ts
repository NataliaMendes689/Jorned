/** Erro de regra de negócio, já com o status HTTP e o título do Problem Details. */
export class DomainError extends Error {
  constructor(
    readonly status: 404 | 409 | 422,
    readonly title: string,
    message: string,
  ) {
    super(message);
    this.name = 'DomainError';
  }
}

export const notFound = (what: string, id: number): DomainError =>
  new DomainError(404, 'Recurso não encontrado', `${what} ${id} não existe.`);

export const conflict = (message: string): DomainError => new DomainError(409, 'Conflito', message);

export const unprocessable = (message: string): DomainError =>
  new DomainError(422, 'Referência inválida', message);
