# Wiki Acessível (HTML) — DIO Trilha HTML Módulo 3

Implementação do desafio de projeto **Recriando a Wikipédia, com um layout melhor** da DIO, baseado em [`digitalinnovationone/trilha-html-modulo-3`](https://github.com/digitalinnovationone/trilha-html-modulo-3). O tema escolhido é um artigo enciclopédico sobre **Acessibilidade na Web**; o texto, o logotipo e a ilustração são **100% originais**.

## Estrutura

- [`DesafioWiki/`](DesafioWiki/) — **Primeira entrega (fiel ao desafio oficial):** mantém o layout e as classes do template (`logo`, `bar`, `content` com `sidebar`/`main`/`anchors`, `footer`) e o `assets/css/style.css` oficial como base, trocando as `div` por elementos semânticos: `header`, `nav` com `aria-label` (trilha, tópicos relacionados e "Neste Artigo"), `main`, `article`, `section` com títulos, `aside`, `figure`/`figcaption` e `footer`. Página com `lang="pt-BR"`, `alt` descritivo nas imagens (logotipo e figura dos princípios em SVG originais) e âncoras reais em "Neste Artigo". Sem JavaScript.

## Como executar

```powershell
npx serve DesafioWiki
```
