# Wiki Acessível (HTML) — DIO Trilha HTML Módulo 3

![Wiki Acessível](../../../docs/capas/19-wiki-html.png)

Implementação do desafio de projeto **Recriando a Wikipédia, com um layout melhor** da DIO, baseado em [`digitalinnovationone/trilha-html-modulo-3`](https://github.com/digitalinnovationone/trilha-html-modulo-3). O tema escolhido é um artigo enciclopédico sobre **Acessibilidade na Web**, para que o próprio conteúdo ensine o que a marcação aplica; o texto, o logotipo e as ilustrações são **100% originais**.

## Estrutura

- [`DesafioWiki/`](DesafioWiki/) — **Primeira entrega (fiel ao desafio oficial):** mantém o layout e as classes do template (`logo`, `bar`, `content` com `sidebar`/`main`/`anchors`, `footer`) e o `assets/css/style.css` oficial como base, trocando as `div` por elementos semânticos: `header`, `nav` com `aria-label` (trilha, tópicos relacionados e "Neste Artigo"), `main`, `article`, `section` com títulos, `aside`, `figure`/`figcaption` e `footer`. Página com `lang="pt-BR"`, `alt` descritivo nas imagens (logotipo e figura dos princípios em SVG originais) e âncoras reais em "Neste Artigo". Sem JavaScript.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional:** artigo completo e glossário com cabeçalho, menu e rodapé compartilhados; infobox como tabela de dados (`caption`, `th scope`); notas de rodapé com `<sup>` e links de volta; referências a fontes primárias; `<abbr title>`, `<dfn>` e `lang="en"`; `aria-current`, skip link e foco visível; tema claro/escuro com contraste verificado, layout responsivo com o índice em `<details>`, movimento reduzido e impressão; auditor de HTML sem dependências com 24 regras e 44 testes **node:test**.

```mermaid
flowchart TB
    subgraph Pagina["Layout do template (as duas entregas)"]
        H["header .logo"] --> B["nav .bar (trilha)"]
        B --> C[".content (grid)"]
        C --> S["sidebar: nav Portal / Tópicos"]
        C --> M["main > article > section + h2[id]"]
        C --> A["anchors: nav Neste artigo"]
        A -- "href=#id" --> M
        C --> F["footer"]
    end
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioWiki/` | `melhorando-repos/site/` |
|---|---|---|
| Páginas | 1 artigo | Artigo + glossário com estrutura compartilhada |
| Semântica | `header`, `nav`, `main`, `article`, `section`, `aside`, `figure`, `footer` | Tudo isso + `table` com `caption`, `dl`/`dfn`, `abbr`, `sup` com notas |
| "Neste Artigo" | Lista de âncoras | `<details>` + `nav` testado contra todos os `h2` |
| Responsividade | Grade fixa do template | Três colunas viram uma abaixo de 1000px |
| Tema | Cores do template | Tokens claro/escuro com contraste ≥ 4,5:1 testado |
| Verificação | Auditoria informativa | `npm test` e `npm run audit` no CI |

## Como foi verificado

As verificações são automatizadas; **não foi feito teste manual com leitor de tela**. O auditor confere estrutura de regiões (`main` único, `nav` rotulados), ordem de títulos, siglas com `title`, `alt` em imagens, tabelas com `caption` e `scope`, ids duplicados, âncoras quebradas, índice apontando para títulos, notas com link de volta, `lang` válido, `rel` seguro em links externos e existência de imagens e CSS. Os testes calculam o contraste das cores a partir das variáveis do CSS nos dois temas. As telas foram conferidas em capturas do Edge em modo headless a 1280px e 500px, nos temas claro e escuro.

### Roteiro para conferir com o NVDA

Quem quiser validar manualmente pode instalar o [NVDA](https://www.nvaccess.org/) e, com a página aberta:

1. Pressionar <kbd>Tab</kbd> logo ao carregar: o primeiro foco deve ser "Pular para o conteúdo".
2. Pressionar <kbd>D</kbd> para percorrer as regiões: banner, trilha de navegação, Portal, principal, Neste artigo e informações de conteúdo.
3. Pressionar <kbd>H</kbd> e <kbd>2</kbd> para navegar pelos títulos e conferir a hierarquia.
4. Abrir a lista de elementos (<kbd>NVDA</kbd> + <kbd>F7</kbd>) e conferir se os links fazem sentido fora de contexto.
5. Na infobox, usar <kbd>Ctrl</kbd> + <kbd>Alt</kbd> + setas e ouvir o cabeçalho de cada linha.
6. Ativar uma nota de rodapé, ouvir a nota e voltar pelo link "Voltar à chamada".

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
npx serve DesafioWiki

# Versão avançada (HTML5 + node:test)
cd melhorando-repos
npm test
npm run audit
npx serve site
```

## Links úteis do desafio

- [NVDA, leitor de tela gratuito](https://www.nvaccess.org/)
- [Wikipédia em português](https://pt.wikipedia.org/), referência de layout
