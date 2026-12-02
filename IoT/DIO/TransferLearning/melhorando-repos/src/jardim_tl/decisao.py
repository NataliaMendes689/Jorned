"""Transforma a probabilidade do modelo numa ação da câmera de jardim.

Errar para os dois lados não custa o mesmo: arrancar um tussilago (a flor amarela
parecida, cultivada como planta medicinal) é perder a planta errada, enquanto deixar
um dente-de-leão para a próxima ronda custa quase nada.
Por isso há duas fronteiras e uma faixa intermediária:

    0 ─── preservar ───┤ limiar_preservar ├── incerto ──┤ limiar_arrancar ├── arrancar ─── 1
"""
from dataclasses import dataclass
from enum import Enum


class Acao(str, Enum):
    ARRANCAR = "arrancar"
    PRESERVAR = "preservar"
    INCERTO = "incerto"


@dataclass(frozen=True)
class Politica:
    limiar_arrancar: float
    limiar_preservar: float = 0.5

    def __post_init__(self):
        if not 0.0 <= self.limiar_preservar <= self.limiar_arrancar <= 1.0:
            raise ValueError("exige 0 <= limiar_preservar <= limiar_arrancar <= 1")

    def decidir(self, prob_dente):
        if not 0.0 <= prob_dente <= 1.0:
            raise ValueError("probabilidade deve estar em [0, 1]")
        if prob_dente >= self.limiar_arrancar:
            return Acao.ARRANCAR
        if prob_dente < self.limiar_preservar:
            return Acao.PRESERVAR
        return Acao.INCERTO


def resumir(acoes):
    """Contagem por ação, com as três chaves sempre presentes (pronto para JSON)."""
    resumo = {a.value: 0 for a in Acao}
    for a in acoes:
        resumo[Acao(a).value] += 1
    return resumo
