import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import { auditDocument, parseTags } from '../src/htmlAudit.js'

const read = (path) => readFileSync(new URL(path, import.meta.url), 'utf8')
const prototype = read('../prototipo/index.html')
const wireframe = read('../../DesafioWireframe/wireframe.html')
const css = read('../../DesafioWireframe/wireframe.css')

const starts = (html) => parseTags(html).filter((tag) => !tag.closing)
const ids = (html) => new Set(starts(html).map((tag) => tag.attrs.id).filter(Boolean))

describe('auditoria de acessibilidade', () => {
  it('o wireframe passa em todas as regras do auditor', () => {
    assert.deepEqual(auditDocument(wireframe), [])
  })

  it('o protótipo passa em todas as regras do auditor', () => {
    assert.deepEqual(auditDocument(prototype), [])
  })

  it('cada seção usa aria-labelledby apontando para o próprio título', () => {
    const sections = starts(prototype).filter((tag) => tag.name === 'section')
    assert.ok(sections.length >= 7)
    for (const section of sections) {
      assert.ok(ids(prototype).has(section.attrs['aria-labelledby']), section.attrs['aria-labelledby'])
    }
  })

  it('placeholders de imagem têm papel img e descrição', () => {
    const placeholders = starts(prototype).filter((tag) => (tag.attrs.class ?? '').includes('wf-image'))
    assert.ok(placeholders.length >= 4)
    for (const placeholder of placeholders) {
      assert.equal(placeholder.attrs.role, 'img')
      assert.ok(placeholder.attrs['aria-label']?.length > 10)
    }
  })
})

describe('decisões de UX verificáveis', () => {
  it('Lei de Miller e Hick: três benefícios, três passos e três planos', () => {
    const countIn = (sectionId, className) => {
      const start = prototype.indexOf(`id="${sectionId}"`)
      const end = prototype.indexOf('</section>', start)
      return (prototype.slice(start, end).match(new RegExp(`<li class="${className}`, 'g')) ?? []).length
    }
    assert.equal(countIn('beneficios', 'wf-card'), 3)
    assert.equal(countIn('planos', 'wf-card'), 3)
    const steps = prototype.slice(prototype.indexOf('class="wf-steps"'), prototype.indexOf('</ol>', prototype.indexOf('class="wf-steps"')))
    assert.equal((steps.match(/<li>/g) ?? []).length, 3)
  })

  it('consistência: o CTA principal usa sempre o mesmo texto', () => {
    const ctas = prototype.match(/<a class="wf-btn[^"]*"[^>]*>([^<]+)<\/a>/g) ?? []
    const comecar = ctas.filter((cta) => cta.includes('Começar'))
    assert.ok(comecar.length >= 4)
    assert.ok(comecar.every((cta) => cta.endsWith('>Começar grátis</a>')))
  })

  it('Lei de Fitts: botões têm no mínimo 48 px de altura', () => {
    assert.match(css, /\.wf-btn \{[^}]*min-height: 48px/)
  })

  it('apenas um plano é destacado (ancoragem sem ambiguidade)', () => {
    assert.equal((prototype.match(/wf-featured/g) ?? []).length, 1)
  })

  it('o menu leva a seções que existem', () => {
    const links = starts(prototype).filter((tag) => tag.name === 'a' && tag.attrs.href?.startsWith('#'))
    for (const link of links) assert.ok(ids(prototype).has(link.attrs.href.slice(1)), link.attrs.href)
  })

  it('preços anuais e mensais estão definidos para os planos pagos', () => {
    const prices = starts(prototype).filter((tag) => tag.attrs['data-monthly'])
    assert.equal(prices.length, 2)
    for (const price of prices) {
      assert.match(price.attrs['data-monthly'], /\/mês$/)
      assert.match(price.attrs['data-yearly'], /\/ano$/)
    }
  })

  it('depoimentos se identificam como fictícios', () => {
    const captions = prototype.match(/<figcaption>[^<]+<\/figcaption>/g) ?? []
    assert.equal(captions.length, 2)
    assert.ok(captions.every((caption) => /fictíci[oa]/.test(caption)))
  })

  it('layout responsivo: grade em uma coluna abaixo de 760 px', () => {
    assert.match(css, /@media \(max-width: 760px\)[\s\S]*grid-template-columns: 1fr/)
  })
})

describe('anotações do protótipo', () => {
  const notes = starts(prototype).filter((tag) => tag.name === 'li' && tag.attrs['data-target'])

  it('há dez anotações numeradas', () => {
    assert.equal(notes.length, 10)
    assert.deepEqual(notes.map((note) => note.attrs.id), notes.map((_, index) => `nota-${index + 1}`))
  })

  it('cada anotação aponta para um título que existe', () => {
    for (const note of notes) assert.ok(ids(prototype).has(note.attrs['data-target']), note.attrs['data-target'])
  })

  it('o painel começa oculto e o botão declara aria-controls e aria-pressed', () => {
    const panel = starts(prototype).find((tag) => tag.attrs.id === 'notas')
    const button = starts(prototype).find((tag) => tag.attrs.id === 'toggleNotes')
    assert.ok('hidden' in panel.attrs)
    assert.equal(button.attrs['aria-controls'], 'notas')
    assert.equal(button.attrs['aria-pressed'], 'false')
  })
})
