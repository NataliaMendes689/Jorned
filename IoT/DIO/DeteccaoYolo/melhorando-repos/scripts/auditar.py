"""Audita um dataset YOLO antes do treino e falha se houver rótulo quebrado.

Uso:
    python scripts/auditar.py ../dados --classes 2
"""
import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))
from sensor_yolo import auditar  # noqa: E402


def main():
    p = argparse.ArgumentParser()
    p.add_argument("dataset", type=Path)
    p.add_argument("--classes", type=int, default=2)
    a = p.parse_args()

    total_erros = 0
    for split in ("train", "val"):
        r = auditar(a.dataset / "images" / split, a.dataset / "labels" / split, a.classes)
        total_erros += sum(len(e) for e in r["erros"].values())
        print(f"{split}: {r['imagens']} imagens, instâncias {r['instancias']}, "
              f"{len(r['erros'])} arquivo(s) com problema")
        for nome, erros in list(r["erros"].items())[:10]:
            print(f"  {nome}: {'; '.join(erros)}")
    sys.exit(1 if total_erros else 0)


if __name__ == "__main__":
    main()
