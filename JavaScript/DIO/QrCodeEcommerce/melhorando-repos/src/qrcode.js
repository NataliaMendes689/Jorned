/**
 * Zero-dependency QR Code encoder (ISO/IEC 18004), byte mode, versions 1 to 10.
 *
 * Pipeline: UTF-8 bytes → bit stream (mode + length + data + padding) → blocks with
 * Reed-Solomon error correction over GF(256) → interleaving → zigzag placement on the
 * matrix → the mask with the lowest penalty → format and version information.
 * Coordinates follow (x, y) = (column, row); `modules[y][x]` is true for dark modules.
 */

/** Error correction levels with the 2-bit value written in the format information. */
export const EC_LEVELS = Object.freeze({ L: 1, M: 0, Q: 3, H: 2 });

export const MAX_VERSION = 10;

/**
 * Block structure per version (index 1..10) and level: [ecPerBlock, blocks1, data1, blocks2?, data2?].
 * Group 2 blocks carry one more data codeword than group 1.
 */
const BLOCKS = [
  null,
  { L: [7, 1, 19], M: [10, 1, 16], Q: [13, 1, 13], H: [17, 1, 9] },
  { L: [10, 1, 34], M: [16, 1, 28], Q: [22, 1, 22], H: [28, 1, 16] },
  { L: [15, 1, 55], M: [26, 1, 44], Q: [18, 2, 17], H: [22, 2, 13] },
  { L: [20, 1, 80], M: [18, 2, 32], Q: [26, 2, 24], H: [16, 4, 9] },
  { L: [26, 1, 108], M: [24, 2, 43], Q: [18, 2, 15, 2, 16], H: [22, 2, 11, 2, 12] },
  { L: [18, 2, 68], M: [16, 4, 27], Q: [24, 4, 19], H: [28, 4, 15] },
  { L: [20, 2, 78], M: [18, 4, 31], Q: [18, 2, 14, 4, 15], H: [26, 4, 13, 1, 14] },
  { L: [24, 2, 97], M: [22, 2, 38, 2, 39], Q: [22, 4, 18, 2, 19], H: [26, 4, 14, 2, 15] },
  { L: [30, 2, 116], M: [22, 3, 36, 2, 37], Q: [20, 4, 16, 4, 17], H: [24, 4, 12, 4, 13] },
  { L: [18, 2, 68, 2, 69], M: [26, 4, 43, 1, 44], Q: [24, 6, 19, 2, 20], H: [28, 6, 15, 2, 16] },
];

const ALIGNMENT = [null, [], [6, 18], [6, 22], [6, 26], [6, 30], [6, 34], [6, 22, 38], [6, 24, 42], [6, 26, 46], [6, 28, 50]];

/** Data codeword lengths of every block, in order, for a version and level. */
export function blockLayout(version, ecLevel) {
  const [ecPerBlock, blocks1, data1, blocks2 = 0, data2 = 0] = BLOCKS[version][ecLevel];
  return { ecPerBlock, dataLengths: [...Array(blocks1).fill(data1), ...Array(blocks2).fill(data2)] };
}

/** Number of data codewords available for a version and level. */
export function dataCapacity(version, ecLevel) {
  return blockLayout(version, ecLevel).dataLengths.reduce((sum, n) => sum + n, 0);
}

const countBits = (version) => (version <= 9 ? 8 : 16);

/** Smallest version whose data capacity holds `byteLength` bytes in byte mode. */
export function chooseVersion(byteLength, ecLevel) {
  for (let version = 1; version <= MAX_VERSION; version++) {
    if (4 + countBits(version) + 8 * byteLength <= dataCapacity(version, ecLevel) * 8) return version;
  }
  throw new RangeError(`conteúdo de ${byteLength} bytes não cabe na versão ${MAX_VERSION} com nível ${ecLevel}`);
}

// --- GF(256) arithmetic with primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D) ---
const EXP = new Uint8Array(512);
const LOG = new Uint8Array(256);
for (let i = 0, x = 1; i < 255; i++) {
  EXP[i] = x;
  LOG[x] = i;
  x = (x << 1) ^ (x & 0x80 ? 0x11d : 0);
}
for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];

/** Product of two field elements. */
export const gfMul = (a, b) => (a && b ? EXP[LOG[a] + LOG[b]] : 0);

function generator(degree) {
  let poly = [1];
  for (let i = 0; i < degree; i++) {
    const next = new Array(poly.length + 1).fill(0);
    poly.forEach((coef, j) => {
      next[j] ^= coef;
      next[j + 1] ^= gfMul(coef, EXP[i]);
    });
    poly = next;
  }
  return poly;
}

