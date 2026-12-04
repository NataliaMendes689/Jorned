# Podcast Manager — DIO

![Podcast Manager](../../../docs/capas/55-podcast-manager.png)

Resolução do desafio **Podcast Manager com Node.js e TypeScript sem frameworks** da DIO: uma API de podcasts em vídeo feita só com o módulo `http` do Node.js, baseada no projeto do expert [`felipeAguiarCode/node-ts-webapi-without-frameworks-podcast-menager`](https://github.com/felipeAguiarCode/node-ts-webapi-without-frameworks-podcast-menager).

> O repositório do expert não traz arquivo `LICENSE` (o `package.json` diz ISC). Por isso o código aqui foi reescrito do zero, seguindo a mesma arquitetura, sem copiar arquivos. Todos os podcasts, episódios e ids de vídeo são fictícios.

## Desafio proposto

- [x] **Node.js + TypeScript** com tipagem `strict`.
- [x] **Módulo HTTP nativo**, sem Express, Fastify ou outro framework web.
- [x] **Organizar e catalogar episódios** em categorias (saúde, esporte, tecnologia, humor...).
- [x] **Listar episódios** (`GET /api/list`) e **filtrar pelo nome do podcast** (`GET /api/podcasts?p=<nome>`), como no projeto do expert.
- [x] **Subir episódios:** cadastro com validação em `POST /api/episodes` (evolução).
- [x] **Distribuir episódios com feeds:** RSS 2.0 por podcast (evolução).
- [x] **Gestão de subscrições:** assinar, cancelar e listar assinaturas (evolução).
- [x] **Análise de audiência:** registro de reproduções e relatório com top episódios, ouvintes únicos e audiência por categoria (evolução).
- [x] **Compatível com diferentes clientes:** JSON, RSS, CORS e cache por ETag (evolução).
- [x] **Repositório público com README** do passo a passo e links úteis.

## Estrutura

- [`DesafioPodcastManager/`](DesafioPodcastManager/): **primeira entrega, fiel ao projeto do expert.**
  - Camadas `controllers`, `services`, `repositories`, `routes`, `models` e `utils`.
  - Episódios em `src/repositories/podcasts.json`, lidos a cada requisição.
  - Scripts `start:dev` (tsx), `start:watch`, `dist` (tsup) e `start:dist`.
  - Correções pequenas em relação ao original:
    - rota desconhecida responde `404` em vez de deixar a conexão aberta;
    - o `204` sai sem corpo;
    - erro inesperado (JSON ilegível, por exemplo) vira `500` e não derruba o processo;
    - o JSON é achado pela pasta do módulo, então o servidor roda de qualquer diretório.
  - `npm test` compila e roda um teste de fumaça: sobe o servidor numa porta livre e faz **6 verificações**: as duas rotas, `204` sem corpo, `404` e `500` com JSON ilegível, rodando de outra pasta.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional, ainda só com `node:http`.**
  - Roteador próprio com parâmetros (`/api/podcasts/:slug`), `404` e `405` com `Allow`.
  - Catálogo com filtros por podcast, categoria e busca sem acento, ordenação e paginação.
  - Cadastro de episódios validado, erros RFC 9457, CORS, ETag e `304`.
  - Feed RSS 2.0 por podcast, subscrições e relatório de audiência.
  - Repositórios injetáveis em memória ou em arquivo JSON.
  - **85 testes Vitest** (unitários e de integração em porta 0 com `fetch`) com **100% de cobertura** de linhas, branches, funções e statements.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Passo a passo da primeira entrega

1. Estudei o projeto do expert: rotas, camadas e formato do JSON.
2. Criei os dados fictícios com `podcastName`, `episode`, `videoId`, `cover`, `link` e `categories`.
3. Montei o `repository` que lê o JSON e filtra por nome.
4. Criei os `services` de listagem e filtro. Eles devolvem `200` com a lista ou `204` sem resultados.
5. Escrevi o `controller`, que grava status, `Content-Type` e corpo na resposta.
6. Liguei tudo no `app.ts`, que compara método e caminho, e no `server.ts`, que usa `http.createServer`.
7. Adicionei o build com tsup e o teste de fumaça para o CI.

## Execução

```powershell
# Primeira entrega
cd DesafioPodcastManager
npm ci
npm run start:dev     # http://localhost:3333 (PORT muda a porta)
npm test              # build + 6 verificações de fumaça

# Evolução
cd ..\melhorando-repos
npm ci
npm run dev           # http://localhost:3333
npm run lint; npm run typecheck
npm test              # 85 testes, cobertura de 100%
npm run build; npm start
```

Exemplos de chamada na primeira entrega:

```powershell
curl http://localhost:3333/api/list
curl "http://localhost:3333/api/podcasts?p=papo-de-bancada"
```

## Links úteis

- Projeto do expert: [`felipeAguiarCode/node-ts-webapi-without-frameworks-podcast-menager`](https://github.com/felipeAguiarCode/node-ts-webapi-without-frameworks-podcast-menager)
- Módulo HTTP do Node.js: <https://nodejs.org/api/http.html>
- RFC 9457 (Problem Details): <https://www.rfc-editor.org/rfc/rfc9457>
- Especificação RSS 2.0: <https://www.rssboard.org/rss-specification>
