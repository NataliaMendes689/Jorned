"""Treina o YOLO11n com transfer learning a partir dos pesos pré-treinados no COCO.

Uso:
    python treinar.py --dados ../dados/data.yaml --epocas 50
"""
import argparse

from ultralytics import YOLO


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--dados", default="../dados/data.yaml")
    p.add_argument("--epocas", type=int, default=50)
    p.add_argument("--imagem", type=int, default=640)
    p.add_argument("--projeto", default="../runs")
    a = p.parse_args()

    modelo = YOLO("yolo11n.pt")
    modelo.train(
        data=a.dados,
        epochs=a.epocas,
        imgsz=a.imagem,
        batch=16,
        seed=42,
        project=a.projeto,
        name="gatos-cachorros",
        exist_ok=True,
    )
    metricas = modelo.val()
    print(f"mAP50: {metricas.box.map50:.3f}  mAP50-95: {metricas.box.map:.3f}")


if __name__ == "__main__":
    main()
