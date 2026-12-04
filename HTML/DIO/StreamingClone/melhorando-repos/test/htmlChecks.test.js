import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { checkLandmarks, checkPage, checkViewport, startTags } from '../src/htmlChecks.js';

const page = (body, lang = 'pt-BR') => `<!DOCTYPE html><html lang="${lang}"><body>${body}</body></html>`;

describe('startTags', () => {
  it('returns start tags with every attribute syntax and skips comments', () => {
    const tags = startTags(`<!-- <p> --><input id=a type='text' required></input><a href="#a">x</a>`);
    assert.deepEqual(tags, [
      { name: 'input', attrs: { id: 'a', type: 'text', required: '' } },
      { name: 'a', attrs: { href: '#a' } },
    ]);
  });
});

describe('checkPage', () => {
  it('accepts a complete page, including icon buttons with aria-label', () => {
    const html = page(`<h1 id="t">T</h1><img src="x.svg" alt=""><a href="#t">t</a><a href="#">topo</a>
      <a href="https://x" target="_blank" rel="noopener">x</a>
      <label for="e">E</label><input id="e" name="e"><input type="hidden" name="h"><button type="submit">ok</button>
      <button type="button" aria-label="Notificações"><svg><use href="#i"/></svg></button>`);
    assert.deepEqual(checkPage(html), []);
  });

  it('reports each broken rule', () => {
    const html = page(`<h1>a</h1><h1>b</h1><img src="x.png"><a href="#nada">x</a>
      <a href="https://x" target="_blank">x</a><input name="sem-rotulo"><select></select><button>ok</button>
      <button type="button"><svg></svg></button><button type="button" aria-label="">  </button>`, 'en');
    assert.deepEqual(checkPage(html), [
      '<html> deve declarar lang="pt-BR"',
      'a página deve ter exatamente um <h1> (encontrados: 2)',
      '<img src="x.png"> sem alt',
      'âncora #nada não aponta para nenhum id',
      'link https://x abre nova aba sem rel="noopener"',
      'campo sem-rotulo sem <label for>',
      'campo select sem <label for>',
      '<button> sem type explícito',
      '<button> sem texto nem aria-label',
      '<button> sem texto nem aria-label',
    ]);
  });

  it('reports a page without h1 or html element', () => {
    assert.deepEqual(checkPage('<p>x</p>'), [
      '<html> deve declarar lang="pt-BR"',
      'a página deve ter exatamente um <h1> (encontrados: 0)',
    ]);
  });
});

describe('checkLandmarks', () => {
  it('accepts one header and main and named navs, sections and asides', () => {
    const html = `<header></header><nav aria-label="Principal"></nav><main>
      <section aria-labelledby="t"><h2 id="t">T</h2></section><aside aria-label="Extra"></aside></main>`;
    assert.deepEqual(checkLandmarks(html), []);
  });

  it('reports missing, repeated and unnamed landmarks', () => {
    const html = `<main></main><main></main><section></section><aside aria-label=" "></aside>
      <section aria-labelledby="fantasma"></section>`;
    assert.deepEqual(checkLandmarks(html), [
      'a página deve ter exatamente um <header> (encontrados: 0)',
      'a página deve ter exatamente um <main> (encontrados: 2)',
      'a página não tem <nav>',
      '<section> sem nome acessível (aria-label ou aria-labelledby)',
      '<aside> sem nome acessível (aria-label ou aria-labelledby)',
      '<section> aponta aria-labelledby="fantasma" para um id inexistente',
    ]);
  });
});

describe('checkViewport', () => {
  const meta = (content) => `<head><meta name="viewport" content="${content}"></head>`;

  it('accepts a zoomable device-width viewport', () => {
    assert.deepEqual(checkViewport(meta('width=device-width, initial-scale=1')), []);
    assert.deepEqual(checkViewport(meta('width=device-width,initial-scale=1.0')), []);
  });

  it('reports a missing, incomplete or zoom-blocking viewport', () => {
    assert.deepEqual(checkViewport('<meta charset="utf-8">'), ['a página não tem <meta name="viewport">']);
    assert.deepEqual(checkViewport('<meta name="viewport">'), [
      'o viewport deve declarar width=device-width',
      'o viewport deve declarar initial-scale=1',
    ]);
    const blocked = 'o viewport não pode bloquear o zoom (user-scalable=no ou maximum-scale)';
    assert.deepEqual(checkViewport(meta('width=980, initial-scale=1, user-scalable=no')), ['o viewport deve declarar width=device-width', blocked]);
    assert.deepEqual(checkViewport(meta('width=device-width, initial-scale=1, maximum-scale=1')), [blocked]);
  });
});
