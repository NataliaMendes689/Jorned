# Dio Bank (TypeScript 5) — `melhorando-repos`

Evolução profissional da [primeira entrega](../DesafioDioBank/): arquitetura em camadas (**domain / application / infrastructure / http**), dinheiro em **centavos inteiros**, CPF e CNPJ validados, livro-razão imutável, API REST com **Fastify 5 + zod**, OpenAPI/Swagger, erros **RFC 9457** e 61 testes com **Vitest**.

```mermaid
flowchart LR
    Client["Cliente HTTP"] --> HTTP["http<br/>Fastify, zod, problem+json, OpenAPI"]
    HTTP --> App["application<br/>BankService (casos de uso), ports"]
    App --> Domain["domain<br/>Money, Account, PeopleAccount, CompanyAccount, BonusAccount, Cpf, Cnpj, políticas"]
    Infra["infrastructure<br/>repositório em memória, relógio, UUID"] -.implementa ports.-> App
```

## Evoluções aplicadas

| Primeira entrega (`DesafioDioBank/`)     | Versão avançada (`melhorando-repos/`)                                                                            |
| ---------------------------------------- | ---------------------------------------------------------------------------------------------------------------- |
| Saldo em `number` (ponto flutuante)      | `Money` imutável em centavos inteiros; entrada como texto decimal (`"10.50"`), `0.10 + 0.20 = 0.30`              |
| Atributos `private` do TypeScript        | Campos `#privados` do JavaScript, `name`/`accountNumber` `readonly` e não graváveis em tempo de execução         |
| `doc_id` numérico sem validação          | Value objects `Cpf` e `Cnpj` com dígitos verificadores                                                           |
| Saldo alterado sem histórico             | Livro-razão com lançamentos congelados (`DEPOSIT`, `BONUS`, `WITHDRAWAL`, `LOAN`, `TRANSFER_IN`, `TRANSFER_OUT`) |
| Saque só com saldo **maior** que o valor | Regra configurável: `strict` (regra literal do desafio) ou `allow-full-balance` (padrão, permite zerar a conta)  |
| Empréstimo sem limite                    | `LoanPolicy` com limite acumulado (padrão R$ 10.000,00)                                                          |
| `+10` fixo no depósito                   | `BonusPolicy` configurável, bônus registrado como lançamento separado                                            |
| `Error` genérico                         | Erros de domínio tipados com código estável, mapeados para `application/problem+json`                            |
| Script de console                        | API REST com zod, OpenAPI em `/openapi.json`, Swagger UI em `/docs`, `GET /health`                               |
| 5 testes `node:test`                     | 61 testes Vitest, cobertura mínima de 90% (domínio 95%), ESLint `strictTypeChecked` e Prettier                   |

### Por que permitir sacar todo o saldo?

O desafio diz "saldo **maior** que o valor solicitado", o que impede zerar a conta. A primeira entrega segue isso literalmente. Aqui o padrão é `allow-full-balance`, porque sacar exatamente o saldo disponível é o comportamento esperado de uma conta real; a regra estrita continua disponível (`withdrawalRule: 'strict'`) e coberta por testes.

## Endpoints

| Método  | Rota                        | Descrição                                              |
| ------- | --------------------------- | ------------------------------------------------------ |
| `POST`  | `/accounts`                 | Abre conta `people` (CPF), `company` (CNPJ) ou `bonus` |
| `GET`   | `/accounts/:id`             | Consulta conta e saldo                                 |
| `POST`  | `/accounts/:id/deposits`    | Depósito (`{"amount":"100.00"}`)                       |
| `POST`  | `/accounts/:id/withdrawals` | Saque                                                  |
| `POST`  | `/accounts/:id/loans`       | Empréstimo (apenas conta empresa)                      |
| `POST`  | `/accounts/:id/transfers`   | Transferência (`targetAccountId`, `amount`)            |
| `PATCH` | `/accounts/:id/status`      | Bloqueia ou reativa (`active` / `blocked`)             |
| `GET`   | `/accounts/:id/statement`   | Extrato com saldo após cada lançamento                 |

Códigos: `201` criação, `400` validação zod, `404` conta inexistente, `409` conta bloqueada, `422` regra de negócio (saldo insuficiente, limite, documento inválido).

## Testes

| Arquivo               | Testes | Cobertura                                                                                                                                            |
| --------------------- | ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| `domain.test.ts`      | 38     | `Money`, CPF/CNPJ, regra estrita x padrão, conta bloqueada, bônus, limite de empréstimo, imutabilidade com `@ts-expect-error` e em tempo de execução |
| `application.test.ts` | 9      | casos de uso, políticas configuradas, transferência sem débito parcial                                                                               |
| `http.test.ts`        | 14     | `fastify.inject`: status, formato problem+json, validação, OpenAPI e health                                                                          |

## Como executar e testar

```powershell
npm ci
npm run lint
npm run typecheck
npm test
npm run dev   # http://localhost:3000/docs
```
