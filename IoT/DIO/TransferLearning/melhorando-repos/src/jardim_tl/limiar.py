"""Escolhe o limiar de "arrancar" a partir da validação, nunca do teste.

O objetivo não é maximizar a acurácia: é garantir que quase tudo o que a câmera
mandar arrancar seja de fato dente-de-leão (precisão alta), e, respeitada essa
garantia, pegar o máximo possível de dentes-de-leão (revocação).
"""
from .metricas import Ponto, curva


class LimiarInatingivel(ValueError):
    """Nenhum limiar atinge a precisão pedida nesta validação."""


def escolher_limiar(probs, rotulos, precisao_alvo):
    """Devolve o `Ponto` com maior revocação entre os que têm `precisao >= precisao_alvo`.

    Empate de revocação: fica o limiar mais alto, que é o mais conservador.
    Sem nenhum ponto que atinja o alvo: levanta `LimiarInatingivel`.
    """
    if not 0.0 < precisao_alvo <= 1.0:
        raise ValueError("precisão alvo deve estar em (0, 1]")
    pontos = curva(probs, rotulos)  # do maior limiar para o menor
    aceitos = [p for p in pontos if p.precisao >= precisao_alvo]
    if not aceitos:
        raise LimiarInatingivel(f"nenhum limiar atinge precisão {precisao_alvo:.0%}")
    # max() fica com o primeiro em caso de empate, e a curva começa no maior limiar.
    return max(aceitos, key=lambda p: p.revocacao)
