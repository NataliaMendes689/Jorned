# Podcast Manager — primeira entrega

API de episódios de podcasts em vídeo com Node.js, TypeScript e o módulo `http` nativo, sem frameworks. Segue a arquitetura do projeto do expert. Os dados são fictícios.

## Rotas

| Método | Rota | Resposta |
|---|---|---|
| `GET` | `/api/list` | `200` com todos os episódios, ou `204` se o JSON estiver vazio |
| `GET` | `/api/podcasts?p=<nome>` | `200` com os episódios do podcast, ou `204` sem resultados |
| qualquer outra | — | `404` com `{ "message": "rota não encontrada" }` |
| qualquer | — | `500` com `{ "message": "erro interno" }` se o JSON não puder ser lido |

O caminho do JSON sai da pasta do módulo (`src/repositories` com `tsx`, `dist/../src/repositories` no build). A variável `PODCASTS_FILE` aponta para outro arquivo.

Exemplo de item:

```json
{
  "podcastName": "papo-de-bancada",
  "episode": "Impressão 3D em casa: por onde começar - Papo de Bancada #12",
  "videoId": "pdb012aXk9",
  "cover": "https://videos.example.com/thumbs/pdb012aXk9.jpg",
  "link": "https://videos.example.com/watch?v=pdb012aXk9",
  "categories": ["tecnologia", "maker"]
}
```

## Estrutura

```text
src/
  server.ts                          http.createServer + listen
  app.ts                             compara método e caminho e chama o controller
  routes/routes.ts                   caminhos das rotas
  controllers/podcasts-controller.ts escreve status, Content-Type e corpo
  services/                          listagem e filtro (200 ou 204)
  repositories/                      podcasts.json e a leitura do arquivo
  models/                            tipos do episódio e da resposta
  utils/                             métodos HTTP, status e Content-Type
scripts/smoke.mjs                    teste de fumaça do servidor compilado
```

## Execução

```powershell
npm ci
npm run start:dev     # http://localhost:3333 (PORT muda a porta)
npm run start:watch   # recarrega ao salvar
npm run build         # tsc --noEmit + tsup em dist/
npm run start:dist    # roda a versão compilada
npm test              # build + 6 verificações de fumaça
```
