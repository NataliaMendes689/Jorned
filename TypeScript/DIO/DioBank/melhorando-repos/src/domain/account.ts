import type { Cnpj, Cpf } from './documents.js';
import {
  InactiveAccountError,
  InsufficientFundsError,
  InvalidAccountDataError,
  LoanLimitExceededError,
} from './errors.js';
import { Money } from './money.js';
import {
  canWithdraw,
  DEFAULT_BONUS_POLICY,
  DEFAULT_LOAN_POLICY,
  type BonusPolicy,
  type LoanPolicy,
  type WithdrawalRule,
} from './policies.js';

export type AccountType = 'people' | 'company' | 'bonus';
export type AccountStatus = 'active' | 'blocked';
export type EntryKind =
  'DEPOSIT' | 'BONUS' | 'WITHDRAWAL' | 'LOAN' | 'TRANSFER_IN' | 'TRANSFER_OUT';

/** Lançamento imutável do extrato. */
export interface LedgerEntry {
  readonly kind: EntryKind;
  readonly amount: Money;
  readonly balanceAfter: Money;
  readonly occurredAt: Date;
}

export interface AccountProps {
  readonly id: string;
  readonly name: string;
  readonly accountNumber: number;
  readonly withdrawalRule?: WithdrawalRule;
}

/** Agregado base: atributos privados (#), nome e número imutáveis, saldo derivado do livro-razão. */
export abstract class Account {
  abstract readonly type: AccountType;
  readonly id: string;
  readonly name: string;
  readonly accountNumber: number;
  readonly withdrawalRule: WithdrawalRule;
  #balance: Money = Money.ZERO;
  #status: AccountStatus = 'active';
  readonly #entries: LedgerEntry[] = [];

  protected constructor(props: AccountProps) {
    const name = props.name.trim();
    if (name.length < 2 || name.length > 100) {
      throw new InvalidAccountDataError('O nome deve ter entre 2 e 100 caracteres.');
    }
    if (!Number.isSafeInteger(props.accountNumber) || props.accountNumber <= 0) {
      throw new InvalidAccountDataError('Número de conta inválido.');
    }
    this.id = props.id;
    this.name = name;
    this.accountNumber = props.accountNumber;
    this.withdrawalRule = props.withdrawalRule ?? 'allow-full-balance';
    Object.defineProperty(this, 'name', { writable: false, configurable: false });
    Object.defineProperty(this, 'accountNumber', { writable: false, configurable: false });
  }

  get balance(): Money {
    return this.#balance;
  }

  get status(): AccountStatus {
    return this.#status;
  }

  get isActive(): boolean {
    return this.#status === 'active';
  }

  /** Cópia congelada do extrato; alterações externas não afetam a conta. */
  statement(): readonly LedgerEntry[] {
    return Object.freeze([...this.#entries]);
  }

  block(): void {
    this.#status = 'blocked';
  }

  activate(): void {
    this.#status = 'active';
  }

  deposit(amount: Money, at: Date): void {
    this.ensureActive();
    this.record('DEPOSIT', amount, at);
  }

  withdraw(amount: Money, at: Date): void {
    this.debit('WITHDRAWAL', amount, at);
  }

  /** Débito da origem de uma transferência, com as mesmas regras do saque. */
  transferOut(amount: Money, at: Date): void {
    this.debit('TRANSFER_OUT', amount, at);
  }

  /** Crédito de transferência: não aplica bônus de depósito. */
  transferIn(amount: Money, at: Date): void {
    this.ensureActive();
    this.record('TRANSFER_IN', amount, at);
  }

  protected ensureActive(): void {
    if (!this.isActive) {
      throw new InactiveAccountError();
    }
  }

  protected record(kind: EntryKind, amount: Money, at: Date): void {
    const isDebit = kind === 'WITHDRAWAL' || kind === 'TRANSFER_OUT';
    this.#balance = isDebit ? this.#balance.subtract(amount) : this.#balance.add(amount);
    this.#entries.push(
      Object.freeze({ kind, amount, balanceAfter: this.#balance, occurredAt: new Date(at) }),
    );
  }

  private debit(kind: 'WITHDRAWAL' | 'TRANSFER_OUT', amount: Money, at: Date): void {
    this.ensureActive();
    if (!canWithdraw(this.withdrawalRule, this.#balance, amount)) {
      throw new InsufficientFundsError();
    }
    this.record(kind, amount, at);
  }
}

export class PeopleAccount extends Account {
  readonly type = 'people';

  constructor(
    props: AccountProps,
    readonly cpf: Cpf,
  ) {
    super(props);
  }
}

export class CompanyAccount extends Account {
  readonly type = 'company';
  #loaned: Money = Money.ZERO;

  constructor(
    props: AccountProps,
    readonly cnpj: Cnpj,
    readonly loanPolicy: LoanPolicy = DEFAULT_LOAN_POLICY,
  ) {
    super(props);
  }

  get loaned(): Money {
    return this.#loaned;
  }

  get availableCredit(): Money {
    return this.loanPolicy.limit.subtract(this.#loaned);
  }

  /** Empréstimo: apenas conta ativa e dentro do limite da política. */
  getLoan(amount: Money, at: Date): void {
    this.ensureActive();
    if (amount.greaterThan(this.availableCredit)) {
      throw new LoanLimitExceededError(this.availableCredit.toString());
    }
    this.#loaned = this.#loaned.add(amount);
    this.record('LOAN', amount, at);
  }
}

export class BonusAccount extends Account {
  readonly type = 'bonus';

  constructor(
    props: AccountProps,
    readonly bonusPolicy: BonusPolicy = DEFAULT_BONUS_POLICY,
  ) {
    super(props);
  }

  /** Depósito com bônus: registra o depósito e o bônus como lançamentos separados. */
  override deposit(amount: Money, at: Date): void {
    super.deposit(amount, at);
    if (!this.bonusPolicy.bonusPerDeposit.isZero()) {
      this.record('BONUS', this.bonusPolicy.bonusPerDeposit, at);
    }
  }
}
