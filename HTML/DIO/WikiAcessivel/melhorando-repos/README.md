# Wiki Acessível (HTML5) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioWiki/) aplicando **HTML5 semântico de enciclopédia** (infobox, índice "Neste artigo", notas de rodapé com links de volta, glossário), **CSS com design tokens** (tema claro e escuro, layout de três colunas que vira uma em telas pequenas) e um **auditor de HTML sem dependências** testado com `node:test`.

```mermaid
flowchart LR
    Site["site/index.html + glossario.html + styles.css"] --> Audit["scripts/audit.js"]
    First["../DesafioWiki/index.html"] --> Audit
    Audit --> Lib["src/htmlAudit.js<br/>auditDocument, tocLinks, findMissing*"]
    Tests["test/*.test.js (node:test)"] --> Lib
    Tests --> Contrast["src/contrast.js<br/>readThemeTokens, contrastRatio"]
    Tests --> Site
    Tests --> First
```

## Evoluções aplicadas

| Primeira entrega (`DesafioWiki/`) | Versão avançada (`melhorando-repos/site/`) |
|---|---|
| Uma página | Artigo + glossário com o mesmo cabeçalho, menu "Portal" e rodapé |
| Grade fixa de três colunas | Três colunas no desktop; abaixo de 1000px vira uma coluna com o índice em `<details>` no topo |
| Índice "Neste Artigo" em lista simples | `<details open>` + `<nav aria-label="Neste artigo">`, validado pela regra `toc-anchors` |
| Siglas em texto corrido | `<abbr title>` para WCAG, W3C, WAI, NVDA, LBI e eMAG; `<dfn>` nos termos definidos; `lang="en"` nas expressões em inglês |
| Sem fontes citadas | Notas com `<sup>` e link de volta (`footnote-backlinks`) + seção de referências com fontes primárias, `target="_blank"` e `rel="noopener noreferrer"` |
| Sem quadro-resumo | Infobox como `<table>` de dados com `<caption>` e `<th scope="row">` |
| Logo com texto embutido no SVG | Marca em SVG decorativa (`alt=""`) e nome do site em HTML, legível nos dois temas |
| Cores fixas do template | Design tokens, `prefers-color-scheme`, contraste mínimo de 4,5:1 verificado por teste, foco visível, skip link, `prefers-reduced-motion` e impressão |
| Sem verificação automatizada | Auditor com 24 regras e 44 testes `node:test` |

## Regras do auditor

`doctype`, `meta-charset`, `meta-viewport`, `title`, `lang-attr`, `single-h1`, `heading-order`, `deprecated-tag`, `abbr-title`, `anchor-href`, `blank-target-rel`, `img-alt`, `duplicate-id`, `broken-fragment`, `aria-labelledby`, `landmark-unique`, `toc-anchors`, `footnote-backlinks`, `table-caption`, `table-scope`, `iframe-title`, `nav-aria-current`, `image-file-exists` e `css-file-exists`.

O `scripts/audit.js` percorre as duas entregas: os achados da primeira são informativos e só a versão avançada reprova a execução (código de saída 1).

## Testes de site

Cabeçalho, menu "Portal" e rodapé idênticos nas duas páginas; `aria-current="page"` só no link da página atual; índice cobrindo todos os `<h2>` do artigo, na ordem; as seis siglas com `title`; quatro notas com chamada e link de volta; referências apontando para W3C, Planalto, gov.br e NV Access; contraste de `--text`, `--muted` e `--link` sobre `--bg` e `--surface` de pelo menos 4,5:1 nos temas claro e escuro, calculado a partir das variáveis do CSS; e, na primeira entrega, as classes oficiais do template (`logo`, `bar`, `content`, `sidebar`, `main`, `anchors`, `footer`) mantidas.

## Como executar e testar

```powershell
npm test          # 44 testes node:test (Node 20+)
npm run audit     # relatório das duas entregas
npx serve site    # abre a versão avançada no navegador
```
