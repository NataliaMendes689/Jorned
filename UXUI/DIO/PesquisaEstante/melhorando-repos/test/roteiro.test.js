import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { carregar } from '../src/carregar.js'
import { extrairPerguntas, lintPergunta, lintRoteiro, palavras } from '../src/roteiro.js'

const ids = (texto) => lintPergunta(texto).map((p) => p.id)

describe('linter de roteiro', () => {
  it('acha 3 perguntas enviesadas no roteiro da primeira entrega', () => {
    const { perguntasAntes, lintAntes } = carregar()
    assert.equal(perguntasAntes.length, 12)
    assert.deepEqual(
      lintAntes.map((item) => [item.numero, item.problemas.map((p) => p.id)]),
      [[3, ['dupla']], [7, ['dupla']], [10, ['fechada', 'hipotetica', 'solucao']]],
    )
  })

  it('o roteiro revisado, com a triagem, não tem nenhum problema', () => {
    assert.deepEqual(carregar().lintDepois, [])
  })

  it('aplica cada regra', () => {
    assert.deepEqual(ids('Você lê todo dia?'), ['fechada'])
    assert.deepEqual(ids('Você não acha que ler antes de dormir é melhor?'), ['fechada', 'indutiva'])
    assert.deepEqual(ids('Ler à noite é mais fácil, né?'), ['indutiva'])
    assert.deepEqual(ids('Quanto você pagaria pela versão premium?'), ['hipotetica'])
    assert.deepEqual(ids('O que você achou das notificações?'), ['solucao'])
    assert.deepEqual(ids(`Conte ${'muito '.repeat(30)}sobre isso.`), ['longa'])
    assert.deepEqual(ids('Conte sobre a última vez em que você leu no ônibus.'), [])
  })

  it('reconhece palavras acentuadas inteiras, onde o \\b do JavaScript falha', () => {
    assert.equal(/você\b/i.test('você lê?'), false)
    assert.equal(palavras('você').test('você lê?'), true)
    assert.equal(palavras('app').test('aplicativo'), false)
  })

  it('extrai só as linhas numeradas do Markdown', () => {
    assert.deepEqual(extrairPerguntas('# Título\n\n1. Primeira?\n- item\n12. Segunda?\n'), ['Primeira?', 'Segunda?'])
    assert.deepEqual(lintRoteiro(['Como foi?']), [])
  })
})
