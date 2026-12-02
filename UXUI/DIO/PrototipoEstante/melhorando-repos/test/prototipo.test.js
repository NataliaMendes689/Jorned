import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import { contrastRatio, parseHex, readTokens, relativeLuminance } from '../src/contraste.js'
import { auditFlow, buildFlow, reachableFrom } from '../src/fluxo.js'
import { auditDocument, parseTags } from '../src/htmlAudit.js'

const read = (path) => readFileSync(new URL(path, import.meta.url), 'utf8')
const original = read('../../DesafioPrototipo/prototipo.html')
const improved = read('../prototipo/index.html')
const tokens = readTokens(read('../prototipo/prototipo.css'))
const starts = (html) => parseTags(html).filter((tag) => !tag.closing)

describe('estrutura e acessibilidade do HTML', () => {
  it('as duas versões passam no auditor', () => {
    assert.deepEqual(auditDocument(original), [])
    assert.deepEqual(auditDocument(improved), [])
  })

  it('cada tela é rotulada pelo próprio título', () => {
    const ids = new Set(starts(improved).map((t) => t.attrs.id).filter(Boolean))
    const screens = starts(improved).filter((t) => t.name === 'section')
    assert.equal(screens.length, 7)
    for (const screen of screens) assert.ok(ids.has(screen.attrs['aria-labelledby']), screen.attrs.id)
  })

  it('a aba ativa de cada tela usa aria-current="page"', () => {
    const active = starts(improved).filter((t) => t.name === 'a' && (t.attrs.class ?? '') === 'active' && ['#inicio', '#buscar', '#metas'].includes(t.attrs.href))
    assert.ok(active.length >= 7)
    for (const tab of active) assert.equal(tab.attrs['aria-current'], 'page', tab.attrs.href)
  })

  it('feedback e estado vazio são anunciados com role="status"', () => {
    for (const id of ['adicionado', 'sem-resultado']) {
      const start = improved.indexOf(`id="${id}"`)
      const end = improved.indexOf('</section>', start)
      assert.match(improved.slice(start, end), /role="status"/, id)
    }
  })
})

describe('fluxo de navegação como grafo', () => {
  it('primeira entrega: 5 telas, todas alcançáveis e sem beco sem saída', () => {
    const flow = buildFlow(original)
    assert.deepEqual([...flow.keys()], ['inicio', 'lista', 'livro', 'buscar', 'metas'])
    assert.deepEqual(auditFlow(flow, 'inicio'), [])
  })

  it('versão avançada: 7 telas, todas alcançáveis e sem beco sem saída', () => {
    const flow = buildFlow(improved)
    assert.equal(flow.size, 7)
    assert.deepEqual(auditFlow(flow, 'inicio'), [])
  })

  it('Grid View e List View alternam entre si', () => {
    const flow = buildFlow(improved)
    assert.ok(flow.get('inicio').includes('lista'))
    assert.ok(flow.get('lista').includes('inicio'))
  })

  it('o toast de "adicionado" permite desfazer (controle e liberdade)', () => {
    assert.ok(buildFlow(improved).get('adicionado').includes('buscar'))
  })

  it('aponta link quebrado, beco sem saída, tela órfã e início inexistente', () => {
    const html = `
      <section class="screen" id="a"><a href="#b">b</a><a href="#x">x</a><section><a href="#a">in</a></section></section>
      <section class="screen" id="b"><a href="#b">self</a></section>
      <section class="screen" id="c"><a href="#a">a</a></section>`
    const flow = buildFlow(html)
    assert.deepEqual(flow.get('a'), ['b', 'x', 'a'])
    assert.deepEqual(auditFlow(flow, 'a'), [
      '"a" leva para "x", que não existe',
      '"b" é um beco sem saída',
      '"c" não é alcançável a partir de "a"',
    ])
    assert.deepEqual(auditFlow(flow, 'z'), ['a tela inicial "z" não existe'])
    assert.deepEqual([...reachableFrom(flow, 'c')].sort(), ['a', 'b', 'c', 'x'])
  })
})

describe('contraste WCAG dos tokens', () => {
  it('calcula a fórmula da WCAG nos extremos e com hex curto', () => {
    assert.equal(contrastRatio('#000', '#fff'), 21)
    assert.equal(contrastRatio('#777777', '#777'), 1)
    assert.deepEqual(parseHex('#2f5d50'), [47, 93, 80])
    assert.equal(relativeLuminance('#ffffff'), 1)
    assert.throws(() => parseHex('verde'), /cor inválida/)
  })

  it('lê os tokens do :root e ignora CSS sem :root', () => {
    assert.equal(tokens.primary, '#2f5d50')
    assert.deepEqual(readTokens('body { color: red; }'), {})
  })

  const pairs = [
    ['texto principal no fundo', tokens.ink, tokens.bg],
    ['texto secundário no fundo', tokens.muted, tokens.bg],
    ['texto secundário no cartão', tokens.muted, tokens.surface],
    ['botão primário', tokens['primary-ink'], tokens.primary],
    ['link primário no cartão', tokens.primary, tokens.surface],
    ['ação do toast', tokens.accent, tokens.ink],
    ['etiqueta "Lido"', '#6b4a12', '#f5e6c8'],
    ['etiqueta de progresso', tokens.primary, '#dbe9e4'],
  ]
  for (const [name, fg, bg] of pairs) {
    it(`${name} atinge AA (4,5:1)`, () => {
      assert.ok(contrastRatio(fg, bg) >= 4.5, `${name}: ${contrastRatio(fg, bg).toFixed(2)}:1`)
    })
  }
})
