"""Roda a câmera de jardim sobre fotos com o modelo ONNX, sem PyTorch.

Cada imagem vira uma linha JSON com a probabilidade de dente-de-leão e a ação
(`arrancar`, `preservar` ou `incerto`); a última linha é o resumo da ronda.
O limiar vem do `resultados/decisao.json` gerado pelo `escolher_limiar.py`.

Uso:
    pip install onnxruntime pillow numpy
    python scripts/camera_jardim.py --modelo ../runs/mobilenet_v3.onnx fotos/*.jpg
"""
import argparse
import json
import sys
from pathlib import Path

import numpy as np
import onnxruntime as ort
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))

from jardim_tl import Politica, resumir  # noqa: E402

MEDIA = np.array([0.485, 0.456, 0.406], dtype=np.float32)
DESVIO = np.array([0.229, 0.224, 0.225], dtype=np.float32)


def preparar(caminho):
    img = Image.open(caminho).convert("RGB").resize((224, 224), Image.BILINEAR)
    x = (np.asarray(img, dtype=np.float32) / 255.0 - MEDIA) / DESVIO
    return x.transpose(2, 0, 1)[None]


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--modelo", default="../runs/mobilenet_v3.onnx")
    p.add_argument("--decisao", default="resultados/decisao.json")
    p.add_argument("imagens", nargs="+")
    a = p.parse_args()

    limiar = json.loads(Path(a.decisao).read_text(encoding="utf-8"))["limiar_arrancar"]
    politica = Politica(limiar_arrancar=limiar)
    sessao = ort.InferenceSession(a.modelo, providers=["CPUExecutionProvider"])
    acoes = []
    for caminho in a.imagens:
        logits = sessao.run(None, {"imagem": preparar(caminho)})[0][0]
        prob = float(np.exp(logits[0]) / np.exp(logits).sum())
        acao = politica.decidir(prob)
        acoes.append(acao)
        print(json.dumps({"arquivo": Path(caminho).name, "prob_dente": round(prob, 4),
                          "acao": acao.value}, ensure_ascii=False))
    print(json.dumps({"resumo": resumir(acoes)}, ensure_ascii=False))


if __name__ == "__main__":
    main()
