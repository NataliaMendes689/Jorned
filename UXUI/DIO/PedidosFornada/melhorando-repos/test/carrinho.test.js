import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import {
  REGRAS,
  adicionar,
  alterarQuantidade,
  avaliarCupom,
  chaveDoItem,
  descreverItem,
  formatarReais,
  janelaDeEntrega,
  lerReais,
  precoUnitario,
  resumir,
  validarCheckout,
} from '../src/carrinho.js'

const margheritaM = { sabores: ['margherita'], tamanho: 'M', borda: false }
const refri = { sabores: ['refrigerante'] }
const carrinhoDoPrototipo = () => adicionar(adicionar([], margheritaM), refri)

describe('preço da pizza', () => {
  it('soma a borda recheada ao tamanho', () => {
    assert.equal(precoUnitario({ sabores: ['margherita'], tamanho: 'P' }), 3990)
    assert.equal(precoUnitario({ sabores: ['margherita'], tamanho: 'G', borda: true }), 6790)
    assert.equal(precoUnitario(refri), 1400)
  })

  it('meio a meio cobra o sabor mais caro', () => {
    assert.equal(precoUnitario({ sabores: ['margherita', 'quatro-queijos'], tamanho: 'M' }), 5690)
    assert.equal(precoUnitario({ sabores: ['quatro-queijos', 'calabresa'], tamanho: 'G', borda: true }), 7490)
  })

  it('recusa combinações impossíveis', () => {
    assert.throws(() => precoUnitario({ sabores: ['margherita', 'calabresa'], tamanho: 'P' }), /média ou na grande/)
    assert.throws(() => precoUnitario({ sabores: ['margherita', 'brownie'], tamanho: 'M' }), /só vale para pizzas/)
    assert.throws(() => precoUnitario({ sabores: ['margherita', 'calabresa', 'quatro-queijos'], tamanho: 'G' }), /1 ou 2 sabores/)
    assert.throws(() => precoUnitario({ sabores: ['margherita'], tamanho: 'XG' }), /tamanho inválido/)
    assert.throws(() => precoUnitario({ sabores: ['lasanha'], tamanho: 'M' }), /produto inexistente/)
  })

  it('descreve o item como o cliente fala', () => {
    assert.equal(descreverItem(margheritaM), 'Margherita média')
    assert.equal(
      descreverItem({ sabores: ['calabresa', 'quatro-queijos'], tamanho: 'G', borda: true }),
      'Meio Calabresa / meio Quatro queijos grande, borda de catupiry',
    )
    assert.equal(descreverItem(refri), 'Refrigerante 2 L')
  })
})

describe('carrinho', () => {
  it('a mesma configuração soma quantidade, e a ordem dos sabores não importa', () => {
    const meio = { sabores: ['calabresa', 'margherita'], tamanho: 'G' }
    let carrinho = adicionar([], meio)
    carrinho = adicionar(carrinho, { ...meio, sabores: ['margherita', 'calabresa'] }, 2)
    assert.equal(carrinho.length, 1)
    assert.equal(carrinho[0].quantidade, 3)
    assert.notEqual(chaveDoItem(meio), chaveDoItem({ ...meio, observacao: 'sem cebola' }))
  })

  it('limita a quantidade a 10 e remove a linha ao chegar a zero', () => {
    let carrinho = adicionar([], refri, 12)
    assert.equal(carrinho[0].quantidade, REGRAS.maxQuantidade)
    carrinho = alterarQuantidade(carrinho, carrinho[0].chave, 5)
    assert.equal(carrinho[0].quantidade, 10)
    assert.deepEqual(alterarQuantidade(carrinho, carrinho[0].chave, -10), [])
    assert.equal(alterarQuantidade(carrinho, 'outra', -1)[0].quantidade, 10)
  })

  it('reproduz os números fixos do protótipo da primeira entrega', () => {
    const r = resumir(carrinhoDoPrototipo())
    assert.deepEqual(
      [r.subtotal, r.taxaEntrega, r.total, r.faltaParaFreteGratis, r.itens],
      [6390, 690, 7080, 1610, 2],
    )
    const html = readFileSync(new URL('../../DesafioPedidos/prototipo/index.html', import.meta.url), 'utf8')
    for (const valor of [r.subtotal, r.taxaEntrega, r.total, r.faltaParaFreteGratis]) {
      assert.ok(html.includes(formatarReais(valor).replace('R$ ', '')), formatarReais(valor))
    }
  })

  it('os preços por tamanho e borda do protótipo CSS batem com a regra', () => {
    const html = readFileSync(new URL('../../DesafioPedidos/prototipo/index.html', import.meta.url), 'utf8')
    const spans = Object.fromEntries([...html.matchAll(/<span class="([pmg][01])">([\d,]+)<\/span>/g)].map(([, k, v]) => [k, v]))
    for (const tamanho of ['P', 'M', 'G']) {
      for (const borda of [false, true]) {
        const esperado = formatarReais(precoUnitario({ sabores: ['margherita'], tamanho, borda })).replace('R$ ', '')
        assert.equal(spans[`${tamanho.toLowerCase()}${borda ? 1 : 0}`], esperado)
      }
    }
  })
})

