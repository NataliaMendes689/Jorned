# Protótipo Navegável: Estante — DIO UX/UI

Resolução do desafio de projeto **Criando um Protótipo Navegável** da DIO: um protótipo de alta fidelidade do **Estante**, um app fictício para acompanhar leituras, com **Grid View** e **List View** e navegação entre as telas.

![Fluxo de telas do protótipo](images/fluxo-telas.png)

## Etapas do desafio

1. **Wireframe de alta fidelidade.** Cinco telas de celular (390 × 844, o frame do iPhone 14 no Figma) com cores, tipografia, capas e dados reais de exemplo.
2. **List View e Grid View.** A coleção aparece em grade de capas na tela inicial e em lista com progresso de leitura na tela "Coleção". O seletor "Grade / Lista" alterna entre as duas.
3. **Protótipo navegável.** Capas, abas, botões e o avatar levam para a tela correspondente, como os hotspots do modo Prototype do Figma.

## Estrutura

- [`DesafioPrototipo/`](DesafioPrototipo/): **primeira entrega.** [`prototipo.html`](DesafioPrototipo/prototipo.html) e [`prototipo.css`](DesafioPrototipo/prototipo.css).
- [`images/`](images/): as telas exportadas.

## Telas e fluxo

| Tela | Conteúdo | Leva para |
|---|---|---|
| Início — Grid View | "Lendo agora" com progresso e coleção em grade de 3 colunas | Detalhe, Lista, Metas, Buscar |
| Coleção — List View | Mesma coleção em lista, com autor, barra e etiqueta de status | Detalhe, Grade, Metas, Buscar |
| Detalhe do livro | Capa, progresso em páginas, previsão de término e notas | Estante, Metas, Buscar |
| Buscar e adicionar | Campo de busca e resultados com "Adicionar" | Detalhe, Estante, Metas |
| Metas | Anel de 8 de 12 livros, sequência de dias e páginas no ano | Estante, Buscar |

## Decisões de design

| Decisão | Fundamento |
|---|---|
| Grade de capas na tela inicial e lista na coleção | Grid View favorece reconhecimento visual; List View favorece comparar progresso e status |
| Seletor "Grade / Lista" no mesmo lugar nas duas telas | Nielsen 4, consistência e padrões |
| "Lendo agora" fixo no topo da estante | A ação mais frequente fica a um toque (Lei de Fitts) |
| Barra de abas inferior com 3 destinos e indicador além da cor | Navegação ao alcance do polegar; a aba ativa não depende só de cor |
| Etiquetas "62%", "Lido" e "Quero ler" | Nielsen 1, visibilidade do status do sistema |
| Alvos de toque de no mínimo 44 px | Diretrizes de toque da Apple e do Material |

## Ferramenta

O desafio sugere o Figma. Este protótipo foi construído em HTML e CSS para ficar versionado no próprio GitHub, editável e navegável direto no navegador. A troca de telas usa só CSS, com `:target`, sem JavaScript, como os links entre frames de um protótipo do Figma.

## Como navegar

Abra [`DesafioPrototipo/prototipo.html`](DesafioPrototipo/prototipo.html) no navegador e clique nos elementos da tela.
