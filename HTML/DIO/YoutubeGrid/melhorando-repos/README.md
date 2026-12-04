# Listagem com CSS Grid — `melhorando-repos`

Evolução da [primeira entrega](../DesafioYoutubeGrid/) que usa Grid em todos os layouts de página e de grade, sem `float`, sem `flex-wrap` e sem JavaScript. Um auditor de CSS e HTML próprio verifica isso, com 33 testes `node:test` e 100% de cobertura (linhas, branches e funções) em `src/`.

## Técnicas de CSS Grid

- **Áreas da página por breakpoint:** `.app` declara `"cabecalho cabecalho" "menu conteudo"`.
  - Abaixo de 1100px, só a coluna do menu muda (`15rem` para `4.5rem`) e ele vira trilho de ícones.
  - Abaixo de 640px, as áreas passam a `"cabecalho" "conteudo" "menu"`, e o menu vira barra inferior com `position: sticky; bottom: 0`.
- **Áreas do conteúdo por container query:** `.conteudo` é `container: conteudo / inline-size`, e `.conteudo__grade` tem três layouts conforme a largura do conteúdo, não da janela:
  - até 46rem: tudo empilhado (chips, recomendados, curtos, trilhas);
  - a partir de 46rem: curtos e "Trilhas em alta" lado a lado;
  - a partir de 70rem: "Trilhas em alta" sobe para a lateral dos recomendados.
- **Subgrid nos cards:** a grade usa `repeat(auto-fill, minmax(min(100%, 15rem), 1fr))`. Cada card ocupa `grid-row: span 3` e declara `grid-template-rows: subgrid`, então miniatura, título e metadados usam as linhas da grade. Um título de três linhas empurra os metadados de toda a linha, e não só os do próprio card.
- **Destaque sem quebrar a ordem:** dentro de `@container (width >= 32rem)`, o primeiro vídeo ocupa `span 2` colunas e `span 6` linhas (dois trios). A miniatura cobre as linhas 1 a 4 e o texto fica nas linhas 5 e 6, alinhado com a segunda fileira de cards. `grid-auto-flow: row dense` só preencheria buracos. Como o destaque é o primeiro item do DOM e o único com span, nada é reordenado, e a ordem visual continua igual à de leitura (há um teste para isso).
- **Curtos:** `grid-auto-flow: column` com `grid-auto-columns: minmax(9.5rem, 11rem)` cria colunas implícitas em um trilho com `overflow-x: auto`, `scroll-snap-type: x mandatory` e `overscroll-behavior-x: contain`. As capas são gradientes CSS com tokens próprios.
- **Temas:** tokens em `:root` sobrescritos em `@media (prefers-color-scheme: dark)`. Os testes calculam 26 pares de contraste em cada tema: texto e texto suave sobre fundo e superfície, chip ativo, marca, foco, os 7 avatares e o texto sobre as duas cores de cada um dos 6 curtos.

## Acessibilidade

- Landmarks nomeados: `header`, `nav aria-label="Principal"`, `nav aria-label="Categorias"`, `main`, e `section`/`aside` com `aria-labelledby` apontando para o `h2`.
- `h1` oculto e uma hierarquia `h2` > `h3` por seção.
- Busca com `role="search"`, `label` oculto e `type="search"`. Botões só com ícone têm `aria-label`, e os ícones têm `aria-hidden`.
- A miniatura é um link decorativo (`tabindex="-1"`, `aria-hidden`), e o link real é o título: uma parada de Tab por vídeo.
- A duração "14:32" é lida como "Duração: 14 minutos e 32 segundos", e a data usa `<time datetime>`.
- Skip link, `:focus-visible` com contorno de 3px, e transições e rolagem suave só com `prefers-reduced-motion: no-preference`.

## Auditor

Os módulos foram copiados do [projeto com Flexbox](../../YoutubeFlexbox/melhorando-repos/) e adaptados:

- **`grid-first` (nova):** reprova `flex-wrap: wrap` e `float`, e exige `display: grid` nos seletores de layout de cada entrega (`src/layouts.js`): casca da página, cabeçalho, áreas do conteúdo, grade, card, trilho de curtos, chips e trilhas.
- **`motion` (nova):** reprova `transition`, `animation` e `scroll-behavior: smooth` fora de `@media (prefers-reduced-motion: no-preference)`.
- **`checkLandmarks` (nova):** um `header` e um `main`, ao menos um `nav`, e nome acessível em todo `nav`, `section` e `aside`, com `aria-labelledby` apontando para um id existente.
- Mantidas: largura fixa, cor literal fora de `:root`, fonte em px, `!important`, foco removido, `h1` único, `alt`, rótulos e nome em botões.

Na primeira entrega, que só gera avisos informativos, ele aponta:
- no HTML, 13 avisos: página sem `h1`, busca sem rótulo, 5 botões sem `type`, 5 botões de ícone sem nome e `nav` sem nome;
- no CSS, 28 avisos: 21 cores literais e 7 fontes em px;
- nenhum aviso de `grid-first`: a primeira entrega já monta os layouts com Grid.

## Como executar e testar

```powershell
npm test        # 33 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
