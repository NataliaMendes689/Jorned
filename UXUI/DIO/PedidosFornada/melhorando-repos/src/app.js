/**
 * Interface do protótipo interativo. Toda regra de preço vem de carrinho.js;
 * este arquivo só desenha e reage. O DOM é montado com createElement e
 * textContent, sem innerHTML.
 */
import { CARDAPIO, CATEGORIAS, TAMANHOS } from './cardapio.js'
import {
  ETAPAS_PEDIDO,
  adicionar,
  alterarQuantidade,
  descreverItem,
  formatarReais,
  janelaDeEntrega,
  precoUnitario,
  resumir,
  validarCheckout,
} from './carrinho.js'
import { lerRota } from './rotas.js'

const $ = (id) => document.getElementById(id)

function h(tag, atributos = {}, ...filhos) {
  const el = document.createElement(tag)
  for (const [nome, valor] of Object.entries(atributos)) {
    if (nome === 'class') el.className = valor
    else if (nome.startsWith('on')) el.addEventListener(nome.slice(2), valor)
    else if (valor === true) el.setAttribute(nome, '')
    else if (valor !== false && valor != null) el.setAttribute(nome, valor)
  }
  el.append(...filhos.flat().filter((f) => f != null && f !== false))
  return el
}

/* ---------- Estado, salvo na sessão quando o navegador deixa ---------- */
const CHAVE = 'fornada:estado:v1'
const inicial = { carrinho: [], cupom: '', pedidos: [], categoria: 'pizzas', busca: '' }

function carregarEstado() {
  if (new URLSearchParams(location.search).has('demo')) return estadoDeDemonstracao()
  try {
    return { ...inicial, ...JSON.parse(sessionStorage.getItem(CHAVE) ?? '{}') }
  } catch {
    return { ...inicial }
  }
}

/** `?demo` abre o protótipo com carrinho, cupom e um pedido em andamento, para apresentações. */
function estadoDeDemonstracao() {
  let carrinho = adicionar([], { sabores: ['margherita'], tamanho: 'M', borda: false })
  carrinho = adicionar(carrinho, { sabores: ['refrigerante'] })
  const anterior = adicionar([], { sabores: ['calabresa', 'quatro-queijos'], tamanho: 'G', borda: true })
  const pedido = {
    numero: 1041,
    etapa: 1,
    previsao: '20h40 e 20h50',
    pagamento: 'Pix',
    total: resumir(anterior).total,
    itens: anterior,
    linhas: anterior.map((l) => ({ quantidade: l.quantidade, descricao: descreverItem(l), valor: l.unitario * l.quantidade })),
  }
  return { ...inicial, carrinho, cupom: 'BEMVINDO', pedidos: [pedido] }
}

let estado = carregarEstado()
let produtoAberto = { sabores: ['margherita'], tamanho: 'M', borda: false, quantidade: 1 }

function salvar() {
  try {
    sessionStorage.setItem(CHAVE, JSON.stringify({ ...estado, busca: '' }))
  } catch {
    /* modo privado ou armazenamento cheio: o protótipo segue em memória */
  }
}

function atualizar(mudancas) {
  estado = { ...estado, ...mudancas }
  salvar()
  desenhar()
}

let temporizador
function avisar(texto) {
  const aviso = $('aviso')
  aviso.textContent = texto
  aviso.classList.add('visivel')
  clearTimeout(temporizador)
  temporizador = setTimeout(() => aviso.classList.remove('visivel'), 2200)
}

/* ---------- Telas ---------- */
const visual = (produto) => h('div', { class: produto.visual, 'aria-hidden': 'true' })
const aPartirDe = (p) => (p.precos ? `a partir de ${formatarReais(p.precos.P)}` : formatarReais(p.preco))

function desenharInicio() {
  $('categorias').replaceChildren(
    ...CATEGORIAS.map((c) =>
      h(
        'button',
        {
          type: 'button',
          class: `chip${c.id === estado.categoria ? ' selected' : ''}`,
          'aria-pressed': String(c.id === estado.categoria),
          onclick: () => atualizar({ categoria: c.id }),
        },
        c.nome,
      ),
    ),
  )
  const termo = estado.busca.trim().toLowerCase()
  const lista = CARDAPIO.filter((p) =>
    termo ? `${p.nome} ${p.descricao}`.toLowerCase().includes(termo) : p.categoria === estado.categoria,
  )
  $('menu').replaceChildren(
    ...lista.map((p) =>
      h(
        'li',
        {},
        h(
          'button',
          { type: 'button', onclick: () => (location.hash = `#produto/${p.id}`) },
          visual(p),
          h(
            'div',
            {},
            h('h3', {}, p.nome, p.selo ? h('span', { class: 'badge' }, ` ${p.selo}`) : null),
            h('p', { class: 'muted' }, p.descricao),
            h('p', { class: 'price' }, aPartirDe(p)),
          ),
        ),
      ),
    ),
  )
  $('menu-vazio').hidden = lista.length > 0
}

