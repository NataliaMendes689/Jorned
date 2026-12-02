"""Treina os dois modelos do roteiro de transfer learning e grava as métricas.

- `cnn`: rede convolucional pequena treinada do zero, a mesma arquitetura do notebook
  de referência do ml4a (4 convoluções de 32 filtros, densa de 256, dropout).
- `vgg16`: VGG16 pré-treinada no ImageNet com **todas** as camadas congeladas; só a
  última camada (4096 → 2) é nova e treinável.

O estado com menor perda de validação é o que vai para o teste e para o disco.

Uso:
    python treinar.py --modelo cnn
    python treinar.py --modelo vgg16
"""
import argparse
import copy
import json
from pathlib import Path

import torch
from torch import nn
from torch.utils.data import DataLoader
from torchvision import datasets, models, transforms

MEDIA = (0.485, 0.456, 0.406)
DESVIO = (0.229, 0.224, 0.225)
EPOCAS_PADRAO = {"cnn": 100, "vgg16": 10}


def transformacao():
    return transforms.Compose([
        transforms.Resize((224, 224)),
        transforms.ToTensor(),
        transforms.Normalize(MEDIA, DESVIO),
    ])


def cnn_do_zero(n_classes):
    def bloco(entrada):
        return [nn.Conv2d(entrada, 32, 3), nn.ReLU(), nn.MaxPool2d(2)]

    return nn.Sequential(
        *bloco(3), *bloco(32), nn.Dropout(0.25),
        *bloco(32), *bloco(32), nn.Dropout(0.25),
        nn.Flatten(),
        nn.Linear(32 * 12 * 12, 256), nn.ReLU(), nn.Dropout(0.5),
        nn.Linear(256, n_classes),
    )


def vgg16_congelada(n_classes):
    rede = models.vgg16(weights=models.VGG16_Weights.IMAGENET1K_V1)
    for p in rede.parameters():
        p.requires_grad = False
    rede.classifier[6] = nn.Linear(4096, n_classes)
    return rede


def rodar_epoca(rede, carregador, perda_fn, dispositivo, otimizador=None):
    rede.train(otimizador is not None)
    total, acertos, soma_perda = 0, 0, 0.0
    matriz = None
    with torch.set_grad_enabled(otimizador is not None):
        for x, y in carregador:
            x, y = x.to(dispositivo), y.to(dispositivo)
            saida = rede(x)
            perda = perda_fn(saida, y)
            if otimizador is not None:
                otimizador.zero_grad()
                perda.backward()
                otimizador.step()
            pred = saida.argmax(1)
            soma_perda += perda.item() * len(y)
            acertos += (pred == y).sum().item()
            total += len(y)
            n = saida.shape[1]
            m = torch.bincount(y * n + pred, minlength=n * n).reshape(n, n).cpu()
            matriz = m if matriz is None else matriz + m
    return soma_perda / total, acertos / total, matriz.tolist()


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--modelo", choices=["cnn", "vgg16"], required=True)
    p.add_argument("--dados", default="../dados")
    p.add_argument("--epocas", type=int)
    p.add_argument("--lote", type=int, default=32)
    p.add_argument("--resultados", default="resultados")
    p.add_argument("--pesos", default="../runs")
    a = p.parse_args()
    epocas = a.epocas or EPOCAS_PADRAO[a.modelo]

    torch.manual_seed(42)
    dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
    conjuntos = {
        nome: datasets.ImageFolder(Path(a.dados) / nome, transformacao())
        for nome in ("treino", "validacao", "teste")
    }
    classes = conjuntos["treino"].classes
    carregar = {
        nome: DataLoader(ds, batch_size=a.lote, shuffle=(nome == "treino"))
        for nome, ds in conjuntos.items()
    }

    rede = (cnn_do_zero if a.modelo == "cnn" else vgg16_congelada)(len(classes)).to(dispositivo)
    treinaveis = [p for p in rede.parameters() if p.requires_grad]
    otimizador = torch.optim.Adam(treinaveis, lr=1e-3)
    perda_fn = nn.CrossEntropyLoss()

    historico, melhor, melhor_perda = [], None, float("inf")
    for epoca in range(1, epocas + 1):
        pt, at, _ = rodar_epoca(rede, carregar["treino"], perda_fn, dispositivo, otimizador)
        pv, av, _ = rodar_epoca(rede, carregar["validacao"], perda_fn, dispositivo)
        historico.append({"epoca": epoca, "perda_treino": pt, "acuracia_treino": at,
                          "perda_validacao": pv, "acuracia_validacao": av})
        print(f"época {epoca:3d}  perda {pt:.3f}/{pv:.3f}  acurácia {at:.3f}/{av:.3f}")
        if pv < melhor_perda:
            melhor_perda, melhor = pv, copy.deepcopy(rede.state_dict())

    rede.load_state_dict(melhor)
    perda_teste, acc_teste, matriz = rodar_epoca(rede, carregar["teste"], perda_fn, dispositivo)
    print(f"teste: perda {perda_teste:.3f}  acurácia {acc_teste:.3f}")

    Path(a.pesos).mkdir(parents=True, exist_ok=True)
    torch.save(melhor, Path(a.pesos) / f"{a.modelo}.pt")
    Path(a.resultados).mkdir(parents=True, exist_ok=True)
    relatorio = {
        "modelo": a.modelo,
        "classes": classes,
        "imagens": {nome: len(ds) for nome, ds in conjuntos.items()},
        "parametros_totais": sum(p.numel() for p in rede.parameters()),
        "parametros_treinaveis": sum(p.numel() for p in treinaveis),
        "historico": historico,
        "teste": {"perda": perda_teste, "acuracia": acc_teste, "matriz_confusao": matriz},
    }
    (Path(a.resultados) / f"{a.modelo}.json").write_text(
        json.dumps(relatorio, indent=2, ensure_ascii=False), encoding="utf-8")


if __name__ == "__main__":
    main()
