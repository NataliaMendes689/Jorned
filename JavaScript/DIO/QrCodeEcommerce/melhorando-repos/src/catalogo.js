import { buildProductLink } from './link.js';

/**
 * Batch input for printed labels: a CSV with header `sku,nome,url`.
 * Fields may be quoted ("...") to contain commas; "" escapes a quote.
 */

function splitCsvLine(line) {
  const fields = [];
  let field = '';
  let quoted = false;
  for (let i = 0; i < line.length; i++) {
    const c = line[i];
    if (quoted && c === '"' && line[i + 1] === '"') {
      field += '"';
      i++;
    } else if (c === '"') {
      quoted = !quoted;
    } else if (c === ',' && !quoted) {
      fields.push(field);
      field = '';
    } else {
      field += c;
    }
  }
  fields.push(field);
  return fields.map((f) => f.trim());
}

const SKU = /^[A-Za-z0-9-]{1,32}$/;

/**
 * Parses and validates the catalog. Errors carry the CSV line number; valid rows get the
 * campaign link already built, so one bad row does not stop the others.
 * @param {string} csv
 * @param {{campaign?: string}} [utm]
 * @returns {{products: {sku: string, nome: string, link: string}[], errors: string[]}}
 */
export function parseCatalog(csv, utm = {}) {
  const lines = csv.replace(/^﻿/, '').split(/\r?\n/);
  const header = splitCsvLine(lines[0]).map((h) => h.toLowerCase());
  if (header.join(',') !== 'sku,nome,url') throw new TypeError('o cabeçalho do CSV deve ser exatamente: sku,nome,url');
  const products = [];
  const errors = [];
  const seen = new Set();
  lines.slice(1).forEach((line, index) => {
    const number = index + 2;
    if (!line.trim()) return;
    const [sku, nome, url, ...extra] = splitCsvLine(line);
    if (extra.length || url === undefined) return errors.push(`linha ${number}: esperava 3 colunas`);
    if (!SKU.test(sku)) return errors.push(`linha ${number}: SKU inválido "${sku}"`);
    if (seen.has(sku)) return errors.push(`linha ${number}: SKU ${sku} repetido`);
    try {
      products.push({ sku, nome, link: buildProductLink(url, utm) });
      seen.add(sku);
    } catch (error) {
      errors.push(`linha ${number}: ${error.message}`);
    }
  });
  return { products, errors };
}
