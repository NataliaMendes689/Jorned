import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { CLASSES, entropyBits, generatePassword, readPasswordConfig, strength } from '../src/senha.js';

const all = { length: 16, upper: true, lower: true, numbers: true, symbols: true };

describe('generatePassword', () => {
  it('has the requested length and one character of each selected class', () => {
    for (let i = 0; i < 50; i++) {
      const password = generatePassword(all);
      assert.equal(password.length, 16);
      for (const pool of Object.values(CLASSES)) assert.ok([...password].some((c) => pool.includes(c)), password);
    }
  });

  it('uses only the selected classes', () => {
    const password = generatePassword({ length: 32, numbers: true });
    assert.match(password, /^[2-9]{32}$/);
  });

  it('is deterministic with an injected random source', () => {
    assert.equal(generatePassword({ length: 8, lower: true }, () => 0), 'aaaaaaaa');
  });

  it('validates length and classes', () => {
    assert.throws(() => generatePassword({ ...all, length: 7 }), /entre 8 e 128/);
    assert.throws(() => generatePassword({ ...all, length: 129 }), /entre 8 e 128/);
    assert.throws(() => generatePassword({ ...all, length: 10.5 }), /entre 8 e 128/);
    assert.throws(() => generatePassword({ length: 12 }), /ao menos um tipo/);
  });
});

describe('readPasswordConfig', () => {
  it('reads the first delivery variables strictly', () => {
    assert.deepEqual(readPasswordConfig({ UPPERCASE_LETTERS: 'false', NUMBERS: 'true', PASSWORD_LENGTH: '20' }),
      { length: 20, upper: false, lower: true, numbers: true, symbols: true });
    assert.deepEqual(readPasswordConfig({}), { length: 16, upper: true, lower: true, numbers: true, symbols: true });
  });

  it('rejects malformed values instead of silently ignoring them', () => {
    assert.throws(() => readPasswordConfig({ NUMBERS: 'sim' }), /NUMBERS deve ser true ou false/);
    assert.throws(() => readPasswordConfig({ PASSWORD_LENGTH: '12=' }), /PASSWORD_LENGTH deve ser um inteiro/);
  });
});

describe('entropia', () => {
  it('computes bits from pool size and labels the strength', () => {
    assert.equal(entropyBits({ length: 10, numbers: true }), 30);
    assert.equal(strength(30), 'fraca');
    assert.equal(strength(60), 'razoável');
    assert.equal(strength(80), 'forte');
    assert.equal(strength(entropyBits(all)), 'forte');
    assert.equal(strength(entropyBits({ ...all, length: 20 })), 'muito forte');
  });
});
