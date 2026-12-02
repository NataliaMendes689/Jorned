/**
 * Mapa de navegação do protótipo interativo: tela → telas que ela pode abrir.
 * É a mesma tabela que o roteador usa, e os testes a auditam como grafo
 * (sem tela órfã, sem beco sem saída, sem destino inexistente).
 */
export const ROTAS = Object.freeze({
  inicio: ['produto', 'carrinho', 'pedidos'],
  produto: ['inicio', 'carrinho', 'pedidos'],
  carrinho: ['inicio', 'checkout', 'pedidos'],
  checkout: ['carrinho', 'acompanhar'],
  acompanhar: ['inicio', 'pedidos'],
  pedidos: ['inicio', 'carrinho', 'acompanhar'],
})

/** "#produto/calabresa" → { tela: 'produto', parametro: 'calabresa' }; desconhecida volta ao início. */
export function lerRota(hash) {
  const [tela = '', parametro = ''] = hash.replace(/^#/, '').split('/')
  return tela in ROTAS ? { tela, parametro } : { tela: 'inicio', parametro: '' }
}

export function comoGrafo() {
  return new Map(Object.entries(ROTAS).map(([tela, destinos]) => [tela, [...destinos]]))
}
