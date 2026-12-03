/**
 * Elenco de pilotos originais. Os perfis de atributo seguem os do enunciado:
 * velocista, equilibrado, técnico, pesado, completo e tanque.
 */
export const PILOTOS = Object.freeze(
  [
    { nome: "Faísca", velocidade: 4, manobrabilidade: 3, poder: 3 },
    { nome: "Brisa", velocidade: 3, manobrabilidade: 4, poder: 2 },
    { nome: "Musgo", velocidade: 2, manobrabilidade: 4, poder: 3 },
    { nome: "Brasa", velocidade: 5, manobrabilidade: 2, poder: 5 },
    { nome: "Garoa", velocidade: 3, manobrabilidade: 4, poder: 4 },
    { nome: "Rochedo", velocidade: 2, manobrabilidade: 2, poder: 5 },
  ].map((piloto) => Object.freeze(piloto)),
);

const normalizar = (texto) =>
  texto.normalize("NFD").replace(/\p{Diacritic}/gu, "").trim().toLowerCase();

/** Aceita o número da lista (1 a 6) ou o nome, sem diferenciar maiúsculas e acentos. */
export function buscarPiloto(texto) {
  const alvo = normalizar(String(texto));
  if (/^\d+$/.test(alvo)) {
    return PILOTOS[Number(alvo) - 1] ?? null;
  }
  return PILOTOS.find((piloto) => normalizar(piloto.nome) === alvo) ?? null;
}
