import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { availableTypes, filterPokemons } from '../src/filter.js'

const pokemons = [
  { number: 1, name: 'bulbasaur', types: ['grass', 'poison'] },
  { number: 4, name: 'charmander', types: ['fire'] },
  { number: 6, name: 'charizard', types: ['fire', 'flying'] },
  { number: 25, name: 'pikachu', types: ['electric'] },
]
const names = (list) => list.map((pokemon) => pokemon.name)

describe('filterPokemons', () => {
  it('sem filtros devolve todos', () => {
    assert.equal(filterPokemons(pokemons).length, 4)
  })

  it('busca por trecho do nome sem diferenciar maiúsculas e acentos', () => {
    assert.deepEqual(names(filterPokemons(pokemons, { query: '  CHAR ' })), ['charmander', 'charizard'])
    assert.deepEqual(names(filterPokemons(pokemons, { query: 'pikachú' })), ['pikachu'])
  })

  it('busca por número com ou sem # e zeros à esquerda', () => {
    for (const query of ['25', '#25', '#025']) {
      assert.deepEqual(names(filterPokemons(pokemons, { query })), ['pikachu'], query)
    }
  })

  it('número não casa com trecho do nome nem com outro número', () => {
    assert.deepEqual(filterPokemons(pokemons, { query: '2' }), [])
  })

  it('filtra por qualquer um dos tipos e combina com a busca', () => {
    assert.deepEqual(names(filterPokemons(pokemons, { type: 'fire' })), ['charmander', 'charizard'])
    assert.deepEqual(names(filterPokemons(pokemons, { type: 'flying' })), ['charizard'])
    assert.deepEqual(names(filterPokemons(pokemons, { type: 'fire', query: 'izard' })), ['charizard'])
  })
})

describe('availableTypes', () => {
  it('lista tipos distintos em ordem alfabética', () => {
    assert.deepEqual(availableTypes(pokemons), ['electric', 'fire', 'flying', 'grass', 'poison'])
  })
})
