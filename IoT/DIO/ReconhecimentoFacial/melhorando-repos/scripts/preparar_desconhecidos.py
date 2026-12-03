"""Recorta rostos de pessoas fora da galeria, separadas entre validação e teste."""
import argparse
from pathlib import Path

import numpy as np
from mtcnn import MTCNN
from PIL import Image

from _caminhos import DADOS, DESCONHECIDOS, FOTOS_POR_DESCONHECIDO
from comum import TAMANHO
from rostos.geometria import expandir, suprimir_duplicadas


def maior_rosto(detector, imagem):
    deteccoes = [((r["box"][0], r["box"][1], r["box"][0] + r["box"][2], r["box"][1] + r["box"][3]), r["confidence"])
                 for r in detector.detect_faces(np.asarray(imagem))]
    mantidas = suprimir_duplicadas(deteccoes)
    if not mantidas:
        return None
    (x0, y0, x1, y1), _ = max(mantidas, key=lambda d: (d[0][2] - d[0][0]) * (d[0][3] - d[0][1]))
    return expandir((x0, y0, x1 - x0, y1 - y0), 0.2, imagem.width, imagem.height)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lfw", required=True)
    args = parser.parse_args()
    detector = MTCNN()
    for split, pessoas in DESCONHECIDOS.items():
        for pessoa in pessoas:
            destino = DADOS / "desconhecidos" / split / pessoa
            destino.mkdir(parents=True, exist_ok=True)
            for foto in sorted((Path(args.lfw) / pessoa).glob("*.jpg"))[:FOTOS_POR_DESCONHECIDO]:
                imagem = Image.open(foto).convert("RGB")
                caixa = maior_rosto(detector, imagem)
                if caixa:
                    imagem.crop(caixa).resize((TAMANHO, TAMANHO)).save(destino / foto.name)
            print(split, pessoa, len(list(destino.glob("*.jpg"))))


if __name__ == "__main__":
    main()
