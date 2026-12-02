# Design system — Fornada

Guia enxuto, do tamanho de um app com 6 telas. Os valores vivem num único arquivo, [`prototipo/tokens.css`](prototipo/tokens.css), usado tanto pelo guia visual quanto pelo protótipo. Assim, mudar uma cor muda tudo de uma vez.

![Design system](../images/design-system.png)

O guia visual completo está em [`design-system.html`](design-system.html).

## Princípios

1. **Apetite primeiro:** cores quentes do forno e da massa; foto e preço em destaque.
2. **Um toque, uma decisão:** cada tela tem uma ação principal, sempre no mesmo lugar (rodapé).
3. **Preço sem surpresa:** o valor atualiza a cada escolha, e taxas aparecem antes do checkout.
4. **Legível para todos:** texto com contraste AA e áreas de toque de pelo menos 44 px.

## Cores

| Token | Valor | Uso |
|---|---|---|
| `--brand` | `#b3311c` | Botão principal, preço, aba ativa |
| `--brand-dark` | `#8c2414` | Hover e estado pressionado |
| `--bg` | `#fff8ef` | Fundo das telas (tom de massa) |
| `--surface` | `#ffffff` | Cartões e campos |
| `--ink` | `#2b1d14` | Texto principal |
| `--muted` | `#6b5546` | Texto de apoio |
| `--accent` | `#f2a541` | Destaques decorativos, nunca texto |
| `--success` | `#2a7048` | Status concluído, frete grátis |

## Tipografia

Família do sistema (Segoe UI, Roboto ou San Francisco), carregada sem custo e legível em telas pequenas.

| Token | Tamanho | Uso |
|---|---|---|
| `--text-xl` | 26 px, negrito | Título da tela |
| `--text-lg` | 20 px, negrito | Nome do produto, total |
| `--text-md` | 16 px | Texto padrão e botões |
| `--text-sm` | 14 px | Descrições e legendas |
| `--text-xs` | 12 px | Selos ("Mais pedida") |

## Espaçamento e forma

- Escala de 4 px: 4, 8, 12, 16, 24 e 32.
- Raios: 8 px em campos, 14 px em cartões e pílula em botões e chips.
- Sombra única e suave nos cartões.

## Componentes

| Componente | Estados | Regra |
|---|---|---|
| Botão principal | padrão, pressionado, desabilitado | Só um por tela; mostra o preço quando adiciona algo ("Adicionar • R$ 49,90") |
| Botão secundário | padrão, pressionado | Contorno na cor da marca |
| Chip de categoria | padrão, selecionado | Selecionado com fundo da marca e `aria-current` |
| Opção (radio) | padrão, selecionada, foco | Cartão inteiro clicável, com 44 px de altura no mínimo |
| Seletor de quantidade | mínimo 1, máximo 10 | Botões − e + com rótulo acessível |
| Cartão de produto | padrão, esgotado | Imagem, nome, descrição curta e preço "a partir de" |
| Linha do tempo do pedido | concluído, atual, futuro | Ícone e texto, nunca só cor |
| Barra de abas | ativa, inativa | 3 destinos: Cardápio, Carrinho, Pedidos |
