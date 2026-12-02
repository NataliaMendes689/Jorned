# Dio Bank API em camadas — `melhorando-repos`

Evolução da [primeira entrega](../DesafioApi/). A API continua em Express, a mesma base do curso, mas agora na versão 5 e organizada em camadas. Cada uma pode ser testada sozinha, e a aplicação inteira é testada por HTTP sem abrir porta.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> app["createApp()<br/>express.json 10kb"]
    app --> ctrl["UserController<br/>valida com zod"]
    ctrl --> svc["UserService<br/>regras e e-mail único"]
    svc --> port["UserRepository<br/>(interface)"]
    port --> mem["InMemoryUserRepository<br/>índice por id e por e-mail"]
    ctrl -. "ZodError / DomainError" .-> err["errorHandler<br/>RFC 9457"]
    err --> client
```

## Evoluções aplicadas

| Primeira entrega (`DesafioApi/`)                      | Versão avançada (`melhorando-repos/`)                                                                                                              |
| ----------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| `DELETE /user` com o e-mail no corpo                  | `DELETE /users/:id` responde `204`, com o id validado como UUID. Corpo em `DELETE` não tem semântica definida no HTTP e muitos proxies o descartam |
| Usuário sem id                                        | `id` gerado com `crypto.randomUUID()` e `createdAt` em ISO 8601, e `POST` devolve `201` com o cabeçalho `Location`                                 |
| Só confere se `name` e `email` existem                | Schema zod: nome de 2 a 80 caracteres, e-mail válido de até 254, campos extras recusados e uma mensagem por campo                                  |
| Mesmo e-mail pode ser cadastrado várias vezes         | E-mail normalizado (minúsculas e sem espaços) e único: o repetido responde `409`                                                                   |
| Erros em formatos diferentes (`{ message }`)          | Todos os erros no padrão RFC 9457, com `application/problem+json`: `400`, `404`, `409`, `413` e `500` sem vazar a mensagem interna                 |
| JSON malformado gera a página de erro HTML do Express | `JSON malformado` em `400` e corpo acima de 10 kB em `413`                                                                                         |
| Banco é um array global compartilhado entre testes    | Repositório atrás de uma interface, injetado no service, com id e relógio também injetáveis. Os testes são determinísticos                         |
| `server.listen` no mesmo arquivo das rotas            | `createApp()` separado do `server.ts`, que trata `SIGINT` e `SIGTERM`                                                                              |
| `x-powered-by: Express`                               | Cabeçalho removido, e `GET /health` para monitoramento                                                                                             |
| 11 testes Jest só com mocks                           | 31 testes Vitest: service, repositório, controller com mocks e integração HTTP com supertest, com 100% de cobertura exigida no CI                  |
| TypeScript 4.8 com CommonJS e sem lint                | TypeScript 5 com ESM, `noUncheckedIndexedAccess` e `exactOptionalPropertyTypes` além do `strict`, e ESLint `strictTypeChecked` + Prettier          |

## Rotas

| Método   | Rota         | Sucesso                  | Erros               |
| -------- | ------------ | ------------------------ | ------------------- |
| `GET`    | `/`          | `200`                    | —                   |
| `GET`    | `/health`    | `200 { "status": "ok" }` | —                   |
| `POST`   | `/users`     | `201` + `Location`       | `400`, `409`, `413` |
| `GET`    | `/users`     | `200`                    | —                   |
| `GET`    | `/users/:id` | `200`                    | `400`, `404`        |
| `DELETE` | `/users/:id` | `204`                    | `400`, `404`        |

Exemplo de erro de validação:

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "errors": [{ "field": "email", "message": "email é obrigatório" }]
}
```

## Como executar e testar

```powershell
npm ci
npm run dev                  # http://localhost:5000 (PORT muda a porta)
npm run lint                 # ESLint + Prettier
npm run typecheck
npm test                     # 31 testes, cobertura de 100%
npm run build; npm start     # versão compilada em dist/
```
