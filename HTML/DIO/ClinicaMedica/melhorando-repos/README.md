# Clínica Médica (HTML5) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioClinica/) aplicando **HTML5 semântico**, **CSS com design tokens** (tema claro e escuro), **acessibilidade** (landmarks, skip link, `aria-current`, formulário rotulado, tabela com `scope`) e um **auditor de HTML sem dependências** testado com `node:test`.

```mermaid
flowchart LR
    Site["site/*.html + styles.css"] --> Audit["scripts/audit.js"]
    First["../DesafioClinica/*.html"] --> Audit
    Audit --> Lib["src/htmlAudit.js<br/>auditDocument, findMissingImageFiles"]
    Tests["test/*.test.js (node:test)"] --> Lib
    Tests --> Site
    Tests --> First
```

## Evoluções aplicadas

| Primeira entrega (`DesafioClinica/`) | Versão avançada (`melhorando-repos/site/`) |
|---|---|
| `<div id="menu/header/content/footer">` | `<header>`, `<nav aria-label>`, `<main>`, `<section aria-labelledby>`, `<footer>` com `<address>` |
| Menu sem indicação da página atual | `aria-current="page"` no item ativo, validado pela regra `nav-aria-current` |
| Sem atalho para o conteúdo | Skip link "Ir para o conteúdo" com foco visível |
| `<th>` sem `scope`, `border` e `cellpadding` no HTML | `<caption>`, `<thead>`, `<tbody>`, `scope="col"` e `scope="row"`, visual em CSS com rolagem horizontal em telas estreitas |
| Campos com `<label>` simples | `autocomplete`, `required`, `minlength`, dica ligada por `aria-describedby` e botões `<button type="submit/reset">`; `action="#"` demonstrativo, sem `mailto:` |
| `<iframe>` com `title` | `title`, `loading="lazy"` e `referrerpolicy` |
| `style.css` mínimo | Design tokens, `prefers-color-scheme`, `prefers-reduced-motion`, layout responsivo e estilos de impressão |
| Sem verificação automatizada | Auditor com 21 regras e 44 testes `node:test`, incluindo consistência entre páginas |

## Regras do auditor

`doctype`, `html-lang`, `meta-charset`, `meta-viewport`, `title`, `single-h1`, `heading-order`, `deprecated-tag`, `abbr-title`, `anchor-href`, `blank-target-rel`, `img-alt`, `duplicate-id`, `broken-fragment`, `aria-labelledby`, `input-label`, `label-for`, `table-scope`, `iframe-title`, `nav-aria-current` e `image-file-exists`.

A primeira entrega continua fiel ao desafio: o relatório mostra os achados dela (por exemplo, `table-scope`) como informativos, e só a versão avançada reprova a execução.

## Testes de consistência entre páginas

Menu idêntico e na mesma ordem em todas as páginas, imagem de cabeçalho distinta por página (e existente em disco), rodapé de contato repetido, tabela de horários idêntica aos dados do desafio, formulário com os cinco controles pedidos (Nome, E-mail, Assunto, Mensagem e botões Enviar/Limpar) e iframe de mapa com `title`.

## Como executar e testar

```powershell
npm test          # 44 testes node:test (Node 20+)
npm run audit     # relatório das duas entregas
npx serve site    # abre a versão avançada no navegador
```