function opcao(nome, valor, marcado, rotulo, extra, aoMudar) {
  return h(
    'label',
    { class: 'option' },
    h('input', { type: 'radio', name: nome, value: valor, checked: marcado, onchange: aoMudar }),
    h('span', {}, rotulo),
    extra,
  )
}

function desenharProduto(id) {
  const produto = CARDAPIO.find((p) => p.id === id) ?? CARDAPIO[0]
  if (produtoAberto.sabores[0] !== produto.id) {
    produtoAberto = { sabores: [produto.id], tamanho: produto.precos ? 'M' : undefined, borda: false, quantidade: 1 }
  }
  const mudar = (mudancas) => {
    produtoAberto = { ...produtoAberto, ...mudancas }
    if (produtoAberto.tamanho === 'P') produtoAberto.sabores = produtoAberto.sabores.slice(0, 1)
    desenharProduto(produto.id)
  }
  // O título fica fixo no HTML para o aria-labelledby da seção nunca apontar para o vazio.
  $('produto-titulo').textContent = produto.nome
  const blocos = [visual({ ...produto, visual: `${produto.visual} lg` }), h('p', { class: 'muted' }, produto.descricao)]

  if (produto.precos) {
    const pizzas = CARDAPIO.filter((p) => p.precos && p.id !== produto.id)
    blocos.push(
      h(
        'fieldset',
        {},
        h('legend', {}, 'Tamanho'),
        TAMANHOS.map((t) =>
          opcao('tamanho', t.id, produtoAberto.tamanho === t.id, `${t.nome} · ${t.fatias} fatias`, formatarReais(produto.precos[t.id]), () => mudar({ tamanho: t.id })),
        ),
      ),
      h(
        'label',
        { class: 'field' },
        'Meio a meio (média ou grande)',
        h(
          'select',
          {
            disabled: produtoAberto.tamanho === 'P',
            onchange: (e) => mudar({ sabores: e.target.value ? [produto.id, e.target.value] : [produto.id] }),
          },
          h('option', { value: '' }, 'Sabor inteiro'),
          pizzas.map((p) => h('option', { value: p.id, selected: produtoAberto.sabores[1] === p.id }, `Metade ${p.nome}`)),
        ),
      ),
      h(
        'fieldset',
        {},
        h('legend', {}, 'Borda'),
        opcao('borda', 'nao', !produtoAberto.borda, 'Sem borda recheada', formatarReais(0), () => mudar({ borda: false })),
        opcao('borda', 'sim', produtoAberto.borda, 'Catupiry', `+ ${formatarReais(800)}`, () => mudar({ borda: true })),
      ),
    )
  }
  blocos.push(
    h(
      'p',
      { class: 'line' },
      h('strong', {}, 'Quantidade'),
      h(
        'span',
        { class: 'stepper' },
        h('button', { type: 'button', 'aria-label': 'Diminuir', disabled: produtoAberto.quantidade <= 1, onclick: () => mudar({ quantidade: produtoAberto.quantidade - 1 }) }, '−'),
        h('span', { 'aria-live': 'polite' }, String(produtoAberto.quantidade)),
        h('button', { type: 'button', 'aria-label': 'Aumentar', disabled: produtoAberto.quantidade >= 10, onclick: () => mudar({ quantidade: produtoAberto.quantidade + 1 }) }, '+'),
      ),
    ),
  )
  $('produto-conteudo').replaceChildren(h('div', { class: 'stack' }, blocos))
  const total = precoUnitario(produtoAberto) * produtoAberto.quantidade
  $('adicionar').textContent = `Adicionar • ${formatarReais(total)}`
}

/** Largura via CSSOM: a CSP sem 'unsafe-inline' bloqueia o atributo style, mas não el.style. */
function barraDeAvanco(percentual) {
  const barra = h('span')
  barra.style.width = `${percentual}%`
  return barra
}

