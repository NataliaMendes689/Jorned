"""Roda o modelo treinado em imagens, pastas, vídeos ou na webcam (fonte 0).

Uso:
    python detectar.py --pesos ../runs/gatos-cachorros/weights/best.pt --fonte foto.jpg
"""
import argparse

from ultralytics import YOLO


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--pesos", default="../runs/gatos-cachorros/weights/best.pt")
    p.add_argument("--fonte", required=True)
    p.add_argument("--confianca", type=float, default=0.4)
    a = p.parse_args()

    modelo = YOLO(a.pesos)
    for resultado in modelo.predict(a.fonte, conf=a.confianca, save=True, stream=True):
        for caixa in resultado.boxes:
            nome = modelo.names[int(caixa.cls)]
            print(f"{resultado.path}: {nome} {float(caixa.conf):.2f} {caixa.xyxy[0].tolist()}")


if __name__ == "__main__":
    main()
