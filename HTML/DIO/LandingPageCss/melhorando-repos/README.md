# Landing Page CSS — `melhorando-repos`

Evolução da [primeira entrega](../DesafioLandingPage/) com **CSS responsivo e acessível** e um **auditor de CSS e HTML sem dependências**, testado com `node:test` e com cobertura de 100% em `src/`.

```mermaid
flowchart LR
    Site["site/index.html + obrigado.html + styles.css"] --> Audit["scripts/audit.js"]
    First["../DesafioLandingPage"] --> Audit
    Audit --> Css["src/cssAudit.js<br/>parseCss, readTokens, auditCss"]
    Audit --> Html["src/htmlChecks.js<br/>startTags, checkLandingPage"]
    Tests["test/*.test.js (node:test)"] --> Css
    Tests --> Html
    Tests --> Contrast["src/contrast.js<br/>luminance, contrastRatio"]
    Tests --> Site
    Tests --> First
```

## O que mudou no CSS

- **Layout fluido:** `.container` com `width: min(100% - 2rem, 72rem)`. Os módulos usam `grid-template-columns: repeat(auto-fit, minmax(min(100%, 17rem), 1fr))`, que dá três colunas no desktop e uma no celular, sem media query.
- **Tipografia fluida:** títulos e textos com `clamp()` em `rem`, para que o zoom de texto do navegador continue funcionando.
- **Design tokens:** todas as cores ficam em `:root`. Os testes leem esses tokens e calculam o contraste WCAG de 14 pares de texto e fundo: 4,5:1 para texto normal e 3:1 para título grande, foco e erro.
- **Gradiente seguro:** `.gradient-text` tem cor sólida e só fica transparente dentro de `@supports (background-clip: text)`.
- **Movimento:** o fundo fixo (parallax) e o `scroll-behavior: smooth` só existem com `prefers-reduced-motion: no-preference`.
- **Formulário:** `label for` em todos os campos, `autocomplete`, `type="email"`, dica ligada por `aria-describedby` e erro visual com `:user-invalid`, que só aparece depois da interação. O envio vai para `obrigado.html`, que avisa que o protótipo é estático e não guarda dados.
- **Navegação:** cabeçalho `sticky` com `scroll-padding-top`, skip link e `:focus-visible` com contorno de 3px.

## Regras do auditor de CSS

| Regra | O que reprova |
|---|---|
| `fixed-width` | `width`/`min-width` em px maior que 320px |
| `raw-color` | Cor literal (hex, `rgb()`, `hsl()`...) fora dos tokens de `:root` |
| `px-font-size` | `font-size` em px |
| `important` | `!important` |
| `gradient-text` | `background-clip: text` sem prefixo `-webkit-`, ou texto transparente fora de `@supports` |
| `focus-outline` | `outline: none` ou `0` em `:focus` |
| `fixed-background` | `background-attachment: fixed` fora de `prefers-reduced-motion: no-preference` |

As verificações de HTML exigem `lang="pt-BR"`, um único `h1`, `alt` em imagens, âncoras internas que apontem para ids existentes, `rel="noopener"` em `target="_blank"`, `label for` em todos os campos e `type` explícito em botões.

O `scripts/audit.js` percorre as duas entregas. Na primeira, os achados são informativos: 4 larguras fixas, cores literais, gradiente sem fallback, fundo fixo e um botão sem `type`. Só a versão avançada reprova a execução. Um teste garante que o auditor continua detectando exatamente essas categorias na primeira entrega.

## Como executar e testar

```powershell
npm test        # node:test com cobertura de 100% (linhas, branches e funções) em src/
npm run audit   # auditoria das duas entregas
npx serve site
```
