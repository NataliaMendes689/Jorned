import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { auditDocument, collectTagNames, findMissingTags, parseTags } from '../src/htmlAudit.js';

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

  it('normalizes tag names to lowercase', () => {
    assert.ok(collectTagNames('<STRONG>x</STRONG>').has('strong'));
  });
});

describe('findMissingTags', () => {
  it('lists each missing tag once, even when the requirement repeats it', () => {
    assert.deepEqual(findMissingTags('<p><mark>x</mark></p>', ['p', 'mark', 'sub', 'p', 'sub']), ['sub']);
  });
});

describe('auditDocument', () => {
  it('accepts a minimal well-formed page', () => {
    assert.deepEqual(auditDocument(page('<h1>Título</h1><h2>Seção</h2>')), []);
  });

  it('requires doctype, lang, charset, viewport and title', () => {
    const found = rules('<html><head></head><body><h1>x</h1></body></html>');
    assert.deepEqual(found, ['doctype', 'html-lang', 'meta-charset', 'meta-viewport', 'title']);
  });

  it('requires exactly one h1', () => {
    assert.ok(rules(page('<h2>x</h2>')).includes('single-h1'));
    assert.ok(rules(page('<h1>a</h1><h1>b</h1>')).includes('single-h1'));
  });

  it('flags headings that skip levels but allows going back up', () => {
    assert.ok(rules(page('<h1>a</h1><h3>b</h3>')).includes('heading-order'));
    assert.deepEqual(rules(page('<h1>a</h1><h2>b</h2><h3>c</h3><h2>d</h2>')), []);
  });

  it('rejects deprecated presentational tags unless explicitly allowed', () => {
    const html = page('<h1>a</h1><font color="red">b</font><center>c</center>');
    assert.deepEqual(rules(html), ['deprecated-tag', 'deprecated-tag']);
    assert.deepEqual(rules(html, { allowDeprecated: true }), []);
  });

  it('requires abbr to explain the abbreviation', () => {
    assert.ok(rules(page('<h1><abbr>CSS</abbr></h1>')).includes('abbr-title'));
    assert.ok(rules(page('<h1><abbr title="  ">CSS</abbr></h1>')).includes('abbr-title'));
  });

  it('requires rel="noopener" on links that open a new tab', () => {
    assert.ok(rules(page('<h1>a</h1><a href="https://x.dev" target="_blank">x</a>')).includes('blank-target-rel'));
    assert.deepEqual(rules(page('<h1>a</h1><a href="https://x.dev" target="_blank" rel="noopener noreferrer">x</a>')), []);
  });

  it('requires alt on images and href on anchors', () => {
    assert.deepEqual(rules(page('<h1>a</h1><img src="x.png"><a>sem destino</a>')), ['anchor-href', 'img-alt']);
  });

  it('detects duplicate ids, broken fragments and broken aria-labelledby', () => {
    const html = page('<h1 id="a">a</h1><p id="a">b</p><a href="#nada">c</a><section aria-labelledby="sumiu"></section>');
    assert.deepEqual(rules(html), ['duplicate-id', 'broken-fragment', 'aria-labelledby']);
  });
});
