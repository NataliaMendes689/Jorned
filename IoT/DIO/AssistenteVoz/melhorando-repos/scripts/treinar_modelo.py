"""Treina a rede de intenções, calibra o limiar de rejeição e grava modelo e métricas.

Uso: python scripts/treinar_modelo.py
Saídas: modelos/intencoes.npz, modelos/limiar.json e resultados/metricas.json
"""
import json
import time
from pathlib import Path

from casa import dados
from casa.avaliacao import calibrar_limiar, falsa_aceitacao, metricas_intencao
from casa.interpretador import Interpretador
from casa.rede import treinar

RAIZ = Path(__file__).resolve().parents[1]


def separar(pares):
    return [f for f, _ in pares], [r for _, r in pares]


def main() -> None:
    treino, validacao = dados.exemplos("treino"), dados.exemplos("validacao")
    inicio = time.perf_counter()
    rede = treinar(*separar(treino), separar(validacao), oculta=32)
    segundos = time.perf_counter() - inicio
    limiar = calibrar_limiar(rede, dados.fora_do_escopo("calibracao"))
    interpretador = Interpretador(rede, limiar)

    (RAIZ / "modelos").mkdir(exist_ok=True)
    (RAIZ / "resultados").mkdir(exist_ok=True)
    rede.salvar(RAIZ / "modelos" / "intencoes.npz")
    (RAIZ / "modelos" / "limiar.json").write_text(json.dumps({"limiar": limiar}, indent=2) + "\n", encoding="utf-8")

    metricas = {
        "treino": {"frases": len(treino), "validacao": len(validacao), "epocas": len(rede.historico),
                   "segundos": round(segundos, 1), "classes": rede.classes},
        "limiar": round(limiar, 4),
        "teste": metricas_intencao(interpretador, dados.exemplos("teste")),
        "ineditas": metricas_intencao(interpretador, dados.exemplos("ineditas")),
        "fora_do_escopo_teste": falsa_aceitacao(interpretador, dados.fora_do_escopo("teste")),
    }
    (RAIZ / "resultados" / "metricas.json").write_text(
        json.dumps(metricas, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps({k: v for k, v in metricas.items() if k != "treino"}, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
