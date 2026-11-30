import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { fileURLToPath } from 'node:url';
import {
  auditDocument, collectImageSources, collectTagNames, findMissingImageFiles, findMissingTags, parseTags,
} from '../src/htmlAudit.js';

const page = (body, head = '<meta charset="UTF-8"><meta name="viewport" content="width=device-width"><title>Teste</title>') =>
  `<!DOCTYPE html><html lang="pt-BR"><head>${head}</head><body>${body}</body></html>`;
const rules = (html, options) => auditDocument(html, options).map((issue) => issue.rule);

describe('parseTags', () => {
  it('reads start tags, end tags and attributes in every quoting style', () => {
    const tags = parseTags('<a href="/x" target=\'_blank\' data-id=7 hidden>link</a>');
    assert.equal(tags.length, 2);
    assert.deepEqual(tags[0].attrs, { href: '/x', target: '_blank', 'data-id': '7', hidden: '' });
    assert.equal(tags[1].closing, true);
  });

  it('ignores tags inside comments, scripts and styles', () => {
    const names = collectTagNames('<!-- <font> --><script>"<marquee>"</script><style>/* <u> */</style><p>ok</p>');
    assert.deepEqual([...names].sort(), ['p', 'script', 'style']);
  });
});

describe('findMissingTags', () => {
  it('lists each missing tag once', () => {
    assert.deepEqual(findMissingTags('<p><table></table></p>', ['p', 'table', 'form', 'form']), ['form']);
  });
});

describe('auditDocument basics', () => {
  it('accepts a minimal well-formed page', () => {
    assert.deepEqual(auditDocument(page('<h1>Título</h1><h2>Seção</h2>')), []);
  });

  it('requires doctype, lang, charset, viewport and title', () => {
    assert.deepEqual(rules('<html><head></head><body><h1>x</h1></body></html>'),
      ['doctype', 'html-lang', 'meta-charset', 'meta-viewport', 'title']);
  });

  it('requires exactly one h1 and no skipped heading levels', () => {
    assert.ok(rules(page('<h2>x</h2>')).includes('single-h1'));
    assert.ok(rules(page('<h1>a</h1><h3>b</h3>')).includes('heading-order'));
  });

  it('rejects deprecated tags unless explicitly allowed', () => {
    const html = page('<h1>a</h1><center>c</center>');
    assert.deepEqual(rules(html), ['deprecated-tag']);
    assert.deepEqual(rules(html, { allowDeprecated: true }), []);
  });

  it('detects duplicate ids and broken fragments', () => {
    assert.deepEqual(rules(page('<h1 id="a">a</h1><p id="a">b</p><a href="#nada">c</a>')), ['duplicate-id', 'broken-fragment']);
  });
});

describe('form rules', () => {
  it('accepts a control with a matching label', () => {
    assert.deepEqual(rules(page('<h1>a</h1><label for="n">Nome</label><input id="n" type="text">')), []);
  });

  it('flags controls without label (input, textarea, select)', () => {
    const found = rules(page('<h1>a</h1><input type="text" name="a"><textarea name="b"></textarea><select name="c"></select>'));
    assert.deepEqual(found, ['input-label', 'input-label', 'input-label']);
  });

  it('accepts aria-label as an accessible name', () => {
    assert.deepEqual(rules(page('<h1>a</h1><input type="search" aria-label="Buscar">')), []);
  });

  it('does not require labels on submit, reset and hidden inputs', () => {
    assert.deepEqual(rules(page('<h1>a</h1><input type="submit" value="Enviar"><input type="reset"><input type="hidden" name="x">')), []);
  });

  it('flags a label that points to a missing id', () => {
    assert.ok(rules(page('<h1>a</h1><label for="x">X</label>')).includes('label-for'));
  });
});

describe('table, iframe and image rules', () => {
  it('requires scope on header cells', () => {
    assert.deepEqual(rules(page('<h1>a</h1><table><tr><th>A</th></tr></table>')), ['table-scope']);
    assert.deepEqual(rules(page('<h1>a</h1><table><tr><th scope="col">A</th></tr></table>')), []);
  });

  it('requires a title on iframes', () => {
    assert.deepEqual(rules(page('<h1>a</h1><iframe src="https://x.dev"></iframe>')), ['iframe-title']);
    assert.deepEqual(rules(page('<h1>a</h1><iframe src="https://x.dev" title="Mapa"></iframe>')), []);
  });

  it('requires alt on images', () => {
    assert.deepEqual(rules(page('<h1>a</h1><img src="x.png">')), ['img-alt']);
  });

  it('reports local images missing on disk but ignores remote ones', () => {
    const file = fileURLToPath(new URL('../site/index.html', import.meta.url));
    const html = '<img src="img/nao-existe.svg" alt="x"><img src="https://x.dev/a.png" alt="y"><img src="img/header-inicio.svg" alt="z">';
    const found = findMissingImageFiles(html, file);
    assert.equal(found.length, 1);
    assert.equal(found[0].rule, 'image-file-exists');
  });

  it('collects image sources in order', () => {
    assert.deepEqual(collectImageSources('<img src="a.svg" alt=""><img src="b.svg" alt="">'), ['a.svg', 'b.svg']);
  });
});

describe('nav-aria-current', () => {
  const nav = (current) => page(`<h1>a</h1><nav><a href="a.html"${current === 'a.html' ? ' aria-current="page"' : ''}>A</a><a href="b.html"${current === 'b.html' ? ' aria-current="page"' : ''}>B</a></nav>`);

  it('passes when only the current page is marked', () => {
    assert.deepEqual(rules(nav('a.html'), { currentPage: 'a.html' }), []);
  });

  it('fails when nothing or the wrong item is marked', () => {
    assert.deepEqual(rules(nav('none'), { currentPage: 'a.html' }), ['nav-aria-current']);
    assert.deepEqual(rules(nav('b.html'), { currentPage: 'a.html' }), ['nav-aria-current']);
  });
});
