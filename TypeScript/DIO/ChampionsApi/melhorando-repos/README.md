# Champions API em camadas — `melhorando-repos`

Evolução da [primeira entrega](../DesafioChampionsApi/). Continua em Express com as mesmas camadas (`routes` → `controllers` → `services` → `repositories` → `models`), mas o repositório é injetado no service: memória nos testes e arquivo JSON em produção.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> app["createApp()<br/>CORS, express.json 10kb"]
    app --> routes["routes.ts<br/>/api"]
    routes --> ctrl["PlayersController / ClubsController<br/>validação zod"]
    ctrl --> svc["LeagueService<br/>regras, filtros, fila de escrita"]
    svc --> port["LeagueRepository<br/>(interface)"]
    port --> mem["InMemoryLeagueRepository<br/>(testes)"]
    port --> file["JsonFileLeagueRepository<br/>escrita atômica"]
    ctrl -. "ZodError / DomainError" .-> err["errorHandler<br/>RFC 9457"]
    err --> client
```

## O que mudou

| Primeira entrega                          | Esta versão                                                                                                                                         |
| ----------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| Confere só se os campos existem           | Schemas zod: textos de 2 a 80 caracteres, posição numa lista fechada, atributos inteiros de 0 a 99, campos extras recusados, uma mensagem por campo |
| Jogador guarda o nome do clube como texto | Jogador aponta para `clubId`, e o clube precisa existir (`422` se não existir)                                                                      |
| `GET /api/players` devolve tudo           | Filtros `club`, `position` e `nationality` (sem diferenciar acento e caixa) e paginação `page`/`limit`                                              |
| Clubes só leitura                         | `POST /api/clubs` (nome único, `409`) e `DELETE /api/clubs/:id` (`409` se o clube ainda tem jogadores)                                              |
| `PATCH` exige os sete atributos           | `PATCH` aceita só os atributos que mudam                                                                                                            |
| Jogadores somem ao reiniciar              | Liga gravada em `data/league.json` com escrita atômica (temporário + `rename`) e fila que serializa escritas                                        |
| Erros `{ message }`                       | RFC 9457 com `application/problem+json`: `400`, `404`, `409`, `413`, `422` e `500` sem vazar detalhes                                               |
| Teste de fumaça                           | 43 testes Vitest (service, repositório em arquivo e integração com supertest) e 100% de cobertura exigida                                           |
| Sem lint                                  | ESLint `strictTypeChecked` + Prettier, TypeScript com `exactOptionalPropertyTypes` e ESM                                                            |

## Estrutura

- `src/server.ts`: lê `PORT` e `DATA_FILE` (padrão `data/league.json`) e abre a porta.
- `src/app.ts`: CORS, limite de 10 kB no corpo, `/health`, prefixo `/api` e tratadores de erro.
- `src/routes.ts`: as oito rotas.
- `src/controllers/`: `PlayersController` e `ClubsController`.
- `src/services/league-service.ts`: regras, filtros e paginação.
- `src/repositories/`: interface `LeagueRepository`, implementações em memória e em arquivo, e dados iniciais fictícios em `seed.ts`.
- `src/models/`: `Player`, `Club`, `Statistics`, `LeagueData`/`Page` e erros de domínio.
- `src/http/`: schemas zod e Problem Details.
- `test/`: testes Vitest.

## Endpoints

| Método   | Rota               | Sucesso            | Erros               |
| -------- | ------------------ | ------------------ | ------------------- |
| `GET`    | `/api/players`     | `200` paginado     | `400`               |
| `GET`    | `/api/players/:id` | `200`              | `400`, `404`        |
| `POST`   | `/api/players`     | `201` + `Location` | `400`, `413`, `422` |
| `PATCH`  | `/api/players/:id` | `200`              | `400`, `404`        |
| `DELETE` | `/api/players/:id` | `204`              | `400`, `404`        |
| `GET`    | `/api/clubs`       | `200` paginado     | `400`               |
| `POST`   | `/api/clubs`       | `201` + `Location` | `400`, `409`        |
| `DELETE` | `/api/clubs/:id`   | `204`              | `400`, `404`, `409` |
| `GET`    | `/health`          | `200`              | —                   |

### `GET /api/players` com filtros

Parâmetros opcionais: `club` (id), `position` (`Goleiro`, `Zagueiro`, `Lateral`, `Meio-campista`, `Atacante`), `nationality`, `page` (padrão 1) e `limit` (1 a 100, padrão 20).

```bash
curl "http://localhost:3333/api/players?position=Atacante"
```

```json
{
  "data": [
    {
      "id": 1,
      "name": "Tiago Seravalle",
      "clubId": 1,
      "nationality": "Brasil",
      "position": "Atacante",
      "statistics": {
        "overall": 90,
        "pace": 88,
        "shooting": 91,
        "passing": 84,
        "dribbling": 89,
        "defending": 36,
        "physical": 74
      }
    }
  ],
  "page": 1,
  "limit": 20,
  "total": 1
}
```

### `GET /api/players/:id`

```bash
curl http://localhost:3333/api/players/99
```

```json
{
  "type": "about:blank",
  "title": "Recurso não encontrado",
  "status": 404,
  "detail": "Não existe jogador com id 99."
}
```

### `POST /api/players`

```bash
curl -i -X POST http://localhost:3333/api/players -H "content-type: application/json" \
  -d '{"name":"Ravi Monteiro","clubId":6,"nationality":"Brasil","position":"Lateral","statistics":{"overall":80,"pace":81,"shooting":70,"passing":75,"dribbling":77,"defending":60,"physical":72}}'
