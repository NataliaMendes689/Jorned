# Website Básico (HTML5) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioWebsite/) aplicando **HTML5 semântico**, **CSS com design tokens** (tema claro e escuro), **acessibilidade** (landmarks, skip link, `aria-labelledby`, foco visível) e um **auditor de HTML sem dependências** testado com `node:test`.

```mermaid
flowchart LR
    Site["site/index.html + styles.css"] --> Audit["scripts/audit.js"]
    First["../DesafioWebsite/index.html"] --> Audit
    Audit --> Lib["src/htmlAudit.js<br/>parseTags, findMissingTags, auditDocument"]
    Tests["test/*.test.js (node:test)"] --> Lib
```

## Evoluções aplicadas

| Primeira entrega (`DesafioWebsite/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Página única com `<body>` direto, sem landmarks | `<header>`, `<nav>`, `<main>`, `<article>`, `<section>`, `<figure>` e `<footer>`, com skip link e seções ligadas por `aria-labelledby` |
| `<font color face size>` para destacar texto | Classe CSS `.legacy-font` com o mesmo visual. A tag obsoleta é bloqueada pela regra `deprecated-tag` |
| Títulos pulam de `<h2>` para `<h4>` | Hierarquia `<h1>` a `<h6>` contínua, validada pela regra `heading-order` |
| Link externo com `target="_blank"` sem proteção | `rel="noopener noreferrer"` e aviso "abre em nova aba" para leitores de tela |
| `<blockquote>` com autor em `<br><small>` | `<figure>` + `<blockquote cite>` com fonte verificável + `<figcaption>` |
| `<del>` sem contraparte e `<u>` só decorativo | `<del>` + `<ins>` para a correção e `<u>` com o sentido HTML5 de anotação (erro de ortografia) |
| Sem estilos e sem metadados | CSS responsivo com `clamp()`, `prefers-color-scheme`, `prefers-reduced-motion`, estilos de impressão, `meta description` e Open Graph |
| Sem verificação automatizada | Auditor com 15 regras e 21 testes `node:test`, incluindo a cobertura de todas as tags exigidas pelo desafio |

## Regras do auditor

`doctype`, `html-lang`, `meta-charset`, `meta-viewport`, `title`, `single-h1`, `heading-order`, `deprecated-tag`, `abbr-title`, `anchor-href`, `blank-target-rel`, `img-alt`, `duplicate-id`, `broken-fragment` e `aria-labelledby`.

A primeira entrega continua fiel ao desafio. O relatório mostra os dois achados dela como informativos, e só a versão avançada reprova a execução.

## Como executar e testar

```powershell
npm test          # 21 testes node:test (Node 20+)
npm run audit     # relatório das duas páginas
npx serve site    # abre a versão avançada no navegador
```
