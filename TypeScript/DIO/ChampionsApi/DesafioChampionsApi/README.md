# Champions API — primeira entrega

API REST com Express 5, TypeScript e `tsx`, organizada em camadas, como no projeto do expert. O tema é uma liga europeia de clubes fictícia: nenhum jogador ou clube existe de verdade.

## Camadas

Cada requisição percorre `routes.ts` → `controllers/` → `services/` → `repositories/`, e os tipos ficam em `models/`.

- `src/server.ts`: lê `PORT` do `.env` e chama `listen`. É o único arquivo que abre porta.
- `src/app.ts`: cria o Express com CORS, `express.json()`, o prefixo `/api`, o `404` de rota desconhecida e o tratador de erro (JSON malformado vira `400`).
- `src/routes.ts`: as seis rotas.
- `src/controllers/`: lê `:id` e corpo e escreve a resposta. Um `:id` que não é inteiro positivo responde `400`.
- `src/services/`: regras e escolha do status (`200`, `201`, `204`, `400` e `404`) por meio de `utils/http-helper.ts`.
- `src/repositories/`: jogadores num array em memória e clubes lidos de `src/data/clubs.json`.
- `src/models/`: `PlayerModel`, `ClubModel`, `StatisticsModel` e `HttpResponse`.

## Endpoints

| Método   | Rota               | Sucesso | Erros                       |
| -------- | ------------------ | ------- | --------------------------- |
| `GET`    | `/api/players`     | `200`   | —                           |
| `GET`    | `/api/players/:id` | `200`   | `400` id inválido, `404`    |
| `POST`   | `/api/players`     | `201`   | `400` corpo incompleto      |
| `PATCH`  | `/api/players/:id` | `200`   | `400`, `404`                |
| `DELETE` | `/api/players/:id` | `204`   | `400`, `404`                |
| `GET`    | `/api/clubs`       | `200`   | —                           |

### `GET /api/players`

```bash
curl http://localhost:3333/api/players
```

```json
[
  {
    "id": 1,
    "name": "Tiago Seravalle",
    "club": "Atlético Vale Sereno",
    "nationality": "Brasil",
    "position": "Atacante",
    "statistics": { "overall": 90, "pace": 88, "shooting": 91, "passing": 84, "dribbling": 89, "defending": 36, "physical": 74 }
  }
]
```

(saída cortada: a lista traz os quatro jogadores.)

### `GET /api/players/:id`

```bash
curl http://localhost:3333/api/players/2
```

```json
{
  "id": 2,
  "name": "Mikael Ostrand",
  "club": "Real Montanha Azul",
  "nationality": "Suécia",
  "position": "Meio-campista",
  "statistics": { "overall": 87, "pace": 76, "shooting": 80, "passing": 90, "dribbling": 85, "defending": 70, "physical": 78 }
}
```

`GET /api/players/99` responde `404` com `{ "message": "Jogador 99 não encontrado" }`.

### `POST /api/players`

```bash
curl -X POST http://localhost:3333/api/players -H "content-type: application/json" \
  -d '{"name":"Ravi Monteiro","club":"Dínamo Pedra Branca","nationality":"Brasil","position":"Lateral","statistics":{"overall":80,"pace":81,"shooting":70,"passing":75,"dribbling":77,"defending":60,"physical":72}}'
```

Resposta `201` com o jogador criado e o `id` gerado (`5`). Sem algum campo, a resposta é `400`:

```json
{ "message": "Informe name, club, nationality, position e statistics com os 7 atributos numéricos" }
```

### `PATCH /api/players/:id`

Recebe as sete estatísticas e devolve o jogador atualizado.

```bash
curl -X PATCH http://localhost:3333/api/players/5 -H "content-type: application/json" \
  -d '{"overall":83,"pace":81,"shooting":70,"passing":75,"dribbling":77,"defending":60,"physical":72}'
```

```json
{ "id": 5, "name": "Ravi Monteiro", "...": "...", "statistics": { "overall": 83, "pace": 81, "...": "..." } }
```

### `DELETE /api/players/:id`

```bash
curl -i -X DELETE http://localhost:3333/api/players/5
```

```text
HTTP/1.1 204 No Content
```

Repetir a chamada responde `404`.

### `GET /api/clubs`

```bash
curl -i http://localhost:3333/api/clubs
```

```text
HTTP/1.1 200 OK
Access-Control-Allow-Origin: *
Content-Type: application/json; charset=utf-8

[{"id":1,"name":"Atlético Vale Sereno","city":"Porto Brisa"},{"id":2,"name":"Real Montanha Azul","city":"Serra Clara"}, ...]
```

## Execução

```powershell
npm install
npm run start:dev    # http://localhost:3333/api (porta definida no .env)
npm test             # typecheck + 9 verificações de fumaça
npm run build; npm start
```

O `npm test` sobe `src/server.ts` numa porta livre e confere cada rota, os status, o JSON malformado e o CORS.