```

Resposta `201` com `Location: /api/players/6` e o jogador no corpo. Com corpo incompleto (`{"name":"X"}`):

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "errors": [
    { "field": "name", "message": "name precisa de pelo menos 2 caracteres" },
    { "field": "clubId", "message": "clubId é obrigatório e numérico" },
    { "field": "nationality", "message": "nationality é obrigatório" },
    {
      "field": "position",
      "message": "position deve ser um de: Goleiro, Zagueiro, Lateral, Meio-campista, Atacante"
    },
    {
      "field": "statistics",
      "message": "statistics é obrigatório, com overall, pace, shooting, passing, dribbling, defending, physical"
    }
  ]
}
```

Com `clubId` inexistente, a resposta é `422` (`Regra de negócio violada`).

### `PATCH /api/players/:id`

```bash
curl -X PATCH http://localhost:3333/api/players/1 -H "content-type: application/json" -d '{"overall":92}'
```

Resposta `200` com o jogador; só `overall` muda. Corpo vazio responde `400` com `informe ao menos um atributo`.

### `DELETE /api/players/:id`

```bash
curl -i -X DELETE http://localhost:3333/api/players/6    # 204 No Content
```

### `GET /api/clubs`

```bash
curl "http://localhost:3333/api/clubs?limit=2"
```

```json
{
  "data": [
    { "id": 1, "name": "Atlético Vale Sereno", "city": "Porto Brisa", "country": "Portugal" },
    { "id": 2, "name": "Real Montanha Azul", "city": "Serra Clara", "country": "Espanha" }
  ],
  "page": 1,
  "limit": 2,
  "total": 6
}
```

### `POST /api/clubs`

```bash
curl -i -X POST http://localhost:3333/api/clubs -H "content-type: application/json" \
  -d '{"name":"Estrela do Cais","city":"Cais","country":"Itália"}'
```

Resposta `201` com `Location: /api/clubs/7`. Nome repetido (sem diferenciar acento e caixa) responde `409`.

### `DELETE /api/clubs/:id`

```bash
curl -i -X DELETE http://localhost:3333/api/clubs/1    # 409: o clube ainda tem 2 jogador(es)
curl -i -X DELETE http://localhost:3333/api/clubs/7    # 204 No Content
```

## Execução

```powershell
npm ci
npm run start:dev            # http://localhost:3333/api (PORT no .env; DATA_FILE muda o arquivo de dados)
npm run lint                 # ESLint + Prettier
npm run typecheck
npm test                     # 43 testes, cobertura de 100%
npm run build; npm start     # versão compilada em dist/
```

Na primeira escrita o servidor cria `data/league.json` a partir dos dados fictícios de `src/repositories/seed.ts`. A pasta `data/` fica fora do Git.

## Como publicar (sem publicar)

A API roda em qualquer hospedagem gratuita de Node.js, como Render ou Railway:

1. Diretório raiz: `TypeScript/DIO/ChampionsApi/melhorando-repos`.
2. Build: `npm ci && npm run build`. Start: `npm start`.
3. A plataforma define `PORT`; não há outros segredos.
4. Discos de planos gratuitos costumam ser efêmeros: aponte `DATA_FILE` para um volume persistente ou aceite que a liga volta ao seed a cada deploy.
