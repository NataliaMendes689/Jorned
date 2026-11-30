import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, mkdirSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import {
  auditDocument, findMissingImageFiles, findMissingStylesheets, parseTags, tocLinks,
} from '../src/htmlAudit.js';
import { contrastRatio, readThemeTokens } from '../src/contrast.js';

/** Builds a minimal valid page around the given body markup. */
const page = (body, lang = 'pt-BR') => `<!DOCTYPE html><html lang="${lang}"><head><meta charset="UTF-8">
<meta name="viewport" content="width=device-width"><title>Teste</title></head><body>${body}</body></html>`;
const MAIN = '<main><h1>Título</h1></main>';
const rules = (html, options) => auditDocument(html, options).map((issue) => issue.rule);

describe('parseTags', () => {
  it('ignores tags inside comments, scripts and styles', () => {
    const names = parseTags('<p>a</p><!-- <nav> --><script>"<main>"</script><style>a{}</style>').map((t) => t.name);
    assert.deepEqual(names, ['p', 'p', 'script', 'script', 'style', 'style']);
  });

  it('reads quoted and bare attributes', () => {
    const [tag] = parseTags('<a href="#x" data-n=3 hidden>');
    assert.deepEqual(tag.attrs, { href: '#x', 'data-n': '3', hidden: '' });
  });
});

describe('auditDocument', () => {
  it('accepts a minimal valid page', () => {
    assert.deepEqual(auditDocument(page(MAIN)), []);
  });

  it('landmark-unique: requires exactly one main', () => {
    assert.ok(rules(page('<h1>x</h1>')).includes('landmark-unique'));
    assert.ok(rules(page(`${MAIN}<main></main>`)).includes('landmark-unique'));
  });

  it('landmark-unique: labels every nav when there are several', () => {
    assert.ok(rules(page(`<nav></nav><nav aria-label="B"></nav>${MAIN}`)).includes('landmark-unique'));
    assert.ok(rules(page(`<nav aria-label="A"></nav><nav aria-label="A"></nav>${MAIN}`)).includes('landmark-unique'));
    assert.deepEqual(rules(page(`<nav></nav>${MAIN}`)), []);
  });

  it('toc-anchors: every TOC link targets a heading id', () => {
    const toc = (href) => page(`<main><h1>T</h1><h2 id="a">A</h2><p id="p">x</p></main><nav aria-label="Neste artigo"><a href="${href}">l</a></nav>`);
    assert.deepEqual(rules(toc('#a')), []);
    assert.ok(rules(toc('#p')).includes('toc-anchors'));
    assert.ok(rules(toc('#zz')).includes('toc-anchors'));
    assert.ok(rules(toc('outra.html')).includes('toc-anchors'));
  });

  it('tocLinks ignores links outside the TOC nav', () => {
    const html = '<nav aria-label="Portal"><a href="a.html">a</a></nav><nav aria-label="Neste artigo"><ol><li><a href="#b">b</a></li></ol></nav><a href="#c">c</a>';
    assert.deepEqual(tocLinks(html), ['#b']);
  });

  it('footnote-backlinks: accepts a call with note and back-link', () => {
    const html = page(`<main><h1>T</h1><p>x<sup><a id="r1" href="#n1">1</a></sup></p><ol><li id="n1">n <a href="#r1">voltar</a></li></ol></main>`);
    assert.deepEqual(rules(html), []);
  });

  it('footnote-backlinks: flags a missing note, missing id and missing back-link', () => {
    assert.ok(rules(page(`<main><h1>T</h1><sup><a id="r1" href="#n9">1</a></sup></main>`)).includes('footnote-backlinks'));
    assert.ok(rules(page(`<main><h1>T</h1><sup><a href="#n1">1</a></sup><p id="n1">n</p></main>`)).includes('footnote-backlinks'));
    assert.ok(rules(page(`<main><h1>T</h1><sup><a id="r1" href="#n1">1</a></sup><p id="n1">n</p></main>`)).includes('footnote-backlinks'));
  });

  it('heading-order: flags skipped levels', () => {
    assert.ok(rules(page('<main><h1>T</h1><h3>x</h3></main>')).includes('heading-order'));
    assert.deepEqual(rules(page('<main><h1>T</h1><h2>x</h2><h3>y</h3><h2>z</h2></main>')), []);
  });

  it('single-h1: requires exactly one h1', () => {
    assert.ok(rules(page('<main><h1>a</h1><h1>b</h1></main>')).includes('single-h1'));
  });

  it('abbr-title: requires the expansion', () => {
    assert.ok(rules(page(`${MAIN}<abbr>W3C</abbr>`)).includes('abbr-title'));
    assert.deepEqual(rules(page(`${MAIN}<abbr title="World Wide Web Consortium">W3C</abbr>`)), []);
  });

  it('img-alt: requires alt but accepts an empty one for decoration', () => {
    assert.ok(rules(page(`${MAIN}<img src="a.svg">`)).includes('img-alt'));
    assert.deepEqual(rules(page(`${MAIN}<img src="a.svg" alt="">`)), []);
  });

  it('iframe-title: requires a title', () => {
    assert.ok(rules(page(`${MAIN}<iframe src="x.html"></iframe>`)).includes('iframe-title'));
  });

  it('table-caption and table-scope: data tables need caption and scoped headers', () => {
    const bad = rules(page(`${MAIN}<table><tr><th>A</th><td>1</td></tr></table>`));
    assert.ok(bad.includes('table-caption'));
    assert.ok(bad.includes('table-scope'));
    assert.deepEqual(rules(page(`${MAIN}<table><caption>C</caption><tr><th scope="row">A</th><td>1</td></tr></table>`)), []);
  });

  it('duplicate-id and broken-fragment', () => {
    assert.ok(rules(page(`<main id="a"><h1 id="a">T</h1></main>`)).includes('duplicate-id'));
    assert.ok(rules(page(`${MAIN}<a href="#nada">x</a>`)).includes('broken-fragment'));
  });

  it('blank-target-rel: requires noopener and noreferrer', () => {
    assert.ok(rules(page(`${MAIN}<a href="https://x.org" target="_blank" rel="noopener">x</a>`)).includes('blank-target-rel'));
    assert.deepEqual(rules(page(`${MAIN}<a href="https://x.org" target="_blank" rel="noopener noreferrer">x</a>`)), []);
  });

  it('lang-attr: requires html lang and valid codes', () => {
    assert.ok(rules(page(MAIN, '')).includes('lang-attr'));
    assert.ok(rules(page(`${MAIN}<span lang="ingles">x</span>`)).includes('lang-attr'));
    assert.deepEqual(rules(page(`${MAIN}<span lang="en">x</span>`)), []);
  });

  it('nav-aria-current: only the current page is marked', () => {
    const nav = (current) => page(`<nav><a href="index.html"${current}>A</a><a href="b.html">B</a></nav>${MAIN}`);
    assert.deepEqual(rules(nav(' aria-current="page"'), { currentPage: 'index.html' }), []);
    assert.ok(rules(nav(''), { currentPage: 'index.html' }).includes('nav-aria-current'));
  });
});

