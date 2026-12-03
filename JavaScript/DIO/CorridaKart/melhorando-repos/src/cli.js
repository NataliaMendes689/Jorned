/**
 * Fluxo do terminal sem depender de process: lê argumentos, pergunta os pilotos que faltam
 * (repetindo a pergunta quando a resposta é inválida) e devolve o código de saída:
 * 0 sucesso, 1 entrada encerrada, 2 argumentos inválidos.
 */
import { PILOTOS, buscarPiloto } from "./pilotos.js";
import { criarSorteio } from "./sorteio.js";
import { correr } from "./corrida.js";
import { narrar } from "./narrador.js";

export class ArgumentoInvalido extends Error {}

const OPCOES = new Set(["--piloto1", "--piloto2", "--rodadas", "--semente"]);

export function lerArgumentos(argv) {
  const opcoes = {};
  for (let i = 0; i < argv.length; i += 2) {
    const [chave, valor] = [argv[i], argv[i + 1]];
    if (!OPCOES.has(chave)) throw new ArgumentoInvalido(`Argumento desconhecido: ${chave}`);
    if (valor === undefined) throw new ArgumentoInvalido(`Falta o valor de ${chave}`);
    opcoes[chave.slice(2)] = valor;
  }
  return {
    piloto1: opcoes.piloto1 === undefined ? undefined : piloto(opcoes.piloto1),
    piloto2: opcoes.piloto2 === undefined ? undefined : piloto(opcoes.piloto2),
    rodadas: opcoes.rodadas === undefined ? 5 : inteiro("--rodadas", opcoes.rodadas, 1, 50),
    semente: opcoes.semente === undefined ? undefined : inteiro("--semente", opcoes.semente, 0, 2 ** 32 - 1),
  };
}

function piloto(texto) {
  const encontrado = buscarPiloto(texto);
  if (!encontrado) throw new ArgumentoInvalido(`Piloto desconhecido: ${texto}`);
  return encontrado;
}

function inteiro(nome, texto, minimo, maximo) {
  const valor = Number(texto);
  if (!/^\d+$/.test(texto) || valor < minimo || valor > maximo) {
    throw new ArgumentoInvalido(`${nome} deve ser um inteiro entre ${minimo} e ${maximo}`);
  }
  return valor;
}

/** `perguntar(texto)` devolve a linha digitada ou `null` quando a entrada terminou. */
export async function executar({ argv, perguntar, escrever, avisar }) {
  let opcoes;
  try {
    opcoes = lerArgumentos(argv);
  } catch (erro) {
    if (!(erro instanceof ArgumentoInvalido)) throw erro;
    avisar(erro.message);
    return 2;
  }
  if (opcoes.piloto1 && opcoes.piloto1 === opcoes.piloto2) {
    avisar("Escolha dois pilotos diferentes");
    return 2;
  }

  if (!opcoes.piloto1 || !opcoes.piloto2) {
    escrever("Pilotos disponíveis:");
    PILOTOS.forEach((p, i) =>
      escrever(`  ${i + 1}. ${p.nome.padEnd(8)} velocidade ${p.velocidade} · manobrabilidade ${p.manobrabilidade} · poder ${p.poder}`),
    );
  }
  const piloto1 = opcoes.piloto1 ?? (await escolher(perguntar, escrever, "Piloto 1", null));
  const piloto2 = piloto1 && (opcoes.piloto2 ?? (await escolher(perguntar, escrever, "Piloto 2", piloto1)));
  if (!piloto2) {
    avisar("Corrida cancelada: a entrada terminou antes da escolha dos pilotos.");
    return 1;
  }

  const resultado = correr(piloto1, piloto2, {
    rodadas: opcoes.rodadas,
    sorteio: criarSorteio(opcoes.semente),
  });
  narrar(resultado).forEach((linha) => escrever(linha));
  return 0;
}

async function escolher(perguntar, escrever, rotulo, jaEscolhido) {
  while (true) {
    const resposta = await perguntar(`${rotulo} (número ou nome): `);
    if (resposta === null) return null;
    const escolhido = buscarPiloto(resposta);
    if (!escolhido) {
      escrever(`"${resposta.trim()}" não está na lista. Tente de novo.`);
    } else if (escolhido === jaEscolhido) {
      escrever(`${escolhido.nome} já está na corrida. Escolha outro piloto.`);
    } else {
      return escolhido;
    }
  }
}
