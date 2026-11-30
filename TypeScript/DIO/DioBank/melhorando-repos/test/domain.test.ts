import { describe, expect, it } from 'vitest';
import { BonusAccount, CompanyAccount, PeopleAccount } from '../src/domain/account.js';
import { Cnpj, Cpf } from '../src/domain/documents.js';
import {
  InactiveAccountError,
  InsufficientFundsError,
  InvalidAccountDataError,
  InvalidAmountError,
  InvalidDocumentError,
  LoanLimitExceededError,
} from '../src/domain/errors.js';
import { Money } from '../src/domain/money.js';
import type { WithdrawalRule } from '../src/domain/policies.js';
import { FIXED_DATE, VALID_CNPJ, VALID_CPF } from './fixtures.js';

const m = (value: string): Money => Money.parse(value);

const people = (rule?: WithdrawalRule): PeopleAccount =>
  new PeopleAccount(
    { id: 'p1', name: 'Ana Teste', accountNumber: 1, ...(rule ? { withdrawalRule: rule } : {}) },
    Cpf.create(VALID_CPF),
  );

const company = (limit = '1000.00'): CompanyAccount =>
  new CompanyAccount(
    { id: 'c1', name: 'Empresa Exemplo', accountNumber: 2 },
    Cnpj.create(VALID_CNPJ),
    {
      limit: m(limit),
    },
  );

describe('Money', () => {
  it('converte texto decimal para centavos inteiros', () => {
    expect(m('10.5').cents).toBe(1050);
    expect(m('0.07').cents).toBe(7);
    expect(m('100').toString()).toBe('100.00');
  });

  it('soma sem erro de ponto flutuante (0.10 + 0.20 = 0.30)', () => {
    expect(m('0.10').add(m('0.20')).toString()).toBe('0.30');
  });

  it('subtrai e rejeita resultado negativo', () => {
    expect(m('10.00').subtract(m('2.50')).toString()).toBe('7.50');
    expect(() => m('1.00').subtract(m('2.00'))).toThrow(InvalidAmountError);
  });

  it.each(['-1', '1.001', 'abc', '', '1e3', '1,50'])('rejeita formato inválido "%s"', (value) => {
    expect(() => Money.parse(value)).toThrow(InvalidAmountError);
  });

  it('positive rejeita zero', () => {
    expect(() => Money.positive('0.00')).toThrow(InvalidAmountError);
  });

  it('fromCents exige inteiro não negativo', () => {
    expect(() => Money.fromCents(1.5)).toThrow(InvalidAmountError);
    expect(() => Money.fromCents(-1)).toThrow(InvalidAmountError);
    expect(Money.fromCents(0)).toBe(Money.ZERO);
  });

  it('compara valores e serializa como texto', () => {
    expect(m('2').greaterThan(m('1'))).toBe(true);
    expect(m('2').greaterThanOrEqual(m('2'))).toBe(true);
    expect(m('2').equals(m('2.00'))).toBe(true);
    expect(JSON.stringify({ v: m('3.4') })).toBe('{"v":"3.40"}');
  });

  it('é imutável', () => {
    const value = m('1.00');
    expect(Object.isFrozen(value)).toBe(true);
  });
});

describe('CPF e CNPJ', () => {
  it('aceita CPF válido com ou sem máscara e formata', () => {
    expect(Cpf.create('52998224725').formatted()).toBe(VALID_CPF);
  });

  it.each(['529.982.247-24', '111.111.111-11', '123', '5299822472'])('rejeita CPF %s', (cpf) => {
    expect(() => Cpf.create(cpf)).toThrow(InvalidDocumentError);
  });

  it('aceita CNPJ válido e formata', () => {
    expect(Cnpj.create('11222333000181').formatted()).toBe(VALID_CNPJ);
  });

  it.each(['11.222.333/0001-80', '00.000.000/0000-00', '1122233300018'])(
    'rejeita CNPJ %s',
    (cnpj) => {
      expect(() => Cnpj.create(cnpj)).toThrow(InvalidDocumentError);
    },
  );
});

