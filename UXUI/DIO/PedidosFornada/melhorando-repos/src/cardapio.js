/** Cardápio da Fornada (fictício). Preços em centavos. */
export const CARDAPIO = Object.freeze([
  {
    id: 'margherita',
    categoria: 'pizzas',
    nome: 'Margherita',
    descricao: 'Molho de tomate, muçarela de búfala, manjericão fresco e azeite',
    precos: { P: 3990, M: 4990, G: 5990 },
    selo: 'Mais pedida',
    visual: 'pizza',
  },
  {
    id: 'calabresa',
    categoria: 'pizzas',
    nome: 'Calabresa',
    descricao: 'Calabresa fatiada, cebola roxa e azeitona',
    precos: { P: 4290, M: 5290, G: 6290 },
    visual: 'pizza calabresa',
  },
  {
    id: 'quatro-queijos',
    categoria: 'pizzas',
    nome: 'Quatro queijos',
    descricao: 'Muçarela, provolone, parmesão e gorgonzola',
    precos: { P: 4690, M: 5690, G: 6690 },
    visual: 'pizza queijos',
  },
  {
    id: 'refrigerante',
    categoria: 'bebidas',
    nome: 'Refrigerante 2 L',
    descricao: 'Cola ou guaraná',
    preco: 1400,
    visual: 'drink',
  },
  {
    id: 'suco',
    categoria: 'bebidas',
    nome: 'Suco de uva 1 L',
    descricao: 'Integral, sem açúcar',
    preco: 1600,
    visual: 'drink',
  },
  {
    id: 'brownie',
    categoria: 'sobremesas',
    nome: 'Brownie',
    descricao: 'Chocolate meio amargo com nozes',
    preco: 1600,
    visual: 'dessert',
  },
])

export const CATEGORIAS = Object.freeze([
  { id: 'pizzas', nome: 'Pizzas' },
  { id: 'bebidas', nome: 'Bebidas' },
  { id: 'sobremesas', nome: 'Sobremesas' },
])

export const TAMANHOS = Object.freeze([
  { id: 'P', nome: 'Pequena', fatias: 4 },
  { id: 'M', nome: 'Média', fatias: 6 },
  { id: 'G', nome: 'Grande', fatias: 8 },
])
