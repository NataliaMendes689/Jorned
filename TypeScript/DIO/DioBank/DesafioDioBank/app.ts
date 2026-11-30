import { BonusAccount } from './class/BonusAccount'
import { CompanyAccount } from './class/CompanyAccount'
import { PeopleAccount } from './class/PeopleAccount'

const attempt = (label: string, action: () => void): void => {
  try {
    action()
  } catch (error) {
    console.log(`${label}: ${(error as Error).message}`)
  }
}

console.log('--- Conta pessoa física ---')
const peopleAccount: PeopleAccount = new PeopleAccount(1, 'Ana', 10)
peopleAccount.deposit(100)
peopleAccount.withdraw(40)
attempt('Saque de 60 com saldo 60', () => peopleAccount.withdraw(60))
peopleAccount.getBalance()
console.log(peopleAccount.getName(), peopleAccount.getAccountNumber(), peopleAccount.getDocId())

console.log('--- Conta empresa ---')
const companyAccount: CompanyAccount = new CompanyAccount('Padaria Exemplo', 20)
companyAccount.deposit(500)
companyAccount.getLoan(1000)
companyAccount.withdraw(200)
companyAccount.getBalance()
companyAccount.setStatus(false)
attempt('Empréstimo com conta inativa', () => companyAccount.getLoan(100))
attempt('Saque com conta inativa', () => companyAccount.withdraw(10))

console.log('--- Conta bônus ---')
const bonusAccount: BonusAccount = new BonusAccount('Bruno', 30)
bonusAccount.deposit(100)
bonusAccount.getBalance()
bonusAccount.withdraw(50)
bonusAccount.getBalance()
