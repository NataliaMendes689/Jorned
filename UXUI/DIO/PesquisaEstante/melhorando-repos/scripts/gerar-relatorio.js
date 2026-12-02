import { readFileSync, writeFileSync } from 'node:fs'
import { carregar } from '../src/carregar.js'
import { gerarRelatorio } from '../src/relatorio.js'
import { validarPesquisa } from '../src/validar.js'

const { pesquisa, lintAntes, lintDepois } = carregar()

const erros = validarPesquisa(pesquisa)
if (erros.length > 0) {
  console.error(`A pesquisa tem ${erros.length} problema(s):\n- ${erros.join('\n- ')}`)
  process.exit(1)
}

const destino = new URL('../relatorio/index.html', import.meta.url)
const html = gerarRelatorio(pesquisa, { lintAntes, lintDepois })
const anterior = (() => {
  try {
    return readFileSync(destino, 'utf8')
  } catch {
    return ''
  }
})()

if (process.argv.includes('--verificar')) {
  if (anterior !== html) {
    console.error('relatorio/index.html está desatualizado: rode npm run relatorio')
    process.exit(1)
  }
  console.log('Relatório em dia com os dados.')
} else {
  writeFileSync(destino, html)
  console.log(`Relatório gerado: ${pesquisa.notas.length} notas, ${pesquisa.insights.length} insights.`)
}
