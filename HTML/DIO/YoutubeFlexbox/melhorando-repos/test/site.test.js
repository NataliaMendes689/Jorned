import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { readFile } from 'node:fs/promises';
import { auditCss, parseCss, readThemeTokens } from '../src/cssAudit.js';
import { checkPage, startTags } from '../src/htmlChecks.js';
import { contrastRatio } from '../src/contrast.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioYoutube/', import.meta.url);
const read = (base, file) => readFile(new URL(file, base), 'utf8');

const html = await read(SITE, 'index.html');
const css = await read(SITE, 'styles.css');
const themes = readThemeTokens(css);
const firstHtml = await read(FIRST, 'index.html');
const firstCss = await read(FIRST, 'assets/css/style.css');
const tags = startTags(html);

/** Text/background pairs used by the page and the minimum WCAG ratio each needs. */
const PAIRS = [
  ['texto', 'bg', 4.5], ['texto', 'superficie', 4.5], ['texto-suave', 'bg', 4.5], ['texto-suave', 'superficie', 4.5],
  ['sobre-chip-ativo', 'chip-ativo', 4.5], ['foco', 'bg', 3], ['sobre-marca', 'marca', 4.5],
  ...['c1', 'c2', 'c3', 'c4', 'c5', 'c6', 'c-usuario'].map((c) => ['sobre-avatar', c, 4.5]),
];

describe('versão avançada', () => {
  it('passes the page checks and the CSS audit (Flexbox only)', () => {
    assert.deepEqual(checkPage(html), []);
    assert.deepEqual(auditCss(css), []);
  });

  it('keeps every token pair above its WCAG minimum in both themes', () => {
    for (const [name, tokens] of Object.entries(themes)) {
      for (const [fg, bg, min] of PAIRS) {
        const ratio = contrastRatio(tokens[fg], tokens[bg]);
        assert.ok(ratio >= min, `${name}: ${fg} sobre ${bg} = ${ratio.toFixed(2)} < ${min}`);
      }
    }
  });

  it('has a filter rule for every category chip and at least one video per category', () => {
    const chips = tags.filter((t) => t.name === 'input' && t.attrs.name === 'categoria').map((t) => t.attrs.value);
    const videos = tags.filter((t) => t.name === 'li' && t.attrs['data-cat']).map((t) => t.attrs['data-cat']);
    assert.equal(chips[0], 'tudo');
    for (const cat of chips.slice(1)) {
      assert.ok(css.includes(`.conteudo:has(#cat-${cat}:checked) .video:not([data-cat="${cat}"])`), cat);
      assert.ok(videos.includes(cat), cat);
    }
    assert.deepEqual([...new Set(videos)].sort(), chips.slice(1).sort());
  });

  it('exposes the chips as one radio group with "Tudo" selected', () => {
    assert.match(html, /<fieldset class="chips">\s*<legend class="sr-only">Filtrar por categoria<\/legend>/);
    const checked = tags.filter((t) => t.name === 'input' && t.attrs.name === 'categoria' && 'checked' in t.attrs);
    assert.deepEqual(checked.map((t) => t.attrs.id), ['cat-tudo']);
  });

  it('derives the columns from container queries and keeps cards from growing', () => {
    const video = parseCss(css).find((r) => r.selector === '.video');
    assert.equal(video.declarations.find((d) => d.property === 'flex').value,
      '0 0 calc((100% - (var(--colunas) - 1) * var(--gap)) / var(--colunas))');
    const columns = parseCss(css).filter((r) => r.selector === '.videos' && r.context.some((c) => c.startsWith('@container conteudo')));
    assert.deepEqual(columns.map((r) => r.declarations[0].value), ['2', '3', '4']);
  });

  it('collapses the menu with the header toggle and below 1100px, and moves it to the bottom below 640px', () => {
    assert.ok(css.includes('.menu-toggle:checked ~ .corpo .menu {'));
    const rule = (media, selector) => parseCss(css).find((r) => r.selector === selector && r.context.includes(media));
    assert.ok(rule('@media (width < 1100px)', '.menu'));
    assert.equal(rule('@media (width < 640px)', '.menu').declarations.find((d) => d.property === 'flex-direction').value, 'row');
  });

  it('gives the decorative thumbnail link no tab stop and keeps the duration for screen readers', () => {
    assert.equal((html.match(/<a class="thumb" href="#" tabindex="-1" aria-hidden="true">/g) ?? []).length, 8);
    assert.equal((html.match(/<p class="sr-only">Duração: \d+ minutos e \d+ segundos<\/p>/g) ?? []).length, 8);
    assert.equal((html.match(/<time datetime="\d{4}-\d{2}-\d{2}">/g) ?? []).length, 8);
  });

  it('references only images and stylesheets that exist', () => {
    const refs = tags.flatMap((t) => [t.name === 'img' && t.attrs.src, t.name === 'link' && t.attrs.href]).filter(Boolean);
    for (const ref of refs) assert.ok(existsSync(new URL(ref, SITE)), ref);
  });
});

describe('primeira entrega', () => {
  it('builds the layout with Flexbox only', () => {
    assert.deepEqual(auditCss(firstCss).filter((i) => i.rule === 'flexbox-only'), []);
    assert.ok((firstCss.match(/display: flex;/g) ?? []).length >= 10);
  });

  it('keeps the classic home structure: header, search, sidebar, chips and 8 videos', () => {
    for (const hook of ['class="cabecalho"', 'class="busca"', 'class="menu-lateral"', 'class="chips"', 'class="videos"']) {
      assert.ok(firstHtml.includes(hook), hook);
    }
    assert.equal(firstHtml.match(/<div class="video">/g).length, 8);
  });

  it('shows what the improved version fixes', () => {
    const found = new Set(auditCss(firstCss).map((issue) => issue.rule));
    assert.deepEqual([...found].sort(), ['px-font-size', 'raw-color']);
    const issues = checkPage(firstHtml);
    assert.ok(issues.includes('a página deve ter exatamente um <h1> (encontrados: 0)'));
    assert.ok(issues.includes('campo input sem <label for>'));
    assert.ok(issues.includes('<button> sem texto nem aria-label'));
  });
});
