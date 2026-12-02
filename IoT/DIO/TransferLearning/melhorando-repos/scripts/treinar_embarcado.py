"""Treina MobileNetV3-Small e VGG16 por transfer learning e mede o custo embarcado.

Os dois modelos partem do ImageNet com o extrator congelado e uma cabeça nova de 2
classes, agora com aumento de dados. Para cada um, o script:

1. guarda o estado com menor perda de validação;
2. exporta para ONNX e confere que o onnxruntime devolve as mesmas probabilidades;
3. mede o tamanho do arquivo ONNX e a latência mediana na CPU com lote 1;
4. grava as probabilidades de dente-de-leão da validação e do teste, que o
   `escolher_limiar.py` usa sem precisar de PyTorch.

Uso (a partir de melhorando-repos/, com a base da primeira entrega em ../dados):
    python scripts/treinar_embarcado.py --modelo mobilenet_v3
    python scripts/treinar_embarcado.py --modelo vgg16
"""
import argparse
import copy
import json
import statistics
import time
from pathlib import Path

import numpy as np
import onnxruntime as ort
import torch
from torch import nn
from torch.utils.data import DataLoader
from torchvision import datasets, models, transforms

MEDIA = (0.485, 0.456, 0.406)
DESVIO = (0.229, 0.224, 0.225)
DENTE = 0  # índice de "dente-de-leao" na ordem alfabética do ImageFolder


def transformacoes():
    final = [transforms.ToTensor(), transforms.Normalize(MEDIA, DESVIO)]
    treino = transforms.Compose([
        transforms.RandomResizedCrop(224, scale=(0.6, 1.0)),
        transforms.RandomHorizontalFlip(),
        transforms.ColorJitter(0.3, 0.3, 0.2),
        *final,
    ])
    avaliacao = transforms.Compose([transforms.Resize((224, 224)), *final])
    return treino, avaliacao


def construir(nome, n_classes):
    if nome == "mobilenet_v3":
        rede = models.mobilenet_v3_small(weights=models.MobileNet_V3_Small_Weights.IMAGENET1K_V1)
        for p in rede.parameters():
            p.requires_grad = False
        rede.classifier[3] = nn.Linear(rede.classifier[3].in_features, n_classes)
        return rede
    rede = models.vgg16(weights=models.VGG16_Weights.IMAGENET1K_V1)
    for p in rede.parameters():
        p.requires_grad = False
    rede.classifier[6] = nn.Linear(4096, n_classes)
    return rede


def probabilidades(rede, carregador, dispositivo):
    rede.eval()
    probs, rotulos = [], []
    with torch.no_grad():
        for x, y in carregador:
            p = torch.softmax(rede(x.to(dispositivo)), dim=1)[:, DENTE]
            probs += p.cpu().tolist()
            rotulos += (y == DENTE).tolist()
    return probs, rotulos


def treinar(rede, carregar, epocas, dispositivo):
    otimizador = torch.optim.Adam([p for p in rede.parameters() if p.requires_grad], lr=1e-3)
    perda_fn = nn.CrossEntropyLoss()
    melhor, melhor_perda = None, float("inf")
    for epoca in range(1, epocas + 1):
        rede.train()
        for x, y in carregar["treino"]:
            otimizador.zero_grad()
            perda_fn(rede(x.to(dispositivo)), y.to(dispositivo)).backward()
            otimizador.step()
        rede.eval()
        with torch.no_grad():
            pv = sum(perda_fn(rede(x.to(dispositivo)), y.to(dispositivo)).item() * len(y)
                     for x, y in carregar["validacao"]) / len(carregar["validacao"].dataset)
        print(f"época {epoca:2d}  perda validação {pv:.4f}")
        if pv < melhor_perda:
            melhor_perda, melhor = pv, copy.deepcopy(rede.state_dict())
    rede.load_state_dict(melhor)


def exportar_e_medir(rede, destino, repeticoes):
    rede = rede.cpu().eval()
    x = torch.randn(1, 3, 224, 224)
    torch.onnx.export(rede, (x,), destino, input_names=["imagem"], output_names=["logits"],
                      dynamic_shapes={"x": {0: torch.export.Dim("lote")}}, dynamo=True,
                      external_data=False)
    sessao = ort.InferenceSession(str(destino), providers=["CPUExecutionProvider"])
    with torch.no_grad():
        esperado = torch.softmax(rede(x), 1).numpy()
    obtido = sessao.run(None, {"imagem": x.numpy()})[0]
    obtido = np.exp(obtido) / np.exp(obtido).sum(1, keepdims=True)
    divergencia = float(np.abs(esperado - obtido).max())

    entrada = {"imagem": x.numpy()}
    for _ in range(10):
        sessao.run(None, entrada)
    tempos = []
    for _ in range(repeticoes):
        inicio = time.perf_counter()
        sessao.run(None, entrada)
        tempos.append((time.perf_counter() - inicio) * 1000)
    return destino.stat().st_size / 1e6, statistics.median(tempos), divergencia


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--modelo", choices=["mobilenet_v3", "vgg16"], required=True)
    p.add_argument("--dados", default="../dados")
    p.add_argument("--epocas", type=int, default=15)
    p.add_argument("--repeticoes", type=int, default=100)
    p.add_argument("--resultados", default="resultados")
    p.add_argument("--pesos", default="../runs")
    a = p.parse_args()

    torch.manual_seed(42)
    dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
    t_treino, t_aval = transformacoes()
    conjuntos = {
        nome: datasets.ImageFolder(Path(a.dados) / nome, t_treino if nome == "treino" else t_aval)
        for nome in ("treino", "validacao", "teste")
    }
    carregar = {nome: DataLoader(ds, batch_size=32, shuffle=(nome == "treino"))
                for nome, ds in conjuntos.items()}

    rede = construir(a.modelo, len(conjuntos["treino"].classes)).to(dispositivo)
    treinar(rede, carregar, a.epocas, dispositivo)
    val = probabilidades(rede, carregar["validacao"], dispositivo)
    teste = probabilidades(rede, carregar["teste"], dispositivo)
    acuracia = sum((pr >= 0.5) == r for pr, r in zip(*teste)) / len(teste[0])

    Path(a.pesos).mkdir(parents=True, exist_ok=True)
    tamanho, latencia, divergencia = exportar_e_medir(rede, Path(a.pesos) / f"{a.modelo}.onnx",
                                                     a.repeticoes)
    print(f"{a.modelo}: teste {acuracia:.3f}  ONNX {tamanho:.1f} MB  "
          f"{latencia:.1f} ms/imagem na CPU  divergência ONNX {divergencia:.1e}")

    Path(a.resultados).mkdir(parents=True, exist_ok=True)
    relatorio = {
        "modelo": a.modelo,
        "tamanho_mb": tamanho,
        "latencia_ms": latencia,
        "acuracia_teste": acuracia,
        "divergencia_onnx": divergencia,
        "validacao": {"probs": val[0], "rotulos": val[1]},
        "teste": {"probs": teste[0], "rotulos": teste[1],
                  "arquivos": [Path(c).name for c, _ in conjuntos["teste"].samples]},
    }
    (Path(a.resultados) / f"{a.modelo}.json").write_text(
        json.dumps(relatorio, indent=2, ensure_ascii=False), encoding="utf-8")


if __name__ == "__main__":
    main()
