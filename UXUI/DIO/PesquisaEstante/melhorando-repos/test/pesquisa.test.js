import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { describe, it } from 'node:test'
import { calcularVeredito, forcaDosGrupos, participantesDe, pontoCritico, priorizar, rice } from '../src/analise.js'
import { carregar } from '../src/carregar.js'
import { auditDocument } from '../src/htmlAudit.js'
import { escapar, gerarRelatorio } from '../src/relatorio.js'
import { encontrarDadosPessoais, validarPesquisa } from '../src/validar.js'

const { pesquisa, lintAntes, lintDepois } = carregar()
const copia = () => structuredClone(pesquisa)

describe('dados da pesquisa', () => {
  it('são consistentes e rastreáveis', () => {
    assert.deepEqual(validarPesquisa(pesquisa), [])
  })

  it('cada veredito declarado é o que as evidências sustentam', () => {
    assert.deepEqual(
      pesquisa.hipoteses.map((h) => [h.id, calcularVeredito(h, pesquisa)]),
      [['H1', 'confirmada'], ['H2', 'confirmada'], ['H3', 'refutada'], ['H4', 'confirmada'], ['H5', 'refutada']],
    )
  })

  it('o padrão mais forte é o registro fragmentado, citado pelas 5 pessoas', () => {
    const [primeiro] = forcaDosGrupos(pesquisa)
    assert.equal(primeiro.id, 'registro')
    assert.deepEqual(primeiro.participantes, ['P1', 'P2', 'P3', 'P4', 'P5'])
  })

  it('RICE prioriza "onde parei" e põe indicações por último', () => {
    assert.deepEqual(
      priorizar(pesquisa).map((o) => [o.id, o.rice]),
      [['OP1', 6], ['OP2', 4], ['OP3', 3.2], ['OP5', 2], ['OP4', 0.4]],
    )
  })

  it('o ponto crítico da jornada é "Trava no livro"', () => {
    assert.equal(pesquisa.jornada.etapas[pontoCritico(pesquisa.jornada)].nome, 'Trava no livro')
  })
})

describe('regras de evidência', () => {
  it('veredito exige 3 pessoas distintas, não 3 notas da mesma pessoa', () => {
    const p = copia()
    p.notas.push({ id: 'N90', participante: 'P1', grupo: 'metas', fala: 'a' }, { id: 'N91', participante: 'P1', grupo: 'metas', fala: 'b' })
    assert.equal(calcularVeredito({ aFavor: ['N09', 'N90', 'N91'], contra: [] }, p), 'inconclusiva')
    assert.equal(calcularVeredito({ aFavor: ['N22', 'N23', 'N24'], contra: ['N25', 'N04', 'N03'] }, p), 'inconclusiva')
    assert.equal(calcularVeredito({ aFavor: ['N22', 'N23', 'N24'], contra: ['N25', 'N01', 'N03'] }, p), 'confirmada')
    assert.equal(calcularVeredito({ aFavor: [], contra: ['N19', 'N20', 'N21'] }, p), 'refutada')
  })

  it('denuncia veredito declarado sem evidência suficiente', () => {
    const p = copia()
    p.hipoteses[1].aFavor = ['N07']
    assert.deepEqual(validarPesquisa(p), ['H2: declarada "confirmada", mas as evidências indicam "inconclusiva"'])
  })

  it('denuncia insight de uma pessoa só, insight órfão e grupo anedótico', () => {
    const p = copia()
    p.insights.push({ id: 'I9', texto: 'x', notas: ['N19'] })
    p.grupos.push({ id: 'solto', titulo: 'Solto' })
    p.notas.push({ id: 'N99', participante: 'P2', grupo: 'solto', fala: 'Só eu penso isso.' })
    assert.deepEqual(validarPesquisa(p), [
      'grupo "Solto" vem de menos de 2 participantes: é anedota, não padrão',
      'I9: precisa de notas de pelo menos 2 participantes',
      'I9: não gerou nenhuma oportunidade',
    ])
  })

  it('denuncia referências quebradas e ids duplicados', () => {
    const p = copia()
    p.notas.push({ ...p.notas[0] })
    p.notas.push({ id: 'N98', participante: 'P9', grupo: 'nenhum', fala: ' ' })
    p.hipoteses[0].aFavor.push('N77')
    p.oportunidades[0].insights.push('I8')
    p.jornada.etapas[0].oportunidades.push('OP9')
    p.jornada.etapas[1].dores.push('N66')
    p.personas[0].baseadaEm.push('P8')
    const erros = validarPesquisa(p)
    for (const esperado of [
      'nota N01 duplicado',
      'N98: participante P9 não existe',
      'N98: grupo nenhum não existe',
      'N98: fala vazia',
      'H1 cita a nota N77, que não existe',
      'OP1 cita o insight I8, que não existe',
      'etapa 1 da jornada cita a oportunidade OP9, que não existe',
      'etapa 2 da jornada cita a nota N66, que não existe',
      'Bruna, a leitora metódica: participante P8 não existe',
    ]) {
      assert.ok(erros.includes(esperado), esperado)
    }
  })

  it('persona só pode citar notas dos participantes em que se baseia', () => {
    const p = copia()
    p.personas[0].itens[0].notas.push('N07', 'N55')
    assert.deepEqual(validarPesquisa(p), [
      'Bruna, a leitora metódica: N07 é de P4, fora dos participantes da persona',
      'Bruna, a leitora metódica cita a nota N55, que não existe',
    ])
  })

  it('valida os números do RICE e da emoção', () => {
    const p = copia()
    Object.assign(p.oportunidades[0], { alcance: 9, impacto: 4, confianca: 1.5, esforco: 0 })
    p.jornada.etapas[0].emocao = 3
    p.notas[0].fala = 'x'.repeat(201)
    assert.deepEqual(validarPesquisa(p), [
      'N01: fala com mais de 200 caracteres',
      'OP1: alcance deve ser de 1 a 5 participantes',
      'OP1: impacto deve ser 0.25, 0.5, 1, 2, 3',
      'OP1: confiança deve estar entre 0 e 1',
      'OP1: esforço deve ser positivo',
      'etapa 1 da jornada: emoção deve ser um inteiro de -2 a 2',
    ])
    assert.equal(rice({ alcance: 3, impacto: 1, confianca: 1, esforco: 3 }), 1)
  })
})

