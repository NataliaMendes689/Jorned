# Champions API — DIO

![Champions API](../../../docs/capas/61-champions-api.png)

Resolução do desafio **API completa com Node.js e Express: Champions League** da DIO: uma API REST em camadas com Express e TypeScript para jogadores e clubes, baseada no projeto do expert [`digitalinnovationone/formacao-nodejs/projeto-champions`](https://github.com/digitalinnovationone/formacao-nodejs/tree/main/projeto-champions).

> O repositório do expert não traz arquivo `LICENSE` (o `package.json` diz ISC). Por isso o código aqui foi reescrito do zero, seguindo as mesmas rotas e camadas, sem copiar arquivos. O tema do desafio é a Champions League, mas os dados descrevem uma liga europeia de clubes fictícia: nenhum jogador ou clube é real.

## Desafio proposto

- [x] **API REST com Node.js, Express e TypeScript**, rodando com `tsx`.
- [x] **Prefixo `/api`** em todas as rotas.
- [x] **`GET /api/players` e `GET /api/players/:id`**, com `404` para jogador inexistente.
- [x] **`POST /api/players`** com `201`, e `400` para corpo incompleto.
- [x] **`PATCH /api/players/:id`** atualizando as estatísticas.
- [x] **`DELETE /api/players/:id`** com `204`.
- [x] **`GET /api/clubs`** lido de um arquivo JSON (`src/data/clubs.json`).
- [x] **Camadas:** rotas, controllers, services e repositories em pastas próprias.
- [x] **Models em TypeScript** para jogador, clube e estatísticas.
- [x] **Status HTTP certos:** `200`, `201`, `204`, `400` e `404`.
- [x] **CORS habilitado** com o pacote `cors`.
- [x] **Porta no `.env`**, `server.ts` separado de `app.ts` e rotas em `routes.ts`.
- [x] **Rodar com `npm run start:dev`.**
- [x] **Ideias para evoluir** (em `melhorando-repos/`): validação com mensagens claras, filtros por clube, posição e nacionalidade, cadastro e remoção de clubes, jogadores gravados em arquivo JSON, endpoints documentados com exemplos e testes automatizados dos services. A hospedagem gratuita ficou documentada, sem publicar.
- [x] **README** com as camadas, os endpoints com exemplo de uso e o que mudou.

### Antes de submeter

- [x] Roda com `npm install` e `npm run start:dev` nas duas versões.
- [x] Os READMEs trazem os endpoints e exemplos de resposta.
- [x] Todo arquivo e pasta citados nos READMEs existem.
- [x] `node_modules` fora do Git, e nenhuma senha, token ou chave versionada (o `.env` só tem `PORT`).
- [x] Link do repositório público.

## Estrutura

- [`DesafioChampionsApi/`](DesafioChampionsApi/): **primeira entrega, fiel às aulas.**
  - `src/server.ts` lê a porta do `.env`; `src/app.ts` monta Express, CORS e o prefixo `/api`; `src/routes.ts` liga as rotas.
  - `controllers/`, `services/`, `repositories/`, `models/` e `utils/http-helper.ts`, uma camada por responsabilidade.
  - Jogadores em memória e seis clubes em `src/data/clubs.json`.
  - Correções em relação ao original: o CORS é registrado antes das rotas (no original vinha depois e não valia para `/api`), `404` em vez de `204` para jogador inexistente, `204` sem corpo no `DELETE`, `400` para id não numérico e JSON malformado.
  - `npm test` faz o typecheck e sobe o servidor numa porta livre: **9 verificações de fumaça**, uma por rota, mais erros e CORS.
  - Camadas e exemplos de cada endpoint em [`DesafioChampionsApi/README.md`](DesafioChampionsApi/README.md).
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional, mesma arquitetura em camadas.**
  - Validação zod com uma mensagem por campo e erros RFC 9457.
  - Filtros por clube, posição e nacionalidade, com paginação.
  - `POST` e `DELETE` de clubes: clube com jogadores não pode ser removido e jogador precisa de clube existente.
  - Persistência em arquivo JSON com escrita atômica; repositório injetável (memória nos testes).
  - **43 testes Vitest** (service, repositório em arquivo e integração com supertest) com **100% de cobertura** de linhas, branches, funções e statements, além de lint e typecheck.
  - Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
# Primeira entrega
cd DesafioChampionsApi
npm install
npm run start:dev    # http://localhost:3333/api
npm test             # typecheck + 9 verificações de fumaça

# Versão avançada
cd ../melhorando-repos
npm ci
npm run start:dev    # http://localhost:3333/api
npm run lint; npm run typecheck
npm test             # 43 testes, cobertura de 100%
npm run build; npm start
```
