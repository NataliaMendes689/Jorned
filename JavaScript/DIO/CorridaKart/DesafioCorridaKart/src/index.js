/**
 * Desafio Node.js da DIO: dois pilotos disputam 5 rodadas. Cada rodada sorteia um bloco
 * (RETA, CURVA ou CONFRONTO) e cada piloto rola um dado de 6 lados somado ao atributo do bloco.
 * Pilotos originais; os atributos seguem os perfis do enunciado.
 */

const player1 = {
  NOME: "Faísca",
  VELOCIDADE: 4,
  MANOBRABILIDADE: 3,
  PODER: 3,
  PONTOS: 0,
};

const player2 = {
  NOME: "Garoa",
  VELOCIDADE: 3,
  MANOBRABILIDADE: 4,
  PODER: 4,
  PONTOS: 0,
};

async function rollDice() {
  return Math.floor(Math.random() * 6) + 1;
}

async function getRandomBlock() {
  const random = Math.random();
  if (random < 0.33) return "RETA";
  if (random < 0.66) return "CURVA";
  return "CONFRONTO";
}

/** Extra do desafio: o confronto sorteia o golpe sofrido pelo perdedor. */
async function getRandomAttack() {
  return Math.random() < 0.5
    ? { NOME: "mancha de óleo 🛢️", DANO: 1 }
    : { NOME: "bomba 💣", DANO: 2 };
}

async function logRollResult(characterName, block, diceResult, attribute) {
  console.log(
    `${characterName} 🎲 rolou um dado de ${block} ${diceResult} + ${attribute} = ${diceResult + attribute}`
  );
}

function perderPontos(character, dano) {
  character.PONTOS = Math.max(0, character.PONTOS - dano);
}

async function playRaceEngine(character1, character2) {
  for (let round = 1; round <= 5; round++) {
    console.log(`🏁 Rodada ${round}`);

    const block = await getRandomBlock();
    console.log(`Bloco: ${block}`);

    const diceResult1 = await rollDice();
    const diceResult2 = await rollDice();

    let totalTestSkill1 = 0;
    let totalTestSkill2 = 0;

    if (block === "RETA") {
      totalTestSkill1 = diceResult1 + character1.VELOCIDADE;
      totalTestSkill2 = diceResult2 + character2.VELOCIDADE;
      await logRollResult(character1.NOME, "velocidade", diceResult1, character1.VELOCIDADE);
      await logRollResult(character2.NOME, "velocidade", diceResult2, character2.VELOCIDADE);
    }

    if (block === "CURVA") {
      totalTestSkill1 = diceResult1 + character1.MANOBRABILIDADE;
      totalTestSkill2 = diceResult2 + character2.MANOBRABILIDADE;
      await logRollResult(character1.NOME, "manobrabilidade", diceResult1, character1.MANOBRABILIDADE);
      await logRollResult(character2.NOME, "manobrabilidade", diceResult2, character2.MANOBRABILIDADE);
    }

    if (block === "CONFRONTO") {
      const powerResult1 = diceResult1 + character1.PODER;
      const powerResult2 = diceResult2 + character2.PODER;

      console.log(`${character1.NOME} confrontou com ${character2.NOME}! 🥊`);
      await logRollResult(character1.NOME, "poder", diceResult1, character1.PODER);
      await logRollResult(character2.NOME, "poder", diceResult2, character2.PODER);

      if (powerResult1 === powerResult2) {
        console.log("Confronto empatado! Nenhum ponto foi perdido");
      } else {
        const [vencedor, perdedor] =
          powerResult1 > powerResult2 ? [character1, character2] : [character2, character1];
        const ataque = await getRandomAttack();
        perderPontos(perdedor, ataque.DANO);
        console.log(
          `${vencedor.NOME} venceu o confronto com uma ${ataque.NOME}! ${perdedor.NOME} perdeu ${ataque.DANO} ponto(s)`
        );
        if (Math.random() < 0.5) {
          vencedor.PONTOS++;
          console.log(`${vencedor.NOME} ganhou um turbo! 🚀 +1 ponto`);
        }
      }
    }

    if (totalTestSkill1 > totalTestSkill2) {
      console.log(`${character1.NOME} marcou um ponto!`);
      character1.PONTOS++;
    } else if (totalTestSkill2 > totalTestSkill1) {
      console.log(`${character2.NOME} marcou um ponto!`);
      character2.PONTOS++;
    }

    console.log("-----------------------------");
  }
}

async function declareWinner(character1, character2) {
  console.log("Resultado final:");
  console.log(`${character1.NOME}: ${character1.PONTOS} ponto(s)`);
  console.log(`${character2.NOME}: ${character2.PONTOS} ponto(s)`);

  if (character1.PONTOS > character2.PONTOS) {
    console.log(`\n${character1.NOME} venceu a corrida! Parabéns! 🏆`);
  } else if (character2.PONTOS > character1.PONTOS) {
    console.log(`\n${character2.NOME} venceu a corrida! Parabéns! 🏆`);
  } else {
    console.log("A corrida terminou em empate");
  }
}

(async function main() {
  console.log(`🏁🚨 Corrida entre ${player1.NOME} e ${player2.NOME} começando...\n`);
  await playRaceEngine(player1, player2);
  await declareWinner(player1, player2);
})();
