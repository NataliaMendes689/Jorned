# Clone de Streaming com Animações — DIO

![Landing e login de um streaming fictício com animações em CSS](../../../docs/capas/63-streaming-clone.png)

Resolução do desafio **Clone do site HBO Max com animações em HTML e CSS** da DIO. Como pede o desafio, o projeto **reproduz a estrutura das páginas do [projeto da expert](https://github.com/micheleambrosio/hbomax)**: landing com menu fixo, hero com gradiente animado, selos de canais, oferta e botão "Assine agora" que balança; dois cartões de plano que giram em 3D quando o outro recebe o hover; seis cartões de "universos" que trocam a arte no hover; rodapé com links e ícones; e a página de login com formulário translúcido. Por questão de marca registrada, a identidade é própria: o streaming fictício **Vesper** tem nome, logo, paleta (noite, âmbar, coral e turquesa), selos, artes e ícones SVG originais, sem nome, logo, imagens, fontes ou personagens do HBO Max.

## Desafio proposto

- [x] Reproduzir as páginas `index.html` (landing) e `signIn.html` (login) do projeto da expert.
- [x] Animações em CSS: `@keyframes` de gradiente e de balanço, `transition` em botões, links e cartões, giro 3D com `:has()` e `perspective`.
- [x] Dar identidade própria ao projeto.
- [x] Ir além na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioStreaming/`](DesafioStreaming/): **primeira entrega**, fiel ao projeto da expert (mesmas classes BEM, mesmos CSS `global`, `index` e `signIn`, mesmas animações), só trocando marca, cores e imagens.
- [`melhorando-repos/`](melhorando-repos/): **evolução** acessível e responsiva.
  - Todas as animações e transições dentro de `@media (prefers-reduced-motion: no-preference)`; o giro 3D só com `hover: hover`.
  - Cada efeito de `:hover` também em `:focus-visible` ou `:focus-within`, com link "Pular para o conteúdo".
  - Cartões de universo viram links; a arte da cena é decorativa (`alt=""`).
  - Botões de plano com `aria-pressed`; o plano escolhido fica salvo no `localStorage` e aparece no login.
  - Login com `label`, `autocomplete`, validação própria com mensagens ligadas por `aria-describedby`, `aria-invalid` e foco no primeiro erro.
  - 18 pares de contraste WCAG AA testados; auditor com as regras novas `hover-focus` e `keyframes`; 50 testes `node:test` com 100% de cobertura.

## Primeira entrega x versão avançada

| Aspecto | `DesafioStreaming/` | `melhorando-repos/site/` |
|---|---|---|
| Movimento | Animações sempre ligadas | Só com `prefers-reduced-motion: no-preference` |
| Teclado | Efeitos só no `:hover` | Mesmo efeito em `:focus-visible`/`:focus-within` |
| Breakpoints | `max-width` em px | Mobile-first, um `@media (width >= 48em)` e grid `auto-fill` |
| Planos | Botões sem estado | `aria-pressed`, status anunciado e escolha salva no `localStorage` |
| Login | Campos sem `label for`, só `:invalid` | Rótulos, mensagens de erro acessíveis e foco no primeiro erro |
| Verificação | — | `npm test` (100% de cobertura) e `npm run audit` |

![Versão avançada a 1440px](images/versao-avancada-1440.png)

<details>
<summary>Versão avançada: login e 390px</summary>

![Login da versão avançada a 1440px](images/versao-avancada-login-1440.png)

![Versão avançada a 390px](images/versao-avancada-390.png)

![Login da versão avançada a 390px](images/versao-avancada-login-390.png)

</details>

<details>
<summary>Primeira entrega a 1440px e 390px</summary>

![Primeira entrega a 1440px](images/primeira-entrega-1440.png)

![Login da primeira entrega a 1440px](images/primeira-entrega-login-1440.png)

![Primeira entrega a 390px](images/primeira-entrega-390.png)

![Login da primeira entrega a 390px](images/primeira-entrega-login-390.png)

</details>

## Execução

```powershell
# Primeira entrega
npx serve DesafioStreaming

# Versão avançada
cd melhorando-repos
npm test        # 50 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
