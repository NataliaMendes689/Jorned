import { EC_LEVELS, encode } from './qrcode.js';
import { toSvg, toTerminal } from './render.js';
import { buildProductLink, isInsecure } from './link.js';
import { entropyBits, generatePassword, readPasswordConfig, strength } from './senha.js';
import { parseCatalog } from './catalogo.js';

/**
 * Command layer of the e-commerce kit. Every side effect goes through `io`
 * (write, ask, readFile, writeFile, mkdir, env), so the whole CLI runs in tests.
 */

export const USAGE = `Kit de utilidades para e-commerce

Uso:
  kit                                   menu interativo
  kit qrcode <url> [--campanha nome] [--nivel L|M|Q|H] [--svg arquivo.svg]
  kit senha [--tamanho n] [--sem-simbolos]
  kit lote <catalogo.csv> --saida <pasta> [--campanha nome] [--nivel L|M|Q|H]`;

/** Splits argv into positionals and `--flag value` / `--switch` options. */
export function parseArgs(argv) {
  const positionals = [];
  const options = {};
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (!arg.startsWith('--')) positionals.push(arg);
    else if (arg === '--sem-simbolos') options.semSimbolos = true;
    else if (i + 1 < argv.length && !argv[i + 1].startsWith('--')) options[arg.slice(2)] = argv[++i];
    else throw new TypeError(`a opção ${arg} precisa de um valor`);
  }
  return { positionals, options };
}

const level = (value = 'M') => {
  const upper = value.toUpperCase();
  if (!(upper in EC_LEVELS)) throw new TypeError(`nível deve ser L, M, Q ou H (recebido "${value}")`);
  return upper;
};

async function qrcode(io, url, options) {
  const link = buildProductLink(url, { campaign: options.campanha });
  const qr = encode(link, { ecLevel: level(options.nivel) });
  io.write(`Link: ${link}\nVersão ${qr.version}, nível ${qr.ecLevel}, máscara ${qr.mask} (${qr.size}x${qr.size} módulos)\n`);
  if (isInsecure(link)) io.write('Aviso: o link usa http; prefira https para a câmera do celular não alertar o cliente.\n');
  if (options.svg) {
    await io.writeFile(options.svg, toSvg(qr, { title: `QR Code para ${link}` }));
    io.write(`SVG salvo em ${options.svg}\n`);
  } else {
    io.write(`${toTerminal(qr)}\n`);
  }
}

function senha(io, options) {
  const config = readPasswordConfig(io.env);
  if (options.tamanho !== undefined) config.length = Number(options.tamanho);
  if (options.semSimbolos) config.symbols = false;
  const password = generatePassword(config);
  const bits = entropyBits(config);
  io.write(`Senha: ${password}\nEntropia: ${bits.toFixed(0)} bits (${strength(bits)})\n`);
}

async function lote(io, file, options) {
  if (!file || !options.saida) throw new TypeError('use: kit lote <catalogo.csv> --saida <pasta>');
  const ecLevel = level(options.nivel);
  const { products, errors } = parseCatalog(await io.readFile(file), { campaign: options.campanha });
  await io.mkdir(options.saida);
  for (const product of products) {
    const qr = encode(product.link, { ecLevel });
    await io.writeFile(`${options.saida}/${product.sku}.svg`, toSvg(qr, { title: `${product.nome}: ${product.link}` }));
  }
  io.write(`${products.length} etiqueta(s) gerada(s) em ${options.saida}\n`);
  errors.forEach((error) => io.write(`Ignorado: ${error}\n`));
  return errors.length ? 1 : 0;
}

async function menu(io) {
  const choice = (await io.ask('Escolha a ferramenta: (1) QR Code, (2) Senha ou (3) Lote de etiquetas: ')).trim();
  if (choice === '1') {
    const url = await io.ask('Link do produto: ');
    const campanha = (await io.ask('Campanha (Enter para nenhuma): ')).trim();
    return qrcode(io, url, campanha ? { campanha } : {});
  }
  if (choice === '2') return senha(io, {});
  if (choice === '3') {
    const file = (await io.ask('Arquivo CSV (sku,nome,url): ')).trim();
    const saida = (await io.ask('Pasta de saída: ')).trim();
    return lote(io, file, { saida });
  }
  throw new TypeError('escolha apenas 1, 2 ou 3');
}

/**
 * Runs one command and returns the process exit code; errors become messages, not stack traces.
 * @param {string[]} argv
 * @param {{write: Function, ask: Function, readFile: Function, writeFile: Function, mkdir: Function, env: object}} io
 */
export async function run(argv, io) {
  try {
    const { positionals: [command, arg], options } = parseArgs(argv);
    if (command === undefined) return (await menu(io)) ?? 0;
    if (command === 'qrcode' && arg) return (await qrcode(io, arg, options)) ?? 0;
    if (command === 'senha') return senha(io, options) ?? 0;
    if (command === 'lote') return await lote(io, arg, options);
    io.write(`${USAGE}\n`);
    return command === 'ajuda' ? 0 : 2;
  } catch (error) {
    io.write(`Erro: ${error.message}\n`);
    return 1;
  }
}
