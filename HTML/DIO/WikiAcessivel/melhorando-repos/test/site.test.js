import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import {
  SEMANTIC_TAGS, articleHeadings, auditDocument, findMissingImageFiles, findMissingStylesheets, findMissingTags, parseTags, tocLinks,
} from '../src/htmlAudit.js';
import { contrastRatio, readThemeTokens } from '../src/contrast.js';

const SITE = new URL('../site/', import.meta.url);
const FIRST = new URL('../../DesafioWiki/', import.meta.url);
const PAGES = ['index.html', 'glossario.html'];
const ACRONYMS = ['WCAG', 'W3C', 'WAI', 'NVDA', 'LBI', 'eMAG'];
const OFFICIAL_CLASSES = ['logo', 'bar', 'content', 'sidebar', 'main', 'anchors', 'footer'];

const read = (url) => readFile(url, 'utf8');
const pages = Object.fromEntries(await Promise.all(PAGES.map(async (file) => [file, await read(new URL(file, SITE))])));
const firstHtml = await read(new URL('index.html', FIRST));
const css = await read(new URL('styles.css', SITE));

const block = (html, pattern) => pattern.exec(html)?.[0].replace(/\s+aria-current="page"/g, '');
const SHARED = {
  header: /<header class="site-header">[\s\S]*?<\/header>/,
  portal: /<aside class="sidebar">[\s\S]*?<\/aside>/,
  footer: /<footer[\s\S]*?<\/footer>/,
};

describe('versão avançada', () => {
  it('passes the strict audit on every page', () => {
    for (const [file, html] of Object.entries(pages)) {
      const path = fileURLToPath(new URL(file, SITE));
      const issues = [...auditDocument(html, { currentPage: file }), ...findMissingImageFiles(html, path), ...findMissingStylesheets(html, path)];
      assert.deepEqual(issues, [], file);
    }
  });

  it('shares identical header, portal navigation and footer', () => {
    for (const [name, pattern] of Object.entries(SHARED)) {
      const blocks = PAGES.map((file) => block(pages[file], pattern));
      assert.ok(blocks[0], name);
      assert.equal(blocks[0], blocks[1], name);
    }
  });

  it('marks the active page with aria-current in the portal nav', () => {
    for (const file of PAGES) {
      assert.match(pages[file], new RegExp(`<a href="${file}" aria-current="page">`));
    }
  });

  it('lists every article h2 in the "Neste artigo" table of contents, in order', () => {
    for (const html of Object.values(pages)) {
      const h2 = articleHeadings(html).filter((h) => h.level === 2).map((h) => `#${h.id}`);
      assert.ok(h2.length > 0);
      assert.deepEqual(tocLinks(html), h2);
    }
  });

  it('keeps the table of contents reachable as a <details> on small screens', () => {
    assert.match(pages['index.html'], /<details class="toc" open>\s*<summary>Neste artigo<\/summary>/);
    assert.match(css, /@media \(max-width: 1000px\)[\s\S]*grid-template-areas: "anchors" "main" "sidebar"/);
  });

  it('expands every required acronym with <abbr title>', () => {
    const abbrs = parseTags(pages['index.html']).filter((t) => t.name === 'abbr' && !t.closing);
    assert.equal(abbrs.length, ACRONYMS.length);
    for (const acronym of ACRONYMS) {
      assert.match(pages['index.html'], new RegExp(`<abbr title="[^"]+">${acronym}</abbr>`), acronym);
      assert.match(pages['glossario.html'], new RegExp(`<abbr title="[^"]+">${acronym}</abbr>`), acronym);
    }
  });

  it('uses dfn for defined terms and lang="en" for English expressions', () => {
    for (const html of Object.values(pages)) {
      assert.match(html, /<dfn\b/);
      assert.match(html, /<span lang="en">/);
    }
  });

  it('has four footnotes, each with a reference link and back-link', () => {
    const html = pages['index.html'];
    for (const n of [1, 2, 3, 4]) {
      assert.match(html, new RegExp(`<sup><a id="ref-${n}" href="#nota-${n}"`));
      assert.match(html, new RegExp(`<li id="nota-${n}">[\\s\\S]*?<a href="#ref-${n}"`));
    }
  });

  it('describes the infobox as a data table with caption and row headers', () => {
    const table = /<table class="infobox">[\s\S]*?<\/table>/.exec(pages['index.html'])[0];
    assert.match(table, /<caption>[^<]+<\/caption>/);
    assert.equal((table.match(/<th scope="row">/g) ?? []).length, 5);
    assert.equal(parseTags(pages['index.html']).filter((t) => t.name === 'table' && !t.closing).length, 1);
  });

  it('links references to primary sources with safe target="_blank"', () => {
    const external = parseTags(pages['index.html']).filter((t) => t.name === 'a' && /^https:/.test(t.attrs.href ?? ''));
    const hosts = new Set(external.map((t) => new URL(t.attrs.href).host));
    for (const host of ['www.w3.org', 'www.planalto.gov.br', 'www.gov.br', 'www.nvaccess.org']) assert.ok(hosts.has(host), host);
    for (const link of external) assert.equal(link.attrs.rel, 'noopener noreferrer');
  });

  it('uses every semantic element of the module and a skip link', () => {
    assert.deepEqual(findMissingTags(pages['index.html'], SEMANTIC_TAGS), []);
    for (const html of Object.values(pages)) assert.match(html, /<a class="skip-link" href="#conteudo">/);
  });
});

