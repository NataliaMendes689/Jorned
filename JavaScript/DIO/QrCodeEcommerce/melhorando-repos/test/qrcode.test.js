import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import {
  MASKS, MAX_VERSION, blockLayout, chooseVersion, dataCapacity, dataCodewords, encode, formatBits, gfMul,
  interleave, penalty, reedSolomon, versionBits,
} from '../src/qrcode.js';

const rows = (qr) => qr.modules.map((row) => row.map(Number).join(''));

describe('Reed-Solomon e tabelas', () => {
  it('reproduces the published 1-M "HELLO WORLD" error correction codewords', () => {
    const data = [32, 91, 11, 120, 209, 114, 220, 77, 67, 64, 236, 17, 236, 17, 236, 17];
    assert.deepEqual(reedSolomon(data, 10), [196, 35, 39, 119, 235, 215, 231, 226, 93, 23]);
  });

  it('multiplies in GF(256) with zero as absorbing element', () => {
    assert.equal(gfMul(0, 7), 0);
    assert.equal(gfMul(2, 0x80), 0x1d);
  });

  it('matches the standard format and version information words', () => {
    assert.equal(formatBits('L', 0), 0b111011111000100);
    assert.equal(formatBits('M', 0), 0b101010000010010);
    assert.equal(formatBits('Q', 0), 0b011010101011111);
    assert.equal(formatBits('H', 0), 0b001011010001001);
    assert.equal(versionBits(7), 0b000111110010010100);
  });

  it('keeps total codewords consistent for every version and level', () => {
    const totals = [0, 26, 44, 70, 100, 134, 172, 196, 242, 292, 346];
    for (let v = 1; v <= MAX_VERSION; v++) {
      for (const level of ['L', 'M', 'Q', 'H']) {
        const { ecPerBlock, dataLengths } = blockLayout(v, level);
        assert.equal(dataCapacity(v, level) + ecPerBlock * dataLengths.length, totals[v], `v${v}-${level}`);
      }
    }
  });

  it('picks the smallest version that fits and rejects content beyond version 10', () => {
    assert.equal(chooseVersion(14, 'M'), 1);
    assert.equal(chooseVersion(15, 'M'), 2);
    assert.equal(chooseVersion(213, 'M'), 10);
    assert.throws(() => chooseVersion(214, 'M'), /não cabe na versão 10/);
  });

  it('pads data with the alternating 0xEC/0x11 bytes', () => {
    const codewords = dataCodewords([0x41], 1, 'M');
    assert.equal(codewords.length, 16);
    assert.deepEqual(codewords.slice(0, 3), [0x40, 0x14, 0x10]);
    assert.deepEqual(codewords.slice(3, 7), [0xec, 0x11, 0xec, 0x11]);
  });

  it('ends with a 4-bit terminator when only four bits remain', () => {
    const codewords = dataCodewords(new Array(14).fill(0x61), 1, 'M');
    assert.equal(codewords.length, 16);
    assert.equal(codewords.at(-1), 0x10);
  });

  it('interleaves blocks of different sizes column by column', () => {
    const data = Array.from({ length: dataCapacity(5, 'Q') }, (_, i) => i);
    const out = interleave(data, 5, 'Q');
    assert.equal(out.length, 134);
    assert.deepEqual(out.slice(0, 4), [0, 15, 30, 46]);
    assert.deepEqual(out.slice(60, 63), [45, 61, out[62]]);
    assert.equal(out.slice(0, 62).every((v, i, a) => a.indexOf(v) === i), true);
  });
});

describe('encode', () => {
  it('produces exactly the reference library matrix for https://dio.me (v1-M, mask 3)', async () => {
    const golden = (await readFile(new URL('./fixtures/dio-me-v1-M-mask3.txt', import.meta.url), 'utf8')).trim().split(/\r?\n/);
    const qr = encode('https://dio.me');
    assert.deepEqual([qr.version, qr.ecLevel, qr.mask, qr.size], [1, 'M', 3, 21]);
    assert.deepEqual(rows(qr), golden);
  });

  it('chooses the mask with the lowest penalty', () => {
    const scores = MASKS.map((_, mask) => penalty(encode('https://loja.exemplo.com/p/1', { mask }).modules));
    const best = encode('https://loja.exemplo.com/p/1');
    assert.equal(penalty(best.modules), Math.min(...scores));
  });

  it('writes version information from version 7 on', () => {
    const qr = encode('x'.repeat(110), { ecLevel: 'M' });
    assert.equal(qr.version, 7);
    const bits = versionBits(7);
    for (let i = 0; i < 18; i++) {
      const dark = ((bits >>> i) & 1) === 1;
      assert.equal(qr.modules[Math.floor(i / 3)][qr.size - 11 + (i % 3)], dark);
      assert.equal(qr.modules[qr.size - 11 + (i % 3)][Math.floor(i / 3)], dark);
    }
  });

  it('encodes UTF-8 and always sets the dark module', () => {
    const qr = encode('Promoção 🚀', { ecLevel: 'H' });
    assert.equal(qr.modules[qr.size - 8][8], true);
  });

  it('validates level, mask and content', () => {
    assert.throws(() => encode('a', { ecLevel: 'X' }), /nível de correção inválido/);
    assert.throws(() => encode('a', { mask: 8 }), /máscara inválida/);
    assert.throws(() => encode('a', { mask: 1.5 }), /máscara inválida/);
    assert.throws(() => encode(''), /não pode ser vazio/);
    assert.throws(() => encode(42), /não pode ser vazio/);
  });
});

describe('penalty', () => {
  it('scores runs, 2x2 blocks and dark balance on a blank 5x5 grid', () => {
    const blank = Array.from({ length: 5 }, () => new Array(5).fill(false));
    assert.equal(penalty(blank), 10 * 3 + 16 * 3 + 100);
  });

  it('adds 40 for each finder-like sequence', () => {
    const row = [1, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0].map(Boolean);
    const grid = Array.from({ length: 11 }, (_, y) => (y === 0 ? row : row.map((_, x) => (x + y) % 2 === 0)));
    const withoutFinder = grid.map((r, y) => (y === 0 ? r.map((_, x) => x % 2 === 0) : r));
    assert.equal(penalty(grid) - penalty(withoutFinder) >= 40, true);
  });
});
