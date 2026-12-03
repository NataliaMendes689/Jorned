import { writeFile } from 'node:fs/promises';
import { encode, MASKS } from '../src/qrcode.js';

/**
 * Writes QR matrices covering every level, all masks and versions 1 to 10 to a JSON file,
 * so scripts/comparar_referencia.py can check them against an independent implementation.
 */
const LENGTHS = [1, 20, 40, 60, 80, 100, 130, 160, 190, 213];
const cases = [];
for (const ecLevel of ['L', 'M', 'Q', 'H']) {
  for (const n of LENGTHS) {
    const text = `https://loja.exemplo.com/p/${'a'.repeat(Math.max(0, n - 27))}`.slice(0, Math.max(n, 1));
    try {
      cases.push({ text, ...encode(text, { ecLevel }) });
    } catch {
      // longer than version 10 allows at this level
    }
  }
}
MASKS.forEach((_, mask) => cases.push({ text: 'Promoção de inverno 🚀', ...encode('Promoção de inverno 🚀', { mask }) }));
const out = process.argv[2] ?? 'casos.json';
await writeFile(out, JSON.stringify(cases.map(({ text, version, ecLevel, mask, modules }) => ({
  text, version, ecLevel, mask, modules: modules.map((row) => row.map(Number).join('')),
}))));
console.log(`${cases.length} casos em ${out}; versões ${[...new Set(cases.map((c) => c.version))].sort((a, b) => a - b).join(', ')}`);
