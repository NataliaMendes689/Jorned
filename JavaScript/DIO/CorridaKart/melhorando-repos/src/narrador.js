/** Transforma o resultado do motor nas linhas que aparecem no terminal. */

const ROTULO = Object.freeze({ RETA: "🛣️  RETA", CURVA: "↪️  CURVA", CONFRONTO: "🥊 CONFRONTO" });

export function narrar({ pilotos, rodadas, placar, vencedor }) {
  const [a, b] = pilotos;
  const linhas = [`🏁🚨 Corrida entre ${a.nome} e ${b.nome} começando...`, ""];

  for (const rodada of rodadas) {
    linhas.push(`🏁 Rodada ${rodada.numero} — ${ROTULO[rodada.bloco]}`);
    rodada.rolagens.forEach(({ dado, atributo, total }, i) => {
      linhas.push(`   ${pilotos[i].nome} 🎲 ${dado} + ${rodada.atributo} ${atributo} = ${total}`);
    });
    linhas.push(`   ${desfecho(rodada, pilotos)}`);
    linhas.push(`   Placar: ${a.nome} ${rodada.placar[0]} × ${rodada.placar[1]} ${b.nome}`);
  }

  linhas.push("", "Resultado final:");
  linhas.push(`${a.nome}: ${placar[0]} ponto(s)`, `${b.nome}: ${placar[1]} ponto(s)`);
  linhas.push(vencedor ? `🏆 ${vencedor.nome} venceu a corrida!` : "🤝 A corrida terminou empatada.");
  return linhas;
}

function desfecho(rodada, pilotos) {
  if (rodada.lider === null) {
    return rodada.bloco === "CONFRONTO"
      ? "Confronto empatado: ninguém perde pontos."
      : "Empate no bloco: ninguém pontua.";
  }
  const lider = pilotos[rodada.lider].nome;
  if (rodada.bloco !== "CONFRONTO") {
    return `${lider} marcou um ponto!`;
  }
  const perdedor = pilotos[1 - rodada.lider].nome;
  const perda =
    rodada.pontosPerdidos === 0
      ? `${perdedor} não tinha pontos a perder`
      : `${perdedor} perdeu ${rodada.pontosPerdidos} ponto(s)`;
  const turbo = rodada.turbo ? ` ${lider} ganhou um turbo 🚀 (+1).` : "";
  return `${lider} acertou uma ${rodada.ataque.nome}: ${perda}.${turbo}`;
}
