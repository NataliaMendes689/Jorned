import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import { contrastRatio, readTokens } from '../src/contraste.js'
import { auditFlow, buildFlow } from '../src/fluxo.js'
import { auditDocument, parseTags } from '../src/htmlAudit.js'
import { ROTAS, comoGrafo, lerRota } from '../src/rotas.js'

const ler = (caminho) => readFileSync(new URL(caminho, import.meta.url), 'utf8')
const original = ler('../../DesafioPedidos/prototipo/index.html')
const guia = ler('../../DesafioPedidos/design-system.html')
const interativo = ler('../prototipo/index.html')
const tokens = readTokens(ler('../../DesafioPedidos/prototipo/tokens.css'))

describe('HTML', () => {
  it('protótipos e guia do design system passam no auditor', () => {
    assert.deepEqual(auditDocument(original), [])
    assert.deepEqual(auditDocument(guia), [])
    assert.deepEqual(auditDocument(interativo), [])
  })

  it('a versão interativa reaproveita os tokens da primeira entrega (fonte única)', () => {
    assert.match(interativo, /href="\.\.\/\.\.\/DesafioPedidos\/prototipo\/tokens\.css"/)
  })

  it('a versão interativa declara Content-Security-Policy', () => {
    assert.match(interativo, /http-equiv="Content-Security-Policy"/)
  })
})

describe('fluxo de navegação', () => {
  it('primeira entrega: 6 telas, todas alcançáveis e sem beco sem saída', () => {
    const fluxo = buildFlow(original)
    assert.deepEqual([...fluxo.keys()], ['inicio', 'produto', 'carrinho', 'checkout', 'acompanhar', 'pedidos'])
    assert.deepEqual(auditFlow(fluxo, 'inicio'), [])
  })

  it('versão interativa: o mapa de rotas também é um grafo sem falhas', () => {
    assert.deepEqual(auditFlow(comoGrafo(), 'inicio'), [])
  })

  it('cada rota tem uma tela no HTML, e cada tela tem uma rota', () => {
    const telas = parseTags(interativo)
      .filter((t) => !t.closing && t.name === 'section' && (t.attrs.class ?? '').includes('screen'))
      .map((t) => t.attrs.id)
    assert.deepEqual(telas.sort(), Object.keys(ROTAS).sort())
  })

  it('lê rotas com parâmetro e volta ao início em rota desconhecida', () => {
    assert.deepEqual(lerRota('#produto/calabresa'), { tela: 'produto', parametro: 'calabresa' })
    assert.deepEqual(lerRota('#carrinho'), { tela: 'carrinho', parametro: '' })
    assert.deepEqual(lerRota('#admin'), { tela: 'inicio', parametro: '' })
    assert.deepEqual(lerRota(''), { tela: 'inicio', parametro: '' })
  })
})

describe('contraste WCAG dos tokens', () => {
  const pares = [
    ['texto no fundo', tokens.ink, tokens.bg],
    ['texto de apoio no fundo', tokens.muted, tokens.bg],
    ['texto de apoio no cartão', tokens.muted, tokens.surface],
    ['botão principal', tokens['brand-ink'], tokens.brand],
    ['preço e links no cartão', tokens.brand, tokens.surface],
    ['preço e links no fundo', tokens.brand, tokens.bg],
    ['mensagens de erro', tokens['brand-dark'], tokens.bg],
    ['selo de entrega grátis', tokens.success, tokens['success-soft']],
    ['selo "Mais pedida"', tokens.ink, tokens['accent-soft']],
    ['botão desabilitado', tokens.muted, tokens.line],
  ]
  for (const [nome, frente, fundo] of pares) {
    it(`${nome} atinge AA (4,5:1)`, () => {
      assert.ok(contrastRatio(frente, fundo) >= 4.5, `${nome}: ${contrastRatio(frente, fundo).toFixed(2)}:1`)
    })
  }

  it('o laranja de destaque não serve para texto, e o guia avisa', () => {
    assert.ok(contrastRatio(tokens.accent, tokens.surface) < 4.5)
    assert.match(ler('../../DesafioPedidos/02-design-system.md'), /Destaques decorativos, nunca texto/)
  })
})
