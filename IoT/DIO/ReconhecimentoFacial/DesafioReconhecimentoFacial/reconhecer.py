"""
Detecção + reconhecimento numa imagem com várias pessoas: a MTCNN encontra todos os rostos e o
classificador dá nome e confiança a cada um, desenhados como na Figura 1 do enunciado.
"""
import argparse

import numpy as np
import tensorflow as tf
from mtcnn import MTCNN
from PIL import Image, ImageDraw, ImageFont

from comum import MODELOS, PESSOAS, TAMANHO, nome_legivel


def reconhecer(imagem, detector, modelo, limiar=0.5):
    matriz = np.asarray(imagem.convert("RGB"))
    resultados = []
    for rosto in detector.detect_faces(matriz):
        if rosto["confidence"] < 0.9:
            continue
        x, y, w, h = rosto["box"]
        dx, dy = int(w * 0.2), int(h * 0.2)
        caixa = (max(0, x - dx), max(0, y - dy), min(imagem.width, x + w + dx), min(imagem.height, y + h + dy))
        recorte = imagem.crop(caixa).resize((TAMANHO, TAMANHO))
        prob = modelo.predict(np.asarray(recorte, dtype="float32")[None], verbose=0)[0]
        indice = int(prob.argmax())
        nome = nome_legivel(PESSOAS[indice]) if prob[indice] >= limiar else "desconhecido"
        resultados.append(((x, y, x + w, y + h), nome, float(prob[indice])))
    return resultados


def desenhar(imagem, resultados):
    saida = imagem.convert("RGB").copy()
    d = ImageDraw.Draw(saida)
    fonte = ImageFont.load_default(size=max(12, imagem.width // 70))
    for (x0, y0, x1, y1), nome, conf in resultados:
        cor = (220, 60, 60) if nome == "desconhecido" else (70, 60, 230)
        d.rectangle((x0, y0, x1, y1), outline=cor, width=3)
        texto = f"{nome} ({conf:.2f})"
        caixa = d.textbbox((x0, y0), texto, font=fonte)
        d.rectangle((x0, caixa[1] - (caixa[3] - caixa[1]) - 6, caixa[2] + 6, y0), fill=cor)
        d.text((x0 + 3, y0 - (caixa[3] - caixa[1]) - 4), texto, fill="white", font=fonte)
    return saida


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("imagem")
    parser.add_argument("--saida", default="reconhecido.png")
    parser.add_argument("--limiar", type=float, default=0.5)
    args = parser.parse_args()

    modelo = tf.keras.models.load_model(MODELOS / "classificador.keras")
    imagem = Image.open(args.imagem)
    resultados = reconhecer(imagem, MTCNN(), modelo, args.limiar)
    for _, nome, conf in resultados:
        print(f"{nome}: {conf:.2f}")
    desenhar(imagem, resultados).save(args.saida)


if __name__ == "__main__":
    main()
