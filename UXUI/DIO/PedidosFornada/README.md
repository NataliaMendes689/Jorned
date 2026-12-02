# App de pedidos Fornada — DIO UX/UI

Resolução do desafio de projeto de **protótipo de app de pedidos** da DIO. O segmento escolhido foi o de pizzaria: a **Fornada** é uma pizzaria de bairro fictícia que quer um canal próprio de pedidos, sem depender dos marketplaces.

![Telas do protótipo](images/telas.png)

## Etapas do desafio

| # | Etapa | Entrega |
|---|---|---|
| 1 | Briefing e análise | [01-briefing.md](DesafioPedidos/01-briefing.md): problema, objetivos com métricas, público, escopo, requisitos, matriz CSD, SWOT e as decisões que saíram da análise |
| 2 | Design system | [02-design-system.md](DesafioPedidos/02-design-system.md) e o guia visual [design-system.html](DesafioPedidos/design-system.html). Os tokens ficam num arquivo só, [tokens.css](DesafioPedidos/prototipo/tokens.css) |
| 3 | Wireframe de alta fidelidade | 6 telas de celular (390 × 844): cardápio, produto, carrinho, checkout, acompanhamento e histórico |
| 4 | Protótipo navegável com lógica | [prototipo/index.html](DesafioPedidos/prototipo/index.html): navegação entre telas, preço que muda com o tamanho e a borda, e campo de troco que só aparece no pagamento em dinheiro |
| 5 | Orçamento | [03-orcamento.md](DesafioPedidos/03-orcamento.md): 8 etapas, 92 horas, R$ 7.820,00, condições de pagamento e o que não está incluído |

![Design system](images/design-system.png)

## Fluxo do pedido

```mermaid
flowchart LR
    inicio["Cardápio"] --> produto["Produto<br/>tamanho e borda"]
    produto -->|Adicionar| carrinho["Carrinho<br/>cupom e entrega"]
    carrinho --> checkout["Checkout<br/>endereço e pagamento"]
    checkout -->|Confirmar| acompanhar["Acompanhar<br/>linha do tempo"]
    acompanhar --> pedidos["Meus pedidos"]
    pedidos -->|Pedir de novo| carrinho
```

## Lógica do protótipo

O desafio pede ênfase na lógica além da navegação. No Figma, isso seria feito com variáveis e condicionais. Aqui a lógica é feita só com CSS:

- **Preço dinâmico:** o botão "Adicionar" mostra o valor da combinação escolhida (3 tamanhos × com ou sem borda), usando o seletor `:has()` sobre os botões de opção marcados.
- **Campo condicional:** "Troco para quanto?" só aparece quando a pessoa escolhe dinheiro.
- **Navegação:** cada tela é uma âncora (`:target`), como os links entre frames de um protótipo do Figma.

## Ferramenta

O desafio sugere Figma ou Adobe XD. Este protótipo foi construído em HTML e CSS para ficar versionado no GitHub e abrir direto no navegador, como um protótipo publicado.

## Estrutura

- [`DesafioPedidos/`](DesafioPedidos/): **primeira entrega.** Briefing, design system, orçamento e protótipo.
- [`images/`](images/): telas e guia do design system.

## Como navegar

Abra [`DesafioPedidos/prototipo/index.html`](DesafioPedidos/prototipo/index.html) no navegador e clique nos elementos da tela. Na pizza, troque o tamanho e a borda; no checkout, escolha dinheiro.
