# Fórmula 1 API com Node.js e Fastify — DIO

![Fórmula 1 API](../../../docs/capas/59-formula1-api.png)

Resolução do desafio **API da Fórmula 1 com Node.js e Fastify** da DIO: uma API leve para aplicações web e móveis, baseada no projeto do expert [`digitalinnovationone/node-formula-1`](https://github.com/digitalinnovationone/node-formula-1).

> O repositório do expert não traz arquivo `LICENSE` (o `package.json` diz ISC). Por isso o código aqui foi reescrito do zero, seguindo as mesmas rotas e ferramentas, sem copiar arquivos. Todas as equipes e pilotos são fictícios.

## Desafio proposto

- [x] **Node.js + Fastify** com TypeScript `strict`.
- [x] **API leve e minimalista**, com dados em memória e respostas rápidas.
- [x] **Rotas da referência:** `GET /teams`, `GET /drivers` e `GET /drivers/:id` com `404` para piloto inexistente.
- [x] **CORS** liberado com `@fastify/cors`, para consumo por apps web e móveis.
- [x] **Scripts da referência:** `tsx` em desenvolvimento e `tsup` para gerar o `dist`.
- [x] **Operações CRUD básicas** de equipes e pilotos (evolução).
- [x] **README** com o passo a passo e links úteis.

## Passo a passo

1. Projeto Node com TypeScript, `tsx` para rodar o `.ts` direto e `tsup` para empacotar.
2. Servidor Fastify com logger e registro do plugin `@fastify/cors`.
3. Listas de equipes e pilotos em memória.
4. Rotas `GET` tipadas, com parâmetro `:id` convertido para número e `404` quando não acha.
5. Porta lida de `.env` (`--env-file`), sem dependência extra.
6. Na evolução: schemas TypeBox, CRUD completo, regras de integridade, erros RFC 9457, OpenAPI e testes.

## Estrutura

- [`DesafioFormula1/`](DesafioFormula1/): **primeira entrega, fiel à referência.**
  - `src/app.ts` monta o Fastify com CORS e as três rotas; `src/server.ts` só escuta a porta.
  - Seis equipes e quatro pilotos fictícios em `src/data.ts`.
  - Scripts `start:dev`, `start:watch`, `dist` e `start:dist`, como no original.
  - `npm test` compila e roda um teste de fumaça que sobe o `dist/server.js` numa porta livre e faz **5 verificações**: as três rotas, o `404` e o CORS.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.**
  - CRUD completo de `/teams` e `/drivers` com validação por JSON Schema (TypeBox).
  - Paginação (`page`, `limit`), busca sem acento e filtro de pilotos por equipe.
  - Integridade: piloto aponta para equipe existente, número de carro único e equipe com pilotos não pode ser removida.
  - Erros RFC 9457, repositório injetável e documento OpenAPI em `/openapi.json`.
  - **25 testes Vitest** com `fastify.inject` e **100% de cobertura** de linhas, branches, funções e statements.
  - Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioFormula1
npm ci
npm run start:dev    # http://localhost:3333
npm test             # build + 5 verificações de fumaça

cd ../melhorando-repos
npm ci
npm run dev          # http://localhost:3333 (PORT muda a porta)
npm run lint; npm run typecheck
npm test             # 25 testes, cobertura de 100%
npm run build; npm start
```

## Links úteis

- [Documentação do Fastify](https://fastify.dev/docs/latest/)
- [`@fastify/cors`](https://github.com/fastify/fastify-cors) e [`@fastify/swagger`](https://github.com/fastify/fastify-swagger)
- [TypeBox](https://github.com/sinclairzx81/typebox) e [type provider do Fastify](https://github.com/fastify/fastify-type-provider-typebox)
- [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457)
- [tsx](https://tsx.is/) e [tsup](https://tsup.egoist.dev/)
