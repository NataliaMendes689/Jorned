/**
 * Fonte de aleatoriedade da corrida. Com semente, usa o gerador mulberry32 e a mesma
 * semente reproduz a mesma corrida; sem semente, usa Math.random.
 */
export function criarSorteio(semente) {
  const numero = semente === undefined ? Math.random : mulberry32(semente);
  return {
    numero,
    dado: () => Math.floor(numero() * 6) + 1,
    bloco: () => {
      const valor = numero();
      if (valor < 1 / 3) return "RETA";
      if (valor < 2 / 3) return "CURVA";
      return "CONFRONTO";
    },
    ataque: () => (numero() < 0.5 ? ATAQUES.oleo : ATAQUES.bomba),
    turbo: () => numero() < 0.5,
  };
}

export const ATAQUES = Object.freeze({
  oleo: Object.freeze({ nome: "mancha de óleo", dano: 1 }),
  bomba: Object.freeze({ nome: "bomba", dano: 2 }),
});

function mulberry32(semente) {
  let estado = semente >>> 0;
  return () => {
    estado = (estado + 0x6d2b79f5) >>> 0;
    let t = estado;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
