import assert from 'node:assert/strict'
import { test } from 'node:test'
import { BonusAccount } from '../class/BonusAccount'
import { CompanyAccount } from '../class/CompanyAccount'
import { PeopleAccount } from '../class/PeopleAccount'

test('depósito e saque alteram o saldo', () => {
  const account = new PeopleAccount(1, 'Ana', 10)
  account.deposit(100)
  account.withdraw(30)
  assert.equal(account.getBalance(), 70)
})

test('saque exige saldo estritamente maior que o valor', () => {
  const account = new PeopleAccount(1, 'Ana', 10)
  account.deposit(50)
  assert.throws(() => account.withdraw(50), /Saldo insuficiente/)
})

test('conta inativa não saca nem pega empréstimo', () => {
  const account = new CompanyAccount('Empresa', 20)
  account.deposit(100)
  account.setStatus(false)
  assert.throws(() => account.withdraw(10), /Conta inválida/)
  assert.throws(() => account.getLoan(10), /Conta inválida/)
})

test('empréstimo acresce o saldo', () => {
  const account = new CompanyAccount('Empresa', 20)
  account.getLoan(1000)
  assert.equal(account.getBalance(), 1000)
})

test('conta bônus deposita 10 a mais', () => {
  const account = new BonusAccount('Bruno', 30)
  account.deposit(100)
  assert.equal(account.getBalance(), 110)
})
