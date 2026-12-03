import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { checkPage, startTags } from '../src/htmlChecks.js';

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