/**
 * Reed-Solomon error correction codewords: remainder of data(x)·x^n divided by the generator.
 * @param {number[]} data
 * @param {number} ecLength
 * @returns {number[]}
 */
export function reedSolomon(data, ecLength) {
  const gen = generator(ecLength);
  const rem = new Array(ecLength).fill(0);
  for (const byte of data) {
    const factor = byte ^ rem.shift();
    rem.push(0);
    for (let i = 0; i < ecLength; i++) rem[i] ^= gfMul(gen[i + 1], factor);
  }
  return rem;
}

/** Data codewords: byte-mode header, payload, terminator and 0xEC/0x11 padding. */
export function dataCodewords(bytes, version, ecLevel) {
  const capacity = dataCapacity(version, ecLevel);
  const bits = [];
  const push = (value, length) => {
    for (let i = length - 1; i >= 0; i--) bits.push((value >>> i) & 1);
  };
  push(0b0100, 4);
  push(bytes.length, countBits(version));
  bytes.forEach((byte) => push(byte, 8));
  push(0, Math.min(4, capacity * 8 - bits.length));
  push(0, (8 - (bits.length % 8)) % 8);
  const codewords = [];
  for (let i = 0; i < bits.length; i += 8) codewords.push(bits.slice(i, i + 8).reduce((acc, bit) => (acc << 1) | bit, 0));
  for (let pad = 0xec; codewords.length < capacity; pad ^= 0xec ^ 0x11) codewords.push(pad);
  return codewords;
}

/** Splits data into blocks, appends error correction and interleaves column by column. */
export function interleave(data, version, ecLevel) {
  const { ecPerBlock, dataLengths } = blockLayout(version, ecLevel);
  let offset = 0;
  const blocks = dataLengths.map((length) => {
    const block = data.slice(offset, (offset += length));
    return { data: block, ec: reedSolomon(block, ecPerBlock) };
  });
  const result = [];
  for (let i = 0; i < Math.max(...dataLengths); i++) {
    for (const block of blocks) if (i < block.data.length) result.push(block.data[i]);
  }
  for (let i = 0; i < ecPerBlock; i++) for (const block of blocks) result.push(block.ec[i]);
  return result;
}

