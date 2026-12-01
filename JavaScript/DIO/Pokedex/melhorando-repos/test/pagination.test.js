import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { nextPage } from '../src/pagination.js'

describe('nextPage', () => {
  it('começa do zero com o tamanho da página', () => {
    assert.deepEqual(nextPage(0, 12, 151), { offset: 0, limit: 12 })
  })

  it('reduz a última página para não passar de 151', () => {
    assert.deepEqual(nextPage(144, 12, 151), { offset: 144, limit: 7 })
  })

  it('retorna null quando tudo já foi carregado', () => {
    assert.equal(nextPage(151, 12, 151), null)
    assert.equal(nextPage(160, 12, 151), null)
  })

  it('rejeita valores inválidos', () => {
    assert.throws(() => nextPage(0, 0, 151), RangeError)
    assert.throws(() => nextPage(-1, 10, 151), RangeError)
    assert.throws(() => nextPage(0.5, 10, 151), TypeError)
  })

  it('carrega exatamente 151 itens somando todas as páginas', () => {
    let loaded = 0
    let page
    while ((page = nextPage(loaded, 12, 151))) loaded += page.limit
    assert.equal(loaded, 151)
  })
})
