import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { buildProductLink, isInsecure } from '../src/link.js';

describe('buildProductLink', () => {
  it('normalizes the URL when no campaign is given', () => {
    assert.equal(buildProductLink('  https://Loja.Exemplo.com/p/1 '), 'https://loja.exemplo.com/p/1');
  });

  it('adds UTM parameters and keeps the existing query', () => {
    assert.equal(
      buildProductLink('https://loja.exemplo.com/p/1?cor=azul', { campaign: 'black-friday' }),
      'https://loja.exemplo.com/p/1?cor=azul&utm_source=qrcode&utm_medium=impresso&utm_campaign=black-friday',
    );
    assert.match(buildProductLink('https://x.com', { campaign: 'a', source: 'vitrine', medium: 'etiqueta' }), /utm_source=vitrine&utm_medium=etiqueta/);
  });

  it('rejects invalid, non-http and credential-bearing links', () => {
    assert.throws(() => buildProductLink('loja sem protocolo'), /link inválido/);
    assert.throws(() => buildProductLink('javascript:alert(1)'), /http ou https/);
    assert.throws(() => buildProductLink('https://admin:123@loja.com'), /usuário ou senha/);
  });

  it('rejects campaign names that would break analytics reports', () => {
    assert.throws(() => buildProductLink('https://x.com', { campaign: 'Black Friday' }), /utm_campaign/);
    assert.throws(() => buildProductLink('https://x.com', { campaign: 'ok', medium: '' }), /utm_medium/);
  });
});

describe('isInsecure', () => {
  it('flags plain http only', () => {
    assert.equal(isInsecure('http://x.com'), true);
    assert.equal(isInsecure('https://x.com'), false);
  });
});
