import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { formatNumber, pickPhoto, toPokemon } from '../src/pokemon.js'
import { detailPayload } from './fixtures.js'

describe('toPokemon', () => {
  it('mapeia número, nome, tipos e tipo principal', () => {
    const pokemon = toPokemon(detailPayload(1, 'bulbasaur', ['grass', 'poison']))
    assert.equal(pokemon.number, 1)
    assert.equal(pokemon.name, 'bulbasaur')
    assert.deepEqual(pokemon.types, ['grass', 'poison'])
    assert.equal(pokemon.type, 'grass')
  })

  it('ordena os tipos pelo slot, mesmo que a API os envie fora de ordem', () => {
    const detail = detailPayload(6, 'charizard', [])
    detail.types = [{ slot: 2, type: { name: 'flying' } }, { slot: 1, type: { name: 'fire' } }]
    assert.deepEqual(toPokemon(detail).types, ['fire', 'flying'])
  })

  it('converte altura de decímetros para cm e peso de hectogramas para kg', () => {
    const pokemon = toPokemon(detailPayload(1, 'bulbasaur', ['grass']))
    assert.equal(pokemon.heightCm, 70)
    assert.equal(pokemon.weightKg, 6.9)
  })

  it('mapeia habilidades e atributos base', () => {
    const pokemon = toPokemon(detailPayload(1, 'bulbasaur', ['grass']))
    assert.deepEqual(pokemon.abilities, ['overgrow'])
    assert.deepEqual(pokemon.stats[0], { name: 'hp', value: 45 })
  })

  it('usa normal como tipo e listas vazias quando faltam dados', () => {
    const pokemon = toPokemon({ id: 9999, name: 'missingno' })
    assert.equal(pokemon.type, 'normal')
    assert.deepEqual(pokemon.types, [])
    assert.deepEqual(pokemon.stats, [])
    assert.equal(pokemon.heightCm, 0)
  })
})

describe('pickPhoto', () => {
  it('prefere a arte dream_world', () => {
    assert.equal(pickPhoto({ other: { dream_world: { front_default: 'a.svg' } }, front_default: 'c.png' }), 'a.svg')
  })

  it('cai para official-artwork e depois para o sprite padrão', () => {
    assert.equal(pickPhoto({ other: { 'official-artwork': { front_default: 'b.png' } } }), 'b.png')
    assert.equal(pickPhoto({ other: { dream_world: { front_default: null } }, front_default: 'c.png' }), 'c.png')
  })

  it('usa uma imagem embutida quando a API não tem nenhuma', () => {
    assert.match(pickPhoto({}), /^data:image\/svg\+xml/)
    assert.match(pickPhoto(), /^data:image\/svg\+xml/)
  })
})

describe('formatNumber', () => {
  it('completa com zeros à esquerda', () => {
    assert.equal(formatNumber(1), '#001')
    assert.equal(formatNumber(25), '#025')
    assert.equal(formatNumber(151), '#151')
  })
})
