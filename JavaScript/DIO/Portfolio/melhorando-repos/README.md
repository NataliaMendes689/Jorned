# Portfólio dinâmico, seguro e acessível — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPortfolio/). O visual do curso continua o mesmo. O que muda é o código que transforma o JSON em página e o próprio formato do JSON, que agora tem um schema próprio.

```mermaid
flowchart LR
    JSON["data/profile.json<br/>schema v2"] --> Load["main.js · loadProfile<br/>timeout, HTTP, JSON inválido"]
    Load --> Valid["profile.js · validateProfile<br/>erros com o índice do item"]
    Valid -->|válido| Render["render.js<br/>createElement + textContent"]
    Valid -->|inválido| Erro["status + Tentar de novo"]
    Render --> Filtro["chips por tag<br/>aria-pressed"]
    Acc["accordion.js<br/>aria-expanded, hidden"] --> Page["index.html"]
    Render --> Page
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPortfolio/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| `innerHTML` com template strings: um nome como `<img onerror=...>` no JSON executa código | Todo texto entra por `textContent`; links passam por `safeHref`, que só aceita `https`, `http` e `mailto`; imagens só `https` ou caminho relativo |
| Links externos com `target="_blank"` sem `rel` | `rel="noopener noreferrer"` em todo link externo e Content Security Policy na página |
| JSON com campos fixos, como `phone` e `email` | Schema v2 próprio: `links` em lista (GitHub, LinkedIn, e-mail...), projetos com `description` e `tags`, idiomas com nível, `timeline` |
| JSON malformado ou fora do formato quebra a página em silêncio | `validateProfile` lista cada problema com o índice do item (`projects[1].url precisa ser https ou http`) e a página mostra o erro |
| `fetch` sem tratamento | Timeout com `AbortController`, mensagem para HTTP de erro, rede e JSON inválido, e botão "Tentar de novo" |
| Lista de projetos fixa | Filtro por tecnologia com chips gerados das tags, `aria-pressed` e contador anunciado por `aria-live` |
| Acordeão só com classe CSS | `aria-expanded`, `aria-controls` e `hidden` no conteúdo fechado, para leitores de tela não lerem o que está recolhido |
| — | Link "Pular para o conteúdo", foco visível, alvos de toque de 44 px e respeito a `prefers-reduced-motion` |
| Scripts globais | ES modules com funções puras e o `document` injetado, testáveis no Node |
| Sem testes | 25 testes com `node:test` e jsdom sobre o `index.html` real, com 100% das linhas cobertas, rodando no CI |

## Schema do `profile.json` (v2)

```json
{
  "version": 2,
  "name": "…", "headline": "…", "location": "…", "photo": "https://…",
  "links": [{ "label": "…", "url": "https://…", "icon": "github" }],
  "skills": { "tools": [{ "name": "…", "logo": "data/imgs/…" }], "personal": ["…"] },
  "languages": [{ "name": "…", "level": "…" }],
  "projects": [{ "name": "…", "description": "…", "url": "https://…", "tags": ["…"], "github": true }],
  "timeline": [{ "title": "…", "period": "…", "description": "…" }]
}
```

## Como executar e testar

```powershell
npm ci
npm test                         # 25 testes com cobertura
python -m http.server 5192       # http://localhost:5192
```

| Desktop | Celular |
|---|---|
| ![Desktop](../images/melhorado-desktop.png) | ![Celular](../images/melhorado-mobile.png) |
