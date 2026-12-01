import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { PokeApiError, createPokeApi } from '../src/pokeApi.js'
import { createFakeFetch } from './fixtures.js'

describe('createPokeApi', () => {
  it('busca uma página e os detalhes de cada Pokémon', async () => {
    const { fetchFn, calls } = createFakeFetch()
    const api = createPokeApi({ fetchFn, baseUrl: 'https://api.example' })

    const page = await api.getPage({ offset: 0, limit: 3 })

    assert.deepEqual(page.map((pokemon) => pokemon.name), ['bulbasaur', 'ivysaur', 'venusaur'])
    assert.equal(calls[0], 'https://api.example/pokemon?offset=0&limit=3')
    assert.equal(calls.length, 4)
  })

  it('reaproveita detalhes já buscados em vez de repetir a requisição', async () => {
    const { fetchFn, calls } = createFakeFetch()
    const api = createPokeApi({ fetchFn, baseUrl: 'https://api.example' })

    await api.getPage({ offset: 0, limit: 2 })
    await api.getDetail('https://api.example/pokemon/1/')

    assert.equal(calls.filter((url) => url.endsWith('/pokemon/1/')).length, 1)
    assert.equal(api.cacheSize, 2)
  })

  it('transforma respostas HTTP de erro em PokeApiError com o status', async () => {
    const { fetchFn } = createFakeFetch({ failOnce: true })
    const api = createPokeApi({ fetchFn, baseUrl: 'https://api.example' })

    await assert.rejects(api.getPage({ offset: 0, limit: 1 }), (error) => {
      assert.ok(error instanceof PokeApiError)
      assert.equal(error.status, 503)
      return true
    })
  })

  it('não guarda no cache um detalhe que falhou, para permitir nova tentativa', async () => {
    let attempts = 0
    const fetchFn = async () => {
      attempts++
      return attempts === 1
        ? { ok: false, status: 500, json: async () => ({}) }
        : { ok: true, status: 200, json: async () => ({ id: 7, name: 'squirtle', types: [] }) }
    }
    const api = createPokeApi({ fetchFn })

    await assert.rejects(api.getDetail('https://api.example/pokemon/7/'))
    await new Promise((resolve) => setImmediate(resolve))
    const pokemon = await api.getDetail('https://api.example/pokemon/7/')

    assert.equal(pokemon.name, 'squirtle')
    assert.equal(attempts, 2)
  })
})