describe('arquivos locais', () => {
  const dir = mkdtempSync(join(tmpdir(), 'wiki-audit-'));
  mkdirSync(join(dir, 'img'));
  writeFileSync(join(dir, 'img', 'ok.svg'), '<svg/>');
  writeFileSync(join(dir, 'ok.css'), '');
  const pageFile = join(dir, 'index.html');

  it('image-file-exists: reports only missing local images', () => {
    const html = '<img src="img/ok.svg" alt=""><img src="img/falta.svg" alt=""><img src="https://x.org/a.png" alt="">';
    assert.deepEqual(findMissingImageFiles(html, pageFile).map((i) => i.message), ['A imagem img/falta.svg não existe no disco.']);
  });

  it('css-file-exists: reports only missing local stylesheets', () => {
    const html = '<link rel="stylesheet" href="ok.css"><link rel="stylesheet" href="falta.css"><link rel="icon" href="x.ico">';
    assert.deepEqual(findMissingStylesheets(html, pageFile).map((i) => i.rule), ['css-file-exists']);
  });
});

describe('contraste', () => {
  it('matches the WCAG reference values', () => {
    assert.equal(contrastRatio('#000000', '#ffffff').toFixed(1), '21.0');
    assert.equal(contrastRatio('#777777', '#ffffff').toFixed(2), '4.48');
    assert.equal(contrastRatio('#fff', '#fff'), 1);
  });

  it('reads light tokens and dark overrides', () => {
    const css = ':root{--bg:#fff;--text:#111;}@media (prefers-color-scheme: dark){:root{--bg:#000;}}';
    assert.deepEqual(readThemeTokens(css), { light: { bg: '#fff', text: '#111' }, dark: { bg: '#000', text: '#111' } });
  });
});
