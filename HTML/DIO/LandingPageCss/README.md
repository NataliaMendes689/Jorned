# Landing Page CSS (HTML + CSS) — DIO Trilha de CSS, Desafio 01

![Landing Page CSS](../../../docs/capas/49-landing-page-css.png)

Implementação do desafio de projeto **Criando sua primeira Landing Page com HTML e CSS** da DIO, baseado em [`digitalinnovationone/trilha-css-desafio-01`](https://github.com/digitalinnovationone/trilha-css-desafio-01) e no protótipo do Figma. As ilustrações (selo, fundo do banner, parede de código, tablet e assinatura do rodapé) são **SVGs originais**, no lugar das fotos e logotipos do template.

## Desafio proposto

- [x] Criar uma landing page institucional que divulgue a Trilha de CSS, só com HTML e CSS.
- [x] Interligar o `index.html` do template às folhas de estilo (`reset.css` + `styles.css`).
- [x] Reproduzir o protótipo do Figma: fundo preto, azul `#33A8DB`, banner com logo circular, chamada para inscrição, lista de módulos em "pílulas", faixa "transforme o mundo com a gente" e rodapé com gradiente.
- [x] Aplicar o título em gradiente com `background-clip: text` e o prefixo `-webkit-background-clip: text`.
- [x] Trabalhar unidades absolutas e relativas (`px`, `rem`, `%`).
- [x] Ir além do original na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioLandingPage/`](DesafioLandingPage/) — **Primeira entrega (fiel ao desafio):** o `index.html` do template, com as mesmas classes e textos, ligado a `assets/css/reset.css` e `assets/css/styles.css`, que seguem as medidas do Figma.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional:** página responsiva de 320px a desktop, com design tokens e contraste verificado. O texto em gradiente tem fallback, a chamada leva a um formulário de inscrição acessível e o parallax respeita `prefers-reduced-motion`. Inclui um auditor de CSS e HTML sem dependências, com 7 regras de CSS, 26 testes `node:test` e 100% de cobertura.

```mermaid
flowchart TB
    subgraph Pagina["Seções da landing page (as duas entregas)"]
        B["Banner: logo + h1 em gradiente + chamada"] --> M["O que vou aprender? (3 módulos)"]
        M --> T["Faixa: transforme o mundo com a gente"]
        T --> C["Evolua e encare novos desafios"]
        C --> F["Rodapé com link"]
    end
    C -. "só na versão avançada" .-> I["Formulário de inscrição → obrigado.html"]
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioLandingPage/` | `melhorando-repos/site/` |
|---|---|---|
| Larguras | Fixas (`600px`, `800px`, `530px`): estouram telas pequenas | `min(100% - 2rem, 72rem)`, `max-width` e grid `auto-fit` |
| Cores | Hex repetido em cada regra | Tokens em `:root`, contraste WCAG testado em 14 pares |
| Título em gradiente | `color: transparent` direto: some sem suporte a `background-clip` | Cor sólida de fallback + gradiente dentro de `@supports` |
| Chamada | `<button>` sem ação | Link para o formulário `#inscricao` (nome, e-mail, módulo, novidades) |
| Módulos | `div` em pílula | `<ol>` com `<h3>` e descrição, em cards responsivos |
| Faixa com fundo fixo | `background-attachment: fixed` sempre | Só com `prefers-reduced-motion: no-preference` e `hover: hover` |
| Navegação | Nenhuma | Cabeçalho fixo com âncoras, skip link e foco visível |
| Verificação | — | `npm test` (cobertura de 100%) e `npm run audit` no CI |

![Primeira entrega e versão avançada lado a lado a 375px](images/comparacao-375px.png)

<details>
<summary>Capturas em 1280px</summary>

| Primeira entrega | Versão avançada |
|---|---|
| ![Primeira entrega em 1280px](images/primeira-entrega-desktop.png) | ![Versão avançada em 1280px](images/versao-avancada-desktop.png) |

</details>

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
npx serve DesafioLandingPage

# Versão avançada (node:test + auditor)
cd melhorando-repos
npm test
npm run audit
npx serve site
```