describe('Account', () => {
  it('depósito e saque alteram o saldo e geram lançamentos', () => {
    const account = people();
    account.deposit(m('100'), FIXED_DATE);
    account.withdraw(m('30'), FIXED_DATE);
    expect(account.balance.toString()).toBe('70.00');
    expect(account.statement().map((e) => e.kind)).toEqual(['DEPOSIT', 'WITHDRAWAL']);
    expect(account.statement()[1]?.balanceAfter.toString()).toBe('70.00');
  });

  it('regra estrita do desafio: não saca valor igual ao saldo', () => {
    const account = people('strict');
    account.deposit(m('50'), FIXED_DATE);
    expect(() => {
      account.withdraw(m('50'), FIXED_DATE);
    }).toThrow(InsufficientFundsError);
    account.withdraw(m('49.99'), FIXED_DATE);
    expect(account.balance.toString()).toBe('0.01');
  });

  it('regra padrão desta versão: permite sacar todo o saldo', () => {
    const account = people();
    account.deposit(m('50'), FIXED_DATE);
    account.withdraw(m('50'), FIXED_DATE);
    expect(account.balance.isZero()).toBe(true);
    expect(() => {
      account.withdraw(m('0.01'), FIXED_DATE);
    }).toThrow(InsufficientFundsError);
  });

  it('conta bloqueada não deposita nem saca; reativada volta a operar', () => {
    const account = people();
    account.deposit(m('10'), FIXED_DATE);
    account.block();
    expect(account.status).toBe('blocked');
    expect(() => {
      account.withdraw(m('1'), FIXED_DATE);
    }).toThrow(InactiveAccountError);
    expect(() => {
      account.deposit(m('1'), FIXED_DATE);
    }).toThrow(InactiveAccountError);
    expect(() => {
      account.transferIn(m('1'), FIXED_DATE);
    }).toThrow(InactiveAccountError);
    account.activate();
    account.withdraw(m('1'), FIXED_DATE);
    expect(account.balance.toString()).toBe('9.00');
  });

  it('valida nome e número da conta', () => {
    const cpf = Cpf.create(VALID_CPF);
    expect(() => new PeopleAccount({ id: 'x', name: ' A ', accountNumber: 1 }, cpf)).toThrow(
      InvalidAccountDataError,
    );
    expect(() => new PeopleAccount({ id: 'x', name: 'Ana', accountNumber: 0 }, cpf)).toThrow(
      InvalidAccountDataError,
    );
  });

  it('extrato é imutável e lançamentos são congelados', () => {
    const account = people();
    account.deposit(m('10'), FIXED_DATE);
    const statement = account.statement();
    expect(Object.isFrozen(statement)).toBe(true);
    expect(Object.isFrozen(statement[0])).toBe(true);
    expect(() => (statement as unknown as unknown[]).push({})).toThrow(TypeError);
    expect(account.statement()).toHaveLength(1);
  });

  it('name e accountNumber não podem ser alterados em tempo de execução', () => {
    const account = people();
    expect(() => {
      (account as unknown as { name: string }).name = 'Outro';
    }).toThrow(TypeError);
    expect(() => {
      (account as unknown as { accountNumber: number }).accountNumber = 99;
    }).toThrow(TypeError);
    expect(account.name).toBe('Ana Teste');
    expect(account.accountNumber).toBe(1);
  });

  it('name, accountNumber e saldo não podem ser alterados em tempo de compilação', () => {
    const account = people();
    const attempt = (): void => {
      // @ts-expect-error name é readonly
      account.name = 'Outro';
      // @ts-expect-error accountNumber é readonly
      account.accountNumber = 2;
      // @ts-expect-error balance só tem getter
      account.balance = Money.ZERO;
    };
    expect('setName' in account).toBe(false);
    expect(typeof attempt).toBe('function');
  });

  it('saldo privado não aparece como propriedade pública', () => {
    const account = people();
    expect(Object.keys(account)).not.toContain('balance');
    expect(JSON.stringify(Object.keys(account))).not.toMatch(/#/);
  });
});

describe('CompanyAccount', () => {
  it('empréstimo acresce o saldo e consome o limite', () => {
    const account = company();
    account.getLoan(m('400'), FIXED_DATE);
    expect(account.balance.toString()).toBe('400.00');
    expect(account.loaned.toString()).toBe('400.00');
    expect(account.availableCredit.toString()).toBe('600.00');
    expect(account.statement()[0]?.kind).toBe('LOAN');
  });

  it('empréstimo acima do limite é recusado', () => {
    const account = company('500.00');
    account.getLoan(m('500'), FIXED_DATE);
    expect(() => {
      account.getLoan(m('0.01'), FIXED_DATE);
    }).toThrow(LoanLimitExceededError);
  });

  it('conta bloqueada não pega empréstimo', () => {
    const account = company();
    account.block();
    expect(() => {
      account.getLoan(m('10'), FIXED_DATE);
    }).toThrow(InactiveAccountError);
  });

  it('usa política padrão quando não informada', () => {
    const account = new CompanyAccount(
      { id: 'c2', name: 'Outra Empresa', accountNumber: 3 },
      Cnpj.create(VALID_CNPJ),
    );
    expect(account.availableCredit.toString()).toBe('10000.00');
  });
});

describe('BonusAccount', () => {
  it('depósito de 100 resulta em 110 com lançamento de bônus separado', () => {
    const account = new BonusAccount({ id: 'b1', name: 'Bruno', accountNumber: 4 });
    account.deposit(m('100'), FIXED_DATE);
    expect(account.balance.toString()).toBe('110.00');
    expect(account.statement().map((e) => `${e.kind}:${e.amount.toString()}`)).toEqual([
      'DEPOSIT:100.00',
      'BONUS:10.00',
    ]);
  });

  it('bônus é configurável e zero desativa o lançamento', () => {
    const custom = new BonusAccount(
      { id: 'b2', name: 'Bia', accountNumber: 5 },
      { bonusPerDeposit: m('2.50') },
    );
    custom.deposit(m('10'), FIXED_DATE);
    expect(custom.balance.toString()).toBe('12.50');
    const none = new BonusAccount(
      { id: 'b3', name: 'Beto', accountNumber: 6 },
      { bonusPerDeposit: Money.ZERO },
    );
    none.deposit(m('10'), FIXED_DATE);
    expect(none.statement()).toHaveLength(1);
  });

  it('transferência recebida não gera bônus', () => {
    const account = new BonusAccount({ id: 'b4', name: 'Bela', accountNumber: 7 });
    account.transferIn(m('100'), FIXED_DATE);
    expect(account.balance.toString()).toBe('100.00');
  });
});
