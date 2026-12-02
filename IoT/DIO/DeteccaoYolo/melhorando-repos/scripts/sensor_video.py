"""Sensor inteligente: roda o YOLO num vídeo ou webcam e publica eventos estáveis em JSON Lines.

Uso:
    python scripts/sensor_video.py --pesos best.pt --fonte 0
    python scripts/sensor_video.py --pesos best.pt --fonte video.mp4 --entrar 5 --sair 15

Cada linha de saída é um evento, pronto para ir a um broker MQTT ou a um log:
    {"quadro": 42, "classe": "gato", "tipo": "entrou"}
"""
import argparse
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))
from sensor_yolo import Deteccao, SensorPresenca  # noqa: E402


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--pesos", required=True)
    p.add_argument("--fonte", default="0", help="arquivo de vídeo ou índice da webcam")
    p.add_argument("--confianca", type=float, default=0.5)
    p.add_argument("--entrar", type=int, default=3, help="quadros seguidos para anunciar entrada")
    p.add_argument("--sair", type=int, default=10, help="quadros seguidos para anunciar saída")
    a = p.parse_args()

    from ultralytics import YOLO  # dependência opcional: só necessária para rodar o modelo

    modelo = YOLO(a.pesos)
    sensor = SensorPresenca(
        tuple(modelo.names.values()), a.confianca, a.entrar, a.sair
    )
    fonte = int(a.fonte) if a.fonte.isdigit() else a.fonte
    # conf baixo no modelo: quem decide o limiar é o sensor, com histerese.
    for resultado in modelo.predict(fonte, stream=True, conf=0.25, verbose=False):
        deteccoes = [
            Deteccao(modelo.names[int(c)], float(s))
            for c, s in zip(resultado.boxes.cls, resultado.boxes.conf)
        ]
        for evento in sensor.atualizar(deteccoes):
            print(json.dumps(evento.__dict__, ensure_ascii=False), flush=True)


if __name__ == "__main__":
    main()
