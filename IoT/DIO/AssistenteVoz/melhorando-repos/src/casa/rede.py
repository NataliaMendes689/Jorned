"""Classificador de intenções: vetorização por hashing e rede neural MLP em NumPy.

Entrada: frase normalizada -> vetor esparso de n-gramas (palavras, bigramas de palavras e
trigramas de caracteres) projetado por CRC32 em `dimensao` posições e normalizado (L2).
Rede: uma camada oculta ReLU e saída softmax, treinada com Adam, regularização L2 e parada
antecipada pela perda de validação. Tudo é determinístico dada a semente.
"""
from dataclasses import dataclass, field
from pathlib import Path
import zlib

import numpy as np

from .texto import normalizar


def ngramas(frase: str) -> list[str]:
    """Palavras, bigramas de palavras e trigramas de caracteres (com bordas) da frase normalizada."""
    palavras = normalizar(frase).split()
    saida = [f"p:{p}" for p in palavras]
    saida += [f"b:{a}_{b}" for a, b in zip(palavras, palavras[1:])]
    for p in palavras:
        marcada = f"<{p}>"
        saida += [f"c:{marcada[i:i + 3]}" for i in range(len(marcada) - 2)]
    return saida


def vetorizar(frases: list[str], dimensao: int) -> np.ndarray:
    """Matriz (frases x dimensao) com a contagem de n-gramas por posição de hash, normalizada por linha."""
    matriz = np.zeros((len(frases), dimensao), dtype=np.float32)
    for i, frase in enumerate(frases):
        for g in ngramas(frase):
            matriz[i, zlib.crc32(g.encode()) % dimensao] += 1.0
    normas = np.linalg.norm(matriz, axis=1, keepdims=True)
    return matriz / np.where(normas == 0, 1.0, normas)


@dataclass
class Rede:
    """Pesos da MLP e os rótulos na ordem da camada de saída."""

    classes: list[str]
    dimensao: int
    w1: np.ndarray
    b1: np.ndarray
    w2: np.ndarray
    b2: np.ndarray
    historico: list[float] = field(default_factory=list)

    def probabilidades(self, frases: list[str]) -> np.ndarray:
        """Probabilidade de cada classe para cada frase (linhas somam 1)."""
        return _adiante(vetorizar(frases, self.dimensao), self)[1]

    def salvar(self, caminho: Path) -> None:
        np.savez_compressed(caminho, classes=np.array(self.classes), dimensao=self.dimensao,
                            w1=self.w1, b1=self.b1, w2=self.w2, b2=self.b2)

    @classmethod
    def carregar(cls, caminho: Path) -> "Rede":
        with np.load(caminho) as dados:
            return cls([str(c) for c in dados["classes"]], int(dados["dimensao"]),
                       dados["w1"], dados["b1"], dados["w2"], dados["b2"])


def _adiante(x: np.ndarray, rede: Rede) -> tuple[np.ndarray, np.ndarray]:
    oculta = np.maximum(0.0, x @ rede.w1 + rede.b1)
    logits = oculta @ rede.w2 + rede.b2
    exp = np.exp(logits - logits.max(axis=1, keepdims=True))
    return oculta, exp / exp.sum(axis=1, keepdims=True)


def _perda(probs: np.ndarray, y: np.ndarray) -> float:
    return float(-np.log(probs[np.arange(len(y)), y] + 1e-12).mean())


def treinar(frases: list[str], rotulos: list[str], validacao: tuple[list[str], list[str]], *, dimensao: int = 1024,
            oculta: int = 64, epocas: int = 200, lote: int = 32, taxa: float = 0.01, l2: float = 1e-4,
            paciencia: int = 15, semente: int = 42) -> Rede:
    """Treina a MLP e devolve os pesos da época com a menor perda de validação."""
    classes = sorted(set(rotulos))
    indice = {c: i for i, c in enumerate(classes)}
    x, y = vetorizar(frases, dimensao), np.array([indice[r] for r in rotulos])
    xv, yv = vetorizar(validacao[0], dimensao), np.array([indice[r] for r in validacao[1]])
    rng = np.random.default_rng(semente)
    rede = Rede(classes, dimensao,
                rng.normal(0, np.sqrt(2 / dimensao), (dimensao, oculta)).astype(np.float32), np.zeros(oculta, np.float32),
                rng.normal(0, np.sqrt(2 / oculta), (oculta, len(classes))).astype(np.float32), np.zeros(len(classes), np.float32))
    params = ["w1", "b1", "w2", "b2"]
    m = {p: np.zeros_like(getattr(rede, p)) for p in params}
    v = {p: np.zeros_like(getattr(rede, p)) for p in params}
    melhor, melhor_pesos, sem_melhora, passo = np.inf, None, 0, 0
    for _ in range(epocas):
        ordem = rng.permutation(len(y))
        for inicio in range(0, len(y), lote):
            idx = ordem[inicio:inicio + lote]
            xb, yb = x[idx], y[idx]
            h, probs = _adiante(xb, rede)
            delta = probs.copy()
            delta[np.arange(len(yb)), yb] -= 1
            delta /= len(yb)
            grad = {"w2": h.T @ delta + l2 * rede.w2, "b2": delta.sum(axis=0)}
            dh = (delta @ rede.w2.T) * (h > 0)
            grad["w1"] = xb.T @ dh + l2 * rede.w1
            grad["b1"] = dh.sum(axis=0)
            passo += 1
            for p in params:
                m[p] = 0.9 * m[p] + 0.1 * grad[p]
                v[p] = 0.999 * v[p] + 0.001 * grad[p] ** 2
                corr_m, corr_v = m[p] / (1 - 0.9 ** passo), v[p] / (1 - 0.999 ** passo)
                setattr(rede, p, (getattr(rede, p) - taxa * corr_m / (np.sqrt(corr_v) + 1e-8)).astype(np.float32))
        perda_val = _perda(_adiante(xv, rede)[1], yv)
        rede.historico.append(perda_val)
        if perda_val < melhor - 1e-4:
            melhor, melhor_pesos, sem_melhora = perda_val, {p: getattr(rede, p).copy() for p in params}, 0
        else:
            sem_melhora += 1
            if sem_melhora >= paciencia:
                break
    for p, valor in melhor_pesos.items():
        setattr(rede, p, valor)
    return rede
