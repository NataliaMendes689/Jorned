# Listagem de Vídeos com CSS Grid — DIO

![Listagem de vídeos com CSS Grid](../../../docs/capas/57-youtube-grid.png)

Resolução do desafio **Construindo a Página de Listagem de Vídeos no YouTube com CSS** da DIO: a página de listagem de uma plataforma de vídeos (cabeçalho com busca, menu lateral, chips de categoria e grade de vídeos), montada principalmente com **CSS Grid**. A identidade é própria e continua a série do [clone com Flexbox](../YoutubeFlexbox/): a plataforma fictícia **Lumen** tem logo, miniaturas em SVG, canais e títulos originais, sem marca, ícones ou imagens do YouTube.

> **Obs.:** o link do Figma da expert ("Desafio de Grid") indicado pela DIO está quebrado e não abre. Por isso o layout foi construído a partir da descrição do desafio e da estrutura de uma página de listagem de vídeos, com identidade própria.

## Desafio proposto

- [x] Construir a página de listagem de vídeos com HTML e CSS.
- [x] Usar principalmente **Grid Layout**: áreas da página, cabeçalho, grade de vídeos e cards.
- [x] Dar identidade própria ao projeto (nome, logo e conteúdo).
- [x] Ir além na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioYoutubeGrid/`](DesafioYoutubeGrid/): **primeira entrega**, fiel ao enunciado.
  - A página é uma grade de áreas nomeadas: `"cabecalho cabecalho" "menu conteudo"`.
  - O cabeçalho é um grid `auto minmax(0, 640px) auto` (marca | busca | ações).
  - A grade de vídeos usa `repeat(auto-fill, minmax(300px, 1fr))`, com 12 cards.
  - Cada card é um grid (miniatura | informações), com avatar e texto em `36px 1fr`.
  - Media queries: menu em trilho de ícones abaixo de 1100px, sem menu e com uma coluna abaixo de 640px.
  - Nenhum `display: flex`: os alinhamentos internos usam `place-items` e `grid-auto-flow: column`.
- [`melhorando-repos/`](melhorando-repos/): **evolução** que explora Grid a fundo, sem JavaScript.
  - Áreas da página reorganizadas por breakpoint e áreas do conteúdo reorganizadas por **container query**.
  - **Subgrid** nos cards: títulos e metadados alinhados entre os cards da mesma linha.
  - Card em **destaque** com `span 2` colunas e `span 6` linhas, sem mudar a ordem de leitura.
  - Seção **Curtos** em um trilho horizontal de colunas implícitas com `scroll-snap`.
  - Temas claro e escuro com tokens e contraste WCAG testado.
  - Auditor de CSS e HTML com a regra nova `grid-first`, 33 testes `node:test` e 100% de cobertura.

```mermaid
flowchart TB
    subgraph Pagina[".app: grid-template-areas por @media"]
        H["cabecalho: marca | busca | ações"]
        M["menu: coluna (>= 1100px), trilho (< 1100px), barra inferior (< 640px)"]
        C[".conteudo__grade: áreas por @container"]
    end
    C --> K["chips: grid-auto-flow column"]
    C --> R["recomendados: auto-fill + minmax, dense"]
    C --> S["curtos: colunas implícitas + scroll-snap"]
    C --> T["trilhas em alta: lateral (>= 70rem) ou embaixo"]
    R --> V["card: grid-row span 3 + subgrid<br/>miniatura / título / metadados"]
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioYoutubeGrid/` | `melhorando-repos/site/` |
|---|---|---|
| Página | Áreas fixas, menu some no celular | Três layouts de áreas: menu completo, trilho e barra inferior |
| Conteúdo | Só chips e grade | Áreas por `@container`: "Trilhas em alta" vai para a lateral só quando o conteúdo tem 70rem |
| Cards | Grid interno; títulos de 1 e 2 linhas desalinham os metadados | `subgrid` de três linhas: metadados na mesma altura em toda a linha |
| Destaque | — | Primeiro vídeo em 2 colunas e 2 trios de linhas, só quando cabem 2 colunas |
| Curtos | — | 6 curtos em trilho horizontal com `scroll-snap-type: x mandatory` |
| Tema | Só claro, cores literais e fontes em px | Tokens claro e escuro (`prefers-color-scheme`), contraste WCAG testado |
| Acessibilidade | Sem `h1`, busca sem rótulo, botões de ícone sem nome, `nav` sem nome | `h1`, landmarks nomeados, `label` na busca, `aria-label`, skip link, foco visível, `prefers-reduced-motion` |
| Verificação | — | `npm test` (100% de cobertura) e `npm run audit` |

![Versão avançada no tema escuro, 1440px](images/versao-avancada-escuro-1440.png)

![Versão avançada a 900px (trilho de ícones), versão avançada a 390px e primeira entrega a 390px](images/tablet-e-celular.png)

<details>
<summary>Primeira entrega a 1440px</summary>

![Primeira entrega a 1440px](images/primeira-entrega-1440.png)

</details>

## Execução

```powershell
# Primeira entrega
npx serve DesafioYoutubeGrid

# Versão avançada
cd melhorando-repos
npm test        # 33 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
