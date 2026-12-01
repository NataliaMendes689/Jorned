# Pokédex com JavaScript — DIO

![Pokédex JavaScript](../../../docs/capas/29-pokedex-javascript.png)

Resolução do desafio de projeto **Construindo uma Pokédex com JavaScript** da DIO, baseado em [`digitalinnovationone/js-developer-pokedex`](https://github.com/digitalinnovationone/js-developer-pokedex).

## Estrutura

- [`DesafioPokedex/`](DesafioPokedex/): **primeira entrega, fiel ao projeto oficial.** Lista paginada dos 151 primeiros Pokémon consumindo a [PokéAPI](https://pokeapi.co), com o modelo `Pokemon`, o cliente `pokeApi` e o botão "Load More", que para no 151º. A única mudança são os caminhos de CSS e JavaScript, que passaram de absolutos para relativos, para a página funcionar em qualquer pasta.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** ES modules, cliente da API com cache e tratamento de erro, renderização segura sem `innerHTML`, busca por nome ou número, filtro por tipo, detalhes em `<dialog>`, rolagem infinita, tema escuro e 31 testes com `node:test` e jsdom. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): capturas das duas versões consumindo a PokéAPI real.

| Primeira entrega | Versão avançada |
|---|---|
| ![Primeira entrega](images/primeira-entrega.png) | ![Versão avançada no tema claro](images/melhorada-claro.png) |

## Como executar e testar

```powershell
# Sirva a pasta Pokedex (ES modules não carregam via file://)
python -m http.server 5180
# Primeira entrega: http://localhost:5180/DesafioPokedex/
# Versão avançada:  http://localhost:5180/melhorando-repos/

cd melhorando-repos
npm ci
npm test        # 31 testes com limites de cobertura
```
