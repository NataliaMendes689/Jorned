/**
 * Regras de negócio do pedido, sem DOM: preço da pizza, carrinho, cupom,
 * entrega e checkout. Todo valor é inteiro em centavos, para que 0,1 + 0,2
 * nunca vire 0,30000000000000004 num total.
 */
import { CARDAPIO } from './cardapio.js'

export const REGRAS = Object.freeze({
  pedidoMinimo: 3000,
  freteGratisAPartirDe: 8000,
  taxaEntrega: 690,
  bordaRecheada: 800,
  maxQuantidade: 10,
})

export const CUPONS = Object.freeze({
  BEMVINDO: { tipo: 'valor', valor: 1000, minimo: 5000 },
  FORNADA10: { tipo: 'percentual', valor: 10, minimo: 0, teto: 2000 },
})

export const ETAPAS_PEDIDO = Object.freeze(['Pedido recebido', 'Preparando no forno', 'Saiu para entrega', 'Entregue'])

const produto = (id) => {
  const encontrado = CARDAPIO.find((p) => p.id === id)
  if (!encontrado) throw new Error(`produto inexistente: ${id}`)
  return encontrado
}

/**
 * Preço unitário. Meio a meio cobra o sabor mais caro no tamanho escolhido,
 * a regra mais comum entre pizzarias, e só existe na média e na grande.
 */
export function precoUnitario({ sabores, tamanho, borda = false }) {
  const pizzas = sabores.map(produto)
  if (pizzas.length === 1 && !pizzas[0].precos) return pizzas[0].preco
  if (pizzas.length < 1 || pizzas.length > 2) throw new Error('uma pizza tem 1 ou 2 sabores')
  if (pizzas.some((p) => !p.precos)) throw new Error('meio a meio só vale para pizzas')
  if (pizzas.length === 2 && tamanho === 'P') throw new Error('meio a meio só na média ou na grande')
  const base = Math.max(...pizzas.map((p) => p.precos[tamanho] ?? Number.NaN))
  if (Number.isNaN(base)) throw new Error(`tamanho inválido: ${tamanho}`)
  return base + (borda ? REGRAS.bordaRecheada : 0)
}

/** Identidade do item: mesma configuração soma quantidade em vez de duplicar a linha. */
export function chaveDoItem({ sabores, tamanho = '', borda = false, observacao = '' }) {
  return [[...sabores].sort().join('+'), tamanho, borda ? 'borda' : '', observacao.trim().toLowerCase()].join('|')
}

export function descreverItem({ sabores, tamanho, borda }) {
  const nomes = sabores.map((id) => produto(id).nome)
  if (!produto(sabores[0]).precos) return nomes[0]
  const tamanhoNome = { P: 'pequena', M: 'média', G: 'grande' }[tamanho]
  const sabor = nomes.length === 2 ? `Meio ${nomes[0]} / meio ${nomes[1]}` : nomes[0]
  return `${sabor} ${tamanhoNome}${borda ? ', borda de catupiry' : ''}`
}

export function adicionar(carrinho, item, quantidade = 1) {
  const chave = chaveDoItem(item)
  const existente = carrinho.find((linha) => linha.chave === chave)
  if (existente) return alterarQuantidade(carrinho, chave, quantidade)
  const novo = { ...item, chave, quantidade: Math.min(quantidade, REGRAS.maxQuantidade), unitario: precoUnitario(item) }
  return [...carrinho, novo]
}

/** Soma `delta` à quantidade; a linha some ao chegar a zero e para no máximo permitido. */
export function alterarQuantidade(carrinho, chave, delta) {
  return carrinho
    .map((linha) =>
      linha.chave === chave
        ? { ...linha, quantidade: Math.min(linha.quantidade + delta, REGRAS.maxQuantidade) }
        : linha,
    )
    .filter((linha) => linha.quantidade > 0)
}

