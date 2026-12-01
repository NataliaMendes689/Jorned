# Pokédex com JavaScript — DIO

Resolução do desafio de projeto **Construindo uma Pokédex com JavaScript** da DIO, baseado em [`digitalinnovationone/js-developer-pokedex`](https://github.com/digitalinnovationone/js-developer-pokedex).

## Estrutura

- [`DesafioPokedex/`](DesafioPokedex/): **primeira entrega, fiel ao projeto oficial.** Lista paginada dos 151 primeiros Pokémon consumindo a [PokéAPI](https://pokeapi.co), com o modelo `Pokemon`, o cliente `pokeApi` e o botão "Load More", que para no 151º.

A única mudança em relação ao original são os caminhos de CSS e JavaScript, que passaram de absolutos (`/assets/...`) para relativos (`assets/...`). Assim a página funciona em qualquer pasta, inclusive no GitHub Pages.

## Como executar

```powershell
cd DesafioPokedex
python -m http.server 5180   # abra http://localhost:5180
```
