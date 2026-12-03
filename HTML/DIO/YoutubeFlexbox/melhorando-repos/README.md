# Clone com Flexbox — `melhorando-repos`

Evolução da [primeira entrega](../DesafioYoutube/) que continua **100% Flexbox**, sem Grid, sem `float` e sem JavaScript. Um auditor de CSS e HTML próprio verifica isso, com 28 testes `node:test` e 100% de cobertura em `src/`.

## Técnicas de CSS

- **Grade sem a "última linha larga":** com `flex: 1 1 300px`, a sobra de espaço é dividida por linha, e uma última linha com menos itens deixa os cards maiores. Aqui cada card tem `flex: 0 0 calc((100% - (var(--colunas) - 1) * var(--gap)) / var(--colunas))`, e `--colunas` vale 1, 2, 3 ou 4 conforme a largura do **conteúdo** (`container: conteudo / inline-size` + `@container`), não da janela. Assim, recolher o menu também ganha uma coluna.
- **Filtro sem JavaScript:** os chips são `<input type="radio">` visualmente ocultos com `<label>` estilizado, dentro de um `fieldset` com `legend`. Regras como `.conteudo:has(#cat-java:checked) .video:not([data-cat="java"]) { display: none; }` filtram a grade. Por ser um grupo de radios nativo, funciona com setas do teclado e o leitor de tela anuncia "Filtrar por categoria".
- **Menu em três formatos:** coluna completa, trilho de ícones (`.menu-toggle:checked ~ .corpo .menu` ou `@media (width < 1100px)`) e barra inferior (`@media (width < 640px)`, `flex-direction: row`). O botão do cabeçalho é um `label` de um checkbox oculto que recebe o foco visível.
- **Cabeçalho elástico:** a busca é `flex: 0 1 40rem` com `min-width: 0`, então encolhe antes de empurrar os ícones para fora da tela.
- **Temas:** tokens em `:root` sobrescritos em `@media (prefers-color-scheme: dark)`. Os testes calculam o contraste de 14 pares nos dois temas: texto e texto suave sobre fundo e superfície, chip ativo, marca, foco e os 7 avatares.

## Acessibilidade

- `role="search"` com `label` oculto; `type="search"`.
- Botões só com ícone têm `aria-label`, e os ícones têm `aria-hidden`.
- `h1` oculto ("Vídeos recomendados"), `nav` com `aria-label` e `aria-current="page"` em "Início".
- A miniatura é um link decorativo (`tabindex="-1"`, `aria-hidden`), e o link real é o título. Assim, cada vídeo tem uma parada de Tab, não duas.
- A duração "12:41" é lida como "Duração: 12 minutos e 41 segundos", e a data usa `<time datetime>`.
- Skip link, `:focus-visible` com contorno de 3px e transições só com `prefers-reduced-motion: no-preference`.

## Auditor

O auditor reaproveita o da [Landing Page CSS](../../LandingPageCss/melhorando-repos/) e acrescenta:

- **`flexbox-only`:** reprova `display: grid`, `inline-grid` e `float`.
- **`readThemeTokens`:** lê os tokens dos temas claro e escuro.
- **Botões sem nome acessível:** sem texto e sem `aria-label`.

Na primeira entrega, que só gera avisos informativos, ele aponta:
- cores literais e fontes em px;
- página sem `h1`;
- busca sem rótulo;
- 5 botões de ícone sem nome.

## Como executar e testar

```powershell
npm test        # 28 testes, 100% de cobertura
npm run audit   # auditoria das duas entregas
npx serve site
```