function desenharCarrinho() {
  const r = resumir(estado.carrinho, { cupom: estado.cupom })
  $('carrinho-vazio').hidden = estado.carrinho.length > 0
  $('form-cupom').hidden = estado.carrinho.length === 0
  $('carrinho-resumo').hidden = estado.carrinho.length === 0
  $('carrinho-itens').replaceChildren(
    ...estado.carrinho.map((linha) =>
      h(
        'div',
        { class: 'card item' },
        visual(CARDAPIO.find((p) => p.id === linha.sabores[0])),
        h('div', {}, h('h3', {}, descreverItem(linha)), h('p', { class: 'price' }, formatarReais(linha.unitario * linha.quantidade))),
        h(
          'span',
          { class: 'stepper' },
          h('button', { type: 'button', 'aria-label': `Remover um ${descreverItem(linha)}`, onclick: () => atualizar({ carrinho: alterarQuantidade(estado.carrinho, linha.chave, -1) }) }, '−'),
          h('span', {}, String(linha.quantidade)),
          h('button', { type: 'button', 'aria-label': `Adicionar mais um ${descreverItem(linha)}`, disabled: linha.quantidade >= 10, onclick: () => atualizar({ carrinho: alterarQuantidade(estado.carrinho, linha.chave, 1) }) }, '+'),
        ),
      ),
    ),
  )
  const mensagem = $('cupom-mensagem')
  mensagem.textContent = r.cupom.mensagem
  mensagem.className = `hint${r.cupom.desconto === 0 && r.cupom.codigo ? ' ruim' : ''}`

  const meta = 8000
  const avanco = Math.min(100, Math.round(((meta - r.faltaParaFreteGratis) / meta) * 100))
  $('carrinho-resumo').replaceChildren(
    ...[
    h('p', { class: 'line' }, h('span', {}, 'Subtotal'), h('span', {}, formatarReais(r.subtotal))),
    r.cupom.desconto ? h('p', { class: 'line' }, h('span', {}, `Cupom ${r.cupom.codigo}`), h('span', {}, `−${formatarReais(r.cupom.desconto)}`)) : null,
    h('p', { class: 'line' }, h('span', {}, 'Entrega'), h('span', {}, r.taxaEntrega ? formatarReais(r.taxaEntrega) : 'Grátis')),
    r.faltaParaFreteGratis
      ? h('div', {}, h('div', { class: 'progresso-frete', role: 'img', 'aria-label': `${avanco}% do caminho até a entrega grátis` }, barraDeAvanco(avanco)), h('p', { class: 'muted' }, `Faltam ${formatarReais(r.faltaParaFreteGratis)} para a entrega grátis.`))
      : h('p', {}, h('span', { class: 'tag ok' }, 'Entrega grátis')),
    h('p', { class: 'line total' }, h('span', {}, 'Total'), h('span', {}, formatarReais(r.total))),
    ].filter(Boolean),
  )
  const continuar = $('continuar')
  continuar.disabled = !r.podeFinalizar
  continuar.textContent = rotuloContinuar(r)
}

function rotuloContinuar(r) {
  if (estado.carrinho.length === 0) return 'Carrinho vazio'
  if (!r.podeFinalizar) return `Faltam ${formatarReais(r.faltaParaMinimo)} para o pedido mínimo`
  return `Continuar • ${formatarReais(r.total)}`
}

function desenharCheckout() {
  $('checkout-total').textContent = formatarReais(resumir(estado.carrinho, { cupom: estado.cupom }).total)
}

function classeDaEtapa(indice, atual) {
  if (indice < atual) return 'done'
  return indice === atual ? 'now' : ''
}

function desenharAcompanhar() {
  const pedido = estado.pedidos[0]
  if (!pedido) return
  $('acompanhar-titulo').textContent = `Pedido nº ${pedido.numero}`
  $('previsao').textContent = pedido.etapa === ETAPAS_PEDIDO.length - 1 ? 'Entregue. Bom apetite!' : pedido.previsao
  $('linha-do-tempo').replaceChildren(
    ...ETAPAS_PEDIDO.map((nome, i) =>
      h('li', { class: classeDaEtapa(i, pedido.etapa), 'aria-current': i === pedido.etapa ? 'step' : false }, nome),
    ),
  )
  $('acompanhar-itens').replaceChildren(
    ...pedido.linhas.map((l) => h('p', { class: 'line' }, h('span', {}, `${l.quantidade} × ${l.descricao}`), h('span', {}, formatarReais(l.valor)))),
    h('p', { class: 'line total' }, h('span', {}, `Total · ${pedido.pagamento}`), h('span', {}, formatarReais(pedido.total))),
  )
  $('avancar').hidden = pedido.etapa >= ETAPAS_PEDIDO.length - 1
}

