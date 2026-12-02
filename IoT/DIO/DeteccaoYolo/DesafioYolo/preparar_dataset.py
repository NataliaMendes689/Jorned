"""Monta um dataset YOLO com duas classes (gato e cachorro) a partir do COCO 2017.

As imagens não ficam no repositório: este script baixa as anotações oficiais,
seleciona as fotos com gatos e cachorros e grava os rótulos no formato YOLO.

Uso:
    python preparar_dataset.py --destino ../dados --por-classe 500
"""
import argparse
import json
import random
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ANOTACOES_URL = "http://images.cocodataset.org/annotations/annotations_trainval2017.zip"
IMAGEM_URL = "http://images.cocodataset.org/{split}/{arquivo}"
CLASSES = {17: 0, 18: 1}  # id COCO -> id YOLO (17 = cat, 18 = dog)
NOMES = ["gato", "cachorro"]


def baixar(url, destino):
    if not destino.exists():
        destino.parent.mkdir(parents=True, exist_ok=True)
        urllib.request.urlretrieve(url, destino)


def carregar_anotacoes(cache, split):
    zip_path = cache / "annotations_trainval2017.zip"
    baixar(ANOTACOES_URL, zip_path)
    with zipfile.ZipFile(zip_path) as z:
        return json.loads(z.read(f"annotations/instances_{split}.json"))


def preparar(destino, cache, split_coco, split_yolo, limite, semente):
    dados = carregar_anotacoes(cache, split_coco)
    imagens = {img["id"]: img for img in dados["images"]}
    caixas = {}
    for anot in dados["annotations"]:
        if anot["category_id"] in CLASSES and not anot["iscrowd"]:
            caixas.setdefault(anot["image_id"], []).append(anot)

    ids = sorted(caixas)
    random.Random(semente).shuffle(ids)
    por_classe = {0: 0, 1: 0}
    escolhidas = []
    for image_id in ids:
        presentes = {CLASSES[a["category_id"]] for a in caixas[image_id]}
        if all(por_classe[c] >= limite for c in presentes):
            continue
        escolhidas.append(image_id)
        for c in presentes:
            por_classe[c] += 1

    pasta_img = destino / "images" / split_yolo
    pasta_lbl = destino / "labels" / split_yolo
    pasta_lbl.mkdir(parents=True, exist_ok=True)

    def processar(image_id):
        img = imagens[image_id]
        w, h = img["width"], img["height"]
        linhas = []
        for a in caixas[image_id]:
            x, y, bw, bh = a["bbox"]
            linhas.append(
                f"{CLASSES[a['category_id']]} {(x + bw / 2) / w:.6f} {(y + bh / 2) / h:.6f} "
                f"{bw / w:.6f} {bh / h:.6f}"
            )
        nome = Path(img["file_name"]).stem
        (pasta_lbl / f"{nome}.txt").write_text("\n".join(linhas) + "\n")
        baixar(IMAGEM_URL.format(split=split_coco, arquivo=img["file_name"]), pasta_img / img["file_name"])

    with ThreadPoolExecutor(max_workers=16) as pool:
        list(pool.map(processar, escolhidas))
    print(f"{split_yolo}: {len(escolhidas)} imagens, instâncias por classe {por_classe}")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--destino", type=Path, default=Path("../dados"))
    p.add_argument("--por-classe", type=int, default=500)
    p.add_argument("--semente", type=int, default=42)
    a = p.parse_args()
    cache = a.destino / "_cache"
    preparar(a.destino, cache, "train2017", "train", a.por_classe, a.semente)
    preparar(a.destino, cache, "val2017", "val", a.por_classe // 4, a.semente)
    (a.destino / "data.yaml").write_text(
        f"path: {a.destino.resolve().as_posix()}\ntrain: images/train\nval: images/val\n"
        f"names:\n  0: {NOMES[0]}\n  1: {NOMES[1]}\n"
    )


if __name__ == "__main__":
    main()
