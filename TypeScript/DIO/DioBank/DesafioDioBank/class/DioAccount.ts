/** Conta base do Dio Bank: todos os atributos são privados e name/accountNumber são imutáveis. */
export abstract class DioAccount {
  private readonly name: string
  private readonly accountNumber: number
  private balance: number = 0
  private status: boolean = true

  constructor(name: string, accountNumber: number) {
    this.name = name
    this.accountNumber = accountNumber
  }

  getName = (): string => {
    return this.name
  }

  getAccountNumber = (): number => {
    return this.accountNumber
  }

  getStatus = (): boolean => {
    return this.status
  }

  /** Bloqueia ou reativa a conta (usado para demonstrar as regras de status). */
  setStatus = (status: boolean): void => {
    this.status = status
  }

  deposit(value: number): void {
    this.validateStatus()
    this.validateValue(value)
    this.balance += value
    console.log(`Voce depositou R$ ${value.toFixed(2)}`)
  }

  /** Regra oficial: apenas contas ativas com saldo MAIOR que o valor solicitado podem sacar. */
  withdraw = (value: number): void => {
    this.validateStatus()
    this.validateValue(value)
    if (this.balance <= value) {
      throw new Error('Saldo insuficiente')
    }
    this.balance -= value
    console.log(`Voce sacou R$ ${value.toFixed(2)}`)
  }

  getBalance = (): number => {
    console.log(`Saldo de ${this.name}: R$ ${this.balance.toFixed(2)}`)
    return this.balance
  }

  /** Crédito protegido para as subclasses (empréstimo e bônus) sem expor o saldo. */
  protected credit(value: number): void {
    this.balance += value
  }

  protected validateStatus = (): boolean => {
    if (this.status) {
      return this.status
    }

    throw new Error('Conta inválida')
  }

  protected validateValue = (value: number): void => {
    if (!Number.isFinite(value) || value <= 0) {
      throw new Error('Valor inválido')
    }
  }
}