describe('confidencialidade', () => {
  it('detecta e-mail, telefone, CPF e @perfil', () => {
    assert.deepEqual(encontrarDadosPessoais('fale comigo em ana@exemplo.com'), ['e-mail'])
    assert.deepEqual(encontrarDadosPessoais('meu número é (15) 99876-5432'), ['telefone'])
    assert.deepEqual(encontrarDadosPessoais('CPF 123.456.789-09'), ['CPF'])
    assert.deepEqual(encontrarDadosPessoais('me segue no @leitora_voraz'), ['perfil de rede social'])
    assert.deepEqual(encontrarDadosPessoais('Li 24 livros em 2025, 300 páginas por mês.'), [])
  })

  it('a pesquisa recusa notas e perfis com dado pessoal', () => {
    const p = copia()
    p.notas[2].fala += ' Me chama no @bruna.lê'
    p.participantes[0].perfil += ', contato ana@exemplo.com'
    assert.deepEqual(validarPesquisa(p), ['perfil de P1 contém e-mail', 'N03: contém perfil de rede social'])
  })

  it('nenhum participante aparece por nome, só por código', () => {
    assert.ok(pesquisa.participantes.every((p) => /^P\d+$/.test(p.id) && !('nome' in p)))
    assert.deepEqual(participantesDe(['N01', 'N19', 'N02'], pesquisa), ['P1'])
  })
})

describe('relatório gerado', () => {
  const html = gerarRelatorio(pesquisa, { lintAntes, lintDepois })

  it('está em dia com os dados (rode npm run relatorio após editar)', () => {
    assert.equal(readFileSync(new URL('../relatorio/index.html', import.meta.url), 'utf8'), html)
  })

  it('passa no auditor de HTML e avisa que as entrevistas são simuladas', () => {
    assert.deepEqual(auditDocument(html), [])
    assert.match(html, /Entrevistas simuladas/)
    assert.doesNotMatch(gerarRelatorio({ ...pesquisa, simulada: false }, { lintAntes, lintDepois }), /Entrevistas simuladas/)
  })

  it('escapa o texto dos dados', () => {
    assert.equal(escapar(`<b>"Ana" & 'Bia'</b>`), '&lt;b&gt;&quot;Ana&quot; &amp; &#39;Bia&#39;&lt;/b&gt;')
  })
})
