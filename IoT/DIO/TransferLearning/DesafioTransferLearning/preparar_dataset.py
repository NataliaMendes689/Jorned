"""Monta a base de duas classes do Oxford Flowers 102 no formato ImageFolder.

O torchvision baixa o dataset e confere os checksums. Os rótulos são lidos direto
do `imagelabels.mat`, que usa a numeração oficial 1..102:
classe 50 = "common dandelion" e classe 12 = "colt's foot" (tussilago).

Cada classe é dividida em treino/validação/teste (70/15/15) com semente fixa, então
a mesma base é reconstruída em qualquer máquina.

Uso:
    python preparar_dataset.py --destino ../dados
"""
import argparse
import random
import shutil
from pathlib import Path

from scipy.io import loadmat
from torchvision.datasets import Flowers102

CLASSES = {50: "dente-de-leao", 12: "tussilago"}
PROPORCOES = (("treino", 0.70), ("validacao", 0.15), ("teste", 0.15))


def dividir(arquivos, semente):
    arquivos = sorted(arquivos)
    random.Random(semente).shuffle(arquivos)
    n = len(arquivos)
    n_treino = round(n * PROPORCOES[0][1])
    n_val = round(n * PROPORCOES[1][1])
    return {
        "treino": arquivos[:n_treino],
        "validacao": arquivos[n_treino:n_treino + n_val],
        "teste": arquivos[n_treino + n_val:],
    }


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--cache", default="../cache", help="onde o torchvision guarda o download")
    p.add_argument("--destino", default="../dados")
    p.add_argument("--semente", type=int, default=42)
    a = p.parse_args()

    Flowers102(a.cache, split="train", download=True)
    base = Path(a.cache) / "flowers-102"
    rotulos = loadmat(base / "imagelabels.mat")["labels"][0]

    destino = Path(a.destino)
    if destino.exists():
        shutil.rmtree(destino)

    for classe, nome in CLASSES.items():
        arquivos = [f"image_{i + 1:05d}.jpg" for i, r in enumerate(rotulos) if r == classe]
        for particao, lista in dividir(arquivos, a.semente).items():
            pasta = destino / particao / nome
            pasta.mkdir(parents=True, exist_ok=True)
            for arq in lista:
                shutil.copy2(base / "jpg" / arq, pasta / arq)
            print(f"{particao:>9} {nome:>14}: {len(lista)} imagens")


if __name__ == "__main__":
    main()
