import { formatNumber } from './pokemon.js'

const STAT_LABELS = {
  hp: 'HP',
  attack: 'Ataque',
  defense: 'Defesa',
  'special-attack': 'Atq. especial',
  'special-defense': 'Def. especial',
  speed: 'Velocidade',
}

const el = (doc, tag, { className, text, attrs } = {}, children = []) => {
  const node = doc.createElement(tag)
  if (className) node.className = className
  if (text !== undefined) node.textContent = text
  for (const [key, value] of Object.entries(attrs ?? {})) node.setAttribute(key, value)
  node.append(...children)
  return node
}

const typeList = (doc, types) =>
  el(doc, 'ol', { className: 'types' }, types.map((type) => el(doc, 'li', { className: `type ${type}`, text: type })))

/**
 * Builds one list item with DOM APIs only. Text from the API goes through textContent,
 * so a malicious name can never inject markup.
 */
export const createPokemonCard = (doc, pokemon) =>
  el(doc, 'li', {}, [
    el(
      doc,
      'button',
      {
        className: `pokemon ${pokemon.type}`,
        attrs: { type: 'button', 'data-number': String(pokemon.number), 'aria-label': `Ver detalhes de ${pokemon.name}` },
      },
      [
        el(doc, 'span', { className: 'number', text: formatNumber(pokemon.number) }),
        el(doc, 'span', { className: 'name', text: pokemon.name }),
        typeList(doc, pokemon.types),
        el(doc, 'img', { attrs: { src: pokemon.photo, alt: '', width: '96', height: '96', loading: 'lazy' } }),
      ],
    ),
  ])

/** Fills the details dialog body for one Pokémon. */
export const renderDetails = (doc, container, pokemon) => {
  const facts = el(doc, 'dl', { className: 'facts' }, [
    el(doc, 'dt', { text: 'Altura' }),
    el(doc, 'dd', { text: `${pokemon.heightCm} cm` }),
    el(doc, 'dt', { text: 'Peso' }),
    el(doc, 'dd', { text: `${pokemon.weightKg.toLocaleString('pt-BR')} kg` }),
    el(doc, 'dt', { text: 'Habilidades' }),
    el(doc, 'dd', { text: pokemon.abilities.join(', ') }),
  ])

  const stats = el(
    doc,
    'ul',
    { className: 'stats', attrs: { 'aria-label': 'Atributos base' } },
    pokemon.stats.map((stat) =>
      el(doc, 'li', {}, [
        el(doc, 'span', { text: STAT_LABELS[stat.name] ?? stat.name }),
        el(doc, 'strong', { text: String(stat.value) }),
        el(doc, 'meter', { attrs: { min: '0', max: '255', value: String(stat.value), 'aria-hidden': 'true' } }),
      ]),
    ),
  )

  container.replaceChildren(
    el(doc, 'div', { className: `hero ${pokemon.type}` }, [
      el(doc, 'img', { attrs: { src: pokemon.photo, alt: `Arte de ${pokemon.name}`, width: '160', height: '160' } }),
    ]),
    el(doc, 'p', { className: 'number', text: formatNumber(pokemon.number) }),
    el(doc, 'h2', { text: pokemon.name, attrs: { id: 'detailsTitle' } }),
    typeList(doc, pokemon.types),
    facts,
    stats,
  )
}
