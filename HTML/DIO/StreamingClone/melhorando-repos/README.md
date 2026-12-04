# Clone de Streaming — `melhorando-repos`

Evolução da [primeira entrega](../DesafioStreaming/). As duas reproduzem a estrutura das páginas do projeto da expert (landing e login do HBO Max), como pede o desafio da DIO, com identidade própria (marca fictícia Vesper, SVGs e paleta originais) por questão de marca registrada; um teste garante que nem o nome, nem as cores, fontes ou imagens da referência aparecem nas páginas.

## O que mudou

- **Animações preservadas e seguras:** gradiente do hero (`@keyframes gradiente`), balanço do botão (`@keyframes balanco`), giro 3D dos planos, troca de arte nos universos e transições de botões e links, todos dentro de `@media (prefers-reduced-motion: no-preference)`.
- **Teclado igual ao mouse:** cada seletor com `:hover` tem o par `:focus-visible` ou `:focus-within` na mesma regra; foco visível em turquesa e link "Pular para o conteúdo".
- **Responsivo:** mobile-first, `clamp()` na tipografia, grid `auto-fill` nos universos e um único breakpoint em `em` para os planos lado a lado.
- **Plano persistido (`app.js`):** botões com `aria-pressed`, região `role="status"` e escolha salva no `localStorage` (com tolerância a armazenamento bloqueado); o login mostra o plano escolhido.
- **Login acessível:** rótulos, `autocomplete`, `novalidate` com validação própria, mensagens em `aria-describedby`, `aria-invalid` e foco no primeiro campo com erro. Nada é enviado.

## Auditor

Módulos vindos do [projeto responsivo](../../ResponsivoChat/melhorando-repos/), com duas regras novas:

- **`hover-focus`:** reprova `:hover` sem o equivalente para teclado.
- **`keyframes`:** reprova `animation` que aponta para um `@keyframes` inexistente e `@keyframes` nunca usado.
- Mantidas: `motion`, cor literal fora de `:root`, fonte em px, `!important`, breakpoints em px, foco removido, viewport, `h1` único, `alt`, rótulos e landmarks.

Na primeira entrega (informativo) ele aponta, entre outros, animações fora de `prefers-reduced-motion`, 15 efeitos só de `:hover`, `!important` e campos sem `<label for>`.

## Como executar e testar

```powershell
npm test        # 50 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
