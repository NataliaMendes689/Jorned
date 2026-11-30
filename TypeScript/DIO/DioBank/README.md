# Dio Bank (TypeScript) — DIO

![Dio Bank TypeScript](../../../docs/capas/24-dio-bank-typescript.png)

Implementação do desafio de projeto **Construindo Uma App Simples de Banco Com TypeScript** (DIO), baseado no repositório oficial [`digitalinnovationone/desafio01-ts`](https://github.com/digitalinnovationone/desafio01-ts): back-end em Node.js e TypeScript para uma aplicação bancária.

## Estrutura

- [`DesafioDioBank/`](DesafioDioBank/) — **Primeira entrega (fiel ao desafio oficial):** mesma estrutura (`app.ts`, `DioAccount`, `PeopleAccount`, `CompanyAccount`) com `deposit`, `withdraw` e `getLoan` implementados, nova conta `BonusAccount` (+10 em cada depósito), todos os atributos privados, `name` e `accountNumber` `readonly` sem `setName`, instâncias de cada conta em `app.ts`, TypeScript 5 `strict`, `tsx` e 5 testes `node:test`. A regra de saque segue o texto oficial: saldo estritamente **maior** que o valor.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em TypeScript 5:** camadas `domain` / `application` / `infrastructure` / `http`, `Money` em centavos inteiros, campos `#privados`, CPF e CNPJ validados, livro-razão imutável, política de empréstimo com limite, política de bônus configurável, regra de saque configurável (estrita ou saldo total), API REST com Fastify 5 + zod, OpenAPI/Swagger, erros RFC 9457, transferência e extrato, ESLint + Prettier e 61 testes Vitest com cobertura mínima.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
cd DesafioDioBank
npm install
npm run dev
npm test

# Versão avançada (Fastify + Vitest)
cd ..\melhorando-repos
npm ci
npm run lint; npm run typecheck; npm test
npm run dev   # http://localhost:3000/docs
```
