import { readFileSync } from 'node:fs'
import { extrairPerguntas, lintRoteiro } from './roteiro.js'

const ler = (caminho) => readFileSync(new URL(caminho, import.meta.url), 'utf8')

/** Lê os dados da pesquisa e aplica o linter nos dois roteiros (primeira entrega e revisado). */
export function carregar() {
  const pesquisa = JSON.parse(ler('../dados/pesquisa.json'))
  const roteiro = JSON.parse(ler('../dados/roteiro.json'))
  const perguntasAntes = extrairPerguntas(ler('../../DesafioPesquisa/02-roteiro-de-entrevista.md'))
  return {
    pesquisa,
    roteiro,
    perguntasAntes,
    lintAntes: lintRoteiro(perguntasAntes),
    lintDepois: lintRoteiro([...roteiro.triagem, ...roteiro.perguntas]),
  }
}
