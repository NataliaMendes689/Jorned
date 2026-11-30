import { describe, expect, it } from 'vitest';
import {
  AccountNotFoundError,
  InactiveAccountError,
  InsufficientFundsError,
  InvalidAccountDataError,
  InvalidDocumentError,
  SameAccountTransferError,
} from '../src/domain/errors.js';
import { Money } from '../src/domain/money.js';
import { FIXED_DATE, makeService, VALID_CNPJ, VALID_CPF } from './fixtures.js';

describe('BankService', () => {
  it('abre contas com números sequenciais e valida documento', async () => {
    const service = makeService();
    const a = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    const b = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    expect(b.accountNumber).toBe(a.accountNumber + 1);
    await expect(
      service.openAccount({ type: 'company', name: 'Empresa', document: '123' }),
    ).rejects.toThrow(InvalidDocumentError);
  });

  it('deposita, saca e registra data do relógio', async () => {
    const service = makeService();
    const { id } = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    await service.deposit(id, '100.00');
    const account = await service.withdraw(id, '25.50');
    expect(account.balance.toString()).toBe('74.50');
    const { entries } = await service.statement(id);
    expect(entries.every((e) => e.occurredAt.getTime() === FIXED_DATE.getTime())).toBe(true);
  });

  it('aplica a regra estrita quando configurada', async () => {
    const service = makeService({ withdrawalRule: 'strict' });
    const { id } = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    await service.deposit(id, '10');
    await expect(service.withdraw(id, '10')).rejects.toThrow(InsufficientFundsError);
  });

  it('empréstimo apenas para conta empresa e com política configurada', async () => {
    const service = makeService({ loanPolicy: { limit: Money.parse('100') } });
    const company = await service.openAccount({
      type: 'company',
      name: 'Empresa',
      document: VALID_CNPJ,
    });
    const person = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    expect((await service.loan(company.id, '100')).balance.toString()).toBe('100.00');
    await expect(service.loan(person.id, '10')).rejects.toThrow(InvalidAccountDataError);
  });

  it('conta bônus usa a política configurada', async () => {
    const service = makeService({ bonusPolicy: { bonusPerDeposit: Money.parse('5') } });
    const { id } = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    expect((await service.deposit(id, '100')).balance.toString()).toBe('105.00');
  });

  it('transfere entre contas e registra os dois lados', async () => {
    const service = makeService();
    const a = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    const b = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    await service.deposit(a.id, '50');
    await service.transfer(a.id, b.id, '20');
    expect(a.balance.toString()).toBe('30.00');
    expect(b.balance.toString()).toBe('20.00');
    expect(b.statement()[0]?.kind).toBe('TRANSFER_IN');
  });

  it('transferência para conta bloqueada não debita a origem', async () => {
    const service = makeService();
    const a = await service.openAccount({ type: 'people', name: 'Ana', document: VALID_CPF });
    const b = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    await service.deposit(a.id, '50');
    await service.changeStatus(b.id, 'blocked');
    await expect(service.transfer(a.id, b.id, '20')).rejects.toThrow(InactiveAccountError);
    expect(a.balance.toString()).toBe('50.00');
  });

  it('rejeita transferência para a mesma conta e conta inexistente', async () => {
    const service = makeService();
    const a = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    await expect(service.transfer(a.id, a.id, '1')).rejects.toThrow(SameAccountTransferError);
    await expect(service.deposit('nao-existe', '1')).rejects.toThrow(AccountNotFoundError);
  });

  it('bloqueia e reativa a conta', async () => {
    const service = makeService();
    const { id } = await service.openAccount({ type: 'bonus', name: 'Bruno' });
    expect((await service.changeStatus(id, 'blocked')).status).toBe('blocked');
    await expect(service.deposit(id, '1')).rejects.toThrow(InactiveAccountError);
    expect((await service.changeStatus(id, 'active')).status).toBe('active');
  });
});
