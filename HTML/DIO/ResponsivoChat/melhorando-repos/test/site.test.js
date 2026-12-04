import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { readFile } from 'node:fs/promises';
import { auditCss, parseCss, readThemeTokens, valuesFor } from '../src/cssAudit.js';
import { checkLandmarks, checkPage, checkViewport, startTags } from '../src/htmlChecks.js';
import { contrastRatio } from '../src/contrast.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioResponsivo/', import.meta.url);
const read = (base, file) => readFile(new URL(file, base), 'utf8');

const html = await read(SITE, 'index.html');
const css = await read(SITE, 'styles.css');
const rules = parseCss(css);
const themes = readThemeTokens(css);
const tags = startTags(html);
const firstHtml = await read(FIRST, 'index.html');
const firstCss = await read(FIRST, 'assets/css/style.css');
const firstRules = parseCss(firstCss);

/** Text/background pairs used by the page and the minimum WCAG ratio each needs. */
const PAIRS = [
  ['texto', 'bg', 4.5], ['texto', 'superficie', 4.5], ['texto-suave', 'bg', 4.5], ['texto-suave', 'superficie', 4.5],
  ['titulo', 'bg', 4.5], ['titulo', 'superficie', 4.5], ['sobre-hero', 'hero', 4.5], ['sobre-hero', 'painel', 4.5],
  ['sobre-botao-claro', 'botao-claro', 4.5], ['sobre-botao-escuro', 'botao-escuro', 4.5], ['sobre-destaque', 'destaque', 4.5],
  ['sobre-rodape', 'rodape', 4.5], ['rodape-titulo', 'rodape', 4.5], ['rodape-lema', 'rodape', 3],
  ['foco', 'bg', 3], ['foco', 'superficie', 3], ['foco-hero', 'hero', 3], ['foco-hero', 'painel', 3],
];

const contexts = (selector, property) => rules
  .filter((r) => r.selector === selector)
  .flatMap((r) => r.declarations.filter((d) => d.property === property).map((d) => [r.context.join(' '), d.value]));

