/**
 * Linter de roteiro de entrevista. Aponta perguntas que enviesam a resposta:
 * fechadas (sim ou não), duplas, hipotéticas, indutivas ou que já embutem a
 * solução. Nenhuma regra substitui o bom senso, mas todas viram conversa na revisão.
 */

/**
 * Casa palavras inteiras em português. O `\b` do JavaScript só conhece letras
 * ASCII: em "você" ele não vê fronteira depois do "ê". Por isso a fronteira aqui
 * é "não ter letra Unicode (\p{L}) antes nem depois".
 */
export function palavras(alternativas) {
  return new RegExp(String.raw`(?<!\p{L})(?:${alternativas})(?!\p{L})`, 'iu')
}

const ABERTURA = palavras(
  'como|o que|por que|porque|quando|onde|quem|qual|quais|quanto|quantos|conte|conta|fala|descreva|explique',
)

export const REGRAS = Object.freeze([
  {
    id: 'fechada',
    mensagem: 'pergunta fechada (sim ou não): prefira "como", "o que" ou "conte sobre"',
    testa: (texto) => /^(você|vc)(?!\p{L})/iu.test(texto) && !ABERTURA.test(texto),
  },
  {
    id: 'dupla',
    mensagem: 'duas perguntas em uma: a pessoa responde só uma delas',
    testa: (texto) => palavras(String.raw`e\s+(?:como|onde|quando|por que|quem|qual|quais|o que|com que frequência)`).test(texto),
  },
  {
    id: 'hipotetica',
    mensagem: 'pergunta sobre comportamento futuro: pessoas preveem mal o que fariam',
    testa: (texto) => palavras('usaria|compraria|pagaria|instalaria|baixaria|assinaria').test(texto),
  },
  {
    id: 'indutiva',
    mensagem: 'pergunta indutiva: sugere a resposta esperada',
    testa: (texto) => palavras('não acha|não seria|concorda|não é verdade|né').test(texto),
  },
  {
    id: 'solucao',
    mensagem: 'fala da solução (app, recurso) em vez do problema da pessoa',
    testa: (texto) => palavras('app|aplicativo|funcionalidade|recurso|botão|notificação|notificações').test(texto),
  },
  {
    id: 'longa',
    mensagem: 'pergunta longa demais (mais de 30 palavras)',
    testa: (texto) => texto.split(/\s+/).filter(Boolean).length > 30,
  },
])

export function lintPergunta(texto) {
  return REGRAS.filter((regra) => regra.testa(texto.trim())).map(({ id, mensagem }) => ({ id, mensagem }))
}

/** Devolve só as perguntas com problema, com o número (base 1) no roteiro. */
export function lintRoteiro(perguntas) {
  return perguntas
    .map((pergunta, indice) => ({ numero: indice + 1, pergunta, problemas: lintPergunta(pergunta) }))
    .filter((item) => item.problemas.length > 0)
}

/** Extrai as perguntas numeradas ("1. ...") de um roteiro em Markdown. */
export function extrairPerguntas(markdown) {
  return [...markdown.matchAll(/^\d+\.[ \t]+(\S.*)$/gm)].map(([, pergunta]) => pergunta.trim())
}
