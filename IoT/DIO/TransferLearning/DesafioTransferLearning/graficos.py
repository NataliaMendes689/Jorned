"""Gera os gráficos comparativos a partir de `resultados/cnn.json` e `resultados/vgg16.json`.

Uso:
    python graficos.py --saida ../images
"""
import argparse
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

CORES = {"cnn": "#257de0", "vgg16": "#f47230"}
NOMES = {"cnn": "CNN do zero", "vgg16": "VGG16 congelada"}
TEXTO, TEXTO_2, GRADE = "#191919", "#666666", "#e6e6e6"
ROTULOS = {"dente-de-leao": "dente-de-leão", "tussilago": "tussilago"}


def estilo(ax, titulo):
    ax.set_title(titulo, loc="left", color=TEXTO, fontsize=12, fontweight="bold")
    ax.grid(axis="y", color=GRADE, linewidth=0.8)
    ax.set_axisbelow(True)
    for lado in ("top", "right"):
        ax.spines[lado].set_visible(False)
    for lado in ("left", "bottom"):
        ax.spines[lado].set_color(GRADE)
    ax.tick_params(colors=TEXTO_2, length=0)
    ax.set_xlabel("época", color=TEXTO_2)


def curvas(relatorios, saida):
    fig, eixos = plt.subplots(1, 2, figsize=(12, 4.5), dpi=120)
    for ax, chave, titulo in ((eixos[0], "perda_validacao", "Perda na validação"),
                              (eixos[1], "acuracia_validacao", "Acurácia na validação")):
        for nome, r in relatorios.items():
            x = [h["epoca"] for h in r["historico"]]
            y = [h[chave] for h in r["historico"]]
            ax.plot(x, y, color=CORES[nome], linewidth=2, label=NOMES[nome])
            ax.annotate(f"{NOMES[nome]}  {y[-1]:.2f}", (x[-1], y[-1]), xytext=(6, 0),
                        textcoords="offset points", va="center", color=TEXTO, fontsize=9)
        estilo(ax, titulo)
        ax.set_xscale("log")
        ax.margins(x=0.02)
    eixos[1].set_ylim(0.4, 1.02)
    eixos[0].legend(frameon=False, labelcolor=TEXTO, loc="upper left")
    fig.tight_layout()
    fig.savefig(saida / "comparacao-validacao.png", facecolor="white")
    plt.close(fig)


def matrizes(relatorios, saida):
    fig, eixos = plt.subplots(1, len(relatorios), figsize=(5.2 * len(relatorios), 4.4), dpi=120)
    for ax, (nome, r) in zip(eixos, relatorios.items()):
        m = r["teste"]["matriz_confusao"]
        classes = [ROTULOS.get(c, c) for c in r["classes"]]
        ax.imshow(m, cmap="Blues", vmin=0)
        maior = max(max(linha) for linha in m)
        for i, linha in enumerate(m):
            for j, v in enumerate(linha):
                ax.text(j, i, str(v), ha="center", va="center", fontsize=16,
                        color="white" if v > maior / 2 else TEXTO)
        ax.set_xticks(range(len(classes)), classes)
        ax.set_yticks(range(len(classes)), classes)
        ax.set_xlabel("previsto", color=TEXTO_2)
        ax.set_ylabel("real", color=TEXTO_2)
        acc = r["teste"]["acuracia"]
        ax.set_title(f"{NOMES[nome]} — teste {acc:.0%}", loc="left", color=TEXTO,
                     fontsize=12, fontweight="bold")
        ax.tick_params(colors=TEXTO_2, length=0)
        for s in ax.spines.values():
            s.set_visible(False)
    fig.tight_layout()
    fig.savefig(saida / "matrizes-confusao.png", facecolor="white")
    plt.close(fig)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--resultados", default="resultados")
    p.add_argument("--saida", default="../images")
    a = p.parse_args()
    relatorios = {
        nome: json.loads((Path(a.resultados) / f"{nome}.json").read_text(encoding="utf-8"))
        for nome in ("cnn", "vgg16")
    }
    saida = Path(a.saida)
    saida.mkdir(parents=True, exist_ok=True)
    curvas(relatorios, saida)
    matrizes(relatorios, saida)
    for nome, r in relatorios.items():
        print(f"{NOMES[nome]:>16}: teste {r['teste']['acuracia']:.3f}  "
              f"treináveis {r['parametros_treinaveis']:,} de {r['parametros_totais']:,}")


if __name__ == "__main__":
    main()
