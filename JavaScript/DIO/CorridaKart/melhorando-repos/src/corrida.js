/**
 * Motor da corrida, sem entrada nem saída: recebe dois pilotos e um sorteio e devolve
 * cada rodada como dado, além do placar e do vencedor. Pontuação nunca fica negativa.
 */

const ATRIBUTO_DO_BLOCO = Object.freeze({
  RETA: "velocidade",
  CURVA: "manobrabilidade",
  CONFRONTO: "poder",
});

export function correr(pilotoA, pilotoB, { sorteio, rodadas = 5 }) {
  if (pilotoA === pilotoB) {
    throw new RangeError("Escolha dois pilotos diferentes");
  }
  const pontos = [0, 0];
  const historico = [];

  for (let numero = 1; numero <= rodadas; numero++) {
    const bloco = sorteio.bloco();
    const atributo = ATRIBUTO_DO_BLOCO[bloco];
    const rolagens = [pilotoA, pilotoB].map((piloto) => {
      const dado = sorteio.dado();
      return { dado, atributo: piloto[atributo], total: dado + piloto[atributo] };
    });
    const [totalA, totalB] = rolagens.map((rolagem) => rolagem.total);
    const lider = totalA === totalB ? null : totalA > totalB ? 0 : 1;
    const rodada = { numero, bloco, atributo, rolagens, lider };

    if (lider !== null && bloco !== "CONFRONTO") {
      pontos[lider] += 1;
    }
    if (lider !== null && bloco === "CONFRONTO") {
      const perdedor = 1 - lider;
      rodada.ataque = sorteio.ataque();
      rodada.pontosPerdidos = Math.min(pontos[perdedor], rodada.ataque.dano);
      pontos[perdedor] -= rodada.pontosPerdidos;
      rodada.turbo = sorteio.turbo();
      if (rodada.turbo) pontos[lider] += 1;
    }

    rodada.placar = [...pontos];
    historico.push(rodada);
  }

  const vencedor = pontos[0] === pontos[1] ? null : pontos[0] > pontos[1] ? pilotoA : pilotoB;
  return { pilotos: [pilotoA, pilotoB], rodadas: historico, placar: pontos, vencedor };
}
