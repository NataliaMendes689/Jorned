import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { parseCatalog } from '../src/catalogo.js';

describe('parseCatalog', () => {
  it('reads quoted fields, BOM, CRLF and blank lines', () => {
    const csv = '\uFEFFSKU,Nome,URL\r\nCAM-1,"Camiseta, azul ""premium""",https://loja.com/c\r\n\r\nCAN-2,Caneca,https://loja.com/k\r\n';
    assert.deepEqual(parseCatalog(csv, { campaign: 'vitrine' }), {
      products: [
        { sku: 'CAM-1', nome: 'Camiseta, azul "premium"', link: 'https://loja.com/c?utm_source=qrcode&utm_medium=impresso&utm_campaign=vitrine' },
        { sku: 'CAN-2', nome: 'Caneca', link: 'https://loja.com/k?utm_source=qrcode&utm_medium=impresso&utm_campaign=vitrine' },
      ],
      errors: [],
    });
  });

  it('reports bad rows with line numbers and keeps the good ones', () => {
    const csv = ['sku,nome,url', 'A-1,Ok,https://x.com/a', 'A-1,Repetido,https://x.com/b', 'B 2,SKU,https://x.com',
      'C-3,Sem link', 'D-4,Demais,https://x.com,extra', 'E-5,Ftp,ftp://x.com'].join('\n');
    const { products, errors } = parseCatalog(csv);
    assert.deepEqual(products.map((p) => p.sku), ['A-1']);
    assert.deepEqual(errors, [
      'linha 3: SKU A-1 repetido',
      'linha 4: SKU inválido "B 2"',
      'linha 5: esperava 3 colunas',
      'linha 6: esperava 3 colunas',
      'linha 7: use um link http ou https (recebido ftp:)',
    ]);
  });

  it('requires the exact header', () => {
    assert.throws(() => parseCatalog('codigo,nome,link\n'), /cabeçalho/);
  });
});
