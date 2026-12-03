"""
Monta uma colagem de fotos de teste (pessoas da galeria e pessoas nunca vistas) e reconhece todos
os rostos de uma vez: com a galeria e limiar, e com o softmax da primeira entrega, para comparar.
"""
import argparse
import json
import random
from pathlib import Path

import numpy as np
import tensorflow as tf
from mtcnn import MTCNN
from PIL import Image, ImageDraw, ImageFont

from _caminhos import DADOS, DESCONHECIDOS, IMAGENS, MODELOS
from avaliar_conjunto_aberto import Extrator
from comum import PESSOAS, TAMANHO, nome_legivel
from rostos import DESCONHECIDO
from rostos.colagem import grade
from rostos.geometria import expandir, suprimir_duplicadas
from rostos.identificacao import identificar

LADO = 250


def montar(lfw):
    sorteio = random.Random(7)
    fotos = []
    for pessoa in PESSOAS[:6]:
        nomes = sorted(p.name for p in (DADOS / "teste" / pessoa).glob("*.jpg"))
        fotos.append(Path(lfw) / pessoa / sorteio.choice(nomes))
    for pessoa in DESCONHECIDOS["teste"][:2]:
        nomes = sorted(p.name for p in (DADOS / "desconhecidos" / "teste" / pessoa).glob("*.jpg"))
        fotos.append(Path(lfw) / pessoa / sorteio.choice(nomes))
    posicoes, tamanho = grade(len(fotos), 4, LADO, 6)
    colagem = Image.new("RGB", tamanho, "white")
    for foto, pos in zip(fotos, posicoes):
        colagem.paste(Image.open(foto).convert("RGB").resize((LADO, LADO)), pos)
    return colagem


def detectar(detector, imagem):
    brutas = [((r["box"][0], r["box"][1], r["box"][0] + r["box"][2], r["box"][1] + r["box"][3]), r["confidence"])
              for r in detector.detect_faces(np.asarray(imagem))]
    return [caixa for caixa, _ in suprimir_duplicadas(brutas)]


def fonte(tamanho):
    """Fonte com acentos quando houver uma TrueType no sistema; senão a padrão do Pillow."""
    for nome in ("segoeui.ttf", "DejaVuSans.ttf", "arial.ttf"):
        try:
            return ImageFont.truetype(nome, tamanho)
        except OSError:
            continue
    return ImageFont.load_default(size=tamanho)


def desenhar(imagem, rotulos, titulo):
    saida = imagem.copy()
    d = ImageDraw.Draw(saida)
    letra = fonte(14)
    for (x0, y0, x1, y1), texto, desconhecido in rotulos:
        cor = (224, 49, 49) if desconhecido else (59, 91, 219)
        d.rectangle((x0, y0, x1, y1), outline=cor, width=3)
        caixa = d.textbbox((0, 0), texto, font=letra)
        altura = caixa[3] - caixa[1] + 6
        topo = max(0, y0 - altura)
        d.rectangle((x0, topo, x0 + caixa[2] + 8, topo + altura), fill=cor)
        d.text((x0 + 4, topo + 2), texto, fill="white", font=letra)
    faixa = Image.new("RGB", (saida.width, 34), (33, 37, 41))
    ImageDraw.Draw(faixa).text((10, 6), titulo, fill="white", font=fonte(16))
    final = Image.new("RGB", (saida.width, saida.height + 34))
    final.paste(faixa, (0, 0))
    final.paste(saida, (0, 34))
    return final


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lfw", required=True)
    args = parser.parse_args()

    colagem = montar(args.lfw)
    DADOS.mkdir(exist_ok=True)
    colagem.save(DADOS / "colagem.png")
    caixas = detectar(MTCNN(), colagem)
    recortes = np.stack([np.asarray(colagem.crop(expandir((x0, y0, x1 - x0, y1 - y0), 0.2, colagem.width,
                                                          colagem.height)).resize((TAMANHO, TAMANHO)), dtype="float32")
                         for x0, y0, x1, y1 in caixas])

    classificador = tf.keras.models.load_model(MODELOS / "classificador.keras")
    galeria_json = json.loads((MODELOS / "galeria.json").read_text(encoding="utf-8"))
    galeria, limiar = galeria_json["centroides"], galeria_json["limiar"]

    softmax = classificador.predict(recortes, verbose=0)
    rot_softmax = [(c, f"{nome_legivel(PESSOAS[i])} ({p:.2f})", False)
                   for c, i, p in zip(caixas, softmax.argmax(1), softmax.max(1))]
    vetores = Extrator().predict(recortes).tolist()
    rot_galeria = []
    for c, v in zip(caixas, vetores):
        nome, sim = identificar(v, galeria, limiar)
        rot_galeria.append((c, f"{nome} ({sim:.2f})", nome == DESCONHECIDO))

    IMAGENS.mkdir(exist_ok=True)
    desenhar(colagem, rot_softmax, "Primeira entrega: softmax sempre escolhe um nome").save(IMAGENS / "demo-softmax.png")
    desenhar(colagem, rot_galeria, f"Galeria + limiar {limiar:.3f}: quem não foi cadastrado vira desconhecido").save(
        IMAGENS / "demo-galeria.png")
    for (_, a, _), (_, b, _) in zip(rot_softmax, rot_galeria):
        print(f"{a:35s} | {b}")


if __name__ == "__main__":
    main()
