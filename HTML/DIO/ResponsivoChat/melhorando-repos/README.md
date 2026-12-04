# Landing Responsiva de Chat — `melhorando-repos`

Evolução da [primeira entrega](../DesafioResponsivo/) com responsividade moderna: tipografia fluida, container queries, menu acessível e temas claro e escuro. Um auditor de CSS e HTML próprio verifica as regras, com 43 testes `node:test` e 100% de cobertura (linhas, branches e funções) em `src/` e em `site/menu.js`.

## Técnicas de responsividade

- **Mobile-first de verdade:** o CSS base é o layout de celular. A única media query de largura é `@media (width >= 64em)`, que troca o botão do menu pela barra horizontal. Em `em`, ela acompanha o zoom de texto.
- **Tipografia fluida:** tokens `--fonte-base`, `--fonte-h1`, `--fonte-h2`, `--espaco-secao` e `--margem` usam `clamp()`, sempre com um termo em `rem` para o zoom continuar funcionando.
- **Container queries:**
  - `.hero` (`container: hero`) passa para duas colunas a partir de 60rem;
  - cada `.destaque` passa para duas colunas a partir de 44rem, e nas alternadas a ilustração vai para a coluna 2 com `grid-column`, sem mudar a ordem do DOM (imagem e depois texto);
  - o rodapé tem 2, 4 ou 5 colunas conforme a largura do próprio rodapé (40rem e 64rem).
- **Imagens:** `<picture>` no hero com uma fonte para `prefers-color-scheme: dark` e um recorte para `(width < 40em)`; todas as imagens têm `width` e `height` (sem salto de layout) e as das seções usam `loading="lazy"`.
- **Movimento:** transições e rolagem suave só dentro de `@media (prefers-reduced-motion: no-preference)`.
- **Temas:** tokens em `:root` sobrescritos em `@media (prefers-color-scheme: dark)`. Os testes calculam 18 pares de contraste em cada tema (texto, títulos, hero, painel do menu, botões, rodapé e foco).

## Menu acessível

- `button` com `aria-expanded` e `aria-controls="menu-painel"` dentro de `nav aria-label="Principal"`.
- Ao abrir, o foco vai para o primeiro link; Tab e Shift+Tab circulam entre o botão e os links do painel; Esc fecha e devolve o foco ao botão.
- O painel só é escondido quando `menu.js` roda (classe `.js` no `<html>`): sem JavaScript, os links continuam visíveis.
- No desktop o botão some e a armadilha de foco é desligada (`checkVisibility()`).

## Auditor

Os módulos vêm do [projeto com Grid](../../YoutubeGrid/melhorando-repos/), adaptados:

- **`responsive` (nova):** reprova breakpoints em px dentro de `@media` e `@container`, e `font-size` só com unidades de viewport (`vw`, `vi`, `cqi`) fora de `clamp()`.
- **`checkViewport` (nova):** exige `<meta name="viewport">` com `width=device-width` e `initial-scale=1`, e reprova `user-scalable=no` e `maximum-scale`.
- Mantidas: largura fixa acima de 320px, cor literal fora de `:root`, fonte em px, `!important`, foco removido, `motion`, `h1` único, `alt`, rótulos, botões e landmarks nomeados.

Na primeira entrega, que só gera avisos informativos, ele aponta:
- no HTML, 7 avisos: `nav` e 6 `section` sem nome acessível;
- no CSS, 34 avisos: 16 cores literais, 1 fonte em px e 17 regras dentro de breakpoints em px.

## Como executar e testar

```powershell
npm test        # 43 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
