# Dio Bank (TypeScript) — DIO

Implementação do desafio de projeto **Construindo Uma App Simples de Banco Com TypeScript** (DIO), baseado no repositório oficial [`digitalinnovationone/desafio01-ts`](https://github.com/digitalinnovationone/desafio01-ts): back-end em Node.js e TypeScript para uma aplicação bancária.

## Estrutura

- [`DesafioDioBank/`](DesafioDioBank/) — **Primeira entrega (fiel ao desafio oficial):** mesma estrutura (`app.ts`, `DioAccount`, `PeopleAccount`, `CompanyAccount`) com `deposit`, `withdraw` e `getLoan` implementados, nova conta `BonusAccount` (+10 em cada depósito), todos os atributos privados, `name` e `accountNumber` `readonly` sem `setName`, instâncias de cada conta em `app.ts`, TypeScript 5 `strict`, `tsx` e 5 testes `node:test`. A regra de saque segue o texto oficial: saldo estritamente **maior** que o valor.

## Como executar e testar

```powershell
cd DesafioDioBank
npm install
npm run dev
npm test
```
