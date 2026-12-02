"""Escolhe o modelo embarcado e o limiar de "arrancar", e avalia a política no teste.

Lê os JSON gravados pelo `treinar_embarcado.py`. O limiar sai só da validação; o
teste é usado uma única vez, no fim, para medir a política escolhida.

Uso:
    python scripts/escolher_limiar.py --precisao 1.0 --max-mb 50 --max-ms 50
"""
import argparse
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))

from jardim_tl import (  # noqa: E402
    Acao, Candidato, Politica, curva, escolher_limiar, escolher_modelo, resumir, tabela_markdown,
)

NOMES = {"mobilenet_v3": "MobileNetV3-Small", "vgg16": "VGG16"}


def grafico(relatorio, limiar, aplicado, saida):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    fig, ax = plt.subplots(figsize=(6.4, 4.6), dpi=120)
    for chave, cor, nome in (("validacao", "#257de0", "validação"), ("teste", "#f47230", "teste")):
        pontos = curva(relatorio[chave]["probs"], relatorio[chave]["rotulos"])
        ax.step([p.revocacao for p in pontos], [p.precisao for p in pontos], where="post",
                color=cor, linewidth=2, label=nome)
    ax.plot([limiar.revocacao], [limiar.precisao], "o", markersize=9, color="#257de0",
            markeredgecolor="white", markeredgewidth=2)
    ax.annotate(f"limiar da validação {limiar.limiar:.2f} → aplicado {aplicado:.2f}", (limiar.revocacao, limiar.precisao),
                xytext=(-10, -18), textcoords="offset points", ha="right", color="#191919")
    ax.set_title(f"{NOMES[relatorio['modelo']]}: precisão × revocação do dente-de-leão",
                 loc="left", color="#191919", fontsize=11, fontweight="bold")
    ax.set_xlabel("revocação", color="#666666")
    ax.set_ylabel("precisão", color="#666666")
    ax.set_ylim(0.5, 1.03)
    ax.grid(color="#e6e6e6", linewidth=0.8)
    for lado in ("top", "right"):
        ax.spines[lado].set_visible(False)
    ax.tick_params(colors="#666666", length=0)
    ax.legend(frameon=False, loc="lower left")
    fig.tight_layout()
    fig.savefig(saida, facecolor="white")
    plt.close(fig)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--resultados", default="resultados")
    p.add_argument("--precisao", type=float, default=1.0)
    p.add_argument("--max-mb", type=float, default=50)
    p.add_argument("--max-ms", type=float, default=50)
    p.add_argument("--imagens", default="../images")
    a = p.parse_args()

    relatorios = {
        arq.stem: json.loads(arq.read_text(encoding="utf-8"))
        for arq in sorted(Path(a.resultados).glob("*.json")) if arq.stem in NOMES
    }
    candidatos = [Candidato(NOMES[n], r["tamanho_mb"], r["latencia_ms"], r["acuracia_teste"])
                  for n, r in relatorios.items()]
    print(tabela_markdown(candidatos, a.max_mb, a.max_ms), "\n")
    escolhido = escolher_modelo(candidatos, a.max_mb, a.max_ms)
    if escolhido is None:
        sys.exit("nenhum modelo cabe no orçamento")
    chave = next(n for n in relatorios if NOMES[n] == escolhido.nome)
    r = relatorios[chave]

    limiar = escolher_limiar(r["validacao"]["probs"], r["validacao"]["rotulos"], a.precisao)
    # "Arrancar" nunca fica abaixo da fronteira de "preservar"; com validação fácil o
    # limiar de precisão total pode cair abaixo de 0,5 e inverteria as faixas.
    politica = Politica(limiar_arrancar=max(limiar.limiar, 0.5))
    acoes = [politica.decidir(pr) for pr in r["teste"]["probs"]]
    cruzado = {"dente-de-leao": resumir([]), "tussilago": resumir([])}
    for acao, real in zip(acoes, r["teste"]["rotulos"]):
        cruzado["dente-de-leao" if real else "tussilago"][acao.value] += 1
    tussilagos_arrancados = cruzado["tussilago"][Acao.ARRANCAR.value]

    decisao = {
        "modelo": escolhido.nome,
        "orcamento": {"max_mb": a.max_mb, "max_ms": a.max_ms},
        "precisao_alvo": a.precisao,
        "limiar_validacao": limiar.limiar,
        "limiar_arrancar": politica.limiar_arrancar,
        "validacao": {"precisao": limiar.precisao, "revocacao": limiar.revocacao},
        "teste_por_classe_real": cruzado,
        "tussilagos_arrancados_no_teste": tussilagos_arrancados,
    }
    Path(a.resultados, "decisao.json").write_text(
        json.dumps(decisao, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(decisao, indent=2, ensure_ascii=False))
    Path(a.imagens).mkdir(parents=True, exist_ok=True)
    grafico(r, limiar, politica.limiar_arrancar, Path(a.imagens) / "precisao-revocacao.png")


if __name__ == "__main__":
    main()
