import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { loadProfile, start } from '../src/main.js'
import { jsonResponse, pageDocument, readProfile } from './helpers.js'

describe('loadProfile', () => {
  it('devolve o perfil quando o JSON é válido', async () => {
    const result = await loadProfile({ fetchImpl: async () => jsonResponse(readProfile()) })
    assert.equal(result.ok, true)
    assert.equal(result.profile.name, 'Natalia Mendes')
  })

  it('informa o status HTTP quando o servidor responde erro', async () => {
    const result = await loadProfile({ fetchImpl: async () => jsonResponse({}, 404) })
    assert.deepEqual(result, { ok: false, error: 'Não foi possível carregar o perfil (HTTP 404).' })
  })

  it('lista os erros de validação', async () => {
    const result = await loadProfile({ fetchImpl: async () => jsonResponse({ ...readProfile(), name: '' }) })
    assert.deepEqual(result, { ok: false, error: 'Perfil inválido: name é obrigatório.' })
  })

  it('não lança em falha de rede ou JSON malformado', async () => {
    const result = await loadProfile({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => { throw new SyntaxError('x') } }),
    })
    assert.equal(result.error, 'Não foi possível carregar o perfil: falha de rede ou JSON malformado.')
  })

  it('cancela a requisição depois do timeout', async () => {
    const fetchImpl = (_, { signal }) =>
      new Promise((_resolve, reject) => {
        signal.addEventListener('abort', () => reject(Object.assign(new Error('abort'), { name: 'AbortError' })))
      })
    const result = await loadProfile({ fetchImpl, timeoutMs: 10 })
    assert.equal(result.error, 'Não foi possível carregar o perfil: o servidor demorou demais.')
  })
})

describe('start', () => {
  it('renderiza o perfil e limpa o status', async () => {
    const doc = pageDocument()
    const result = await start(doc, { fetchImpl: async () => jsonResponse(readProfile()) })
    assert.equal(result.ok, true)
    assert.equal(doc.getElementById('status').textContent, '')
    assert.equal(doc.getElementById('retry').hidden, true)
    assert.equal(doc.body.getAttribute('aria-busy'), 'false')
    assert.ok(doc.querySelectorAll('#projects > li').length > 0)
  })

  it('mostra o erro e o botão "Tentar de novo", que recarrega com sucesso', async () => {
    const doc = pageDocument()
    let calls = 0
    const fetchImpl = async () => (++calls === 1 ? jsonResponse({}, 500) : jsonResponse(readProfile()))
    await start(doc, { fetchImpl })

    const retry = doc.getElementById('retry')
    assert.equal(doc.getElementById('status').textContent, 'Não foi possível carregar o perfil (HTTP 500).')
    assert.equal(retry.hidden, false)

    retry.click()
    await new Promise((resolve) => setTimeout(resolve, 0))
    assert.equal(calls, 2)
    assert.equal(retry.hidden, true)
    assert.equal(doc.getElementById('profile-name').textContent, 'Natalia Mendes')
  })
})
