import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { filterProjects, projectTags, safeHref, safeImageSrc, validateProfile } from '../src/profile.js'
import { readProfile } from './helpers.js'

describe('safeHref', () => {
  it('aceita https, http e mailto', () => {
    assert.equal(safeHref('https://github.com/x'), 'https://github.com/x')
    assert.equal(safeHref('http://exemplo.com'), 'http://exemplo.com/')
    assert.equal(safeHref('mailto:a@b.com'), 'mailto:a@b.com')
  })

  it('recusa javascript:, data:, relativos e valores que não são texto', () => {
    for (const url of ['javascript:alert(1)', 'JaVaScRiPt:alert(1)', 'data:text/html,x', '/local', 'não é url', 42, null]) {
      assert.equal(safeHref(url), null, String(url))
    }
  })
})

describe('safeImageSrc', () => {
  it('aceita caminho relativo e https', () => {
    assert.equal(safeImageSrc('data/imgs/js.png'), 'data/imgs/js.png')
    assert.equal(safeImageSrc('https://github.com/x.png'), 'https://github.com/x.png')
  })

  it('recusa http, javascript:, data: e vazio', () => {
    for (const src of ['http://x.com/a.png', 'javascript:alert(1)', 'data:image/png;base64,AA', '  ', undefined]) {
      assert.equal(safeImageSrc(src), null, String(src))
    }
  })

  it('recusa URL que nem o parser aceita', () => {
    assert.equal(safeImageSrc('https://[mal-formada'), null)
  })
})

describe('validateProfile', () => {
  it('o profile.json publicado é válido', () => {
    assert.deepEqual(validateProfile(readProfile()), [])
  })

  it('recusa o que não é objeto', () => {
    for (const value of [null, [], 'x', 1]) {
      assert.deepEqual(validateProfile(value), ['o perfil precisa ser um objeto JSON'])
    }
  })

  it('aponta campos e listas com problema, com o índice do item', () => {
    const errors = validateProfile({
      version: 1,
      name: ' ',
      headline: 'Dev',
      location: 'SP',
      photo: 'javascript:alert(1)',
      links: [{ label: 'X', url: 'javascript:alert(1)' }],
      projects: [{ name: 'P', url: 'https://x.com', tags: ['ok', ''] }, null],
      timeline: 'não é lista',
      languages: [{}],
      skills: { tools: [{ name: '', logo: 'javascript:x' }], personal: ['ok', 3] },
    })
    assert.deepEqual(errors, [
      'version deve ser 2',
      'name é obrigatório',
      'photo precisa ser https ou um caminho relativo',
      'links[0].url precisa ser https, http ou mailto',
      'projects[0].tags deve ser uma lista de textos',
      'projects[1].name é obrigatório',
      'projects[1].url precisa ser https ou http',
      'projects[1].tags deve ser uma lista de textos',
      'timeline deve ser uma lista',
      'languages[0].name é obrigatório',
      'skills.tools[0].name é obrigatório',
      'skills.tools[0].logo inválido',
      'skills.personal deve ter só textos',
    ])
  })

  it('exige skills com as duas listas', () => {
    const profile = { ...readProfile(), skills: { tools: [] } }
    assert.deepEqual(validateProfile(profile), ['skills.tools e skills.personal devem ser listas'])
  })
})

describe('tags e filtro', () => {
  const projects = [
    { name: 'A', tags: ['React', '.NET'] },
    { name: 'B', tags: ['Docker', 'React'] },
  ]

  it('lista tags únicas em ordem alfabética', () => {
    assert.deepEqual(projectTags(projects), ['.NET', 'Docker', 'React'])
  })

  it('filtra pela tag e mostra todos com null', () => {
    assert.deepEqual(filterProjects(projects, 'Docker').map((p) => p.name), ['B'])
    assert.equal(filterProjects(projects, null), projects)
  })
})
