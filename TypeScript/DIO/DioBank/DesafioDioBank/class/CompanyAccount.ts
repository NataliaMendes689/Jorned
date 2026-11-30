import { DioAccount } from './DioAccount'

export class CompanyAccount extends DioAccount {
  constructor(name: string, accountNumber: number) {
    super(name, accountNumber)
  }

  /** Empréstimo: apenas contas ativas; o saldo é acrescido do valor emprestado. */
  getLoan = (value: number): void => {
    this.validateStatus()
    this.validateValue(value)
    this.credit(value)
    console.log(`Voce pegou um empréstimo de R$ ${value.toFixed(2)}`)
  }
}
