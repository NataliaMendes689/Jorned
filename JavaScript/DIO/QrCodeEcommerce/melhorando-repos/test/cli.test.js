import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { USAGE, parseArgs, run } from '../src/cli.js';

function fakeIo({ answers = [], files = {}, env = {} } = {}) {
  const io = {
    env,
    out: '',
    written: {},
    dirs: [],
    write: (text) => { io.out += text; },
    ask: async (question) => { io.out += question; return answers.shift() ?? ''; },
    readFile: async (file) => {
      if (!(file in files)) throw new Error(`arquivo não encontrado: ${file}`);
      return files[file];
    },
    writeFile: async (file, content) => { io.written[file] = content; },
    mkdir: async (dir) => { io.dirs.push(dir); },
  };
  return io;
}

const CSV = 'sku,nome,url\nCAM-1,Camiseta,https://loja.com/c\nRUIM,Sem link,ftp://loja.com\n';

describe('parseArgs', () => {
  it('separates positionals, valued options and switches', () => {
    assert.deepEqual(parseArgs(['qrcode', 'https://x.com', '--nivel', 'H', '--sem-simbolos']),
      { positionals: ['qrcode', 'https://x.com'], options: { nivel: 'H', semSimbolos: true } });
    assert.throws(() => parseArgs(['--svg']), /--svg precisa de um valor/);
    assert.throws(() => parseArgs(['--svg', '--nivel', 'H']), /--svg precisa de um valor/);
  });
});

describe('run', () => {
  it('prints a terminal QR Code with the campaign link', async () => {
    const io = fakeIo();
    assert.equal(await run(['qrcode', 'https://loja.com/p/1', '--campanha', 'vitrine', '--nivel', 'q'], io), 0);
    assert.match(io.out, /Link: https:\/\/loja\.com\/p\/1\?utm_source=qrcode&utm_medium=impresso&utm_campaign=vitrine/);
    assert.match(io.out, /nível Q, máscara \d/);
    assert.match(io.out, /█▀/);
  });

  it('saves an SVG and warns about plain http', async () => {
    const io = fakeIo();
    assert.equal(await run(['qrcode', 'http://loja.com', '--svg', 'saida.svg'], io), 0);
    assert.match(io.out, /Aviso: o link usa http/);
    assert.match(io.out, /SVG salvo em saida\.svg/);
    assert.match(io.written['saida.svg'], /<title>QR Code para http:\/\/loja\.com\/<\/title>/);
  });

  it('generates a password from env and flags', async () => {
    const io = fakeIo({ env: { PASSWORD_LENGTH: '12' } });
    assert.equal(await run(['senha', '--sem-simbolos'], io), 0);
    assert.match(io.out, /Senha: [A-Za-z2-9]{12}\nEntropia: \d+ bits \(razoável\)/);
    const custom = fakeIo();
    await run(['senha', '--tamanho', '24'], custom);
    assert.match(custom.out, /Senha: \S{24}\n/);
  });

  it('creates one SVG label per valid catalog row and returns 1 when rows were skipped', async () => {
    const io = fakeIo({ files: { 'c.csv': CSV } });
    assert.equal(await run(['lote', 'c.csv', '--saida', 'etiquetas', '--campanha', 'loja-fisica'], io), 1);
    assert.deepEqual(io.dirs, ['etiquetas']);
    assert.deepEqual(Object.keys(io.written), ['etiquetas/CAM-1.svg']);
    assert.match(io.written['etiquetas/CAM-1.svg'], /<title>Camiseta: https:\/\/loja\.com\/c\?utm_source=qrcode/);
    assert.match(io.out, /1 etiqueta\(s\) gerada\(s\) em etiquetas\nIgnorado: linha 3: use um link http ou https/);
  });

  it('returns 0 for a clean batch and validates its arguments', async () => {
    const io = fakeIo({ files: { 'ok.csv': 'sku,nome,url\nA,B,https://x.com\n' } });
    assert.equal(await run(['lote', 'ok.csv', '--saida', 'out', '--nivel', 'H'], io), 0);
    const missing = fakeIo();
    assert.equal(await run(['lote', 'c.csv'], missing), 1);
    assert.match(missing.out, /use: kit lote/);
    const badLevel = fakeIo({ files: { 'c.csv': CSV } });
    assert.equal(await run(['lote', 'c.csv', '--saida', 'x', '--nivel', 'Z'], badLevel), 1);
    assert.match(badLevel.out, /nível deve ser L, M, Q ou H/);
  });

  it('drives the interactive menu for each tool', async () => {
    const qr = fakeIo({ answers: ['1', 'https://loja.com/p/2', ' promo ']});
    assert.equal(await run([], qr), 0);
    assert.match(qr.out, /utm_campaign=promo/);
    const noCampaign = fakeIo({ answers: ['1', 'https://loja.com/p/2', '']});
    await run([], noCampaign);
    assert.match(noCampaign.out, /Link: https:\/\/loja\.com\/p\/2\n/);
    const password = fakeIo({ answers: ['2'] });
    assert.equal(await run([], password), 0);
    assert.match(password.out, /Senha: /);
    const batch = fakeIo({ answers: ['3', 'c.csv', 'saida'], files: { 'c.csv': CSV } });
    assert.equal(await run([], batch), 1);
    assert.ok(batch.written['saida/CAM-1.svg']);
    const invalid = fakeIo({ answers: ['9'] });
    assert.equal(await run([], invalid), 1);
    assert.match(invalid.out, /Erro: escolha apenas 1, 2 ou 3/);
  });

  it('shows usage for help and unknown commands, and turns errors into messages', async () => {
    const help = fakeIo();
    assert.equal(await run(['ajuda'], help), 0);
    assert.equal(help.out, `${USAGE}\n`);
    const unknown = fakeIo();
    assert.equal(await run(['qrcode'], unknown), 2);
    const error = fakeIo();
    assert.equal(await run(['qrcode', 'nao-e-link'], error), 1);
    assert.equal(error.out, 'Erro: link inválido: "nao-e-link"\n');
  });
});
