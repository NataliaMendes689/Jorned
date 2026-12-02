export abstract class DomainError extends Error {
  abstract readonly status: number;
  abstract readonly title: string;
}

export class UserNotFoundError extends DomainError {
  readonly status = 404;
  readonly title = 'Usuário não encontrado';

  constructor(id: string) {
    super(`Não existe usuário com id ${id}.`);
  }
}

export class EmailAlreadyUsedError extends DomainError {
  readonly status = 409;
  readonly title = 'E-mail já cadastrado';

  constructor(email: string) {
    super(`Já existe um usuário com o e-mail ${email}.`);
  }
}