/** 15-bit format information: level and mask protected by BCH(15,5) and XOR-masked. */
export function formatBits(ecLevel, mask) {
  const data = (EC_LEVELS[ecLevel] << 3) | mask;
  let rem = data;
  for (let i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
  return ((data << 10) | rem) ^ 0x5412;
}

/** 18-bit version information (versions 7+), protected by BCH(18,6). */
export function versionBits(version) {
  let rem = version;
  for (let i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1f25);
  return (version << 12) | rem;
}

/** Mask predicates indexed 0..7, as defined by the standard. */
export const MASKS = Object.freeze([
  (x, y) => (x + y) % 2 === 0,
  (x, y) => y % 2 === 0,
  (x) => x % 3 === 0,
  (x, y) => (x + y) % 3 === 0,
  (x, y) => (Math.floor(y / 2) + Math.floor(x / 3)) % 2 === 0,
  (x, y) => ((x * y) % 2) + ((x * y) % 3) === 0,
  (x, y) => (((x * y) % 2) + ((x * y) % 3)) % 2 === 0,
  (x, y) => (((x + y) % 2) + ((x * y) % 3)) % 2 === 0,
]);

const bit = (value, i) => ((value >>> i) & 1) === 1;

function functionPatterns(version) {
  const size = version * 4 + 17;
  const modules = Array.from({ length: size }, () => new Array(size).fill(false));
  const reserved = Array.from({ length: size }, () => new Array(size).fill(false));
  const set = (x, y, dark) => {
    modules[y][x] = dark;
    reserved[y][x] = true;
  };
  for (let i = 0; i < size; i++) {
    set(6, i, i % 2 === 0);
    set(i, 6, i % 2 === 0);
  }
  for (const [cx, cy] of [[3, 3], [size - 4, 3], [3, size - 4]]) {
    for (let dy = -4; dy <= 4; dy++) {
      for (let dx = -4; dx <= 4; dx++) {
        const [x, y] = [cx + dx, cy + dy];
        const ring = Math.max(Math.abs(dx), Math.abs(dy));
        if (x >= 0 && x < size && y >= 0 && y < size) set(x, y, ring !== 2 && ring !== 4);
      }
    }
  }
  const centers = ALIGNMENT[version];
  const last = centers.length - 1;
  centers.forEach((cy, i) => centers.forEach((cx, j) => {
    if ((i === 0 && j === 0) || (i === 0 && j === last) || (i === last && j === 0)) return;
    for (let dy = -2; dy <= 2; dy++) {
      for (let dx = -2; dx <= 2; dx++) set(cx + dx, cy + dy, Math.max(Math.abs(dx), Math.abs(dy)) !== 1);
    }
  }));
  drawFormat(set, size, 0, 'M');
  if (version >= 7) {
    const bits = versionBits(version);
    for (let i = 0; i < 18; i++) {
      const [a, b] = [size - 11 + (i % 3), Math.floor(i / 3)];
      set(a, b, bit(bits, i));
      set(b, a, bit(bits, i));
    }
  }
  return { size, modules, reserved };
}

function drawFormat(set, size, mask, ecLevel) {
  const bits = formatBits(ecLevel, mask);
  for (let i = 0; i <= 5; i++) set(8, i, bit(bits, i));
  set(8, 7, bit(bits, 6));
  set(8, 8, bit(bits, 7));
  set(7, 8, bit(bits, 8));
  for (let i = 9; i < 15; i++) set(14 - i, 8, bit(bits, i));
  for (let i = 0; i < 8; i++) set(size - 1 - i, 8, bit(bits, i));
  for (let i = 8; i < 15; i++) set(8, size - 15 + i, bit(bits, i));
  set(8, size - 8, true);
}

function placeCodewords(modules, reserved, codewords) {
  const size = modules.length;
  let i = 0;
  for (let right = size - 1; right >= 1; right -= 2) {
    if (right === 6) right = 5;
    const upward = ((right + 1) & 2) === 0;
    for (let vert = 0; vert < size; vert++) {
      const y = upward ? size - 1 - vert : vert;
      for (const x of [right, right - 1]) {
        if (reserved[y][x]) continue;
        modules[y][x] = i < codewords.length * 8 && bit(codewords[i >>> 3], 7 - (i & 7));
        i++;
      }
    }
  }
}

/**
 * Penalty score used to pick a mask: runs of five or more (N1), 2x2 blocks (N2),
 * finder-like 1:1:3:1:1 sequences with four light modules on one side (N3) and dark balance (N4).
 */
export function penalty(modules) {
  const size = modules.length;
  const lines = [...modules, ...modules.map((_, x) => modules.map((row) => row[x]))];
  let score = 0;
  for (const line of lines) {
    let run = 1;
    for (let i = 1; i <= size; i++) {
      if (i < size && line[i] === line[i - 1]) run++;
      else {
        if (run >= 5) score += run - 2;
        run = 1;
      }
    }
    const text = line.map(Number).join('');
    score += 40 * (text.split('10111010000').length - 1 + text.split('00001011101').length - 1);
  }
  for (let y = 0; y < size - 1; y++) {
    for (let x = 0; x < size - 1; x++) {
      const c = modules[y][x];
      if (c === modules[y][x + 1] && c === modules[y + 1][x] && c === modules[y + 1][x + 1]) score += 3;
    }
  }
  const dark = modules.flat().filter(Boolean).length;
  score += 10 * Math.floor(Math.abs((dark * 20) / (size * size) - 10));
  return score;
}

/**
 * Encodes text as a QR Code.
 * @param {string} text UTF-8 content, such as a product URL.
 * @param {{ecLevel?: 'L'|'M'|'Q'|'H', mask?: number}} [options] fixed mask for tests; best mask otherwise.
 * @returns {{version: number, ecLevel: string, mask: number, size: number, modules: boolean[][]}}
 */
export function encode(text, { ecLevel = 'M', mask } = {}) {
  if (!(ecLevel in EC_LEVELS)) throw new RangeError(`nível de correção inválido: ${ecLevel}`);
  if (mask !== undefined && !(Number.isInteger(mask) && mask >= 0 && mask <= 7)) throw new RangeError(`máscara inválida: ${mask}`);
  if (typeof text !== 'string' || text.length === 0) throw new TypeError('conteúdo do QR Code não pode ser vazio');
  const bytes = [...new TextEncoder().encode(text)];
  const version = chooseVersion(bytes.length, ecLevel);
  const codewords = interleave(dataCodewords(bytes, version, ecLevel), version, ecLevel);
  const { size, modules: base, reserved } = functionPatterns(version);
  placeCodewords(base, reserved, codewords);

  const build = (m) => {
    const modules = base.map((row, y) => row.map((dark, x) => (reserved[y][x] ? dark : dark !== MASKS[m](x, y))));
    drawFormat((x, y, dark) => { modules[y][x] = dark; }, size, m, ecLevel);
    return modules;
  };
  const candidates = mask === undefined ? MASKS.map((_, m) => m) : [mask];
  const best = candidates.map((m) => ({ m, modules: build(m) }))
    .reduce((a, b) => (penalty(b.modules) < penalty(a.modules) ? b : a));
  return { version, ecLevel, mask: best.m, size, modules: best.modules };
}
