import { DioAccount } from './DioAccount'

/** Novo tipo de conta sem atributos extras: cada depósito recebe 10 a mais. */
export class BonusAccount extends DioAccount {
  constructor(name: string, accountNumber: number) {
    super(name, accountNumber)
  }

  override deposit(value: number): void {
    super.deposit(value + 10)
  }
}
