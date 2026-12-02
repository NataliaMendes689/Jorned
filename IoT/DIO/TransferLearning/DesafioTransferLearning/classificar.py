"""Classifica uma ou mais imagens com um modelo treinado pelo `treinar.py`.

Uso:
    python classificar.py --modelo vgg16 foto1.jpg foto2.jpg
"""
import argparse
from pathlib import Path

import torch
from PIL import Image

from treinar import cnn_do_zero, transformacao, vgg16_congelada

CLASSES = ["dente-de-leao", "tussilago"]  # ordem alfabética do ImageFolder


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--modelo", choices=["cnn", "vgg16"], default="vgg16")
    p.add_argument("--pesos", default="../runs")
    p.add_argument("imagens", nargs="+")
    a = p.parse_args()

    rede = (cnn_do_zero if a.modelo == "cnn" else vgg16_congelada)(len(CLASSES))
    rede.load_state_dict(torch.load(Path(a.pesos) / f"{a.modelo}.pt", map_location="cpu"))
    rede.eval()
    t = transformacao()
    with torch.no_grad():
        for caminho in a.imagens:
            x = t(Image.open(caminho).convert("RGB")).unsqueeze(0)
            prob = torch.softmax(rede(x), dim=1)[0]
            i = int(prob.argmax())
            print(f"{caminho}: {CLASSES[i]} ({prob[i]:.1%})")


if __name__ == "__main__":
    main()
