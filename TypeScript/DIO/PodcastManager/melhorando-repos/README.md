# Podcast Manager sem frameworks — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPodcastManager/). Continua sem framework web: só `node:http`, `node:crypto` e `node:fs`. A diferença está na organização e em tudo o que a descrição do desafio promete: catálogo, cadastro, feed, subscrições e audiência.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> app["createApp()<br/>CORS, preflight, Problem Details"]
    app --> router["Router<br/>:parâmetros, 404, 405"]
    router --> ctrl["controllers<br/>validação de query e corpo"]
    ctrl --> svc["services<br/>catálogo, feed, subscrições, audiência"]
    svc --> port["repositórios<br/>(interfaces)"]
    port --> mem["memória"]
    port --> file["arquivo JSON"]
```

## Evoluções aplicadas

| Primeira entrega                               | `melhorando-repos`                                                                                    |
| ---------------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| `if` por rota comparando a URL inteira         | `Router` próprio com `:parâmetros` decodificados, `404` para rota inexistente e `405` com `Allow`     |
| Só lista tudo ou filtra pelo nome exato        | Filtros por podcast, categoria e busca (sem acento e sem diferença de maiúsculas), ordem e paginação  |
| Sem cadastro                                   | `POST /api/episodes` validado, com `201` e `Location`, e `409` para `videoId` repetido                |
| Sem distribuição                               | Feed RSS 2.0 por podcast, com XML escapado e caracteres proibidos removidos                           |
| Sem subscrições                                | Assinar (`201`, ou `200` se já assinava), cancelar (`204`) e listar as assinaturas de um ouvinte      |
| Sem audiência                                  | Registro de reproduções e relatório com top episódios, ouvintes únicos, tempo ouvido e categorias     |
| Erros em JSON simples, sem validação           | Erros RFC 9457 (`application/problem+json`) com os campos inválidos. URL malformada vira `400`        |
| Sem cache                                      | ETag forte (SHA-1 do corpo) em todo `GET 200` e `304` com `If-None-Match` (lista, `*` e `W/`)         |
| Sem CORS                                       | `Access-Control-Allow-Origin` configurável e preflight `OPTIONS`                                      |
| Corpo da requisição não era lido               | Leitura com limite de 16 KiB mesmo sem `Content-Length` (`413`), `415` e `400` para JSON malformado   |
| Repositório lê o arquivo direto, sem interface | Repositórios por interface, injetados nos services. Relógio e gerador de id também são injetáveis     |
| JSON sem validação                             | Catálogo validado como o cadastro e sem slug, id ou `videoId` repetido. `CATALOG_FILE` grava os novos |
| CommonJS, sem lint e só teste de fumaça        | ESM, TypeScript `strict` com `noUncheckedIndexedAccess`, ESLint `strictTypeChecked` + Prettier        |
| 6 verificações de fumaça                       | 85 testes Vitest, unitários e de integração com o servidor em porta 0, com 100% de cobertura exigida  |

## Rotas

| Método    | Rota                                              | Sucesso         | Erros                      |
| --------- | ------------------------------------------------- | --------------- | -------------------------- |
| `GET`     | `/health`                                         | `200`           | —                          |
| `GET`     | `/api/podcasts`                                   | `200`           | —                          |
| `GET`     | `/api/podcasts/:slug`                             | `200`           | `404`                      |
| `GET`     | `/api/podcasts/:slug/episodes`                    | `200` paginado  | `400`, `404`               |
| `GET`     | `/api/podcasts/:slug/feed.rss`                    | `200` RSS 2.0   | `404`                      |
| `POST`    | `/api/podcasts/:slug/subscriptions`               | `201` ou `200`  | `400`, `404`, `413`, `415` |
| `DELETE`  | `/api/podcasts/:slug/subscriptions/:subscriberId` | `204`           | `404`                      |
| `GET`     | `/api/subscribers/:subscriberId/subscriptions`    | `200`           | `400`                      |
| `GET`     | `/api/episodes`                                   | `200` paginado  | `400`                      |
| `POST`    | `/api/episodes`                                   | `201`           | `400`, `409`, `413`, `415` |
| `GET`     | `/api/episodes/:id`                               | `200`           | `404`                      |
| `POST`    | `/api/episodes/:id/plays`                         | `201`           | `400`, `404`, `413`, `415` |
| `GET`     | `/api/analytics/audience`                         | `200`           | `400`, `404`               |
| `OPTIONS` | qualquer caminho                                  | `204` preflight | —                          |

Filtros de `GET /api/episodes`:

- `podcast`: slug do podcast.
- `category`: categoria, sem diferença de acento ou maiúscula (`saude` acha `saúde`).
- `q`: busca no título, na descrição e no nome do podcast.
- `sort`: `newest` (padrão) ou `oldest`.
- `page` (padrão 1) e `pageSize` (padrão 10, máximo 50).

`GET /api/analytics/audience` aceita `podcast` e `top` (padrão 5, máximo 20).

Exemplo de cadastro:

```json
{
  "podcast": "riso-solto",
  "title": "Piadas de elevador",
  "videoId": "rso004Ab1c",
  "durationSeconds": 1300,
  "categories": ["humor"]
}
```

Exemplo de erro de validação:

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos não passaram na validação.",
  "instance": "/api/episodes",
  "errors": [{ "field": "videoId", "message": "videoId é obrigatório" }]
}
```

## Estrutura

```text
src/
  server.ts       sobe o servidor, lê PORT, PUBLIC_BASE_URL, CORS_ORIGIN e CATALOG_FILE
  app.ts          CORS, preflight, roteamento e tradução de erros
  container.ts    monta os services com as dependências injetadas
  routes/         tabela de rotas
  controllers/    catálogo, subscrições e audiência
  services/       regras de negócio, feed RSS e escape de XML
  repositories/   interfaces, memória e arquivo JSON
  domain/         tipos, erros e validação
  http/           roteador, leitura do corpo, respostas e Problem Details
data/catalog.json catálogo fictício inicial (4 podcasts, 8 episódios)
```

## Configuração

| Variável          | Padrão                  | Uso                                                         |
| ----------------- | ----------------------- | ----------------------------------------------------------- |
| `PORT`            | `3333`                  | porta HTTP                                                  |
| `PUBLIC_BASE_URL` | `http://localhost:PORT` | links absolutos do feed RSS                                 |
| `CORS_ORIGIN`     | `*`                     | valor de `Access-Control-Allow-Origin`                      |
| `CATALOG_FILE`    | —                       | arquivo JSON do catálogo. Episódios novos são gravados nele |

Sem `CATALOG_FILE`, o catálogo nasce de `data/catalog.json` e as mudanças ficam só em memória. Subscrições e reproduções ficam em memória.

## Como executar e testar

```powershell
npm ci
npm run dev                  # http://localhost:3333
npm run lint                 # ESLint + Prettier
npm run typecheck
npm test                     # 85 testes, cobertura de 100%
npm run build; npm start     # versão compilada em dist/
```

Resultado do `npm test`:

| Arquivo                | Testes |
| ---------------------- | ------ |
| `validation.test.ts`   | 30     |
| `http.test.ts`         | 20     |
| `repositories.test.ts` | 21     |
| `services.test.ts`     | 10     |
| `router.test.ts`       | 4      |

Cobertura: 100% de statements (486), branches (258), funções (143) e linhas (436).
