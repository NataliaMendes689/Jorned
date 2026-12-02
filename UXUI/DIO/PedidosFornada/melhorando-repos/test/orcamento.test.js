import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import { calcularOrcamento, dividirEmParcelas } from '../src/orcamento.js'

const dados = JSON.parse(readFileSync(new URL('../dados/orcamento.json', import.meta.url), 'utf8'))
const markdown = readFileSync(new URL('../../DesafioPedidos/03-orcamento.md', import.meta.url), 'utf8')

describe('orçamento', () => {
  it('as etapas e horas são as mesmas da proposta da primeira entrega', () => {
    const linhas = [...markdown.matchAll(/^\| \d \| ([^|]+) \| [^|]+ \| (\d+) \|$/gm)].map(([, nome, horas]) => ({
      nome: nome.trim(),
      horas: Number(horas),
    }))
    assert.deepEqual(linhas, dados.etapas)
  })

  it('sem reserva nem imposto, reproduz o total da primeira entrega', () => {
    const simples = calcularOrcamento({ etapas: dados.etapas, valorHora: dados.valorHora })
    assert.equal(simples.horas, 92)
    assert.equal(simples.total, 782000)
    assert.match(markdown, /\*\*R\$ 7\.820,00\*\*/)
  })

  it('com 10% de contingência e 6% de imposto embutido', () => {
    const o = calcularOrcamento(dados)
    assert.deepEqual(
      { servico: o.servico, reserva: o.reserva, imposto: o.imposto, total: o.total },
      { servico: 782000, reserva: 78200, imposto: 54906, total: 915106 },
    )
    // O imposto é 6% do preço final, não do custo: 6% × 9.151,06 ≈ 549,06.
    assert.ok(Math.abs(o.imposto - o.total * 0.06) < 1)
    assert.deepEqual(o.parcelas, [366042, 274532, 274532])
    assert.equal(o.parcelas.reduce((a, b) => a + b), o.total)
  })

  it('divide em parcelas sem perder centavos', () => {
    assert.deepEqual(dividirEmParcelas(100, [33, 33, 34]), [33, 33, 34])
    assert.deepEqual(dividirEmParcelas(1000, [33, 33, 34]), [330, 330, 340])
    assert.deepEqual(dividirEmParcelas(10, [33, 33, 34]), [3, 3, 4])
    assert.deepEqual(dividirEmParcelas(1, [50, 50]), [1, 0])
    for (const total of [1, 7, 99, 100003]) {
      assert.equal(dividirEmParcelas(total, [40, 30, 30]).reduce((a, b) => a + b), total)
    }
  })

  it('recusa parcelas que não somam 100% e alíquota impossível', () => {
    assert.throws(() => calcularOrcamento({ ...dados, parcelas: [50, 30] }), /somar 100%/)
    assert.throws(() => calcularOrcamento({ ...dados, aliquota: 1 }), /alíquota/)
  })
})
