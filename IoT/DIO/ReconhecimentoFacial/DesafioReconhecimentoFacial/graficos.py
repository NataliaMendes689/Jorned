"""Gera a matriz de confusão e as curvas de treino a partir de resultados/metricas.json."""
import json

import matplotlib.pyplot as plt
import numpy as np

from comum import RAIZ, RESULTADOS

AZUL, LARANJA = "#4C6EF5", "#E8590C"


def main():
    m = json.loads((RESULTADOS / "metricas.json").read_text(encoding="utf-8"))
    imagens = RAIZ / "images"

    matriz = np.array(m["matriz_confusao"])
    fig, ax = plt.subplots(figsize=(7.5, 6.5))
    ax.imshow(matriz, cmap="Blues")
    ax.set_xticks(range(len(m["pessoas"])), m["pessoas"], rotation=40, ha="right")
    ax.set_yticks(range(len(m["pessoas"])), m["pessoas"])
    for i in range(len(matriz)):
        for j in range(len(matriz)):
            ax.text(j, i, matriz[i, j], ha="center", va="center",
                    color="white" if matriz[i, j] > matriz.max() / 2 else "#212529")
    ax.set_xlabel("previsto")
    ax.set_ylabel("verdadeiro")
    ax.set_title(f"Teste: acurácia {m['acuracia_teste']:.1%}")
    fig.tight_layout()
    fig.savefig(imagens / "matriz-confusao.png", dpi=120)

    cabeca, fino = m["historico"]["cabeca"], m["historico"]["ajuste_fino"]
    treino = cabeca["accuracy"] + fino["accuracy"]
    validacao = cabeca["val_accuracy"] + fino["val_accuracy"]
    epocas = range(1, len(treino) + 1)
    fig, ax = plt.subplots(figsize=(8, 4.2))
    ax.plot(epocas, treino, color=AZUL, linewidth=2, label="treino")
    ax.plot(epocas, validacao, color=LARANJA, linewidth=2, label="validação")
    ax.axvline(len(cabeca["accuracy"]) + 0.5, color="#868E96", linestyle="--")
    ax.text(len(cabeca["accuracy"]) + 0.8, 0.3, "ajuste fino", color="#495057")
    ax.set_xlabel("época")
    ax.set_ylabel("acurácia")
    ax.set_ylim(0, 1)
    ax.grid(alpha=0.3)
    ax.legend()
    ax.set_title("MobileNetV2: cabeça nova e depois ajuste fino")
    fig.tight_layout()
    fig.savefig(imagens / "treino.png", dpi=120)


if __name__ == "__main__":
    main()
