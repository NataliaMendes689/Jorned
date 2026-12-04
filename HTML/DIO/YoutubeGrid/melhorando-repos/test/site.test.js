import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { readFile } from 'node:fs/promises';
import { auditCss, parseCss, readThemeTokens, valuesFor } from '../src/cssAudit.js';
import { checkLandmarks, checkPage, startTags } from '../src/htmlChecks.js';
import { contrastRatio } from '../src/contrast.js';
import { LAYOUT_SELECTORS } from '../src/layouts.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioYoutubeGrid/', import.meta.url);
const read = (base, file) => readFile(new URL(file, base), 'utf8');

const html = await read(SITE, 'index.html');
const css = await read(SITE, 'styles.css');
const rules = parseCss(css);
const themes = readThemeTokens(css);
const tags = startTags(html);
const firstHtml = await read(FIRST, 'index.html');
const firstCss = await read(FIRST, 'assets/css/style.css');
const firstRules = parseCss(firstCss);

const SHORTS = [1, 2, 3, 4, 5, 6];

/** Text/background pairs used by the page and the minimum WCAG ratio each needs. */
const PAIRS = [
  ['texto', 'bg', 4.5], ['texto', 'superficie', 4.5], ['texto-suave', 'bg', 4.5], ['texto-suave', 'superficie', 4.5],
  ['sobre-chip-ativo', 'chip-ativo', 4.5], ['foco', 'bg', 3], ['sobre-marca', 'marca', 4.5],
  ...['c1', 'c2', 'c3', 'c4', 'c5', 'c6', 'c-usuario'].map((c) => ['sobre-avatar', c, 4.5]),
  ...SHORTS.flatMap((n) => [['sobre-curto', `curto-${n}-de`, 4.5], ['sobre-curto', `curto-${n}-ate`, 4.5]]),
];

/** Declarations of `selector` grouped by the at-rule chain that wraps them. */
const byContext = (list, selector, property) => list
  .filter((r) => r.selector === selector)
  .flatMap((r) => r.declarations.filter((d) => d.property === property).map((d) => [r.context.join(' '), d.value]));