function desenharPedidos() {
  $('pedidos-vazio').hidden = estado.pedidos.length > 0
  $('historico').replaceChildren(
    ...estado.pedidos.map((p) =>
      h(
        'li',
        { class: 'card' },
        h('p', { class: 'line' }, h('strong', {}, `Nº ${p.numero}`), h('span', { class: p.etapa === 3 ? 'tag ok' : 'badge' }, ETAPAS_PEDIDO[p.etapa])),
        h('p', { class: 'muted' }, p.linhas.map((l) => l.descricao).join(', ')),
        h(
          'button',
          {
            type: 'button',
            class: 'btn secondary',
            onclick: () => {
              let carrinho = estado.carrinho
              for (const linha of p.itens) carrinho = adicionar(carrinho, linha, linha.quantidade)
              atualizar({ carrinho })
              location.hash = '#carrinho'
            },
          },
          'Pedir de novo',
        ),
      ),
    ),
  )
}

/* ---------- Roteador ---------- */
function desenhar() {
  const { tela, parametro } = lerRota(location.hash)
  for (const secao of document.querySelectorAll('.screen')) secao.classList.toggle('ativa', secao.id === tela)
  for (const aba of document.querySelectorAll('.tabbar a')) {
    const ativa = aba.dataset.tela === tela || (aba.dataset.tela === 'inicio' && tela === 'produto') || (aba.dataset.tela === 'carrinho' && tela === 'checkout') || (aba.dataset.tela === 'pedidos' && tela === 'acompanhar')
    aba.classList.toggle('active', ativa)
    if (ativa) aba.setAttribute('aria-current', 'page')
    else aba.removeAttribute('aria-current')
  }
  const quantidade = resumir(estado.carrinho).itens
  $('contador').hidden = quantidade === 0
  $('contador').textContent = String(quantidade)
  if (tela === 'inicio') desenharInicio()
  if (tela === 'produto') desenharProduto(parametro)
  if (tela === 'carrinho') desenharCarrinho()
  if (tela === 'checkout') desenharCheckout()
  if (tela === 'acompanhar') desenharAcompanhar()
  if (tela === 'pedidos') desenharPedidos()
}

/* ---------- Ações ---------- */
$('busca').addEventListener('input', (e) => {
  estado = { ...estado, busca: e.target.value }
  desenharInicio()
})

$('adicionar').addEventListener('click', () => {
  const { quantidade, ...item } = produtoAberto
  atualizar({ carrinho: adicionar(estado.carrinho, item, quantidade) })
  avisar(`${quantidade} × ${descreverItem(item)} no carrinho`)
  location.hash = '#inicio'
})

$('form-cupom').addEventListener('submit', (e) => {
  e.preventDefault()
  atualizar({ cupom: $('cupom').value })
})

$('continuar').addEventListener('click', () => {
  if (resumir(estado.carrinho, { cupom: estado.cupom }).podeFinalizar) location.hash = '#checkout'
})

$('form-checkout').addEventListener('submit', (e) => {
  e.preventDefault()
  const dados = Object.fromEntries(new FormData(e.target))
  const r = resumir(estado.carrinho, { cupom: estado.cupom })
  const erros = validarCheckout(dados, r.total)
  for (const campo of ['rua', 'numero', 'cep', 'pagamento', 'trocoPara']) {
    $(`erro-${campo}`).textContent = erros[campo] ?? ''
    const entrada = e.target.elements[campo]
    if (entrada instanceof HTMLInputElement) entrada.setAttribute('aria-invalid', String(Boolean(erros[campo])))
  }
  const primeiro = Object.keys(erros)[0]
  if (primeiro) {
    const alvo = e.target.elements[primeiro]
    ;(alvo instanceof RadioNodeList ? alvo[0] : alvo)?.focus()
    return
  }
  const nomes = { pix: 'Pix', cartao: 'Cartão', dinheiro: 'Dinheiro' }
  const pedido = {
    numero: 1042 + estado.pedidos.length,
    etapa: 0,
    previsao: janelaDeEntrega(new Date()),
    pagamento: nomes[dados.pagamento],
    total: r.total,
    itens: estado.carrinho,
    linhas: estado.carrinho.map((l) => ({ quantidade: l.quantidade, descricao: descreverItem(l), valor: l.unitario * l.quantidade })),
  }
  atualizar({ pedidos: [pedido, ...estado.pedidos], carrinho: [], cupom: '' })
  location.hash = '#acompanhar'
})

$('avancar').addEventListener('click', () => {
  const [atual, ...resto] = estado.pedidos
  if (atual) atualizar({ pedidos: [{ ...atual, etapa: Math.min(atual.etapa + 1, ETAPAS_PEDIDO.length - 1) }, ...resto] })
})

window.addEventListener('hashchange', desenhar)
$('cupom').value = estado.cupom
desenhar()
