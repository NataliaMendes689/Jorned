"""
Detecta o rosto principal de cada foto do LFW com a rede MTCNN (já treinada) e salva os recortes
em dados/<split>/<pessoa>/. A divisão treino/validação/teste é feita por pessoa, com semente fixa.
"""
import argparse
import random

import numpy as np
from mtcnn import MTCNN
from PIL import Image

from comum import DADOS, MAX_FOTOS, PESSOAS, SEMENTE, TAMANHO


def recortar(detector, caminho, margem=0.2):
    imagem = np.asarray(Image.open(caminho).convert("RGB"))
    rostos = [r for r in detector.detect_faces(imagem) if r["confidence"] >= 0.9]
    if not rostos:
        return None
    x, y, w, h = max(rostos, key=lambda r: r["box"][2] * r["box"][3])["box"]
    dx, dy = int(w * margem), int(h * margem)
    altura, largura = imagem.shape[:2]
    caixa = (max(0, x - dx), max(0, y - dy), min(largura, x + w + dx), min(altura, y + h + dy))
    return Image.fromarray(imagem).crop(caixa).resize((TAMANHO, TAMANHO))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lfw", required=True, help="pasta lfw_funneled do LFW")
    args = parser.parse_args()

    detector = MTCNN()
    sorteio = random.Random(SEMENTE)
    for pessoa in PESSOAS:
        fotos = sorted((__import__("pathlib").Path(args.lfw) / pessoa).glob("*.jpg"))
        sorteio.shuffle(fotos)
        fotos = fotos[:MAX_FOTOS]
        n_val = n_teste = round(len(fotos) * 0.15)
        divisao = {"teste": fotos[:n_teste], "validacao": fotos[n_teste:n_teste + n_val],
                   "treino": fotos[n_teste + n_val:]}
        for split, lista in divisao.items():
            destino = DADOS / split / pessoa
            destino.mkdir(parents=True, exist_ok=True)
            salvos = 0
            for foto in lista:
                rosto = recortar(detector, foto)
                if rosto is not None:
                    rosto.save(destino / foto.name)
                    salvos += 1
            print(f"{pessoa:20s} {split:10s} {salvos}/{len(lista)} rostos")


if __name__ == "__main__":
    main()