describe('cupons, entrega e pedido mínimo', () => {
  it('BEMVINDO dá R$ 10 a partir de R$ 50 e FORNADA10 tem teto de R$ 20', () => {
    assert.equal(avaliarCupom(' bemvindo ', 6390).desconto, 1000)
    assert.equal(avaliarCupom('BEMVINDO', 4990).mensagem, 'Válido para pedidos a partir de R$ 50,00')
    assert.equal(avaliarCupom('FORNADA10', 6390).desconto, 639)
    assert.equal(avaliarCupom('FORNADA10', 30000).desconto, 2000)
    assert.deepEqual(avaliarCupom('PIZZAGRATIS', 6390), { codigo: 'PIZZAGRATIS', desconto: 0, mensagem: 'Cupom não encontrado' })
    assert.equal(avaliarCupom('', 6390).mensagem, '')
  })

  it('a entrega grátis considera o valor depois do desconto', () => {
    let carrinho = adicionar([], { sabores: ['quatro-queijos'], tamanho: 'G' })
    carrinho = adicionar(carrinho, refri)
    assert.equal(resumir(carrinho).taxaEntrega, 0)
    const comCupom = resumir(carrinho, { cupom: 'BEMVINDO' })
    assert.deepEqual([comCupom.taxaEntrega, comCupom.total, comCupom.faltaParaFreteGratis], [690, 7780, 910])
  })

  it('bloqueia abaixo do pedido mínimo e carrinho vazio não cobra entrega', () => {
    const r = resumir(adicionar([], refri))
    assert.deepEqual([r.podeFinalizar, r.faltaParaMinimo], [false, 1600])
    const vazio = resumir([])
    assert.deepEqual([vazio.podeFinalizar, vazio.taxaEntrega, vazio.total], [false, 0, 0])
    assert.equal(resumir(carrinhoDoPrototipo()).podeFinalizar, true)
  })
})

describe('checkout', () => {
  const ok = { rua: 'Rua das Oliveiras', numero: '120', cep: '18000-000', pagamento: 'pix' }

  it('aceita um pedido completo', () => {
    assert.deepEqual(validarCheckout(ok, 7080), {})
    assert.deepEqual(validarCheckout({ ...ok, pagamento: 'dinheiro', trocoPara: '' }, 7080), {})
    assert.deepEqual(validarCheckout({ ...ok, pagamento: 'dinheiro', trocoPara: 'R$ 100,00' }, 7080), {})
  })

  it('aponta cada campo com problema', () => {
    assert.deepEqual(validarCheckout({}, 7080), {
      rua: 'Informe a rua',
      numero: 'Informe o número',
      cep: 'CEP no formato 00000-000',
      pagamento: 'Escolha como pagar',
    })
    assert.deepEqual(validarCheckout({ ...ok, pagamento: 'dinheiro', trocoPara: '50' }, 7080), {
      trocoPara: 'O troco precisa ser para R$ 70,80 ou mais',
    })
    assert.deepEqual(validarCheckout({ ...ok, pagamento: 'dinheiro', trocoPara: 'cem' }, 7080), { trocoPara: 'Valor inválido' })
  })

  it('lê e formata reais sem erro de ponto flutuante', () => {
    assert.equal(lerReais('1.234,56'), 123456)
    assert.equal(lerReais('100'), 10000)
    assert.ok(Number.isNaN(lerReais('10,999')))
    assert.equal(formatarReais(7080), 'R$ 70,80')
  })

  it('calcula a janela de entrega, inclusive depois da meia-noite', () => {
    assert.equal(janelaDeEntrega(new Date(2026, 11, 4, 20, 0)), '20h40 e 20h50')
    assert.equal(janelaDeEntrega(new Date(2026, 11, 4, 23, 30)), '00h10 e 00h20')
  })
})
