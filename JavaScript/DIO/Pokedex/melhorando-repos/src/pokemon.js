/**
 * @typedef {object} Pokemon
 * @property {number} number
 * @property {string} name
 * @property {string[]} types
 * @property {string} type primary type, used for the card color
 * @property {string} photo
 * @property {number} heightCm
 * @property {number} weightKg
 * @property {string[]} abilities
 * @property {{name: string, value: number}[]} stats
 */

const PLACEHOLDER = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 96"><circle cx="48" cy="48" r="40" fill="none" stroke="white" stroke-width="6"/><path d="M8 48h80" stroke="white" stroke-width="6"/><circle cx="48" cy="48" r="10" fill="white"/></svg>',
)

/** Picks the best available artwork, falling back when the API has no dream_world sprite. */
export const pickPhoto = (sprites = {}) =>
  sprites.other?.dream_world?.front_default ??
  sprites.other?.['official-artwork']?.front_default ??
  sprites.front_default ??
  PLACEHOLDER

/**
 * Maps a PokéAPI /pokemon/{id} payload to the app model. Height comes in decimetres and
 * weight in hectograms; both are converted here so the UI never repeats the math.
 * @returns {Pokemon}
 */
export const toPokemon = (detail) => {
  const types = [...(detail.types ?? [])].sort((a, b) => a.slot - b.slot).map((slot) => slot.type.name)
  return {
    number: detail.id,
    name: detail.name,
    types,
    type: types[0] ?? 'normal',
    photo: pickPhoto(detail.sprites),
    heightCm: (detail.height ?? 0) * 10,
    weightKg: (detail.weight ?? 0) / 10,
    abilities: (detail.abilities ?? []).map((entry) => entry.ability.name),
    stats: (detail.stats ?? []).map((entry) => ({ name: entry.stat.name, value: entry.base_stat })),
  }
}

/** Formats the Pokédex number with leading zeros, e.g. 1 -> "#001". */
export const formatNumber = (number) => `#${String(number).padStart(3, '0')}`