const areasOf = (list, selector) => byContext(list, selector, 'grid-template-areas')
  .map(([context, value]) => [context, value.match(/"[^"]+"/g).join(' ')]);

describe('versão avançada', () => {
  it('passes the page, landmark and CSS audits, with every layout selector built on Grid', () => {
    assert.deepEqual(checkPage(html), []);
    assert.deepEqual(checkLandmarks(html), []);
    assert.deepEqual(auditCss(css, { layoutSelectors: LAYOUT_SELECTORS.avancada }), []);
  });

  it('keeps every token pair above its WCAG minimum in both themes', () => {
    assert.equal(PAIRS.length, 26);
    for (const [name, tokens] of Object.entries(themes)) {
      for (const [fg, bg, min] of PAIRS) {
        const ratio = contrastRatio(tokens[fg], tokens[bg]);
        assert.ok(ratio >= min, `${name}: ${fg} sobre ${bg} = ${ratio.toFixed(2)} < ${min}`);
      }
    }
  });

  it('reorganizes the page areas by breakpoint: sidebar, rail and bottom bar', () => {
    assert.deepEqual(areasOf(rules, '.app'), [
      ['', '"cabecalho cabecalho" "menu conteudo"'],
      ['@media (width < 640px)', '"cabecalho" "conteudo" "menu"'],
    ]);
    assert.deepEqual(byContext(rules, '.app', 'grid-template-columns'), [
      ['', 'var(--largura-menu) minmax(0, 1fr)'],
      ['@media (width < 1100px)', 'var(--largura-trilho) minmax(0, 1fr)'],
      ['@media (width < 640px)', 'minmax(0, 1fr)'],
    ]);
  });

  it('reorganizes the content areas by container query, not by viewport', () => {
    assert.match(css, /container: conteudo \/ inline-size;/);
    assert.deepEqual(areasOf(rules, '.conteudo__grade'), [
      ['', '"chips" "recomendados" "curtos" "trilhas"'],
      ['@container conteudo (width >= 46rem)', '"chips chips" "recomendados recomendados" "curtos trilhas"'],
      ['@container conteudo (width >= 70rem)', '"chips chips" "recomendados trilhas" "curtos trilhas"'],
    ]);
    for (const area of ['chips', 'recomendados', 'curtos', 'trilhas']) {
      assert.deepEqual(valuesFor(rules, `.${area}`, 'grid-area'), [area]);
    }
  });

  it('fills the video grid with auto-fill + minmax and aligns every card through a three-row subgrid', () => {
    assert.deepEqual(valuesFor(rules, '.videos', 'grid-template-columns'), ['repeat(auto-fill, minmax(min(100%, 15rem), 1fr))']);
    assert.deepEqual(valuesFor(rules, '.videos', 'grid-auto-flow'), ['row dense']);
    assert.deepEqual(valuesFor(rules, '.video', 'grid-row'), ['span 3']);
    assert.deepEqual(valuesFor(rules, '.video', 'grid-template-rows'), ['subgrid']);
    assert.deepEqual(['.video__thumb', '.video__titulo', '.video__meta'].map((s) => valuesFor(rules, s, 'grid-row')[0]), ['1', '2', '3']);
  });

  it('spans the featured card over two columns and two row trios only in a two-column container', () => {
    const featured = rules.filter((r) => r.selector === '.video--destaque');
    assert.deepEqual(featured.map((r) => [r.context, r.declarations]), [[['@container (width >= 32rem)'], [
      { property: 'grid-column', value: 'span 2' }, { property: 'grid-row', value: 'span 6' },
    ]]]);
    assert.deepEqual(valuesFor(rules, '.video--destaque .video__thumb', 'grid-row'), ['1 / 5']);
    assert.deepEqual(valuesFor(rules, '.video--destaque .video__titulo', 'grid-row'), ['5']);
    assert.deepEqual(valuesFor(rules, '.video--destaque .video__meta', 'grid-row'), ['6']);
  });

  it('keeps the reading order: the featured card is the first and only one, so dense never reorders', () => {
    const cards = tags.filter((t) => t.name === 'li' && /\bvideo\b/.test(t.attrs.class ?? ''));
    assert.equal(cards.length, 12);
    assert.deepEqual(cards.map((t, i) => [i, t.attrs.class]).filter(([, c]) => c.includes('destaque')), [[0, 'video video--destaque']]);
  });

  it('scrolls the shorts on a horizontal grid with scroll-snap', () => {
    assert.deepEqual(['grid-auto-flow', 'scroll-snap-type', 'overflow-x'].map((p) => valuesFor(rules, '.curtos__lista', p)[0]),
      ['column', 'x mandatory', 'auto']);
    assert.deepEqual(valuesFor(rules, '.curto', 'scroll-snap-align'), ['start']);
    for (const n of SHORTS) assert.ok(html.includes(`class="curto curto--${n}"`), `curto ${n}`);
  });

  it('gives the decorative thumbnail link no tab stop and keeps duration and date for screen readers', () => {
    assert.equal((html.match(/<a class="video__thumb" href="#" tabindex="-1" aria-hidden="true">/g) ?? []).length, 12);
    assert.equal((html.match(/<span class="sr-only">Duração: \d+ minutos e \d+ segundos<\/span>/g) ?? []).length, 12);
    assert.equal((html.match(/<time datetime="\d{4}-\d{2}-\d{2}">/g) ?? []).length, 12);
  });

  it('references only images and stylesheets that exist', () => {
    const refs = tags.flatMap((t) => [t.name === 'img' && t.attrs.src, t.name === 'link' && t.attrs.href]).filter(Boolean);
    assert.equal(refs.length, 13);
    for (const ref of refs) assert.ok(existsSync(new URL(ref, SITE)), ref);
  });
});

describe('primeira entrega', () => {
  it('builds the page with named grid areas and the videos with auto-fill + minmax', () => {
    assert.deepEqual(areasOf(firstRules, '.pagina'), [
      ['', '"cabecalho cabecalho" "menu conteudo"'],
      ['@media (max-width: 640px)', '"cabecalho" "conteudo"'],
    ]);
    assert.deepEqual(valuesFor(firstRules, '.videos', 'grid-template-columns'), ['repeat(auto-fill, minmax(300px, 1fr))', '1fr']);
    assert.deepEqual(auditCss(firstCss, { layoutSelectors: LAYOUT_SELECTORS.primeira }).filter((i) => i.rule === 'grid-first'), []);
    assert.doesNotMatch(firstCss, /display: flex/);
  });

  it('keeps the listing structure: header, search, sidebar, chips and 12 videos', () => {
    for (const hook of ['class="cabecalho"', 'class="busca"', 'class="menu"', 'class="chips"', 'class="videos"']) {
      assert.ok(firstHtml.includes(hook), hook);
    }
    assert.equal(firstHtml.match(/<div class="video">/g).length, 12);
  });

  it('shows what the improved version fixes', () => {
    const found = new Set(auditCss(firstCss).map((issue) => issue.rule));
    assert.deepEqual([...found].sort(), ['px-font-size', 'raw-color']);
    const issues = [...checkPage(firstHtml), ...checkLandmarks(firstHtml)];
    assert.ok(issues.includes('a página deve ter exatamente um <h1> (encontrados: 0)'));
    assert.ok(issues.includes('campo input sem <label for>'));
    assert.ok(issues.includes('<button> sem texto nem aria-label'));
    assert.ok(issues.includes('<nav> sem nome acessível (aria-label ou aria-labelledby)'));
  });
});
