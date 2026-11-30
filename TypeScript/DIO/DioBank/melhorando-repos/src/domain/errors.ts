/** Códigos estáveis de erro de domínio, usados pelo adaptador HTTP para montar o problem+json. */
export type DomainErrorCode =
  | 'invalid-amount'
  | 'insufficient-funds'
  | 'inactive-account'
  | 'loan-limit-exceeded'
  | 'invalid-document'
  | 'invalid-account-data'
  | 'same-account-transfer'
  | 'account-not-found';

/** Erro de regra de negócio com código tipado. */
export class DomainError extends Error {
  constructor(
    readonly code: DomainErrorCode,
    message: string,
  ) {
    super(message);
    this.name = 'DomainError';
  }
}

export class InvalidAmountError extends DomainError {
  constructor(message = 'O valor deve ser positivo e ter no máximo 2 casas decimais.') {
    super('invalid-amount', message);
  }
}

export class InsufficientFundsError extends DomainError {
  constructor() {
    super('insufficient-funds', 'Saldo insuficiente para a operação.');
  }
}

export class InactiveAccountError extends DomainError {
  constructor() {
    super('inactive-account', 'A conta está bloqueada.');
  }
}

export class LoanLimitExceededError extends DomainError {
  constructor(available: string) {
    super('loan-limit-exceeded', `Limite de empréstimo excedido. Disponível: ${available}.`);
  }
}

export class InvalidDocumentError extends DomainError {
  constructor(kind: 'CPF' | 'CNPJ') {
    super('invalid-document', `${kind} inválido.`);
  }
}

export class InvalidAccountDataError extends DomainError {
  constructor(message: string) {
    super('invalid-account-data', message);
  }
}

export class SameAccountTransferError extends DomainError {
  constructor() {
    super('same-account-transfer', 'Origem e destino da transferência devem ser diferentes.');
  }
}

export class AccountNotFoundError extends DomainError {
  constructor(id: string) {
    super('account-not-found', `Conta ${id} não encontrada.`);
  }
}