describe('estilos da versão avançada', () => {
  const tokens = readThemeTokens(css);

  for (const theme of ['light', 'dark']) {
    it(`meets 4.5:1 for body text, muted text and links in the ${theme} theme`, () => {
      const t = tokens[theme];
      for (const fg of ['text', 'muted', 'link']) {
        for (const bg of ['bg', 'surface']) {
          const ratio = contrastRatio(t[fg], t[bg]);
          assert.ok(ratio >= 4.5, `${theme}: --${fg} sobre --${bg} = ${ratio.toFixed(2)}`);
        }
      }
    });
  }

  it('defines a different palette for dark mode', () => {
    assert.notEqual(tokens.light.bg, tokens.dark.bg);
    assert.notEqual(tokens.light.text, tokens.dark.text);
  });

  it('supports reduced motion, print and visible focus', () => {
    assert.match(css, /@media \(prefers-reduced-motion: reduce\)/);
    assert.match(css, /@media print/);
    assert.match(css, /:focus-visible\s*\{[^}]*outline: 3px/);
  });
});

describe('primeira entrega', () => {
  const classes = new Set(parseTags(firstHtml).flatMap((t) => (t.attrs.class ?? '').split(/\s+/)).filter(Boolean));

  it('keeps the official class names of the template', () => {
    for (const name of OFFICIAL_CLASSES) assert.ok(classes.has(name), name);
  });

  it('replaces the template divs with semantic elements', () => {
    assert.deepEqual(findMissingTags(firstHtml, SEMANTIC_TAGS), []);
    assert.match(firstHtml, /<html lang="pt-BR">/);
    assert.match(firstHtml, /<aside class="anchors">\s*<nav aria-label="Neste artigo">/);
    assert.match(firstHtml, /<nav class="sidebar" aria-label="[^"]+">/);
  });

  it('has no audit findings and every image file exists', () => {
    const path = fileURLToPath(new URL('index.html', FIRST));
    assert.deepEqual([...auditDocument(firstHtml), ...findMissingImageFiles(firstHtml, path), ...findMissingStylesheets(firstHtml, path)], []);
  });

  it('points every "Neste Artigo" anchor at an article section', () => {
    const h2 = articleHeadings(firstHtml).filter((h) => h.level === 2).map((h) => `#${h.id}`);
    assert.deepEqual(tocLinks(firstHtml), h2);
  });

  it('keeps the official stylesheet rules as its base', async () => {
    const style = await read(new URL('assets/css/style.css', FIRST));
    assert.match(style, /grid-template-areas: "sidebar main anchors";/);
    assert.match(style, /grid-template-columns: minmax\(0,15rem\) minmax\(0,2\.5fr\) minmax\(0,15rem\);/);
    assert.match(style, /\.footer \{\s*min-height: 100px;/);
  });

  it('contains no JavaScript', () => {
    assert.doesNotMatch(firstHtml, /<script\b/i);
  });
});
