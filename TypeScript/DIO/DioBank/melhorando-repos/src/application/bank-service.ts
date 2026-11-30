import {
  BonusAccount,
  CompanyAccount,
  PeopleAccount,
  type Account,
  type LedgerEntry,
} from '../domain/account.js';
import { Cnpj, Cpf } from '../domain/documents.js';
import {
  AccountNotFoundError,
  InactiveAccountError,
  InvalidAccountDataError,
  SameAccountTransferError,
} from '../domain/errors.js';
import { Money } from '../domain/money.js';
import type { BonusPolicy, LoanPolicy, WithdrawalRule } from '../domain/policies.js';
import type { AccountRepository, Clock, IdGenerator } from './ports.js';

export type OpenAccountCommand =
  | { readonly type: 'people'; readonly name: string; readonly document: string }
  | { readonly type: 'company'; readonly name: string; readonly document: string }
  | { readonly type: 'bonus'; readonly name: string };

export interface StatementView {
  readonly account: Account;
  readonly entries: readonly LedgerEntry[];
}

export interface BankServiceOptions {
  readonly withdrawalRule?: WithdrawalRule;
  readonly loanPolicy?: LoanPolicy;
  readonly bonusPolicy?: BonusPolicy;
}

/** Casos de uso do Dio Bank: abrir conta, depositar, sacar, emprestar, transferir e extrato. */
export class BankService {
  constructor(
    private readonly accounts: AccountRepository,
    private readonly clock: Clock,
    private readonly ids: IdGenerator,
    private readonly options: BankServiceOptions = {},
  ) {}

  async openAccount(command: OpenAccountCommand): Promise<Account> {
    const props = {
      id: this.ids.next(),
      name: command.name,
      accountNumber: await this.accounts.nextAccountNumber(),
      ...(this.options.withdrawalRule ? { withdrawalRule: this.options.withdrawalRule } : {}),
    };
    const account = this.create(command, props);
    await this.accounts.save(account);
    return account;
  }

  async getAccount(id: string): Promise<Account> {
    const account = await this.accounts.findById(id);
    if (!account) {
      throw new AccountNotFoundError(id);
    }
    return account;
  }

  async deposit(id: string, amount: string): Promise<Account> {
    return this.mutate(id, (account) => {
      account.deposit(Money.positive(amount), this.clock.now());
    });
  }

  async withdraw(id: string, amount: string): Promise<Account> {
    return this.mutate(id, (account) => {
      account.withdraw(Money.positive(amount), this.clock.now());
    });
  }

  async loan(id: string, amount: string): Promise<Account> {
    return this.mutate(id, (account) => {
      if (!(account instanceof CompanyAccount)) {
        throw new InvalidAccountDataError('Empréstimo disponível apenas para conta empresa.');
      }
      account.getLoan(Money.positive(amount), this.clock.now());
    });
  }

  /** Transferência atômica em memória: valida ambas as contas antes de debitar. */
  async transfer(sourceId: string, targetId: string, amount: string): Promise<Account> {
    if (sourceId === targetId) {
      throw new SameAccountTransferError();
    }
    const value = Money.positive(amount);
    const source = await this.getAccount(sourceId);
    const target = await this.getAccount(targetId);
    const at = this.clock.now();
    if (!target.isActive) {
      throw new InactiveAccountError();
    }
    source.transferOut(value, at);
    target.transferIn(value, at);
    await this.accounts.save(source);
    await this.accounts.save(target);
    return source;
  }

  async changeStatus(id: string, status: 'active' | 'blocked'): Promise<Account> {
    return this.mutate(id, (account) => {
      if (status === 'active') {
        account.activate();
      } else {
        account.block();
      }
    });
  }

  async statement(id: string): Promise<StatementView> {
    const account = await this.getAccount(id);
    return { account, entries: account.statement() };
  }

  private async mutate(id: string, action: (account: Account) => void): Promise<Account> {
    const account = await this.getAccount(id);
    action(account);
    await this.accounts.save(account);
    return account;
  }

  private create(
    command: OpenAccountCommand,
    props: { id: string; name: string; accountNumber: number },
  ): Account {
    switch (command.type) {
      case 'people':
        return new PeopleAccount(props, Cpf.create(command.document));
      case 'company':
        return new CompanyAccount(props, Cnpj.create(command.document), this.options.loanPolicy);
      case 'bonus':
        return new BonusAccount(props, this.options.bonusPolicy);
    }
  }
}
