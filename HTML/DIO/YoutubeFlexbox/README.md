# Clone do YouTube com Flexbox — DIO Trilha de CSS

![Clone com Flexbox](../../../docs/capas/52-youtube-flexbox.png)

Resolução do desafio de projeto **Clonando a página do YouTube com CSS Flexbox** da DIO, com o design do Figma "Desafio de Flexbox" como referência. A página reproduz a estrutura da home de uma plataforma de vídeos (cabeçalho com busca, menu lateral, chips de categoria e grade de vídeos). A identidade é própria, como o desafio sugere: a plataforma fictícia **Lumen** tem logo, miniaturas, canais e títulos originais, sem marca, ícones ou imagens do YouTube.

## Desafio proposto

- [x] Clonar a página inicial do YouTube com HTML e CSS, seguindo o Figma de referência.
- [x] Usar **Flexbox** em todo o layout: cabeçalho, busca, menu, chips, grade e cards.
- [x] Dar identidade própria ao projeto (nome, logo e conteúdo).
- [x] Ir além na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioYoutube/`](DesafioYoutube/) — **Primeira entrega:** layout fiel à home clássica, só com Flexbox:
  - O cabeçalho usa `justify-content: space-between`.
  - A busca é um `flex: 0 1 640px`, com campo `flex: 1`.
  - O menu lateral é uma coluna fixa.
  - Os chips ficam numa linha com rolagem horizontal.
  - A grade usa `flex-wrap` com `flex: 1 1 300px`.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução, ainda 100% Flexbox e sem JavaScript:**
  - Colunas por **container query**, com largura igual em todas as linhas.
  - **Filtro de categorias com `:has()`** sobre radios reais.
  - Menu que vira trilho de ícones (abaixo de 1100px ou pelo botão) e barra inferior no celular.
  - Temas claro e escuro com contraste testado.
  - Semântica e acessibilidade: busca com `role="search"`, botões de ícone com nome acessível, `aria-current`, `time` e skip link.
  - Auditor de CSS e HTML com 28 testes `node:test` e 100% de cobertura.

```mermaid
flowchart TB
    subgraph Pagina["Layout em Flexbox (as duas entregas)"]
        H["header: início | busca (flex 0 1) | fim<br/>justify-content: space-between"] --> C[".corpo (flex row)"]
        C --> M["menu (flex column)<br/>trilho < 1100px, barra inferior < 640px"]
        C --> X["conteúdo (flex: 1)"]
        X --> K["chips (flex row + overflow-x)"]
        X --> V["vídeos (flex-wrap)"]
        V --> Card["card (flex column) → info (flex row: avatar + texto)"]
    end
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioYoutube/` | `melhorando-repos/site/` |
|---|---|---|
| Grade | `flex: 1 1 300px`: os cards da última linha ficam mais largos | `flex: 0 0 calc(...)` com `--colunas` 1 a 4 por `@container` |
| Menu | Fixo com 240px em qualquer tela | Completo, trilho de ícones (abaixo de 1100px ou pelo botão) ou barra inferior (abaixo de 640px) |
| Chips | `span` sem função | `fieldset` de radios que filtram a grade com `:has()`, operáveis por teclado |
| Celular | Menu e busca estouram a tela | Busca encolhe, ações secundárias somem e o menu vai para baixo |
| Tema | Só claro, cores literais | Tokens claro e escuro (`prefers-color-scheme`), contraste WCAG testado |
| Acessibilidade | Botões só com ícone, sem `h1`, campo sem rótulo | `aria-label`, `h1` oculto, `label` na busca, `aria-current`, duração lida por extenso, miniatura fora da ordem de tabulação |
| Verificação | — | `npm test` (100% de cobertura) e `npm run audit` no CI |

![Versão avançada no tema escuro, 1440px](images/versao-avancada-escuro-1440.png)

![Filtro "Java" a 900px com menu em trilho, versão avançada a 375px e primeira entrega a 375px](images/filtro-trilho-e-celular.png)

<details>
<summary>Primeira entrega a 1440px</summary>

![Primeira entrega a 1440px](images/primeira-entrega-1440.png)

</details>

## Como executar e testar

```powershell
# Primeira entrega
npx serve DesafioYoutube

# Versão avançada
cd melhorando-repos
npm test
npm run audit
npx serve site
```
