# Landing Responsiva de Chat — DIO

![Landing responsiva de uma plataforma de chat](../../../docs/capas/60-responsivo-chat.png)

Resolução do desafio **Desafio de Responsividade: Reproduzindo a página do Discord** da DIO: a página inicial de uma plataforma de comunidades por voz, vídeo e texto, com foco em **responsividade no CSS**. Como pede o desafio, o projeto **reproduz a estrutura da landing pública do Discord**: cabeçalho com logo, links ao centro e botão "Entrar"; hero escuro "IMAGINE UM LUGAR..." com dois botões e ilustração ampla na base; três seções alternando ilustração e texto em fundos claro e cinza; seção final centralizada com a chamada "Pronto para começar a jornada?"; e rodapé escuro em colunas. Por questão de marca registrada, a identidade é própria: a plataforma fictícia **Ecoa** tem nome, logo, paleta (petróleo, coral e areia) e ilustrações SVG originais, sem o nome, o logo, o mascote, as ilustrações, a fonte ou as cores do Discord.

> **Obs.:** o link do Figma da expert ("Desafio de Responsividade") indicado pela DIO está quebrado e não abre. Por isso o layout seguiu a descrição do desafio e a estrutura da landing pública do Discord, com identidade própria.

## Desafio proposto

- [x] Reproduzir a página inicial da plataforma de chat com HTML e CSS.
- [x] Aplicar os conceitos de **responsividade**: mobile-first, media queries, imagens fluidas e unidades relativas.
- [x] Cabeçalho com logo, links ao centro, botão "Entrar" e menu lateral no celular.
- [x] Hero centralizado em fundo escuro, três seções alternadas (ilustração e texto), seção final com chamada para download e rodapé com colunas, na mesma ordem da landing do Discord.
- [x] Dar identidade própria ao projeto (nome, logo, paleta e ilustrações).
- [x] Ir além na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioResponsivo/`](DesafioResponsivo/): **primeira entrega**, fiel ao enunciado.
  - Estilos base para celular, ampliados por `@media (min-width: 768px)` e `@media (min-width: 1024px)`.
  - Menu lateral sem JavaScript (checkbox + `label`), que vira links centralizados no desktop.
  - Hero centralizado com ilustração ampla na base; três seções com ilustração e texto que alternam de lado a partir de 768px.
  - Rodapé em grid de 2, 4 e 5 colunas; imagens com `max-width: 100%` e medidas em `em` e `%`.
- [`melhorando-repos/`](melhorando-repos/): **evolução** com responsividade moderna.
  - Tipografia e espaçamentos fluidos com `clamp()`.
  - Hero, seções e rodapé reorganizados por **container query**; a única media query de largura é a do menu, em `em`.
  - Menu disclosure acessível (`aria-expanded`, foco preso no painel, Esc fecha) com JavaScript mínimo.
  - `<picture>` com ilustração própria para o tema escuro e recorte para telas estreitas.
  - Temas claro e escuro com contraste WCAG testado e `prefers-reduced-motion`.
  - Auditor com a regra nova `responsive` e a checagem de viewport, 46 testes `node:test` e 100% de cobertura.

## Primeira entrega x versão avançada

| Aspecto | `DesafioResponsivo/` | `melhorando-repos/site/` |
|---|---|---|
| Breakpoints | `min-width` em px (768 e 1024) | Um `@media (width >= 64em)` para o menu; o resto por `@container` |
| Tipografia | Tamanhos fixos trocados por breakpoint | `clamp()` em fonte, títulos, margens e espaço entre seções |
| Menu | Menu lateral por checkbox escondido, sem estado para leitor de tela | Botão com `aria-expanded`/`aria-controls`, foco preso, Esc fecha; sem JS o menu fica visível |
| Imagens | `<img>` fluido | `<picture>` com fontes por tema e largura, `width`/`height` e `loading="lazy"` |
| Tema | Só claro, cores literais | Tokens claro e escuro, 18 pares de contraste testados nos dois temas |
| Verificação | — | `npm test` (100% de cobertura) e `npm run audit` |

![Versão avançada no tema escuro, 1440px](images/versao-avancada-escuro-1440.png)

<details>
<summary>Versão avançada a 900px e 390px</summary>

![Versão avançada a 900px](images/versao-avancada-900.png)

![Versão avançada a 390px](images/versao-avancada-390.png)

</details>

<details>
<summary>Primeira entrega a 1440px e 390px</summary>

![Primeira entrega a 1440px](images/primeira-entrega-1440.png)

![Primeira entrega a 390px](images/primeira-entrega-390.png)

</details>

## Execução

```powershell
# Primeira entrega
npx serve DesafioResponsivo

# Versão avançada
cd melhorando-repos
npm test        # 46 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
