"""Métricas de classificação binária em Python puro, sem NumPy nem PyTorch.

A classe positiva é sempre a erva daninha (dente-de-leão): `rotulos[i]` é True quando
a imagem i é um dente-de-leão e `probs[i]` é a probabilidade que o modelo deu a isso.
"""
from dataclasses import dataclass


@dataclass(frozen=True)
class Ponto:
    limiar: float
    precisao: float
    revocacao: float


def _validar(probs, rotulos):
    if len(probs) != len(rotulos):
        raise ValueError("probs e rotulos devem ter o mesmo tamanho")
    if not any(rotulos):
        raise ValueError("é preciso ao menos um exemplo positivo")
    if any(not 0.0 <= p <= 1.0 for p in probs):
        raise ValueError("probabilidades devem estar em [0, 1]")


def precisao_revocacao(probs, rotulos, limiar):
    """Precisão e revocação ao prever positivo quando `prob >= limiar`.

    Sem nenhuma previsão positiva, a precisão é 1.0 por convenção: nada foi
    arrancado, então nenhum tussilago foi arrancado por engano.
    """
    _validar(probs, rotulos)
    vp = sum(1 for p, r in zip(probs, rotulos) if p >= limiar and r)
    fp = sum(1 for p, r in zip(probs, rotulos) if p >= limiar and not r)
    positivos = sum(1 for r in rotulos if r)
    precisao = vp / (vp + fp) if vp + fp else 1.0
    return Ponto(limiar, precisao, vp / positivos)


def curva(probs, rotulos):
    """Um ponto por limiar candidato (cada probabilidade distinta), do maior ao menor."""
    _validar(probs, rotulos)
    return [precisao_revocacao(probs, rotulos, t) for t in sorted(set(probs), reverse=True)]


def matriz_confusao(reais, previstos, classes):
    """Matriz `m[real][previsto]` em contagens, na ordem de `classes`."""
    indice = {c: i for i, c in enumerate(classes)}
    m = [[0] * len(classes) for _ in classes]
    for r, p in zip(reais, previstos, strict=True):
        m[indice[r]][indice[p]] += 1
    return m
