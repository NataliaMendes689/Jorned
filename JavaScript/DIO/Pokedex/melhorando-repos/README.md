# Pokédex em JavaScript moderno — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPokedex/). A mesma Pokédex dos 151 primeiros Pokémon, agora com módulos testáveis, renderização segura e recursos de navegação.

```mermaid
flowchart LR
    Main["main.js"] --> App["app.js<br/>startApp"]
    App --> Api["pokeApi.js<br/>cache + PokeApiError"]
    Api --> Model["pokemon.js<br/>toPokemon, pickPhoto"]
    App --> Pages["pagination.js<br/>nextPage"]
    App --> Filter["filter.js<br/>busca e tipo"]
    App --> Render["render.js<br/>DOM sem innerHTML"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPokedex/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Scripts globais carregados em ordem | ES modules com dependências explícitas e injetadas (`document`, cliente da API, observer) |
| HTML montado com `innerHTML` e template strings | Elementos criados com DOM e `textContent`, então nenhum texto da API vira HTML |
| `fetch` sem tratamento de erro | `PokeApiError` com o status HTTP, mensagem na tela e botão para tentar de novo |
| Cada clique refaz as requisições | Cache de detalhes por URL, sem guardar falhas, que podem ser repetidas |
| Imagem só do `dream_world` | Escolhe `dream_world`, `official-artwork`, sprite padrão ou um SVG embutido |
| Cálculo do limite dentro do clique | `nextPage` puro, testado para somar exatamente 151 |
| Só lista | Busca por nome ou número (`25`, `#25`, `#025`), filtro por tipo e contador de resultados |
| Sem detalhes | `<dialog>` com altura, peso, habilidades e atributos base |
| Botão "Load More" | Rolagem infinita com `IntersectionObserver` e botão como alternativa |
| Sem acessibilidade explícita | Cards como botões com rótulo, região `aria-live`, skip link e foco visível |
| Visual fixo | Tema claro e escuro, grid responsivo e `prefers-reduced-motion` |
| Sem testes | 31 testes com `node:test` e jsdom, sem rede, com limites de cobertura (98,75% das linhas) |

## Como executar e testar

```powershell
npm ci
npm start       # http://localhost:5173
npm test        # 31 testes; falha abaixo de 90% de linhas
```
