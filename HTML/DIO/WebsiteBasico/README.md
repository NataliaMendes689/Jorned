# Website Básico (HTML) — DIO Trilha HTML Módulo 1

![Website HTML](../../../docs/capas/15-website-html.png)

Implementação do desafio de projeto **Website com estrutura básica em HTML** da DIO, baseado em [`digitalinnovationone/trilha-html-modulo-1`](https://github.com/digitalinnovationone/trilha-html-modulo-1).

## Estrutura

- [`DesafioWebsite/`](DesafioWebsite/) — **Primeira entrega (fiel ao desafio oficial):** página "Uma Breve História da Web" usando todas as tags vistas nas aulas (`<h1>` a `<h6>`, `<p>`, `<mark>`, `<small>`, `<i>`, `<u>`, `<strong>`, `<ol>`, `<ul>`, `<li>`, `<a>`, `<hr>`, `<sub>`, `<sup>`, `<blockquote>`) e as tags pesquisadas (`<font>`, `<del>`, `<abbr>`).
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em HTML5:** estrutura semântica (`header`, `nav`, `main`, `article`, `section`, `figure`, `footer`), `<font>` substituída por CSS, CSS com design tokens e tema escuro, acessibilidade (skip link, `aria-labelledby`, foco visível, `rel="noopener"`), citação com fonte verificável e auditor de HTML sem dependências com 21 testes **node:test**.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
npx serve DesafioWebsite

# Versão avançada (HTML5 + node:test)
cd melhorando-repos
npm test
npm run audit
npx serve site
```