describe('versão avançada', () => {
  it('passes the viewport, page, landmark and CSS audits (including the responsive rule)', () => {
    assert.deepEqual(checkViewport(html), []);
    assert.deepEqual(checkPage(html), []);
    assert.deepEqual(checkLandmarks(html), []);
    assert.deepEqual(auditCss(css), []);
  });

  it('keeps every token pair above its WCAG minimum in both themes', () => {
    assert.equal(PAIRS.length, 18);
    for (const [name, tokens] of Object.entries(themes)) {
      for (const [fg, bg, min] of PAIRS) {
        const ratio = contrastRatio(tokens[fg], tokens[bg]);
        assert.ok(ratio >= min, `${name}: ${fg} sobre ${bg} = ${ratio.toFixed(2)} < ${min}`);
      }
    }
  });

  it('sizes the type and the section spacing with clamp()', () => {
    for (const token of ['fonte-base', 'fonte-h1', 'fonte-h2', 'espaco-secao', 'margem']) {
      assert.match(themes.light[token], /^clamp\(/, token);
    }
    assert.deepEqual(valuesFor(rules, '.hero h1', 'font-size'), ['var(--fonte-h1)']);
    assert.deepEqual(valuesFor(rules, '.destaque h2', 'font-size'), ['var(--fonte-h2)']);
  });

  it('lays out hero, alternating sections and footer by container query, not by viewport', () => {
    for (const name of ['hero', 'destaque', 'rodape']) assert.match(css, new RegExp(`container: ${name} / inline-size;`));
    assert.deepEqual(contexts('.hero__acoes', 'flex-direction'), [['', 'column'], ['@container hero (width >= 40rem)', 'row']]);
    assert.deepEqual(contexts('.destaque__conteudo', 'grid-template-columns'), [['@container destaque (width >= 44rem)', '3fr 2fr']]);
    assert.deepEqual(contexts('.destaque--alternado .destaque__conteudo', 'grid-template-columns'), [['@container destaque (width >= 44rem)', '2fr 3fr']]);
    assert.deepEqual(contexts('.destaque--alternado .destaque__conteudo img', 'grid-column'), [['@container destaque (width >= 44rem)', '2']]);
    assert.deepEqual(contexts('.rodape__grade', 'grid-template-columns'), [
      ['', 'repeat(2, minmax(0, 1fr))'],
      ['@container rodape (width >= 40rem)', 'repeat(4, minmax(0, 1fr))'],
      ['@container rodape (width >= 64rem)', '2fr repeat(4, minmax(0, 1fr))'],
    ]);
  });

  it('keeps the DOM order (image, then text) in every section, so only the visual order alternates', () => {
    const sections = [...html.matchAll(/<section class="destaque[^"]*"[\s\S]*?<\/section>/g)].map(([s]) => s);
    assert.equal(sections.length, 3);
    for (const section of sections) assert.ok(section.indexOf('<img') < section.indexOf('<h2'));
  });

  it('is mobile-first: the only viewport query is a min-width in em for the horizontal menu', () => {
    const queries = new Set(rules.flatMap((r) => r.context).filter((c) => c.startsWith('@media') && !/prefers-/.test(c)));
    assert.deepEqual([...queries], ['@media (width >= 64em)']);
    assert.deepEqual(contexts('.menu__botao', 'display'), [['', 'grid'], ['@media (width >= 64em)', 'none']]);
  });

  it('exposes the menu as a disclosure that hides the panel only when JavaScript is running', () => {
    assert.match(html, /<button type="button" class="menu__botao" aria-expanded="false" aria-controls="menu-painel">/);
    assert.ok(tags.some((t) => t.attrs.id === 'menu-painel'));
    assert.match(html, /<script type="module" src="menu.js"><\/script>/);
    assert.deepEqual(valuesFor(rules, '.js .menu__painel:not([data-aberto])', 'display'), ['none', 'flex']);
  });

  it('art-directs the hero with <picture>: dark theme and narrow screens get their own SVG', () => {
    const sources = tags.filter((t) => t.name === 'source').map((t) => [t.attrs.media, t.attrs.srcset]);
    assert.deepEqual(sources, [['(prefers-color-scheme: dark)', 'img/hero-escuro.svg'], ['(width < 40em)', 'img/hero-estreito.svg']]);
  });

  it('gives every image intrinsic width and height to avoid layout shift, and lazy-loads the sections', () => {
    const images = tags.filter((t) => t.name === 'img');
    assert.equal(images.length, 7);
    for (const img of images) assert.ok(img.attrs.width && img.attrs.height, img.attrs.src);
    assert.equal(images.filter((img) => img.attrs.loading === 'lazy').length, 4);
  });

  it('follows the reference landing structure: header, hero, 3 alternating sections, final call and footer', () => {
    const order = ['class="cabecalho"', 'class="hero"', 'convite-titulo', 'voz-titulo', 'comunidade-titulo', 'class="alcance"', 'class="rodape"'];
    const positions = order.map((hook) => html.indexOf(hook));
    assert.ok(positions.every((p, i) => p > (positions[i - 1] ?? -1)), positions.join());
    const menuLinks = [...html.match(/<ul class="menu__lista">[\s\S]*?<\/ul>/)[0].matchAll(/<a href="#">([^<]+)<\/a>/g)].map(([, t]) => t);
    assert.deepEqual(menuLinks, ['Baixar', 'Ecoa Plus', 'Descubra', 'Segurança', 'Suporte', 'Blog', 'Carreiras']);
    assert.ok(html.indexOf('cabecalho__entrar') > html.indexOf('</nav>'), '"Entrar" fica à direita, fora do menu');
    assert.match(html, /<h3>Pronto para começar a jornada\?<\/h3>/);
    assert.equal(html.match(/<nav class="rodape__coluna"/g).length, 4);
  });

  it('opens the menu as a side drawer on narrow screens and centres the links on desktop', () => {
    assert.deepEqual(valuesFor(rules, '.js .menu__painel', 'position'), ['fixed', 'static']);
    assert.deepEqual(valuesFor(rules, '.js .menu__painel', 'width'), ['min(20rem, 85%)', 'auto']);
    assert.deepEqual(contexts('.cabecalho__barra', 'grid-template-areas'), [['', '"logo entrar menu"'], ['@media (width >= 64em)', '"logo menu entrar"']]);
  });

  it('only animates when the user allows motion', () => {
    assert.ok(rules.filter((r) => r.declarations.some((d) => d.property === 'transition'))
      .every((r) => r.context.includes('@media (prefers-reduced-motion: no-preference)')));
  });

  it('references only files that exist', () => {
    const refs = tags.flatMap((t) => [t.attrs.src, t.attrs.srcset, t.name === 'link' && t.attrs.href]).filter(Boolean);
    assert.equal(refs.length, 11);
    for (const ref of refs) assert.ok(existsSync(new URL(ref, SITE)), ref);
  });
});

describe('primeira entrega', () => {
  it('is mobile-first with min-width media queries and a viewport meta', () => {
    assert.deepEqual(checkViewport(firstHtml), []);
    const queries = new Set(firstRules.flatMap((r) => r.context));
    assert.deepEqual([...queries], ['@media (min-width: 768px)', '@media (min-width: 1024px)']);
  });

  it('opens the hamburger menu with the checkbox hack and keeps header, hero, 4 sections and footer', () => {
    assert.deepEqual(valuesFor(firstRules, '.menu-toggle:checked ~ .menu', 'display'), ['block']);
    for (const hook of ['class="cabecalho"', 'class="hero"', 'class="alcance"', 'class="rodape"']) assert.ok(firstHtml.includes(hook), hook);
    assert.equal(firstHtml.match(/<section class="destaque/g).length, 3);
    assert.equal(firstHtml.match(/<li><a href="#">/g).length, 7 + 16);
  });

  it('shows what the improved version fixes', () => {
    const found = new Set(auditCss(firstCss).map((issue) => issue.rule));
    assert.deepEqual([...found].sort(), ['px-font-size', 'raw-color', 'responsive']);
    assert.ok(checkLandmarks(firstHtml).includes('<nav> sem nome acessível (aria-label ou aria-labelledby)'));
  });
});

describe('identidade própria nas duas entregas', () => {
  it('reproduces the layout without the reference brand name, its blurple colour or its proprietary fonts', async () => {
    const files = [html, css, firstHtml, firstCss];
    for (const svg of ['logo', 'hero', 'convite', 'voz', 'comunidade', 'alcance']) files.push(await read(SITE, `img/${svg}.svg`));
    for (const text of files) assert.doesNotMatch(text, /discord|clyde|#5865f2|ginto|gg sans/i);
  });
});
