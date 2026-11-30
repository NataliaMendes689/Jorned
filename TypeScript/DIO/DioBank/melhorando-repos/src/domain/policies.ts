import { Money } from './money.js';

/**
 * Regra de saque.
 * - `strict`: regra literal do desafio, saldo deve ser MAIOR que o valor.
 * - `allow-full-balance`: permite sacar todo o saldo (padrão desta versão, escolha deliberada).
 */
export type WithdrawalRule = 'strict' | 'allow-full-balance';

export const canWithdraw = (rule: WithdrawalRule, balance: Money, amount: Money): boolean =>
  rule === 'strict' ? balance.greaterThan(amount) : balance.greaterThanOrEqual(amount);

/** Política de empréstimo de conta empresa: soma dos empréstimos limitada. */
export interface LoanPolicy {
  readonly limit: Money;
}

/** Política de bônus: valor extra creditado a cada depósito. */
export interface BonusPolicy {
  readonly bonusPerDeposit: Money;
}

export const DEFAULT_LOAN_POLICY: LoanPolicy = Object.freeze({ limit: Money.parse('10000.00') });
export const DEFAULT_BONUS_POLICY: BonusPolicy = Object.freeze({
  bonusPerDeposit: Money.parse('10.00'),
});