export function avaliarCupom(codigo, subtotal) {
  const normalizado = codigo.trim().toUpperCase()
  if (!normalizado) return { codigo: '', desconto: 0, mensagem: '' }
  const cupom = CUPONS[normalizado]
  if (!cupom) return { codigo: normalizado, desconto: 0, mensagem: 'Cupom não encontrado' }
  if (subtotal < cupom.minimo) {
    return {
      codigo: normalizado,
      desconto: 0,
      mensagem: `Válido para pedidos a partir de ${formatarReais(cupom.minimo)}`,
    }
  }
  const bruto = cupom.tipo === 'valor' ? cupom.valor : Math.round((subtotal * cupom.valor) / 100)
  const desconto = Math.min(bruto, cupom.teto ?? bruto, subtotal)
  return { codigo: normalizado, desconto, mensagem: `Cupom aplicado: −${formatarReais(desconto)}` }
}

/** Resumo do carrinho. A entrega grátis considera o valor já com desconto. */
export function resumir(carrinho, { cupom = '' } = {}) {
  const subtotal = carrinho.reduce((soma, linha) => soma + linha.unitario * linha.quantidade, 0)
  const avaliado = avaliarCupom(cupom, subtotal)
  const aposDesconto = subtotal - avaliado.desconto
  const freteGratis = aposDesconto >= REGRAS.freteGratisAPartirDe
  const taxaEntrega = carrinho.length === 0 || freteGratis ? 0 : REGRAS.taxaEntrega
  return {
    itens: carrinho.reduce((soma, linha) => soma + linha.quantidade, 0),
    subtotal,
    cupom: avaliado,
    taxaEntrega,
    total: aposDesconto + taxaEntrega,
    faltaParaFreteGratis: freteGratis ? 0 : REGRAS.freteGratisAPartirDe - aposDesconto,
    faltaParaMinimo: Math.max(REGRAS.pedidoMinimo - aposDesconto, 0),
    podeFinalizar: carrinho.length > 0 && aposDesconto >= REGRAS.pedidoMinimo,
  }
}

/** Valida o checkout e devolve um objeto campo → mensagem; vazio significa pronto. */
export function validarCheckout({ rua = '', numero = '', cep = '', pagamento = '', trocoPara = '' }, total) {
  const erros = {}
  if (rua.trim().length < 3) erros.rua = 'Informe a rua'
  if (!/^\d+[a-zA-Z]?$/.test(numero.trim())) erros.numero = 'Informe o número'
  if (!/^\d{5}-?\d{3}$/.test(cep.trim())) erros.cep = 'CEP no formato 00000-000'
  if (!['pix', 'cartao', 'dinheiro'].includes(pagamento)) erros.pagamento = 'Escolha como pagar'
  if (pagamento === 'dinheiro' && trocoPara.trim()) {
    const valor = lerReais(trocoPara)
    if (Number.isNaN(valor)) erros.trocoPara = 'Valor inválido'
    else if (valor < total) erros.trocoPara = `O troco precisa ser para ${formatarReais(total)} ou mais`
  }
  return erros
}

const REAIS = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export function formatarReais(centavos) {
  return REAIS.format(centavos / 100).replace(/\s/u, ' ')
}

/** Lê "100", "100,00", "R$ 1.234,50" e devolve centavos; NaN se não for valor. */
export function lerReais(texto) {
  const limpo = texto.replace(/R\$|\s/gu, '').replace(/\./g, '').replace(',', '.')
  if (!/^\d+(\.\d{1,2})?$/.test(limpo)) return Number.NaN
  return Math.round(Number(limpo) * 100)
}

/** Previsão de entrega: de 40 a 50 minutos depois do pedido, em "HHhMM". */
export function janelaDeEntrega(horario) {
  const hhmm = (minutos) => {
    const total = (horario.getHours() * 60 + horario.getMinutes() + minutos) % (24 * 60)
    return `${String(Math.floor(total / 60)).padStart(2, '0')}h${String(total % 60).padStart(2, '0')}`
  }
  return `${hhmm(40)} e ${hhmm(50)}`
}
