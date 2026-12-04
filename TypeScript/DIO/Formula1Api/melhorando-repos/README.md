# Fórmula 1 API em camadas — `melhorando-repos`

Evolução da [primeira entrega](../DesafioFormula1/). Continua em Fastify, mas agora com CRUD completo, schemas TypeBox que validam a entrada, serializam a saída e geram o OpenAPI, e regras de integridade num service testável sozinho.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> app["buildApp()<br/>CORS, bodyLimit 10 kB"]
    app --> schema["Schemas TypeBox<br/>params, query, body, resposta"]
    schema --> svc["ChampionshipService<br/>integridade"]
    svc --> port["Repository&lt;T&gt;<br/>(interface)"]
    port --> mem["InMemoryRepository<br/>dados fictícios"]
    app -. "validação / DomainError" .-> err["errorHandler<br/>RFC 9457"]
    app --> oas["/openapi.json<br/>@fastify/swagger"]
```

## Evoluções aplicadas

- **CRUD completo:** `POST`, `PUT` e `DELETE` em `/teams` e `/drivers`, com `201` + `Location` e `204` sem corpo.
- **Validação por JSON Schema (TypeBox):** nomes de 2 a 60 caracteres, `carNumber` de 1 a 99, ids inteiros positivos e campos extras recusados.
- **Paginação e filtros:** `page`, `limit` (até 50), `search` sem diferenciar acentos e `teamId` em `/drivers`. A resposta traz `data`, `page`, `limit` e `total`.
- **Integridade:**
  - piloto com equipe inexistente responde `422`;
  - número de carro repetido responde `409`;
  - nome de equipe repetido responde `409`;
  - equipe com pilotos não pode ser removida (`409`).
- **Erros RFC 9457** com `application/problem+json`: `400` (com erro por campo), `404`, `409`, `413`, `422` e `500` sem vazar a mensagem interna.
- **Repositório injetável:** o service depende da interface `Repository<T>`; os testes injetam repositórios próprios, inclusive um que falha.
- **OpenAPI 3** gerado pelo `@fastify/swagger` a partir dos mesmos schemas, em `/openapi.json`.
- **Piloto referencia equipe por `teamId`**, em vez do nome solto da primeira entrega.
- **Qualidade:** TypeScript com ESM, `noUncheckedIndexedAccess` e `exactOptionalPropertyTypes`, ESLint `strictTypeChecked` + Prettier.
- **25 testes Vitest** (10 de service e repositório, 15 HTTP com `fastify.inject`, sem abrir porta) com 100% de cobertura exigida.

## Rotas

| Método   | Rota            | Sucesso            | Erros                      |
| -------- | --------------- | ------------------ | -------------------------- |
| `GET`    | `/health`       | `200`              | —                          |
| `GET`    | `/openapi.json` | `200`              | —                          |
| `GET`    | `/teams`        | `200` paginado     | `400`                      |
| `POST`   | `/teams`        | `201` + `Location` | `400`, `409`, `413`        |
| `GET`    | `/teams/:id`    | `200`              | `400`, `404`               |
| `PUT`    | `/teams/:id`    | `200`              | `400`, `404`, `409`        |
| `DELETE` | `/teams/:id`    | `204`              | `400`, `404`, `409`        |
| `GET`    | `/drivers`      | `200` paginado     | `400`                      |
| `POST`   | `/drivers`      | `201` + `Location` | `400`, `409`, `422`        |
| `GET`    | `/drivers/:id`  | `200`              | `400`, `404`               |
| `PUT`    | `/drivers/:id`  | `200`              | `400`, `404`, `409`, `422` |
| `DELETE` | `/drivers/:id`  | `204`              | `400`, `404`               |

Exemplo de conflito:

```json
{
  "type": "about:blank",
  "title": "Conflito",
  "status": 409,
  "detail": "Equipe 1 tem 2 piloto(s) e não pode ser removida."
}
```

## Como executar e testar

```powershell
npm ci
npm run dev                  # http://localhost:3333 (PORT muda a porta)
npm run lint                 # ESLint + Prettier
npm run typecheck
npm test                     # 25 testes, cobertura de 100%
npm run build; npm start     # versão compilada em dist/
```
